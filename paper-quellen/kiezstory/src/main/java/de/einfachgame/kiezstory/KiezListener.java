package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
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
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class KiezListener implements Listener {
   private final KiezStoryPlugin plugin;
   private final Map<UUID, Long> lastPlace = new HashMap();
   private final Map<UUID, Long> lastTileOpen = new HashMap();
   /** Hinweis "außerhalb der Bauplätze ..." nur einmal pro Sitzung. */
   private final java.util.Set<UUID> rebuildHintShown = new java.util.HashSet<>();

   public KiezListener(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   private boolean inKiez(World w) {
      return this.plugin.welten().isCityWorld(w);
   }

   private boolean mayBuild(Player p, Block b) {
      return this.plugin.guard().mayUse(p, b);
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onPlace(BlockPlaceEvent e) {
      Player p = e.getPlayer();
      if (this.inKiez(e.getBlock().getWorld())) {
         if (!this.mayBuild(p, e.getBlock())) {
            e.setCancelled(true);
            p.sendActionBar(Msg.c(this.plugin.guard().denyText(p, e.getBlock())));
         } else {
            String id = TechCoreBridge.idOf(e.getItemInHand());
            PlayerData d = this.plugin.store().get(p);
            if (this.isAnschluss(e.getItemInHand())) {
               // KiezCraft: Grenze vor dem Setzen prüfen, sonst wäre der Hausanschluss nur noch ein Kabel
               int max = this.plugin.getConfig().getInt("max-eigenbauten", 10);
               if (d.houses.stream().filter((hx) -> hx.custom).count() >= (long)max) {
                  e.setCancelled(true);
                  Msg.send(p, "<red>Du hast schon " + max + " eigene Gebäude angemeldet. Bau erst einen Hausanschluss ab.");
               }
            } else {
               if (id != null && this.plugin.shop().locked(id, d)) {
                  e.setCancelled(true);
                  int ch = this.plugin.shop().unlockChapter(id);
                  Msg.send(p, ch >= 99 ? "<red>Das gibt es im Story-Modus nicht." : "<red>Diese Maschine schaltest du erst in Kapitel " + ch + " frei.");
               }

            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void onPlaced(BlockPlaceEvent e) {
      this.lastPlace.put(e.getPlayer().getUniqueId(), e.getBlock().getWorld().getGameTime());
      this.rebuildHint(e.getPlayer(), e.getBlock());
      this.closeTileMenuSoon(e.getPlayer());
      if (this.inKiez(e.getBlock().getWorld()) && this.isAnschluss(e.getItemInHand())) {
         Player p = e.getPlayer();
         PlayerData d = this.plugin.store().get(p);
         long count = d.houses.stream().filter((hx) -> hx.custom).count();
         int max = this.plugin.getConfig().getInt("max-eigenbauten", 10);
         if (count >= (long)max) {
            Msg.send(p, "<red>Du hast schon " + max + " eigene Gebäude angemeldet.");
         } else {
            Block b = e.getBlock();
            House h = new House(b.getX(), b.getZ(), true, false);
            h.custom = true;
            h.ax = b.getX();
            h.ay = b.getY();
            h.az = b.getZ();
            d.houses.add(h);
            this.plugin.city().marker(b.getWorld(), h);
            this.plugin.store().save(d);
            Msg.send(p, "<green>Eigenes Gebäude angemeldet!</green> <gray>Leg jetzt ein Kabel mit Strom an den Hausanschluss. Redstone-Lampen im Umkreis von 8 Blöcken gehen dann mit an.");
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onMenuOpen(InventoryOpenEvent e) {
      if (e.getInventory().getHolder() instanceof Tile) {
         Player p = (Player)e.getPlayer();
         long now = p.getWorld().getGameTime();
         Long placed = (Long)this.lastPlace.get(p.getUniqueId());
         if (placed != null && now - placed <= 1L) {
            e.setCancelled(true);
         } else {
            this.lastTileOpen.put(p.getUniqueId(), now);
         }
      }
   }

   /**
    * Beim Aufstufen baut die Stadt außerhalb der Bauplätze und Versorgungsgänge neu. Maschinen, Kabel, Rohre und
    * volle Kisten bleiben stehen, normale Blöcke dort können aber verschwinden. Einmal darauf hinweisen.
    */
   private void rebuildHint(Player p, Block b) {
      if (!this.inKiez(b.getWorld()) || this.rebuildHintShown.contains(p.getUniqueId()) || TechCoreBridge.isTechCore(b)) {
         return;
      }

      org.bukkit.Location l = b.getLocation();
      if (this.plugin.map().isOnPlot(l) || this.plugin.map().isInUtilityTunnel(l) || this.plugin.map().cityAt(l) == null) {
         return;
      }

      this.rebuildHintShown.add(p.getUniqueId());
      Msg.send(p, "<yellow>Tipp:</yellow> <gray>Hier steht die Stadt. Wenn sie mit dem nächsten Kapitel wächst, baut sie ihre Gebäude neu – normale Blöcke können dann verschwinden. Maschinen, Kabel, Rohre und volle Kisten bleiben immer stehen. Eigene Gebäude am besten auf die <white>Bauplätze</white> oder unter die Erde in die <white>Versorgungsgänge</white>.");
   }

   private void closeTileMenuSoon(Player p) {
      Long opened = (Long)this.lastTileOpen.get(p.getUniqueId());
      if (opened != null && p.getWorld().getGameTime() - opened <= 1L && p.getOpenInventory().getTopInventory().getHolder() instanceof Tile) {
         Bukkit.getScheduler().runTask(this.plugin, () -> p.closeInventory());
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onBreak(BlockBreakEvent e) {
      Player p = e.getPlayer();
      Block b = e.getBlock();
      if (this.inKiez(b.getWorld())) {
         if (!this.mayBuild(p, b)) {
            e.setCancelled(true);
            p.sendActionBar(Msg.c(this.plugin.guard().denyText(p, b)));
         } else {
            PlayerData d = this.plugin.store().get(p);
            House hit = null;

            for(House h : d.houses) {
               if (h.ax == b.getX() && h.ay == b.getY() && h.az == b.getZ()) {
                  hit = h;
               }
            }

            if (hit != null && !hit.custom) {
               e.setCancelled(true);
               Msg.send(p, "<red>Den Hausanschluss kannst du nicht abbauen – leg einfach ein Kabel daran.");
            } else if (hit != null) {
               for(Block lamp : hit.lamps(b.getWorld())) {
                  CityManager.light(lamp, false);
               }

               this.plugin.city().removeMarker(b.getWorld(), hit);
               d.houses.remove(hit);
               this.plugin.store().save(d);
               // KiezCraft: früher gab es den Hausanschluss zurück und TechCore warf zusätzlich ein Kabel ab
               e.setCancelled(true);
               TechCoreBridge.removeSilently(b);
               if (p.getGameMode() != GameMode.CREATIVE) {
                  p.getInventory().addItem(new ItemStack[]{this.plugin.anschlussItem(1)}).values().forEach((rest) -> p.getWorld().dropItem(p.getLocation(), rest));
               }

               Msg.send(p, "<yellow>Eigener Hausanschluss abgebaut – das Gebäude zählt nicht mehr.");
            }

         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onExplode(EntityExplodeEvent e) {
      if (this.inKiez(e.getLocation().getWorld())) {
         e.blockList().removeIf((b) -> b.getType() == Material.WAXED_CHISELED_COPPER);
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onSpawn(CreatureSpawnEvent e) {
      if (this.inKiez(e.getLocation().getWorld()) && e.getSpawnReason() == SpawnReason.NATURAL) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOW
   )
   public void onInteract(PlayerInteractEntityEvent e) {
      String role = this.npcRole(e.getRightClicked());
      if (role != null) {
         e.setCancelled(true);
         if (e.getHand() == EquipmentSlot.HAND) {
            Player p = e.getPlayer();
            PlayerData d = this.plugin.store().get(p);
            String owner = (String)e.getRightClicked().getPersistentDataContainer().get(this.plugin.keyOwner(), PersistentDataType.STRING);
            if (owner != null && !owner.equals(p.getUniqueId().toString())) {
               Msg.send(p, "<gray>Das ist nicht deine Stadt. Mit <white>/techcore</white> kommst du in deine eigene.");
            } else {
               if ("otto".equals(role)) {
                  this.plugin.quests().talk(p, d);
               } else if ("haendler".equals(role)) {
                  this.plugin.shop().open(p);
               }

            }
         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onDamage(EntityDamageEvent e) {
      if (this.npcRole(e.getEntity()) != null) {
         e.setCancelled(true);
      }

   }

   private String npcRole(Entity e) {
      return (String)e.getPersistentDataContainer().get(this.plugin.keyNpc(), PersistentDataType.STRING);
   }

   @EventHandler
   public void onJoin(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      PlayerData d = this.plugin.store().get(p);
      if (this.inKiez(p.getWorld())) {
         this.enter(p);
      } else if (d.wasInCity && d.built) {
         // Spielerwelten werden beim Serverstart nicht von selbst geladen: zurück in die eigene Stadt.
         d.wasInCity = false;
         Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (p.isOnline()) {
               this.plugin.enter(p);
            }
         }, 10L);
      }

   }

   @EventHandler
   public void onQuit(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      PlayerData d = this.plugin.store().get(p);
      if (this.inKiez(p.getWorld())) {
         this.plugin.rememberPosition(p, d);
      }

      d.wasInCity = this.plugin.inOwnWorld(p, d);
      this.rebuildHintShown.remove(p.getUniqueId());
      d.cityReady = false;
      this.plugin.store().save(d);
   }

   @EventHandler
   public void onWorldChange(PlayerChangedWorldEvent e) {
      Player p = e.getPlayer();
      if (this.inKiez(p.getWorld())) {
         this.enter(p);
      } else if (this.inKiez(e.getFrom())) {
         PlayerData d = this.plugin.store().get(p);
         d.cityReady = false;
         this.plugin.sidebar().hide(p);

         this.plugin.store().save(d);
      }

   }

   private void enter(Player p) {
      PlayerData d = this.plugin.store().get(p);
      d.cityReady = false;
      this.plugin.sidebar().show(p);

      if (d.built && this.plugin.inOwnWorld(p, d)) {
         this.plugin.quests().start(p, d);
         this.plugin.cityReady(p, d);
      }

   }

   private boolean isAnschluss(ItemStack item) {
      return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(this.plugin.keyAnschluss(), PersistentDataType.BYTE);
   }

   static boolean has(Entity e, NamespacedKey key) {
      return e.getPersistentDataContainer().has(key, PersistentDataType.STRING);
   }
}
