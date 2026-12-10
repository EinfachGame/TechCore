package de.einfachgame.kiezstory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * KiezStory – Story-Spielmodus für TechCore.
 * Nach dem großen Stromausfall baut jeder Spieler seinen eigenen Kiez wieder auf.
 */
public final class KiezStoryPlugin extends JavaPlugin {

    private DataStore store;
    private QuestManager quests;
    private Shop shop;
    private Sidebar sidebar;
    private World kiez;
    private CityManager city;
    private NamespacedKey keyNpc;
    private NamespacedKey keyOwner;
    private NamespacedKey keyAnschluss;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        for (String file : new String[]{"quests.yml", "shop.yml"}) {
            if (!new java.io.File(getDataFolder(), file).exists()) {
                saveResource(file, false);
            }
        }
        keyNpc = new NamespacedKey(this, "npc");
        keyOwner = new NamespacedKey(this, "owner");
        keyAnschluss = new NamespacedKey(this, "hausanschluss");

        store = new DataStore(getDataFolder(), getLogger());
        quests = new QuestManager(this);
        shop = new Shop(this);
        sidebar = new Sidebar(this);

        String name = getConfig().getString("welt-name", "kiez");
        kiez = Bukkit.getWorld(name);
        if (kiez == null) {
            getLogger().info("Lade oder erstelle die Kiez-Welt '" + name + "' ...");
            kiez = new WorldCreator(name).generator(new KiezGenerator()).createWorld();
        }
        // Tag-Nacht-Wechsel (nachts sieht man die Neon-Lichter am besten)
        if (kiez != null) {
            boolean cycle = getConfig().getBoolean("tag-nacht-zyklus", true);
            kiez.setGameRule(org.bukkit.GameRule.DO_DAYLIGHT_CYCLE, cycle);
            kiez.setGameRule(org.bukkit.GameRule.DO_MOB_SPAWNING, false);
        }

        getServer().getPluginManager().registerEvents(new KiezListener(this), this);
        getServer().getPluginManager().registerEvents(shop, this);
        KiezCommand cmd = new KiezCommand(this);
        getCommand("kiez").setExecutor(cmd);
        getCommand("kiez").setTabCompleter(cmd);

        // Stadt (Strom, Einwohner, Steuern) alle 5 Sekunden
        city = new CityManager(this);
        getServer().getScheduler().runTaskTimer(this, city, 100L, CityManager.PERIOD_SECONDS * 20L);
        // Aufträge und Anzeige alle 2 Sekunden
        getServer().getScheduler().runTaskTimer(this, () -> {
            if (kiez == null) {
                return;
            }
            for (Player p : kiez.getPlayers()) {
                PlayerData d = store.get(p);
                if (d.built) {
                    quests.check(p, d);
                    city.sparks(p, d);
                }
                sidebar.update(p);
            }
        }, 40L, 40L);
        // Sicherheitsspeicherung alle 5 Minuten
        getServer().getScheduler().runTaskTimer(this, store::saveAll, 6000L, 6000L);

