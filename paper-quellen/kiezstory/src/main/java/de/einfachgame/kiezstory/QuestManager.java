package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.tile.Tile;
import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class QuestManager {
   private final KiezStoryPlugin plugin;
   private final Map<Integer, Chapter> chapters = new TreeMap();

   public QuestManager(KiezStoryPlugin plugin) {
      this.plugin = plugin;
      this.load();
   }

   public void load() {
      this.chapters.clear();
      File f = new File(this.plugin.getDataFolder(), "quests.yml");
      YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
      ConfigurationSection all = y.getConfigurationSection("kapitel");
      if (all == null) {
         this.plugin.getLogger().warning("quests.yml enthält keine Kapitel!");
      } else {
         for(String key : all.getKeys(false)) {
            ConfigurationSection s = all.getConfigurationSection(key);
            if (s != null) {
               Chapter c = new Chapter();
               c.number = Integer.parseInt(key);
               c.name = s.getString("name", "Kapitel " + key);
               c.bonus = s.getInt("bonus", 0);
               c.outro = s.getStringList("abschluss");

               for(Map<?, ?> m : s.getMapList("auftraege")) {
                  Quest q = new Quest();
                  q.id = String.valueOf(m.get("id"));

                  try {
                     q.type = QuestManager.Type.valueOf(String.valueOf(m.get("typ")).toUpperCase());
                  } catch (IllegalArgumentException var13) {
                     Logger var10000 = this.plugin.getLogger();
                     String var10001 = q.id;
                     var10000.warning("Unbekannter Auftrags-Typ bei " + var10001 + ": " + String.valueOf(m.get("typ")));
                     continue;
                  }

                  q.title = String.valueOf(m.get("titel"));
                  Object var12 = m.get("ziel");
                  int var20;
                  if (var12 instanceof Number) {
                     Number n = (Number)var12;
                     var20 = n.intValue();
                  } else {
                     var20 = 1;
                  }

                  q.target = var20;
                  var12 = m.get("belohnung");
                  if (var12 instanceof Number) {
                     Number n = (Number)var12;
                     var20 = n.intValue();
                  } else {
                     var20 = 0;
                  }

                  q.reward = var20;
                  q.machine = m.get("maschine") == null ? null : String.valueOf(m.get("maschine"));
                  if (m.get("material") != null) {
                     q.material = Material.matchMaterial(String.valueOf(m.get("material")));
                  }

                  var12 = m.get("text");
                  if (var12 instanceof List) {
                     List<?> list = (List)var12;
                     list.forEach((o) -> q.text.add(String.valueOf(o)));
                  }

                  var12 = m.get("geschenk");
                  if (var12 instanceof List) {
                     List<?> list = (List)var12;
                     list.forEach((o) -> q.gifts.add(String.valueOf(o)));
                  }

                  c.quests.add(q);
               }

               this.chapters.put(c.number, c);
            }
         }

         this.plugin.getLogger().info(this.chapters.size() + " Kapitel geladen.");
      }
   }

   public Chapter chapter(int n) {
      return (Chapter)this.chapters.get(n);
   }

   public Quest current(PlayerData d) {
      Chapter c = (Chapter)this.chapters.get(d.chapter);
      return c != null && d.quest < c.quests.size() ? (Quest)c.quests.get(d.quest) : null;
   }

   public String chapterName(PlayerData d) {
      Chapter c = (Chapter)this.chapters.get(d.chapter);
      return c == null ? "Fortsetzung folgt" : c.name;
   }

   public int progress(Player p, PlayerData d, Quest q) {
      World w = this.plugin.cityWorld(d);
      de.einfachgame.kiezstory.netz.KiezNetz netz = this.plugin.netz();
      de.einfachgame.kiezstory.bedarf.BedarfPruefer bedarf = this.plugin.bedarf();
      switch (q.type) {
         case WEBSEITE:
            return netz != null && netz.webseiteAktuell(d.uuid) ? 1 : 0;
         case WEBSEITE_UMZUG:
            return netz != null && netz.webseiteUmgezogen(d.uuid) ? 1 : 0;
         case FUNKMAST:
            return netz == null ? 0 : netz.funkmastenMitStrom(d.uuid);
         case WASSER:
            return bedarf == null ? 0 : bedarf.haeuserMit(de.einfachgame.kiezstory.bedarf.Bedarf.WASSER, d);
         case GAS:
            return bedarf == null ? 0 : bedarf.haeuserMit(de.einfachgame.kiezstory.bedarf.Bedarf.GAS, d);
         default:
            break;
      }

      switch (q.type.ordinal()) {
         case 1:
         case 2:
            if (w == null) {
               return Math.max(0, d.lastProgress);
            }

            int count = 0;

            for(Tile t : TechCoreBridge.tilesInPlot(w, d.plot)) {
               if (q.machine != null && q.machine.equals(TechCoreBridge.idOf(t)) && (q.type == QuestManager.Type.AUFSTELLEN || t.energy() > 0)) {
                  ++count;
               }
            }

            return count;
         case 3:
            return d.powered;
         case 4:
            return d.residents;
         case 5:
            return d.neubauten;
         case 6:
            return d.customPowered;
         default:
            return d.progress;
      }
   }

   public void start(Player p, PlayerData d) {
      Quest q = this.current(d);
      if (q != null && !d.questStarted) {
         if (q.type == QuestManager.Type.GESPRAECH) {
            Msg.send(p, "<yellow>Neuer Auftrag:</yellow> <white>" + q.title + "</white> <gray>(Rechtsklick auf Otto vor der Werkstatt)</gray>");
         } else {
            d.questStarted = true;
            Msg.send(p, "<yellow>Neuer Auftrag:</yellow> <white>" + q.title);
            q.text.forEach((line) -> Msg.otto(p, line));
            this.giveGifts(p, q);
         }
      }
   }

   private void giveGifts(Player p, Quest q) {
      for(String g : q.gifts) {
         String[] parts = g.split(":");
         int amount = 1;
         String id;
         if (g.startsWith("minecraft:")) {
            id = parts[0] + ":" + parts[1];
            if (parts.length > 2) {
               amount = parseInt(parts[2]);
            }
         } else {
            id = parts[0];
            if (parts.length > 1) {
               amount = parseInt(parts[1]);
            }
         }

         ItemStack stack = TechCoreBridge.item(id, amount);
         if (stack == null) {
            this.plugin.getLogger().warning("Geschenk nicht gefunden: " + g);
         } else {
            p.getInventory().addItem(new ItemStack[]{stack}).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
            Msg.send(p, "<green>Du hast bekommen:</green> <white>" + amount + "x " + plainName(stack));
         }
      }

   }

   public void talk(Player p, PlayerData d) {
      Quest q = this.current(d);
      if (q == null) {
         Msg.otto(p, "Du hast alles geschafft, was ich mir vorgenommen hatte. Neue Kapitel kommen bald!");
      } else if (q.type == QuestManager.Type.GESPRAECH) {
         d.questStarted = true;
         q.text.forEach((line) -> Msg.otto(p, line));
         this.giveGifts(p, q);
         d.progress = q.target;
         this.check(p, d);
      } else if (q.type == QuestManager.Type.LIEFERN && q.material != null) {
         int need = q.target - d.progress;
         int removed = 0;
         ItemStack[] contents = p.getInventory().getStorageContents();

         for(int i = 0; i < contents.length && removed < need; ++i) {
            ItemStack s = contents[i];
            if (s != null && s.getType() == q.material && TechCoreBridge.idOf(s) == null) {
               int take = Math.min(need - removed, s.getAmount());
               s.setAmount(s.getAmount() - take);
               removed += take;
            }
         }

         p.getInventory().setStorageContents(contents);
         if (removed > 0) {
            d.progress += removed;
            Msg.otto(p, "Danke! " + removed + " abgegeben – noch " + Math.max(0, q.target - d.progress) + " fehlen.");
            this.check(p, d);
         } else {
            int var10 = q.target - d.progress;
            Msg.otto(p, "Bring mir bitte " + var10 + " " + q.material.name().toLowerCase().replace('_', ' ') + ".");
         }

      } else {
         String var10001 = q.title;
         Msg.send(p, "<yellow>Auftrag:</yellow> <white>" + var10001 + "</white> <gray>(" + this.progress(p, d, q) + "/" + q.target + ")");
         q.text.forEach((line) -> Msg.otto(p, line));
      }
   }

   public void check(Player p, PlayerData d) {
      Quest q = this.current(d);
      if (q != null) {
         if (q.type != QuestManager.Type.GESPRAECH) {
            this.start(p, d);
         }

         int prog = this.progress(p, d, q);
         d.lastProgress = prog;
         if (prog >= q.target) {
            TechCoreBridge.credit(d.uuid, d.name, (long)q.reward, "Auftrag: " + q.title);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.2F);
            Msg.send(p, "<green>Auftrag geschafft:</green> <white>" + q.title + "</white> <gold>+" + q.reward + " Kiezmark");
            ++d.quest;
            d.progress = 0;
            d.questStarted = false;
            Chapter c = (Chapter)this.chapters.get(d.chapter);
            if (c != null && d.quest >= c.quests.size()) {
               TechCoreBridge.credit(d.uuid, d.name, (long)c.bonus, "Kapitel " + c.number + " geschafft");
               p.showTitle(Title.title(Msg.c("<gold>Kapitel " + c.number + " geschafft!"), Msg.c("<yellow>" + c.name + " <gray>– Bonus: <gold>" + c.bonus + " Kiezmark"), Times.times(Duration.ofMillis(500L), Duration.ofSeconds(4L), Duration.ofSeconds(1L))));
               p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
               c.outro.forEach((line) -> Msg.otto(p, line));
               ++d.chapter;
               d.quest = 0;
               Chapter next = (Chapter)this.chapters.get(d.chapter);
               if (next != null) {
                  Msg.send(p, "<gold>Kapitel " + next.number + ": " + next.name + "</gold> <gray>– in Ottos Kiosk gibt es neue Technik!");
               }

               // Die Stadt wächst mit: neue Bezirke werden aufgebaut (KiezMap-Stufe = geschaffte Kapitel).
               this.plugin.syncStage(p, d);
            }

            this.plugin.store().save(d);
            this.start(p, d);
         }
      }
   }

   private static int parseInt(String s) {
      try {
         return Integer.parseInt(s.trim());
      } catch (NumberFormatException var2) {
         return 1;
      }
   }

   static String plainName(ItemStack s) {
      return s.hasItemMeta() && s.getItemMeta().hasDisplayName() ? PlainTextComponentSerializer.plainText().serialize(s.getItemMeta().displayName()) : s.getType().name().toLowerCase().replace('_', ' ');
   }

   public static enum Type {
      GESPRAECH,
      AUFSTELLEN,
      LAUFEN,
      HAEUSER,
      EINWOHNER,
      NEUBAU,
      EIGENBAU,
      LIEFERN,
      /** Netz-Teil: Stadt-Webseite ist aktuell (ziel 1) */
      WEBSEITE,
      /** Netz-Teil: Webseite ist auf den eigenen TechCore-Server umgezogen (ziel 1) */
      WEBSEITE_UMZUG,
      /** Netz-Teil: so viele Funkmasten mit Strom stehen in der Stadt (ziel) */
      FUNKMAST,
      /** Bedarf-Teil: so viele Häuser haben Wasser (ziel) */
      WASSER,
      /** Bedarf-Teil: so viele Häuser haben Gas (ziel) */
      GAS;
   }

   public static class Quest {
      String id;
      Type type;
      String title;
      int target;
      int reward;
      String machine;
      Material material;
      List<String> text = new ArrayList();
      List<String> gifts = new ArrayList();
   }

   public static class Chapter {
      int number;
      String name;
      int bonus;
      List<Quest> quests = new ArrayList();
      List<String> outro = new ArrayList();
   }
}
