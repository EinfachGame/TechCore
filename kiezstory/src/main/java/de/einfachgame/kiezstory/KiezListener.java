package de.einfachgame.kiezstory;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

/** Schutz der Grundstücke, Figuren (Otto, Händler), Betreten und Verlassen der Kiez-Welt. */
public class KiezListener implements Listener {

    private final KiezStoryPlugin plugin;

    public KiezListener(KiezStoryPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean inKiez(World w) {
        return w != null && w.equals(plugin.kiezWorld());
    }

    private boolean mayBuild(Player p, Block b) {
        if (p.hasPermission("kiezstory.admin") && p.getGameMode() == org.bukkit.GameMode.CREATIVE) {
            return true;
        }
        PlayerData d = plugin.store().get(p);
        return Plots.inPlot(d.plot, b.getX(), b.getZ());
    }

    // ------------------------------------------------------------ Bauen und Abbauen

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (!inKiez(e.getBlock().getWorld())) {
            return;
        }
        if (!mayBuild(p, e.getBlock())) {
            e.setCancelled(true);
            Msg.send(p, "<red>Du kannst nur in deiner eigenen Stadt bauen.");
            return;
        }
        String id = TechCoreBridge.idOf(e.getItemInHand());
        PlayerData d = plugin.store().get(p);
        if (e.getItemInHand().hasItemMeta() && e.getItemInHand().getItemMeta().getPersistentDataContainer()
                .has(plugin.keyAnschluss(), PersistentDataType.BYTE)) {
            return; // Hausanschluss wird nach dem Setzen angemeldet (onPlaced)
        }
        if (id != null && plugin.shop().locked(id, d)) {
            e.setCancelled(true);
            int ch = plugin.shop().unlockChapter(id);
            Msg.send(p, ch >= 99 ? "<red>Das gibt es im Story-Modus nicht."
                    : "<red>Diese Maschine schaltest du erst in Kapitel " + ch + " frei.");
        }
    }

