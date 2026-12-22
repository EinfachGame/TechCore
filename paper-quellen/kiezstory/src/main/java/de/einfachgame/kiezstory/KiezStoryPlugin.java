package de.einfachgame.kiezstory;

import de.einfachgame.kiezstory.map.City;
import de.einfachgame.kiezstory.map.KiezMap;
import de.einfachgame.kiezstory.map.build.BuildJob;
import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.dev.Statistik;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Villager.Profession;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * KiezStory – großes Plugin: Story, Aufträge, Steuern, Shop (Ottos Kiosk), Cyberpunk-Stadt (KiezMap),
 * Bedürfnisse, Netz/Webseite, Dashboard, Tutorial und NPC-Verkehr.
 *
 * Jeder Spieler hat seine EIGENE Welt mit seiner Stadt (keine große gemeinsame Flachwelt mehr).
 */
public final class KiezStoryPlugin extends JavaPlugin {
   private static final Set<Material> CONTAINERS = EnumSet.noneOf(Material.class);
   private DataStore store;
   private QuestManager quests;
   private Shop shop;
   private Sidebar sidebar;
   private CityManager city;
   private FieldGuard guard;
   private KiezWelten welten;
   private KiezMap map;
   private Stadtplan plan;
   private de.einfachgame.kiezstory.bedarf.BedarfPruefer bedarf;
   private de.einfachgame.kiezstory.netz.KiezNetz netz;
   private de.einfachgame.kieztutorial.KiezTutorialPlugin tutorial;
   private de.einfachgame.kiezstory.verkehr.KiezVerkehr verkehr;
   private NamespacedKey keyNpc;
   private NamespacedKey keyOwner;
   private NamespacedKey keyAnschluss;
   /** Spieler, deren Stadt gerade zum ersten Mal gebaut wird. */
   private final Set<UUID> building = new HashSet<>();
   private boolean sidebarOn;
   private Object placeholder;

   static {
      for (Material m : Material.values()) {
         String n = m.name();
         if (!m.isLegacy() && m.isBlock() && (n.endsWith("CHEST") || n.endsWith("SHULKER_BOX") || n.equals("BARREL") || n.equals("HOPPER")
               || n.equals("DISPENSER") || n.equals("DROPPER") || n.endsWith("FURNACE") || n.equals("SMOKER") || n.equals("BREWING_STAND")
               || n.equals("CRAFTER"))) {
            CONTAINERS.add(m);
         }
      }
   }

