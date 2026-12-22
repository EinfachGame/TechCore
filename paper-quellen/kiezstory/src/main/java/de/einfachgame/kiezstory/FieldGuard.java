package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.Worlds;
import io.papermc.paper.entity.TeleportFlag;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockIgniteEvent.IgniteCause;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * KiezCraft: Feldschutz in der TechCore-Welt, wie bei Prison.
 * Jeder baut und benutzt nur auf seinem eigenen Feld (Baufläche ohne die 2 Randblöcke).
 * Besucher dürfen schauen, aber nichts benutzen, öffnen, aufheben oder umbauen.
 * Nichts wirkt über die Feldgrenze: Explosionen, Wasser und Lava, Kolben, Feuer, Bäume, Werfer,
 * TechCore-Atombombe, Kernschmelze und Autos. Zu Fuß, im Boot oder per Enderperle verlässt niemand sein Feld.
 * Wer stirbt, kommt in der eigenen Stadt wieder. Das Team im Kreativ- oder Zuschauermodus ist ausgenommen.
 */
public final class FieldGuard implements Listener, Worlds.Guard {
   static final String TEAM = "kiezstory.team";
   static final String ADMIN = "kiezstory.admin";
   /** Diese Gegenstände darf man auch beim Blick auf fremde Blöcke benutzen (essen, trinken, Bogen ...). */
   private static final Set<Material> HARMLESS = EnumSet.of(Material.POTION, Material.MILK_BUCKET, Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.SHIELD, Material.SPYGLASS, Material.GOAT_HORN, Material.FISHING_ROD, Material.ENDER_PEARL, Material.SNOWBALL, Material.COMPASS, Material.RECOVERY_COMPASS, Material.CLOCK, Material.MAP, Material.FILLED_MAP, Material.WRITABLE_BOOK, Material.WRITTEN_BOOK, Material.KNOWLEDGE_BOOK);
   private final KiezStoryPlugin plugin;
   private final Map<Integer, WorldBorder> borders = new HashMap<>();
   private Location lastExplosion;
   private long lastExplosionTick = -1L;