    /** Eigener Hausanschluss gesetzt: als Gebäude anmelden. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaced(BlockPlaceEvent e) {
        lastPlace.put(e.getPlayer().getUniqueId(), e.getBlock().getWorld().getGameTime());
        closeTileMenuSoon(e.getPlayer());
        if (!inKiez(e.getBlock().getWorld()) || !e.getItemInHand().hasItemMeta()
                || !e.getItemInHand().getItemMeta().getPersistentDataContainer().has(plugin.keyAnschluss(), PersistentDataType.BYTE)) {
            return;
        }
        Player p = e.getPlayer();
        PlayerData d = plugin.store().get(p);
        long count = d.houses.stream().filter(h -> h.custom).count();
        int max = plugin.getConfig().getInt("max-eigenbauten", 10);
        if (count >= max) {
            Msg.send(p, "<red>Du hast schon " + max + " eigene Gebäude angemeldet.");
            return;
        }
        Block b = e.getBlock();
        House h = new House(b.getX(), b.getZ(), true, false);
        h.custom = true;
        h.ax = b.getX();
        h.ay = b.getY();
        h.az = b.getZ();
        d.houses.add(h);
        plugin.city().marker(b.getWorld(), h);
        plugin.store().save(d);
        Msg.send(p, "<green>Eigenes Gebäude angemeldet!</green> <gray>Leg jetzt ein Kabel mit Strom an den Hausanschluss. "
                + "Redstone-Lampen im Umkreis von 8 Blöcken gehen dann mit an.");
    }

    // ------------------------------------------------------------ TechCore: Menü nicht beim Platzieren öffnen

    private final java.util.Map<java.util.UUID, Long> lastPlace = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, Long> lastTileOpen = new java.util.HashMap<>();

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMenuOpen(org.bukkit.event.inventory.InventoryOpenEvent e) {
        if (!(e.getInventory().getHolder() instanceof de.einfachgame.techcoreplugin.tile.Tile)) {
            return;
        }
        Player p = (Player) e.getPlayer();
        long now = p.getWorld().getGameTime();
        Long placed = lastPlace.get(p.getUniqueId());
        if (placed != null && now - placed <= 1) {
            e.setCancelled(true); // gerade einen Block gesetzt – kein Menü
            return;
        }
        lastTileOpen.put(p.getUniqueId(), now);
    }

    private void closeTileMenuSoon(Player p) {
        Long opened = lastTileOpen.get(p.getUniqueId());
        if (opened != null && p.getWorld().getGameTime() - opened <= 1
                && p.getOpenInventory().getTopInventory().getHolder() instanceof de.einfachgame.techcoreplugin.tile.Tile) {
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> p.closeInventory());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Block b = e.getBlock();
        if (!inKiez(b.getWorld())) {
            return;
        }
        if (!mayBuild(p, b)) {
            e.setCancelled(true);
            Msg.send(p, "<red>Du kannst nur in deiner eigenen Stadt abbauen.");
            return;
        }
        PlayerData d = plugin.store().get(p);
        House hit = null;
        for (House h : d.houses) {
            if (h.ax == b.getX() && h.ay == b.getY() && h.az == b.getZ()) {
                hit = h;
            }
        }
        if (hit != null && !hit.custom) {
            e.setCancelled(true);
            Msg.send(p, "<red>Den Hausanschluss kannst du nicht abbauen – leg einfach ein Kabel daran.");
        } else if (hit != null) {
            // eigener Hausanschluss: abmelden und zurückgeben
            for (org.bukkit.block.Block lamp : hit.lamps(b.getWorld())) {
                CityManager.light(lamp, false);
            }
            plugin.city().removeMarker(b.getWorld(), hit);
            d.houses.remove(hit);
            e.setDropItems(false);
            p.getInventory().addItem(plugin.anschlussItem(1));
            Msg.send(p, "<yellow>Eigener Hausanschluss abgebaut – das Gebäude zählt nicht mehr.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if (inKiez(e.getLocation().getWorld())) {
            e.blockList().removeIf(b -> b.getType() == Material.WAXED_CHISELED_COPPER);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (inKiez(e.getLocation().getWorld()) && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) {
            e.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ Figuren

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEntityEvent e) {
        String role = npcRole(e.getRightClicked());
        if (role == null) {
            return;
        }
        e.setCancelled(true);
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) {
            return; // sonst käme der Klick zweimal an (Haupt- und Nebenhand)
        }
        Player p = e.getPlayer();
        PlayerData d = plugin.store().get(p);
        String owner = e.getRightClicked().getPersistentDataContainer().get(plugin.keyOwner(), PersistentDataType.STRING);
        if (owner != null && !owner.equals(p.getUniqueId().toString())) {
            Msg.send(p, "<gray>Das ist nicht deine Stadt. Mit <white>/kiez</white> kommst du in deine eigene.");
            return;
        }
        if ("otto".equals(role)) {
            plugin.quests().talk(p, d);
        } else if ("haendler".equals(role)) {
            plugin.shop().open(p);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (npcRole(e.getEntity()) != null) {
            e.setCancelled(true);
        }
    }

    private String npcRole(Entity e) {
        return e.getPersistentDataContainer().get(plugin.keyNpc(), PersistentDataType.STRING);
    }

    // ------------------------------------------------------------ Betreten und Verlassen

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (inKiez(p.getWorld())) {
            enter(p);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        PlayerData d = plugin.store().get(p);
        if (inKiez(p.getWorld())) {
            plugin.rememberPosition(p, d);
        }
        d.cityReady = false;
        plugin.store().save(d);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (inKiez(p.getWorld())) {
            enter(p);
        } else if (inKiez(e.getFrom())) {
            PlayerData d = plugin.store().get(p);
            d.cityReady = false;
            plugin.sidebar().hide(p);
            plugin.store().save(d);
        }
    }

    private void enter(Player p) {
        PlayerData d = plugin.store().get(p);
        d.cityReady = false;
        plugin.sidebar().show(p);
        if (d.built) {
            plugin.quests().start(p, d);
        }
    }

    /** Für Abfragen, ob ein Schlüssel gesetzt ist. */
    static boolean has(Entity e, NamespacedKey key) {
        return e.getPersistentDataContainer().has(key, PersistentDataType.STRING);
    }
}