   @Override
   public void onEnable() {
      this.saveDefaultConfig();

      for (String file : new String[]{"quests.yml", "shop.yml"}) {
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
      // Spielerwelten bei TechCore anmelden, bevor irgendeine davon geladen wird
      this.welten = new KiezWelten(this);
      this.map = new KiezMap(this);
      this.map.enable();
      if (this.map.layout().size() + 2 * 6 > Plots.FIELD - 2 * Plots.MARGIN) {
         this.getLogger().severe("Die Bezirks-Karte in karte.yml ist zu groß für eine Spielerwelt (höchstens 10 x 10 Häuserblöcke).");
      }

      this.plan = new Stadtplan(this);
      this.map.nameLookup(this::cityByPlayerName);
      this.map.onAfterBuild(this::afterCityBuild);
      // Der Stadtbau überschreibt nie Maschinen, Kabel, Rohre, volle Kisten oder Hausanschlüsse.
      BuildJob.keep = this::keepWhenBuilding;
      String mode = this.getConfig().getString("seitenleiste", "auto");
      this.sidebarOn = mode.equalsIgnoreCase("an") || mode.equalsIgnoreCase("auto") && !this.getServer().getPluginManager().isPluginEnabled("TAB");
      this.guard = new FieldGuard(this);
      Worlds.setGuard(this.guard);
      // KiezCraft: Stadt-Zeilen für die Statistik im TechCore-Rechner (statt App Store und Abos, Christoph 13.12.2026).
      Statistik.setStadt(this::statistik);
      this.getServer().getPluginManager().registerEvents(this.guard, this);
      this.getServer().getPluginManager().registerEvents(new KiezListener(this), this);
      this.getServer().getPluginManager().registerEvents(this.shop, this);
      // Ottos Kiosk bekommt sein Hintergrundbild nur, wenn das Kiez-Ressourcenpaket geladen ist
      this.shop.packCheck(this.sidebar.dashboard()::paketGeladen);
      TechCoreCommand cmd = new TechCoreCommand(this);
      this.getCommand("techcore").setExecutor(cmd);
      this.getCommand("techcore").setTabCompleter(cmd);
      // Baustein Bedarf: Strom, Wasser (ab Kapitel 2) und Gas (ab Kapitel 4) für die Bewohner
      this.bedarf = new de.einfachgame.kiezstory.bedarf.BedarfPruefer(new de.einfachgame.kiezstory.bedarf.BedarfEinstellungen(this.getConfig().getConfigurationSection("bedarf"), this.getLogger()));
      this.city = new CityManager(this);
      this.getServer().getScheduler().runTaskTimer(this, this.city, 100L, 100L);
      // Um 1 Tick versetzt zu TechCore (Strom alle 5 Ticks), damit Aufträge nicht genau nach dem Umverteilen messen
      this.getServer().getScheduler().runTaskTimer(this, () -> {
         for (Player p : Bukkit.getOnlinePlayers()) {
            if (!this.welten.isCityWorld(p.getWorld())) {
               continue;
            }

            PlayerData d = this.store.get(p);
            if (d.built && this.inOwnWorld(p, d)) {
               this.quests.check(p, d);
               this.city.sparks(p, d);
            }

            // Dashboard oder Seitenleiste (Sidebar entscheidet selbst)
            this.sidebar.update(p);
         }

      }, 42L, 40L);
      this.getServer().getScheduler().runTaskTimer(this, this.store::saveAll, 6000L, 6000L);
      this.getServer().getScheduler().runTaskTimer(this, this.welten::unloadEmpty, 1200L, 1200L);
      if (this.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
         this.placeholder = new TechCorePlaceholder(this);
         ((TechCorePlaceholder)this.placeholder).register();
         this.getLogger().info("Platzhalter %techcore_...% für TAB angemeldet.");
      }

      for (Player p : Bukkit.getOnlinePlayers()) {
         if (this.welten.isCityWorld(p.getWorld())) {
            this.sidebar.show(p);

            this.guard.checkPlace(p);
         }
      }

      // Baustein Tutorial: Pfeile, Lichtsäulen und leuchtende Boxen – nur in der eigenen, fertigen Stadt
      de.einfachgame.kieztutorial.KiezTutorialPlugin.tutorialWelt = (pl, w) -> pl.getUniqueId().equals(this.welten.owner(w)) && this.store.get(pl).built;
      de.einfachgame.kieztutorial.KiezTutorialPlugin.techcoreId = TechCoreBridge::idAt;
      de.einfachgame.kieztutorial.KiezTutorialPlugin.standardPunkte = this.plan::tutorialPunkte;
      this.tutorial = new de.einfachgame.kieztutorial.KiezTutorialPlugin(this);
      this.tutorial.aktivieren();
      // Baustein Verkehr: NPC-Autos auf den Straßen jeder Stadt (ab Stufe 3), sie tanken an der Tankstelle
      this.verkehr = new de.einfachgame.kiezstory.verkehr.KiezVerkehr(this);
      this.verkehr.start();
      de.einfachgame.kiezstory.map.life.CityLife.ownCars = false;
      org.bukkit.command.PluginCommand kv = this.getCommand("kverkehr");
      if (kv != null) {
         de.einfachgame.kiezstory.verkehr.VerkehrBefehl vb = new de.einfachgame.kiezstory.verkehr.VerkehrBefehl(this.verkehr);
         kv.setExecutor(vb);
         kv.setTabCompleter(vb);
      }

      this.getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener() {
         @org.bukkit.event.EventHandler
         public void getankt(de.einfachgame.kiezstory.verkehr.NpcAutoGetanktEvent e) {
            KiezStoryPlugin.this.carRefuelled(e);
         }
      }, this);
      // Baustein Netz: Stadt-Webseite und Internet über TechCore-Funkmasten
      this.netz = new de.einfachgame.kiezstory.netz.KiezNetz(this);
      this.netz.starte();
      this.getLogger().info("KiezStory ist bereit. Mit /techcore geht es los! Jeder Spieler bekommt seine eigene Welt ("
         + this.welten.prefix() + "...), Seitenleiste: " + (this.sidebarOn ? "eigene" : "über TAB"));
   }

