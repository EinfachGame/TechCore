package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.dev.Statistik;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Villager.Profession;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class KiezStoryPlugin extends JavaPlugin {
   private DataStore store;
   private QuestManager quests;
   private Shop shop;
   private Sidebar sidebar;
   private World kiez;
   private CityManager city;
   private FieldGuard guard;
   private NamespacedKey keyNpc;
   private NamespacedKey keyOwner;
   private NamespacedKey keyAnschluss;
   private final Set<UUID> building = new HashSet();
   /** KiezCraft: Städte werden nacheinander gebaut, nie zwei gleichzeitig (Ruckler). */
   private final Deque<UUID> buildQueue = new ArrayDeque<>();
   private boolean sidebarOn;
   private Object placeholder;

   public void onEnable() {
      this.saveDefaultConfig();

      for(String file : new String[]{"quests.yml", "shop.yml"}) {
         if (!(new File(this.getDataFolder(), file)).exists()) {
            this.saveResource(file, false);
         }
      }

      this.keyNpc = new NamespacedKey(this, "npc");
      this.keyOwner = new NamespacedKey(this, "owner");
      this.keyAnschluss = new NamespacedKey(this, "hausanschluss");
      this.store = new DataStore(this.getDataFolder(), this.getLogger());
      this.quests = new QuestManager(this);
      this.shop = new Shop(this);
      this.sidebar = new Sidebar(this);
      String name = this.getConfig().getString("welt-name", "techcore");
      // Vor dem Erstellen anmelden, damit TechCore beim Generieren schon Reaktorkristall-Erz setzt
      Worlds.register(name);
      this.kiez = Bukkit.getWorld(name);
      if (this.kiez == null) {
         this.getLogger().info("Lade oder erstelle die TechCore-Welt '" + name + "' ...");
         this.kiez = (new WorldCreator(name)).generator(new KiezGenerator()).createWorld();
      }

      if (this.kiez == null) {
         this.getLogger().severe("Die TechCore-Welt '" + name + "' konnte nicht erstellt werden. KiezStory wird abgeschaltet.");
         this.getServer().getPluginManager().disablePlugin(this);
         return;
      }

      boolean cycle = this.getConfig().getBoolean("tag-nacht-zyklus", true);
      this.kiez.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, cycle);
      this.kiez.setGameRule(GameRule.DO_MOB_SPAWNING, false);
      this.kiez.setGameRule(GameRule.DO_INSOMNIA, false);
      this.kiez.setGameRule(GameRule.DO_PATROL_SPAWNING, false);
      this.kiez.setGameRule(GameRule.DO_TRADER_SPAWNING, false);
      String mode = this.getConfig().getString("seitenleiste", "auto");
      this.sidebarOn = mode.equalsIgnoreCase("an") || mode.equalsIgnoreCase("auto") && !this.getServer().getPluginManager().isPluginEnabled("TAB");
      this.guard = new FieldGuard(this);
      Worlds.setGuard(this.guard);
      // KiezCraft: Stadt-Zeilen für die Statistik im TechCore-Rechner (statt App Store und Abos, Christoph 13.12.2026).
      Statistik.setStadt(this::statistik);
      this.getServer().getPluginManager().registerEvents(this.guard, this);
      this.getServer().getPluginManager().registerEvents(new KiezListener(this), this);
      this.getServer().getPluginManager().registerEvents(this.shop, this);
      TechCoreCommand cmd = new TechCoreCommand(this);
      this.getCommand("techcore").setExecutor(cmd);
      this.getCommand("techcore").setTabCompleter(cmd);
      this.city = new CityManager(this);
      this.getServer().getScheduler().runTaskTimer(this, this.city, 100L, 100L);
      // Um 1 Tick versetzt zu TechCore (Strom alle 5 Ticks), damit Aufträge nicht genau nach dem Umverteilen messen
      this.getServer().getScheduler().runTaskTimer(this, () -> {
         for(Player p : this.kiez.getPlayers()) {
            PlayerData d = this.store.get(p);
            if (d.built) {
               this.quests.check(p, d);
               this.city.sparks(p, d);
            }

            if (this.sidebarOn) {
               this.sidebar.update(p);
            }
         }

      }, 42L, 40L);
      this.getServer().getScheduler().runTaskTimer(this, this.store::saveAll, 6000L, 6000L);
      if (this.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
         this.placeholder = new TechCorePlaceholder(this);
         ((TechCorePlaceholder)this.placeholder).register();
         this.getLogger().info("Platzhalter %techcore_...% für TAB angemeldet.");
      }

      for(Player p : this.kiez.getPlayers()) {
         if (this.sidebarOn) {
            this.sidebar.show(p);
         }

         this.guard.checkPlace(p);
      }

      this.getLogger().info("KiezStory ist bereit. Mit /techcore geht es los! Welt: " + this.kiez.getName() + ", Seitenleiste: " + (this.sidebarOn ? "eigene" : "über TAB"));
   }

   public void onDisable() {
      if (this.placeholder != null) {
         ((TechCorePlaceholder)this.placeholder).unregister();
      }

      Worlds.setGuard(null);
      Statistik.setStadt(null);
      if (this.store != null) {
         if (this.kiez != null) {
            for(Player p : this.kiez.getPlayers()) {
               this.rememberPosition(p, this.store.get(p));
               p.setWorldBorder(null);
            }
         }

         this.store.saveAll();
      }

   }

   /** /techcore: in die eigene Stadt. Beim ersten Mal gibt es ein Feld, Startgeld und die Stadt wird gebaut. */
   public void enter(Player p) {
      PlayerData d = this.store.get(p);
      if (d.plot < 0) {
         d.plot = this.store.takeField(p.getUniqueId());
         d.built = false;
         this.store.save(d);
         this.getLogger().info("KiezStory: " + p.getName() + " bekommt Feld " + Plots.name(d.plot) + ".");
      }

      if (!d.startPaid) {
         d.startPaid = true;
         TechCoreBridge.credit(p.getUniqueId(), p.getName(), this.getConfig().getLong("start-kiezmark", 100L), "Startgeld für deine Stadt");
         this.store.save(d);
      }

      if (!d.built) {
         if (this.building.contains(p.getUniqueId())) {
            Msg.send(p, "<yellow>Deine Stadt wird gerade gebaut, einen Moment ...");
         } else if (this.buildQueue.contains(p.getUniqueId())) {
            Msg.send(p, "<yellow>Deine Stadt ist in der Warteschlange, gleich geht es los ...");
         } else {
            this.buildQueue.add(p.getUniqueId());
            if (this.building.isEmpty()) {
               this.nextBuild();
            } else {
               Msg.send(p, "<yellow>Gerade wird eine andere Stadt gebaut. Deine kommt gleich danach.");
            }
         }
      } else if (p.getWorld().equals(this.kiez)) {
         p.teleportAsync(TownBuilder.spawn(this.kiez, d.plot));
      } else {
         Location target = d.hasLast && Plots.inPlot(d.plot, (int)Math.floor(d.lastX), (int)Math.floor(d.lastZ)) ? new Location(this.kiez, d.lastX, d.lastY, d.lastZ, d.lastYaw, d.lastPitch) : TownBuilder.spawn(this.kiez, d.plot);
         p.teleportAsync(target);
      }
   }

   private void nextBuild() {
      UUID id = (UUID)this.buildQueue.poll();
      if (id != null) {
         Player p = Bukkit.getPlayer(id);
         PlayerData d = this.store.get(id);
         if (p != null && d.plot >= 0 && !d.built) {
            this.building.add(id);
            Msg.send(p, "<yellow>Deine Stadt wird gebaut ... das dauert etwa 10 Sekunden.");
            TownBuilder.buildTown(this, this.kiez, d.plot, d, () -> {
               this.building.remove(id);
               d.lotsUsed = 0;
               this.spawnNpcs(d);

               for(House h : d.houses) {
                  this.city.marker(this.kiez, h);
               }

               d.built = true;
               this.store.save(d);
               if (p.isOnline()) {
                  p.teleportAsync(TownBuilder.spawn(this.kiez, d.plot)).thenRun(() -> {
                     p.showTitle(Title.title(Msg.c("<light_purple>Willkommen in Neo-Kiez"), Msg.c("<gray>Seit dem großen Blackout ist die Stadt dunkel ...")));
                     Msg.send(p, "<white>Sprich mit <gold>Ingenieur Otto</gold> vor den Kiez-Werken (Rechtsklick).");
                     Msg.send(p, "<gray>Zurück, wo du vorher warst: <white>/techcore verlassen</white> · Hilfe: <white>/techcore hilfe");
                  });
               }

               this.nextBuild();
            });
         } else {
            this.nextBuild();
         }

      }
   }

   /** /techcore verlassen: zurück an die Stelle vor dem Betreten, sonst an den Spawn der Hauptwelt. */
   public void leave(Player p) {
      PlayerData d = this.store.get(p);
      if (p.getWorld().equals(this.kiez)) {
         this.rememberPosition(p, d);
      }

      World back = d.backWorld == null ? null : Bukkit.getWorld(d.backWorld);
      if (back != null && !back.equals(this.kiez)) {
         p.teleportAsync(new Location(back, d.backX, d.backY, d.backZ, d.backYaw, d.backPitch));
      } else {
         World main = Bukkit.getWorld(this.getConfig().getString("hauptwelt", "world"));
         if (main == null || main.equals(this.kiez)) {
            main = (World)Bukkit.getWorlds().get(0);
         }

         p.teleportAsync(main.getSpawnLocation());
      }
   }

   /** Stelle in der eigenen Stadt merken, damit /techcore später dort weitermacht. */
   public void rememberPosition(Player p, PlayerData d) {
      Location l = p.getLocation();
      if (l.getWorld() != null && l.getWorld().equals(this.kiez) && Plots.inField(d.plot, l.getBlockX(), l.getBlockZ())) {
         d.hasLast = true;
         d.lastX = l.getX();
         d.lastY = l.getY();
         d.lastZ = l.getZ();
         d.lastYaw = l.getYaw();
         d.lastPitch = l.getPitch();
      }

   }

   /** Stelle außerhalb der TechCore-Welt merken, für /techcore verlassen. */
   public void rememberBack(PlayerData d, Location from) {
      if (from != null && from.getWorld() != null && !from.getWorld().equals(this.kiez)) {
         d.backWorld = from.getWorld().getName();
         d.backX = from.getX();
         d.backY = from.getY();
         d.backZ = from.getZ();
         d.backYaw = from.getYaw();
         d.backPitch = from.getPitch();
         this.store.save(d);
      }

   }

   public void spawnNpcs(PlayerData d) {
      this.removeNpcs(d);
      this.spawnNpc(TownBuilder.ottoSpot(this.kiez, d.plot), "otto", "Ingenieur Otto", Profession.TOOLSMITH, d);
      this.spawnNpc(TownBuilder.traderSpot(this.kiez, d.plot), "haendler", "Händler", Profession.LIBRARIAN, d);
   }

   private void removeNpcs(PlayerData d) {
      for(Location l : new Location[]{TownBuilder.ottoSpot(this.kiez, d.plot), TownBuilder.traderSpot(this.kiez, d.plot)}) {
         l.getChunk().load();
         this.kiez.getNearbyEntities(l, (double)3.0F, (double)3.0F, (double)3.0F).forEach((e) -> {
            String role = (String)e.getPersistentDataContainer().get(this.keyNpc, PersistentDataType.STRING);
            if ("otto".equals(role) || "haendler".equals(role)) {
               e.remove();
            }

         });
      }

   }

   private void spawnNpc(Location loc, String role, String name, Villager.Profession job, PlayerData d) {
      loc.getChunk().load();
      this.kiez.spawn(loc, Villager.class, (v) -> {
         v.customName(Component.text(name, NamedTextColor.GOLD));
         v.setCustomNameVisible(true);
         v.setAI(false);
         v.setInvulnerable(true);
         v.setSilent(true);
         v.setPersistent(true);
         v.setRemoveWhenFarAway(false);
         v.setProfession(job);
         v.setVillagerLevel(5);
         v.getPersistentDataContainer().set(this.keyNpc, PersistentDataType.STRING, role);
         v.getPersistentDataContainer().set(this.keyOwner, PersistentDataType.STRING, d.uuid.toString());
      });
   }

   /** KiezCraft: Zeilen "Deine Stadt" für die Statistik im TechCore-Rechner. */
   private List<String> statistik(Player p) {
      PlayerData d = this.store.get(p);
      List<String> l = new ArrayList<>();
      if (d.plot < 0 || !d.built) {
         l.add("Noch keine Stadt. Mit /techcore geht es los.");
         return l;
      }

      int interval = Math.max(10, this.getConfig().getInt("steuer-intervall-sekunden", 300));
      long perResident = Math.max(0, this.getConfig().getInt("steuer-pro-einwohner", 1));
      String every = interval == 60 ? "jede Minute" : (interval % 60 == 0 ? "alle " + interval / 60 + " Minuten" : "alle " + interval + " Sekunden");
      int s = Math.max(0, d.taxSeconds);
      l.add("Feld " + Plots.name(d.plot) + " · Kapitel " + d.chapter + ": " + this.quests.chapterName(d));
      l.add("Einwohner: " + d.residents);
      l.add("Häuser mit Strom: " + d.powered + " / " + d.houses.size());
      l.add("Steuern: " + (long)d.residents * perResident + " Kiezmark " + every);
      l.add("Nächste Steuer in " + s / 60 + ":" + String.format("%02d", s % 60) + " (nur in der TechCore-Welt)");
      l.add("Steuern bisher: " + d.taxTotal + " Kiezmark");
      l.add("Neubauten: " + d.neubauten);
      return l;
   }

   public DataStore store() {
      return this.store;
   }

   public QuestManager quests() {
      return this.quests;
   }

   public Shop shop() {
      return this.shop;
   }

   public Sidebar sidebar() {
      return this.sidebar;
   }

   public boolean sidebarOn() {
      return this.sidebarOn;
   }

   public FieldGuard guard() {
      return this.guard;
   }

   public ItemStack anschlussItem(int amount) {
      ItemStack it = TechCoreBridge.item("cable", amount);
      if (it == null) {
         it = new ItemStack(Material.WAXED_CHISELED_COPPER, amount);
      }

      ItemMeta m = it.getItemMeta();
      m.displayName(Msg.c("<gold>⚡ Hausanschluss").decoration(TextDecoration.ITALIC, false));
      m.lore(List.of(Msg.c("<gray>An dein eigenes Gebäude stellen,").decoration(TextDecoration.ITALIC, false), Msg.c("<gray>dann ein Kabel anlegen.").decoration(TextDecoration.ITALIC, false)));
      m.getPersistentDataContainer().set(this.keyAnschluss, PersistentDataType.BYTE, (byte)1);
      it.setItemMeta(m);
      return it;
   }

   public NamespacedKey keyAnschluss() {
      return this.keyAnschluss;
   }

   public CityManager city() {
      return this.city;
   }

   public World kiezWorld() {
      return this.kiez;
   }

   public NamespacedKey keyNpc() {
      return this.keyNpc;
   }

   public NamespacedKey keyOwner() {
      return this.keyOwner;
   }
}
