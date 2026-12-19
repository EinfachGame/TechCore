package de.einfachgame.kiezstory;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class Shop implements Listener {
   private final KiezStoryPlugin plugin;
   private final List<Offer> offers = new ArrayList();
   private final Map<String, Integer> unlock = new HashMap();

   public Shop(KiezStoryPlugin plugin) {
      this.plugin = plugin;
      this.load();
   }

   public void load() {
      this.offers.clear();
      this.unlock.clear();
      YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(this.plugin.getDataFolder(), "shop.yml"));

      for(Map<?, ?> m : y.getMapList("angebote")) {
         Offer o = new Offer();
         o.id = String.valueOf(m.get("id"));
         Object var6 = m.get("menge");
         int var10001;
         if (var6 instanceof Number n) {
            var10001 = n.intValue();
         } else {
            var10001 = 1;
         }

         o.amount = var10001;
         var6 = m.get("preis");
         if (var6 instanceof Number n) {
            var10001 = n.intValue();
         } else {
            var10001 = 0;
         }

         o.price = var10001;
         var6 = m.get("kapitel");
         if (var6 instanceof Number n) {
            var10001 = n.intValue();
         } else {
            var10001 = 1;
         }

         o.chapter = var10001;
         this.offers.add(o);
      }

      ConfigurationSection s = y.getConfigurationSection("freischaltung");
      if (s != null) {
         for(String key : s.getKeys(false)) {
            int chapter = Integer.parseInt(key);

            for(String id : s.getStringList(key)) {
               this.unlock.put(id, chapter);
            }
         }
      }

   }

   public boolean locked(String techcoreId, PlayerData d) {
      Integer need = (Integer)this.unlock.get(techcoreId);
      return need != null && need > d.chapter;
   }

   public int unlockChapter(String techcoreId) {
      return (Integer)this.unlock.getOrDefault(techcoreId, 1);
   }

   public int neubauPrice(PlayerData d) {
      return this.plugin.getConfig().getInt("neubau-preis", 400) + this.plugin.getConfig().getInt("neubau-preis-anstieg", 150) * d.neubauten;
   }

   public void open(Player p) {
      PlayerData d = this.plugin.store().get(p);
      Holder h = new Holder();
      // KiezCraft: angezeigter Wohnturm-Preis gilt, solange das Menü offen ist (Christoph 13.12.2026).
      h.neubauPreis = this.neubauPrice(d);
      h.inv = Bukkit.createInventory(h, 54, Msg.c("<dark_gray>Händler <gray>– <gold>" + TechCoreBridge.kiezmark(d.uuid) + " Kiezmark"));
      int slot = 0;

      for(Offer o : this.offers) {
         if (slot < 45 && o.chapter <= d.chapter + 1) {
            ItemStack icon = this.icon(o, d);
            if (icon != null) {
               h.inv.setItem(slot, icon);
               if (o.chapter <= d.chapter) {
                  h.slots.put(slot, o);
               }

               ++slot;
            }
         }
      }

      ItemStack info = new ItemStack(Material.SUNFLOWER);
      ItemMeta meta = info.getItemMeta();
      meta.displayName(Msg.c("<gold>Kontostand: " + TechCoreBridge.kiezmark(d.uuid) + " Kiezmark").decoration(TextDecoration.ITALIC, false));
      meta.lore(List.of(Msg.c("<gray>Einwohner: <white>" + d.residents).decoration(TextDecoration.ITALIC, false), Msg.c("<gray>Steuern gesamt: <white>" + d.taxTotal).decoration(TextDecoration.ITALIC, false)));
      info.setItemMeta(meta);
      h.inv.setItem(49, info);
      p.openInventory(h.inv);
   }

   private ItemStack icon(Offer o, PlayerData d) {
      boolean open = o.chapter <= d.chapter;
      int price = o.price;
      List<Component> lore = new ArrayList();
      ItemStack icon;
      if ("HAUSANSCHLUSS".equals(o.id)) {
         icon = this.plugin.anschlussItem(1);
         lore.add(gray("Für dein selbst gebautes Gebäude."));
         lore.add(gray("Platzieren, Kabel anlegen – fertig."));
         lore.add(gray("Redstone-Lampen im Umkreis gehen mit an."));
      } else if ("NEUBAU".equals(o.id)) {
         icon = new ItemStack(Material.POLISHED_BLACKSTONE_BRICKS);
         price = this.neubauPrice(d);
         ItemMeta m = icon.getItemMeta();
         m.displayName(Msg.c("<yellow>Neuer Wohnturm").decoration(TextDecoration.ITALIC, false));
         icon.setItemMeta(m);
         int free = TownBuilder.lots(d.plot).size() - d.lotsUsed;
         lore.add(gray("Wird sofort auf dem nächsten"));
         lore.add(gray("freien Bauplatz gebaut."));
         lore.add(gray("Freie Bauplätze: " + free));
      } else {
         icon = TechCoreBridge.item(o.id, Math.max(1, Math.min(64, o.amount)));
         if (icon == null) {
            this.plugin.getLogger().warning("Shop: Gegenstand nicht gefunden: " + o.id);
            return null;
         }

         icon = icon.clone();
      }

      if (!open) {
         ItemStack locked = new ItemStack(Material.GRAY_DYE);
         ItemMeta lm = locked.getItemMeta();
         lm.displayName(Msg.c("<gray>???").decoration(TextDecoration.ITALIC, false));
         lm.lore(List.of(Msg.c("<red>Ab Kapitel " + o.chapter).decoration(TextDecoration.ITALIC, false)));
         locked.setItemMeta(lm);
         return locked;
      } else {
         ItemMeta meta = icon.getItemMeta();
         List<Component> old = meta.lore() == null ? new ArrayList() : new ArrayList(meta.lore());
         old.addAll(lore);
         old.add(Component.empty());
         int var10001 = o.amount;
         old.add(Msg.c("<gray>Menge: <white>" + var10001).decoration(TextDecoration.ITALIC, false));
         String var14 = TechCoreBridge.kiezmark(d.uuid) >= (long)price ? "<green>" : "<red>";
         old.add(Msg.c(var14 + "Preis: " + price + " Kiezmark").decoration(TextDecoration.ITALIC, false));
         old.add(Msg.c("<yellow>Klick zum Kaufen").decoration(TextDecoration.ITALIC, false));
         meta.lore(old);
         icon.setItemMeta(meta);
         return icon;
      }
   }

   private static Component gray(String s) {
      return Msg.c("<gray>" + s).decoration(TextDecoration.ITALIC, false);
   }

   @EventHandler
   public void onClick(InventoryClickEvent e) {
      InventoryHolder var3 = e.getInventory().getHolder();
      if (var3 instanceof Holder h) {
         e.setCancelled(true);
         HumanEntity var4 = e.getWhoClicked();
         if (var4 instanceof Player p) {
            if (e.getClickedInventory() == e.getView().getTopInventory()) {
               Offer o = (Offer)h.slots.get(e.getRawSlot());
               if (o == null) {
                  return;
               }

               PlayerData d = this.plugin.store().get(p);
               if ("NEUBAU".equals(o.id)) {
                  this.buyHouse(p, d, h.neubauPreis);
               } else if ("HAUSANSCHLUSS".equals(o.id)) {
                  if (!TechCoreBridge.debit(d.uuid, (long)o.price, "Händler: Hausanschluss")) {
                     Msg.send(p, "<red>Dafür hast du nicht genug Kiezmark.");
                     return;
                  }

                  p.getInventory().addItem(new ItemStack[]{this.plugin.anschlussItem(o.amount)}).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
                  Msg.send(p, "<green>Gekauft: Hausanschluss.</green> <gray>Stell ihn an dein selbst gebautes Gebäude und leg ein Kabel dran.");
               } else {
                  ItemStack stack = TechCoreBridge.item(o.id, o.amount);
                  if (stack == null) {
                     return;
                  }

                  if (!TechCoreBridge.debit(d.uuid, (long)o.price, "Händler: " + o.amount + "x " + QuestManager.plainName(stack))) {
                     Msg.send(p, "<red>Dafür hast du nicht genug Kiezmark.");
                     p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0F, 1.0F);
                     return;
                  }

                  p.getInventory().addItem(new ItemStack[]{stack}).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
                  p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
                  int var10001 = o.amount;
                  Msg.send(p, "<green>Gekauft:</green> <white>" + var10001 + "x " + QuestManager.plainName(stack) + "</white> <gray>für <gold>" + o.price + " Kiezmark");
               }

               this.plugin.store().save(d);
               Bukkit.getScheduler().runTask(this.plugin, () -> this.open(p));
               return;
            }
         }

      }
   }

   @EventHandler
   public void onDrag(InventoryDragEvent e) {
      if (e.getInventory().getHolder() instanceof Holder) {
         e.setCancelled(true);
      }

   }

   private void buyHouse(Player p, PlayerData d, int shown) {
      List<House> lots = TownBuilder.lots(d.plot);
      if (d.lotsUsed >= lots.size()) {
         Msg.send(p, "<red>Alle Bauplätze sind schon bebaut – bau dir auf einer freien Baufläche selbst etwas!");
      } else {
         String blocked = TowerBuilder.blocked(this.plugin.kiezWorld(), (House)lots.get(d.lotsUsed));
         if (blocked != null) {
            Msg.send(p, "<red>Der nächste Bauplatz ist nicht frei: " + Msg.escape(blocked) + ". Räum ihn erst, sonst reißt der Neubau es ab.");
            return;
         }

         int price = this.neubauPrice(d);
         if (shown >= 0 && price != shown) {
            // Jeder Wohnturm macht den nächsten teurer: nie mehr abbuchen, als das Menü zeigt.
            Msg.send(p, "<yellow>Der Preis für den nächsten Wohnturm ist jetzt <gold>" + price + " Kiezmark</gold>. Klick noch einmal, um zu kaufen.");
            Bukkit.getScheduler().runTask(this.plugin, () -> this.open(p));
            return;
         }

         if (!TechCoreBridge.debit(d.uuid, (long)price, "Neuer Wohnturm")) {
            Msg.send(p, "<red>Ein neuer Wohnturm kostet " + price + " Kiezmark.");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0F, 1.0F);
         } else {
            House h = (House)lots.get(d.lotsUsed);
            ++d.lotsUsed;
            ++d.neubauten;
            TownBuilder.buildHouse(this.plugin.kiezWorld(), h, new Random());
            d.houses.add(h);
            this.plugin.city().marker(this.plugin.kiezWorld(), h);
            p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0F, 1.2F);
            Msg.send(p, "<green>Neuer Wohnturm gebaut!</green> <gray>Schließ ihn noch an den Strom an (Hausanschluss vorne rechts).");
            Msg.send(p, "<gray>Position: <white>" + h.ax + " / " + h.ay + " / " + h.az + "</white> – oder <white>/techcore anschluss");
            // Menü neu zeichnen, damit der höhere Preis für den nächsten Wohnturm sofort dasteht.
            Bukkit.getScheduler().runTask(this.plugin, () -> {
               if (p.isOnline() && p.getOpenInventory().getTopInventory().getHolder() instanceof Holder) {
                  this.open(p);
               }
            });
         }
      }
   }

   public static class Offer {
      String id;
      int amount;
      int price;
      int chapter;
   }

   static class Holder implements InventoryHolder {
      final Map<Integer, Offer> slots = new HashMap();
      Inventory inv;
      int neubauPreis = -1;

      public Inventory getInventory() {
         return this.inv;
      }
   }
}