   @Override
   public void onDisable() {
      if (this.netz != null) {
         this.netz.stoppe();
      }

      if (this.tutorial != null) {
         this.tutorial.abschalten();
      }

      if (this.verkehr != null) {
         this.verkehr.stop();
      }

      if (this.sidebar != null) {
         for (Player p : Bukkit.getOnlinePlayers()) {
            this.sidebar.hide(p);
         }
      }

      if (this.placeholder != null) {
         ((TechCorePlaceholder)this.placeholder).unregister();
      }

      BuildJob.keep = b -> false;
      Worlds.setGuard(null);
      Statistik.setStadt(null);
      if (this.store != null) {
         for (Player p : Bukkit.getOnlinePlayers()) {
            if (this.welten != null && this.welten.isCityWorld(p.getWorld())) {
               PlayerData d = this.store.get(p);
               this.rememberPosition(p, d);
               d.wasInCity = true;
               p.setWorldBorder(null);
            }
         }

         this.store.saveAll();
      }

      if (this.map != null) {
         this.map.disable();
      }
   }

   // ---------------- Welten und Stadt ----------------

   /** Die geladene eigene Welt des Spielers oder null. */
   public World cityWorld(PlayerData d) {
      return d == null || d.uuid == null ? null : this.welten.loaded(d.uuid);
   }

   /** Steht der Spieler gerade in seiner eigenen Welt? */
   public boolean inOwnWorld(Player p, PlayerData d) {
      World w = p.getWorld();
      return d.uuid.equals(this.welten.owner(w));
   }

   /** Ankunftspunkt in der Stadt des Spielers (lädt die Welt bei Bedarf). */
   public Location spawn(PlayerData d) {
      World w = this.welten.load(d.uuid);
      return this.plan.spawn(w);
   }

   /** Besitzer der Stadt in dieser Welt (Daten) oder null. */
   public PlayerData ownerOf(World w) {
      UUID id = this.welten.owner(w);
      return id == null ? null : this.store.get(id);
   }

   public boolean isBuilding(UUID id) {
      return id != null && this.building.contains(id);
   }

   private City cityByPlayerName(String name) {
      Player online = Bukkit.getPlayerExact(name);
      PlayerData d = online != null ? this.store.get(online) : this.store.byName(name);
      return d == null ? null : this.plan.existingCity(d);
   }

   /** Beim Stadtbau nicht überschreiben: TechCore-Blöcke, Hausanschlüsse und Behälter mit Inhalt. */
   private boolean keepWhenBuilding(Block b) {
      Material m = b.getType();
      if (m == Material.NOTE_BLOCK || m == Material.BARRIER || m == Material.WAXED_CHISELED_COPPER || m.name().contains("COPPER_DOOR")) {
         return m == Material.WAXED_CHISELED_COPPER || TechCoreBridge.isTechCore(b);
      } else if (CONTAINERS.contains(m)) {
         BlockState s = b.getState(false);
         return s instanceof Container c && !c.getInventory().isEmpty();
      } else {
         return false;
      }
   }

   /** Nach jedem fertigen Stadtbau (erster Bau oder Aufstufen): Hausanschlüsse und Figuren prüfen. */
   private void afterCityBuild(City c) {
      UUID id;
      try {
         id = UUID.fromString(c.name());
      } catch (IllegalArgumentException e) {
         return;
      }

      PlayerData d = this.store.get(id);
      World w = this.welten.loaded(id);
      if (w == null || d.plot < 0) {
         return;
      }

      this.plan.placeConnections(w, d);
      this.plan.setupTraffic(d, c.stage());
      if (d.built) {
         this.spawnNpcs(d);
      }
   }