   FieldGuard(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   private boolean inWorld(World w) {
      return this.plugin.welten().isCityWorld(w);
   }

   /** Team im Kreativ- oder Zuschauermodus: kein Feldschutz, keine Grenze. */
   boolean exempt(Player p) {
      return p.hasPermission(ADMIN) && (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR);
   }

   /** Das Team darf jede Stadt besuchen, auch wenn Besuche abgelehnt sind. */
   static boolean team(Player p) {
      return p.hasPermission(TEAM) || p.hasPermission(ADMIN);
   }

   /** Darf p diesen Block verändern oder benutzen? In der TechCore-Welt nur in der eigenen Baufläche. */
   boolean mayUse(Player p, Block b) {
      if (this.inWorld(b.getWorld()) && !this.exempt(p)) {
         PlayerData d = this.plugin.store().get(p);
         // Nur in der eigenen Welt, und dort nicht am äußersten Rand (2 Blöcke).
         return d.uuid.equals(this.plugin.welten().owner(b.getWorld())) && Plots.inPlot(d.plot, b.getX(), b.getZ());
      } else {
         return true;
      }
   }

   /** Warum geht es hier nicht? Für Meldungen an den Spieler. */
   String denyText(Player p, Block b) {
      PlayerData d = this.plugin.store().get(p);
      PlayerData owner = this.plugin.ownerOf(b.getWorld());
      if (owner != null && owner.uuid.equals(d.uuid)) {
         return "<red>Am Rand deiner Welt (2 Blöcke) kann niemand bauen.";
      } else {
         return owner != null ? "<red>Das gehört zur Stadt von " + owner.name + ". Bauen kannst du nur in deiner eigenen (<white>/techcore</white>)." : "<red>Hier kannst du nichts verändern. Deine Stadt erreichst du mit <white>/techcore</white>.";
      }
   }

   private void deny(Player p, Block b) {
      p.sendActionBar(Msg.c(this.denyText(p, b)));
   }

   private boolean isNpc(Entity e) {
      return e.getPersistentDataContainer().has(this.plugin.keyNpc(), PersistentDataType.STRING);
   }

   /** Wer steckt hinter diesem Schaden (Spieler, Pfeil eines Spielers, gezündetes TNT ...)? */
   private static Player responsible(Entity e) {
      if (e instanceof Player p) {
         return p;
      } else if (e instanceof Projectile pr && pr.getShooter() instanceof Player p) {
         return p;
      } else if (e instanceof TNTPrimed t && t.getSource() instanceof Player p) {
         return p;
      } else if (e instanceof AreaEffectCloud c && c.getSource() instanceof Player p) {
         return p;
      } else {
         return null;
      }
   }

   private static boolean harmless(ItemStack item) {
      return item == null || item.getType().isAir() || item.getType().isEdible() || HARMLESS.contains(item.getType());
   }

   /** Liegt target in der Baufläche des Feldes, in dem origin liegt? */
   private static boolean sameArea(Location origin, Block target) {
      return Plots.inPlot(Plots.fieldAt(origin), target.getX(), target.getZ());
   }

   private static boolean sameArea(Block origin, Block target) {
      return Plots.inPlot(Plots.fieldAt(origin), target.getX(), target.getZ());
   }

   // ---- TechCore: Atombombe, Kernschmelze, Autos -------------------------------------------------

   public boolean canAffect(Location origin, Block target) {
      return !this.inWorld(target.getWorld()) || sameArea(origin, target);
   }

   public boolean canDrive(Location from, Location to) {
      return !this.inWorld(to.getWorld()) || Plots.inPlot(Plots.fieldAt(from), to.getBlockX(), to.getBlockZ());
   }

   // ---- Besucher: nichts benutzen, öffnen, aufheben oder umbauen --------------------------------

   @EventHandler(
      priority = EventPriority.LOWEST
   )
   public void onInteract(PlayerInteractEvent e) {
      Block b = e.getClickedBlock();
      if (b != null && this.inWorld(b.getWorld()) && !this.mayUse(e.getPlayer(), b)) {
         if (e.getAction() == Action.RIGHT_CLICK_BLOCK && harmless(e.getItem())) {
            e.setUseInteractedBlock(Result.DENY);
         } else {
            e.setCancelled(true);
         }

         if (e.getAction() != Action.PHYSICAL && e.getHand() == EquipmentSlot.HAND && (e.getItem() != null || b.getType().isInteractable() || e.getAction() == Action.LEFT_CLICK_BLOCK)) {
            this.deny(e.getPlayer(), b);
         }

      }
   }

   private void entity(Cancellable e, Player p, Entity target, EquipmentSlot hand) {
      if (this.inWorld(target.getWorld()) && !(target instanceof Player) && !this.isNpc(target) && !this.mayUse(p, target.getLocation().getBlock())) {
         e.setCancelled(true);
         if (hand == EquipmentSlot.HAND) {
            this.deny(p, target.getLocation().getBlock());
         }

      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onEntityInteract(PlayerInteractEntityEvent e) {
      this.entity(e, e.getPlayer(), e.getRightClicked(), e.getHand());
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onEntityInteractAt(PlayerInteractAtEntityEvent e) {
      this.entity(e, e.getPlayer(), e.getRightClicked(), e.getHand());
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onArmorStand(PlayerArmorStandManipulateEvent e) {
      this.entity(e, e.getPlayer(), e.getRightClicked(), e.getHand());
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onDamage(EntityDamageByEntityEvent e) {
      if (!(e.getEntity() instanceof Player) && this.inWorld(e.getEntity().getWorld()) && !this.isNpc(e.getEntity())) {
         Player p = responsible(e.getDamager());
         if (p != null && !this.mayUse(p, e.getEntity().getLocation().getBlock())) {
            e.setCancelled(true);
         }

      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onHangingBreak(HangingBreakByEntityEvent e) {
      Player p = e.getRemover() == null ? null : responsible(e.getRemover());
      if (p != null && !this.mayUse(p, e.getEntity().getLocation().getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onHangingPlace(HangingPlaceEvent e) {
      if (e.getPlayer() != null && !this.mayUse(e.getPlayer(), e.getBlock().getRelative(e.getBlockFace()))) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onVehicleDamage(VehicleDamageEvent e) {
      Player p = e.getAttacker() == null ? null : responsible(e.getAttacker());
      if (p != null && !this.mayUse(p, e.getVehicle().getLocation().getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onVehicleDestroy(VehicleDestroyEvent e) {
      Player p = e.getAttacker() == null ? null : responsible(e.getAttacker());
      if (p != null && !this.mayUse(p, e.getVehicle().getLocation().getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onVehicleEnter(VehicleEnterEvent e) {
      if (e.getEntered() instanceof Player p && !this.mayUse(p, e.getVehicle().getLocation().getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onBucketEmpty(PlayerBucketEmptyEvent e) {
      if (!this.mayUse(e.getPlayer(), e.getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onBucketFill(PlayerBucketFillEvent e) {
      if (!this.mayUse(e.getPlayer(), e.getBlockClicked())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onBucketEntity(PlayerBucketEntityEvent e) {
      if (!this.mayUse(e.getPlayer(), e.getEntity().getLocation().getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onPickup(EntityPickupItemEvent e) {
      if (e.getEntity() instanceof Player p) {
         Item item = e.getItem();
         if (!p.getUniqueId().equals(item.getThrower()) && !this.mayUse(p, item.getLocation().getBlock())) {
            e.setCancelled(true);
         }
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onSign(SignChangeEvent e) {
      if (!this.mayUse(e.getPlayer(), e.getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onFertilize(BlockFertilizeEvent e) {
      if (e.getPlayer() != null && !this.mayUse(e.getPlayer(), e.getBlock())) {
         e.setCancelled(true);
      }

   }

   // ---- Nichts wirkt über die Feldgrenze ---------------------------------------------------------

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onIgnite(BlockIgniteEvent e) {
      Block b = e.getBlock();
      if (this.inWorld(b.getWorld())) {
         Player p = e.getPlayer() != null ? e.getPlayer() : (e.getIgnitingEntity() == null ? null : responsible(e.getIgnitingEntity()));
         if (p != null) {
            if (!this.mayUse(p, b)) {
               e.setCancelled(true);
            }
         } else if (e.getIgnitingBlock() != null) {
            if (!sameArea(e.getIgnitingBlock(), b)) {
               e.setCancelled(true);
            }
         } else if (e.getCause() == IgniteCause.EXPLOSION && this.lastExplosion != null && this.lastExplosionTick == b.getWorld().getGameTime() && !sameArea(this.lastExplosion, b)) {
            e.setCancelled(true);
         }

      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onSpread(BlockSpreadEvent e) {
      if (this.inWorld(e.getBlock().getWorld()) && !sameArea(e.getSource(), e.getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onBurn(BlockBurnEvent e) {
      if (e.getIgnitingBlock() != null && this.inWorld(e.getBlock().getWorld()) && !sameArea(e.getIgnitingBlock(), e.getBlock())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onFlow(BlockFromToEvent e) {
      Block from = e.getBlock();
      Block to = e.getToBlock();
      if ((from.getX() >> 9 != to.getX() >> 9 || from.getZ() >> 9 != to.getZ() >> 9) && this.inWorld(from.getWorld())) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onPistonExtend(BlockPistonExtendEvent e) {
      Block piston = e.getBlock();
      if (this.inWorld(piston.getWorld())) {
         BlockFace dir = e.getDirection();
         if (!sameArea(piston, piston.getRelative(dir))) {
            e.setCancelled(true);
         } else {
            for(Block b : e.getBlocks()) {
               if (!sameArea(piston, b) || !sameArea(piston, b.getRelative(dir))) {
                  e.setCancelled(true);
                  return;
               }
            }

         }
      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onPistonRetract(BlockPistonRetractEvent e) {
      Block piston = e.getBlock();
      if (this.inWorld(piston.getWorld())) {
         BlockFace dir = e.getDirection();

         for(Block b : e.getBlocks()) {
            if (!sameArea(piston, b) || !sameArea(piston, b.getRelative(dir)) || !sameArea(piston, b.getRelative(dir.getOppositeFace()))) {
               e.setCancelled(true);
               return;
            }
         }

      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onEntityExplode(EntityExplodeEvent e) {
      Location origin = e.getLocation();
      if (this.inWorld(origin.getWorld())) {
         this.lastExplosion = origin.clone();
         this.lastExplosionTick = origin.getWorld().getGameTime();
         e.blockList().removeIf((b) -> !sameArea(origin, b));
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onBlockExplode(BlockExplodeEvent e) {
      Location origin = e.getBlock().getLocation();
      if (this.inWorld(origin.getWorld())) {
         this.lastExplosion = origin;
         this.lastExplosionTick = origin.getWorld().getGameTime();
         e.blockList().removeIf((b) -> !sameArea(origin, b));
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onGrow(StructureGrowEvent e) {
      Location origin = e.getLocation();
      if (this.inWorld(origin.getWorld())) {
         int field = Plots.fieldAt(origin);
         e.getBlocks().removeIf((s) -> !Plots.inPlot(field, s.getX(), s.getZ()));
      }

   }

   @EventHandler(
      priority = EventPriority.LOWEST,
      ignoreCancelled = true
   )
   public void onDispense(BlockDispenseEvent e) {
      Block b = e.getBlock();
      if (this.inWorld(b.getWorld()) && b.getBlockData() instanceof Directional dir && !sameArea(b, b.getRelative(dir.getFacing()))) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onPortal(PlayerPortalEvent e) {
      if (this.inWorld(e.getFrom().getWorld())) {
         e.setCancelled(true);
         e.getPlayer().sendActionBar(Msg.c("<red>Portale führen aus der TechCore-Welt nirgendwohin. Raus geht es mit <white>/techcore verlassen</white>."));
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onEntityPortal(EntityPortalEvent e) {
      if (this.inWorld(e.getFrom().getWorld())) {
         e.setCancelled(true);
      }

   }

   // ---- Feldgrenze: zu Fuß, im Boot und per Enderperle bleibt jeder in seinem Feld --------------

   @EventHandler(
      ignoreCancelled = true
   )
   public void onMove(PlayerMoveEvent e) {
      if (e.hasChangedBlock()) {
         Location from = e.getFrom();
         Location to = e.getTo();
         if ((from.getBlockX() >> 9 != to.getBlockX() >> 9 || from.getBlockZ() >> 9 != to.getBlockZ() >> 9) && this.inWorld(to.getWorld()) && !this.exempt(e.getPlayer())) {
            Location stay = from.clone();
            stay.setYaw(to.getYaw());
            stay.setPitch(to.getPitch());
            e.setTo(stay);
            e.getPlayer().sendActionBar(Msg.c("<yellow>Hier endet das Feld."));
         }

      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onVehicleMove(VehicleMoveEvent e) {
      Location from = e.getFrom();
      Location to = e.getTo();
      if ((from.getBlockX() >> 9 != to.getBlockX() >> 9 || from.getBlockZ() >> 9 != to.getBlockZ() >> 9) && this.inWorld(to.getWorld())) {
         Vehicle v = e.getVehicle();

         for(Entity passenger : v.getPassengers()) {
            if (passenger instanceof Player p && !this.exempt(p)) {
               v.setVelocity(v.getVelocity().zero());
               v.teleport(from, TeleportFlag.EntityState.RETAIN_PASSENGERS);
               p.sendActionBar(Msg.c("<yellow>Hier endet das Feld."));
               return;
            }
         }

      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onTeleport(PlayerTeleportEvent e) {
      Player p = e.getPlayer();
      Location from = e.getFrom();
      Location to = e.getTo();
      boolean fromWorld = this.inWorld(from.getWorld());
      boolean intoWorld = this.inWorld(to.getWorld());
      PlayerData d = this.plugin.store().get(p);
      if (fromWorld && intoWorld && !from.getWorld().equals(to.getWorld())) {
         this.plugin.rememberPosition(p, d);
      }

      if (fromWorld && !intoWorld) {
         this.plugin.rememberPosition(p, d);
      } else if (intoWorld) {
         if (this.exempt(p)) {
            if (!fromWorld) {
               this.plugin.rememberBack(d, from);
            }

         } else {
            // In welche Stadt geht es? (Jede Spielerwelt gehört genau einem Spieler.)
            PlayerData owner = this.plugin.ownerOf(to.getWorld());
            boolean sameWorld = fromWorld && from.getWorld().equals(to.getWorld());
            TeleportCause cause = e.getCause();
            if (cause == TeleportCause.ENDER_PEARL || cause == TeleportCause.CHORUS_FRUIT || cause == TeleportCause.CONSUMABLE_EFFECT) {
               if (!sameWorld || Plots.fieldAt(from) != Plots.fieldAt(to)) {
                  e.setCancelled(true);
                  p.sendActionBar(Msg.c("<yellow>Über die Grenze geht das nicht."));
               }
            } else if (!sameWorld) {
               if (owner != null && owner.uuid.equals(d.uuid)) {
                  if (!fromWorld) {
                     this.plugin.rememberBack(d, from);
                  }
               } else if (owner != null && owner.built && (!owner.visitsOff || team(p))) {
                  if (!fromWorld) {
                     this.plugin.rememberBack(d, from);
                  }

                  this.welcome(p, owner);
               } else {
                  e.setCancelled(true);
                  if (owner != null && owner.visitsOff) {
                     Msg.send(p, "<red>" + owner.name + " möchte gerade keinen Besuch.");
                  } else if (owner != null) {
                     Msg.send(p, "<red>" + owner.name + " hat noch keine fertige Stadt.");
                  } else {
                     if (!fromWorld) {
                        this.plugin.rememberBack(d, from);
                     }

                     Bukkit.getScheduler().runTask(this.plugin, () -> {
                        if (p.isOnline()) {
                           this.plugin.enter(p);
                        }

                     });
                  }
               }
            }

         }
      }
   }

   /** Meldungen beim Besuch (nur in der TechCore-Welt, wie bei Prison). */
   private void welcome(Player visitor, PlayerData owner) {
      Bukkit.getScheduler().runTask(this.plugin, () -> {
         if (visitor.isOnline() && this.inWorld(visitor.getWorld())) {
            Msg.send(visitor, "<green>Du besuchst die Stadt von " + owner.name + ".</green> <gray>Bauen kannst du nur in deiner eigenen.");
            Player host = Bukkit.getPlayer(owner.uuid);
            if (host != null && !host.equals(visitor) && this.inWorld(host.getWorld())) {
               Msg.send(host, "<gray>" + visitor.getName() + " besucht deine Stadt. Besuche abschalten: <white>/techcore besuch aus");
            }
         }

      });
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void onTeleported(PlayerTeleportEvent e) {
      if (this.inWorld(e.getTo().getWorld()) || this.inWorld(e.getFrom().getWorld())) {
         this.borderLater(e.getPlayer());
      }

   }

   @EventHandler
   public void onWorldChange(PlayerChangedWorldEvent e) {
      this.borderLater(e.getPlayer());
   }

   @EventHandler
   public void onGameMode(PlayerGameModeChangeEvent e) {
      if (this.inWorld(e.getPlayer().getWorld())) {
         this.borderLater(e.getPlayer());
      }

   }

   @EventHandler
   public void onJoin(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      if (this.inWorld(p.getWorld())) {
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (p.isOnline()) {
               this.checkPlace(p);
            }

         });
      }

   }

   /** Wer wiederkommt und in einer fremden Stadt steht, die keinen Besuch mehr will, geht nach Hause. */
   void checkPlace(Player p) {
      if (this.inWorld(p.getWorld()) && !this.exempt(p)) {
         PlayerData d = this.plugin.store().get(p);
         PlayerData owner = this.plugin.ownerOf(p.getWorld());
         if (owner == null || !owner.uuid.equals(d.uuid)) {
            if (owner == null || !owner.built || owner.visitsOff && !team(p)) {
               this.sendHome(p, owner == null ? "<gray>Hier ist keine Stadt für dich." : "<gray>" + owner.name + " möchte gerade keinen Besuch.");
               return;
            }
         }
      }

      this.updateBorder(p);
   }

   /** Zurück in die eigene Stadt, ohne Stadt aus der TechCore-Welt hinaus. */
   void sendHome(Player p, String why) {
      Msg.send(p, why);
      PlayerData d = this.plugin.store().get(p);
      if (d.plot >= 0 && d.built) {
         p.teleportAsync(this.plugin.spawn(d));
      } else {
         this.plugin.leave(p);
      }

   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onRespawn(PlayerRespawnEvent e) {
      Player p = e.getPlayer();
      if (this.inWorld(p.getWorld())) {
         PlayerData d = this.plugin.store().get(p);
         if (d.plot >= 0 && d.built) {
            Location r = e.getRespawnLocation();
            if (!d.uuid.equals(this.plugin.welten().owner(r.getWorld())) || Plots.fieldAt(r) != d.plot) {
               e.setRespawnLocation(this.plugin.spawn(d));
            }
         }

         this.borderLater(p);
      }
   }

   // ---- Sichtbare Grenze: jeder sieht die Grenze des Feldes, in dem er steht ----------------------

   void borderLater(Player p) {
      Bukkit.getScheduler().runTask(this.plugin, () -> {
         if (p.isOnline()) {
            this.updateBorder(p);
         }

      });
   }

   void updateBorder(Player p) {
      if (this.inWorld(p.getWorld()) && !this.exempt(p)) {
         int field = Plots.fieldAt(p.getLocation());
         if (field < 0) {
            p.setWorldBorder(null);
         } else {
            WorldBorder wb = (WorldBorder)this.borders.computeIfAbsent(field, (f) -> {
               WorldBorder b = Bukkit.createWorldBorder();
               b.setCenter(Plots.centerX(f), Plots.centerZ(f));
               b.setSize((double)Plots.FIELD);
               b.setWarningDistance(4);
               return b;
            });
            if (p.getWorldBorder() != wb) {
               p.setWorldBorder(wb);
            }

         }
      } else if (p.getWorldBorder() != null) {
         p.setWorldBorder(null);
      }

   }

   // ---- Besuche an und aus ------------------------------------------------------------------------

   /** Besuche ablehnen: alle Gäste (außer dem Team) verlassen das Feld. */
   void visitsOff(Player owner, PlayerData d) {
      d.visitsOff = true;
      this.plugin.store().save(d);
      if (d.plot >= 0) {
         World own = this.plugin.cityWorld(d);
         for(Player o : own == null ? List.<Player>of() : own.getPlayers()) {
            if (!o.equals(owner) && !team(o)) {
               this.sendHome(o, "<gray>" + owner.getName() + " hat Besuche ausgeschaltet.");
            }
         }
      }

   }

}