        // Spieler, die beim Neuladen schon in der Kiez-Welt sind
        for (Player p : kiez.getPlayers()) {
            sidebar.show(p);
        }
        getLogger().info("KiezStory ist bereit. Mit /kiez geht es los!");
    }

    @Override
    public void onDisable() {
        if (store != null) {
            if (kiez != null) {
                for (Player p : kiez.getPlayers()) {
                    rememberPosition(p, store.get(p));
                }
            }
            store.saveAll();
        }
    }

    // ------------------------------------------------------------ Betreten / Verlassen

    /** Bringt den Spieler in seine Stadt. Beim ersten Mal wird die Stadt gebaut. */
    public void enter(Player p) {
        PlayerData d = store.get(p);
        if (d.plot < 0) {
            d.plot = store.takeNextPlot();
            d.kiezmark = getConfig().getLong("start-kiezmark", 100);
            store.save(d);
        }
        if (!d.built) {
            if (building.contains(p.getUniqueId())) {
                Msg.send(p, "<yellow>Deine Stadt wird gerade gebaut, einen Moment ...");
                return;
            }
            building.add(p.getUniqueId());
            Msg.send(p, "<yellow>Deine Stadt wird gebaut ... das dauert etwa 10 Sekunden.");
            TownBuilder.buildTown(this, kiez, d.plot, d, () -> {
                building.remove(p.getUniqueId());
                d.lotsUsed = 0;
                spawnNpcs(d);
                for (House h : d.houses) {
                    city.marker(kiez, h);
                }
                d.built = true;
                store.save(d);
                if (p.isOnline()) {
                    p.teleport(TownBuilder.spawn(kiez, d.plot));
                    p.showTitle(net.kyori.adventure.title.Title.title(
                            Msg.c("<light_purple>Willkommen in Neo-Kiez"),
                            Msg.c("<gray>Seit dem großen Blackout ist die Stadt dunkel ...")));
                    Msg.send(p, "<white>Sprich mit <gold>Ingenieur Otto</gold> vor den Kiez-Werken (Rechtsklick).");
                    Msg.send(p, "<gray>Zurück in die normale Welt: <white>/kiez verlassen");
                }
            });
            return;
        }
        Location target = d.hasLast
                ? new Location(kiez, d.lastX, d.lastY, d.lastZ, d.lastYaw, d.lastPitch)
                : TownBuilder.spawn(kiez, d.plot);
        p.teleport(target);
    }

    private final java.util.Set<java.util.UUID> building = new java.util.HashSet<>();

    public void leave(Player p) {
        PlayerData d = store.get(p);
        if (p.getWorld().equals(kiez)) {
            rememberPosition(p, d);
        }
        World main = Bukkit.getWorld(getConfig().getString("hauptwelt", "world"));
        if (main == null) {
            main = Bukkit.getWorlds().get(0);
        }
        p.teleport(main.getSpawnLocation());
    }

    public void rememberPosition(Player p, PlayerData d) {
        Location l = p.getLocation();
        if (!Plots.inPlot(d.plot, l.getBlockX(), l.getBlockZ())) {
            return;
        }
        d.hasLast = true;
        d.lastX = l.getX();
        d.lastY = l.getY();
        d.lastZ = l.getZ();
        d.lastYaw = l.getYaw();
        d.lastPitch = l.getPitch();
    }

    /** Stellt Otto und den Händler in die Stadt (alte werden vorher entfernt). */
    public void spawnNpcs(PlayerData d) {
        removeNpcs(d);
        spawnNpc(TownBuilder.ottoSpot(kiez, d.plot), "otto", "Ingenieur Otto", Villager.Profession.TOOLSMITH, d);
        spawnNpc(TownBuilder.traderSpot(kiez, d.plot), "haendler", "Händler", Villager.Profession.LIBRARIAN, d);
    }

    private void removeNpcs(PlayerData d) {
        for (Location l : new Location[]{TownBuilder.ottoSpot(kiez, d.plot), TownBuilder.traderSpot(kiez, d.plot)}) {
            l.getChunk().load();
            kiez.getNearbyEntities(l, 3, 3, 3).forEach(e -> {
                String role = e.getPersistentDataContainer().get(keyNpc, PersistentDataType.STRING);
                if ("otto".equals(role) || "haendler".equals(role)) {
                    e.remove();
                }
            });
        }
    }

    private void spawnNpc(Location loc, String role, String name, Villager.Profession job, PlayerData d) {
        loc.getChunk().load();
        kiez.spawn(loc, Villager.class, v -> {
            v.customName(Component.text(name, NamedTextColor.GOLD));
            v.setCustomNameVisible(true);
            v.setAI(false);
            v.setInvulnerable(true);
            v.setSilent(true);
            v.setPersistent(true);
            v.setRemoveWhenFarAway(false);
            v.setProfession(job);
            v.setVillagerLevel(5);
            v.getPersistentDataContainer().set(keyNpc, PersistentDataType.STRING, role);
            v.getPersistentDataContainer().set(keyOwner, PersistentDataType.STRING, d.uuid.toString());
        });
    }

    // ------------------------------------------------------------ Zugriff für andere Klassen

    public DataStore store() {
        return store;
    }

    public QuestManager quests() {
        return quests;
    }

    public Shop shop() {
        return shop;
    }

    public Sidebar sidebar() {
        return sidebar;
    }

    /** Kaufbarer Hausanschluss für selbst gebaute Gebäude: ein TechCore-Kabel mit Markierung. */
    public org.bukkit.inventory.ItemStack anschlussItem(int amount) {
        org.bukkit.inventory.ItemStack it = TechCoreBridge.item("cable", amount);
        if (it == null) {
            it = new org.bukkit.inventory.ItemStack(org.bukkit.Material.WAXED_CHISELED_COPPER, amount);
        }
        org.bukkit.inventory.meta.ItemMeta m = it.getItemMeta();
        m.displayName(Msg.c("<gold>⚡ Hausanschluss").decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        m.lore(java.util.List.of(
                Msg.c("<gray>An dein eigenes Gebäude stellen,").decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                Msg.c("<gray>dann ein Kabel anlegen.").decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false)));
        m.getPersistentDataContainer().set(keyAnschluss, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    public NamespacedKey keyAnschluss() {
        return keyAnschluss;
    }

    public CityManager city() {
        return city;
    }

    public World kiezWorld() {
        return kiez;
    }

    public NamespacedKey keyNpc() {
        return keyNpc;
    }

    public NamespacedKey keyOwner() {
        return keyOwner;
    }
}