   /** Stadt auf die Stufe bringen, die zum Kapitel passt (nach einem geschafften Kapitel oder Admin-Befehl). */
   public void syncStage(Player p, PlayerData d) {
      City c = this.plan.existingCity(d);
      World w = this.cityWorld(d);
      if (c == null || w == null || !c.built() || !d.built || this.map.busy(w.getName())) {
         return;
      }

      int target = Stadtplan.targetStage(d);
      if (c.stage() != target) {
         this.map.build(c, target);
         if (p != null) {
            Msg.send(p, target > c.stage()
               ? "<light_purple>Deine Stadt wächst!</light_purple> <gray>Neue Bezirke werden aufgebaut (Stufe " + target + "). Maschinen, Kabel und volle Kisten bleiben stehen."
               : "<gray>Deine Stadt wird auf Stufe " + target + " gesetzt.");
         }
      }
   }

   /** /techcore: in die eigene Welt. Beim ersten Mal wird die Welt angelegt und die Stadt gebaut. */
   public void enter(Player p) {
      PlayerData d = this.store.get(p);
      if (d.plot < 0) {
         d.plot = Plots.HOME;
         d.built = false;
         this.store.save(d);
      }

      if (!d.startPaid) {
         d.startPaid = true;
         TechCoreBridge.credit(p.getUniqueId(), p.getName(), this.getConfig().getLong("start-kiezmark", 100L), "Startgeld für deine Stadt");
         this.store.save(d);
      }

      boolean wasInside = this.welten.isCityWorld(p.getWorld());
      if (!wasInside) {
         this.rememberBack(d, p.getLocation());
      }

      World w = this.welten.load(d.uuid);
      if (w == null) {
         Msg.send(p, "<red>Deine Welt konnte nicht geladen werden. Bitte sag dem Team Bescheid.");
         return;
      }

      // Stadt fehlt in cities.yml oder wurde nie fertig (z. B. Neustart mitten im Bau): noch einmal bauen
      City existing = this.plan.existingCity(d);
      if (d.built && (existing == null || !existing.built())) {
         this.getLogger().warning("Stadt von " + p.getName() + " ist nicht als fertig eingetragen – sie wird (noch einmal) gebaut.");
         d.built = false;
      }

      if (!d.built) {
         this.startBuild(p, d, w);
         return;
      }

      Location target;
      if (!this.inOwnWorld(p, d) && d.hasLast && Plots.inPlot(d.plot, (int)Math.floor(d.lastX), (int)Math.floor(d.lastZ))) {
         target = new Location(w, d.lastX, d.lastY, d.lastZ, d.lastYaw, d.lastPitch);
      } else {
         target = this.plan.spawn(w);
      }

      p.teleportAsync(target).thenRun(() -> Bukkit.getScheduler().runTask(this, () -> this.syncStage(p, d)));
   }

   private void startBuild(Player p, PlayerData d, World w) {
      UUID id = p.getUniqueId();
      City c = this.plan.city(d);
      if (this.building.contains(id) || this.map.busy(w.getName())) {
         int pos = this.map.builds().position(w.getName());
         Msg.send(p, pos > 0 ? "<yellow>Deine Stadt ist in der Warteschlange (Platz " + pos + "), gleich geht es los ..." : "<yellow>Deine Stadt wird gerade gebaut, einen Moment ...");
         p.teleportAsync(this.plan.spawn(w));
         return;
      }

      this.building.add(id);
      if (this.map.builds().busy()) {
         Msg.send(p, "<yellow>Gerade wird eine andere Stadt gebaut. Deine kommt gleich danach.");
      }

      Msg.send(p, "<yellow>Deine eigene Welt ist da – die Stadt wird jetzt gebaut. Das dauert ein bis zwei Minuten, du kannst schon zuschauen.");
      p.teleportAsync(this.plan.spawn(w));
      this.map.build(c, Stadtplan.targetStage(d), () -> {
         // Hausanschlüsse, Figuren und Verkehr setzt danach afterCityBuild (läuft nach jedem Stadtbau)
         this.building.remove(id);
         d.lotsUsed = 0;
         d.built = true;
         this.store.save(d);
         Player online = Bukkit.getPlayer(id);
         if (online != null && online.isOnline()) {
            if (!this.inOwnWorld(online, d)) {
               online.teleportAsync(this.plan.spawn(w));
            }

            online.showTitle(Title.title(Msg.c("<light_purple>Willkommen in Neo-Kiez"), Msg.c("<gray>Seit dem großen Blackout ist die Stadt dunkel ...")));
            Msg.send(online, "<white>Sprich mit <gold>Ingenieur Otto</gold> vor der Werkstatt (Rechtsklick).");
            Msg.send(online, "<gray>Zurück, wo du vorher warst: <white>/techcore verlassen</white> · Hilfe: <white>/techcore hilfe");
            this.quests.start(online, d);
            this.cityReady(online, d);
         }
      });
   }

   /** Wird gerufen, wenn ein Spieler seine fertige Stadt betritt oder sie fertig wird (für Tutorial, Dashboard ...). */
   void cityReady(Player p, PlayerData d) {
      // Tutorial beim ersten Mal in der fertigen Stadt starten (oder dort weitermachen)
      if (this.tutorial != null && this.tutorial.getConfig().getBoolean("auto-start", true) && !this.tutorial.laeuft(p) && !this.tutorial.istFertig(p)) {
         this.tutorial.starte(p, false);
      }
   }

   /** /techcore verlassen: zurück an die Stelle vor dem Betreten, sonst an den Spawn der Hauptwelt. */
   public void leave(Player p) {
      PlayerData d = this.store.get(p);
      if (this.inOwnWorld(p, d)) {
         this.rememberPosition(p, d);
      }

      World back = d.backWorld == null ? null : Bukkit.getWorld(d.backWorld);
      if (back != null && !this.welten.isCityWorld(back)) {
         p.teleportAsync(new Location(back, d.backX, d.backY, d.backZ, d.backYaw, d.backPitch));
      } else {
         World main = Bukkit.getWorld(this.getConfig().getString("hauptwelt", "world"));
         if (main == null || this.welten.isCityWorld(main)) {
            main = (World)Bukkit.getWorlds().get(0);
         }

         p.teleportAsync(main.getSpawnLocation());
      }
   }

   /** Stelle in der eigenen Stadt merken, damit /techcore später dort weitermacht. */
   public void rememberPosition(Player p, PlayerData d) {
      Location l = p.getLocation();
      if (this.inOwnWorld(p, d) && Plots.inField(d.plot, l.getBlockX(), l.getBlockZ())) {
         d.hasLast = true;
         d.lastX = l.getX();
         d.lastY = l.getY();
         d.lastZ = l.getZ();
         d.lastYaw = l.getYaw();
         d.lastPitch = l.getPitch();
      }

   }

   /** Stelle außerhalb der Stadt-Welten merken, für /techcore verlassen. */
   public void rememberBack(PlayerData d, Location from) {
      if (from != null && from.getWorld() != null && !this.welten.isCityWorld(from.getWorld())) {
         d.backWorld = from.getWorld().getName();
         d.backX = from.getX();
         d.backY = from.getY();
         d.backZ = from.getZ();
         d.backYaw = from.getYaw();
         d.backPitch = from.getPitch();
         this.store.save(d);
      }

   }

   /** Ein NPC-Auto hat in einer Stadt getankt: der Besitzer der Stadt verdient daran (config: tanken-kiezmark-pro-liter). */
   private void carRefuelled(de.einfachgame.kiezstory.verkehr.NpcAutoGetanktEvent e) {
      UUID owner;
      try {
         owner = UUID.fromString(e.getNetz().name);
      } catch (IllegalArgumentException ex) {
         return;
      }

      double perLiter = this.getConfig().getDouble("tanken-kiezmark-pro-liter", 0.2);
      long amount = Math.round(e.getLiter() * perLiter);
      if (amount > 0L) {
         TechCoreBridge.creditMerged(owner, amount, "Tankstelle: NPC-Autos");
      }
   }

   /** Kurz bevor eine leere Spielerwelt entladen wird. */
   void beforeUnload(World w) {
      PlayerData d = this.ownerOf(w);
      if (d != null) {
         City c = this.plan.existingCity(d);
         if (c != null) {
            // Einwohner, Autos und Schilder von KiezMap nicht mit der Welt speichern
            this.map.life().refresh(c);
         }

         d.cityReady = false;
         this.store.save(d);
      }
   }

   // ---------------- Figuren ----------------

   public void spawnNpcs(PlayerData d) {
      World w = this.cityWorld(d);
      if (w == null) {
         return;
      }

      this.removeNpcs(w, d);
      this.spawnNpc(w, this.plan.ottoSpot(w), "otto", "Ingenieur Otto", Profession.TOOLSMITH, d);
      this.spawnNpc(w, this.plan.traderSpot(w), "haendler", this.getConfig().getString("kiosk-name", "Ottos Kiosk"), Profession.LIBRARIAN, d);
   }

   private void removeNpcs(World w, PlayerData d) {
      for (Location l : new Location[]{this.plan.ottoSpot(w), this.plan.traderSpot(w)}) {
         l.getChunk().load();
         w.getNearbyEntities(l, 3.0, 3.0, 3.0).forEach((e) -> {
            String role = (String)e.getPersistentDataContainer().get(this.keyNpc, PersistentDataType.STRING);
            if ("otto".equals(role) || "haendler".equals(role)) {
               e.remove();
            }

         });
      }

   }

   private void spawnNpc(World w, Location loc, String role, String name, Villager.Profession job, PlayerData d) {
      loc.getChunk().load();
      w.spawn(loc, Villager.class, (v) -> {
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
      String every = interval == 60 ? "jede Minute" : (interval % 60 == 0 ? "alle " + interval / 60 + " Minuten" : "alle " + interval + " Sekunden");
      int s = Math.max(0, d.taxSeconds);
      City c = this.plan.existingCity(d);
      l.add("Eigene Welt · Stadtstufe " + (c == null ? 0 : c.stage()) + " · Kapitel " + d.chapter + ": " + this.quests.chapterName(d));
      l.add("Einwohner: " + d.residents);
      l.add("Häuser mit Strom: " + d.powered + " / " + d.houses.size());
      l.add("Steuern: ca. " + d.lastTax + " Kiezmark " + every);
      l.add("Nächste Steuer in " + s / 60 + ":" + String.format("%02d", s % 60) + " (nur in deiner Stadt)");
      l.add("Steuern bisher: " + d.taxTotal + " Kiezmark");
      l.add("Neubauten: " + d.neubauten);
      return l;
   }

   // ---------------- Zugriff ----------------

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

   public KiezWelten welten() {
      return this.welten;
   }

   public KiezMap map() {
      return this.map;
   }

   public Stadtplan plan() {
      return this.plan;
   }

   public de.einfachgame.kiezstory.bedarf.BedarfPruefer bedarf() {
      return this.bedarf;
   }

   public de.einfachgame.kiezstory.netz.KiezNetz netz() {
      return this.netz;
   }

   public de.einfachgame.kiezstory.verkehr.KiezVerkehr verkehr() {
      return this.verkehr;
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

   public NamespacedKey keyNpc() {
      return this.keyNpc;
   }

   public NamespacedKey keyOwner() {
      return this.keyOwner;
   }

   /** Name eines Spielers für Meldungen (auch offline). */
   static String nameOf(UUID id) {
      OfflinePlayer o = Bukkit.getOfflinePlayer(id);
      return o.getName() == null ? id.toString() : o.getName();
   }
}
