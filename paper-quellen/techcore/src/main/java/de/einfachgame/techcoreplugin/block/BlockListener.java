package de.einfachgame.techcoreplugin.block;

import com.destroystokyo.paper.event.block.BlockDestroyEvent;
import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.TechCorePlugin;
import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.dev.ComputerTile;
import de.einfachgame.techcoreplugin.funk.Funkmast;
import de.einfachgame.techcoreplugin.funk.FunkmastTile;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.oil.Canister;
import de.einfachgame.techcoreplugin.reactor.ControllerTile;
import de.einfachgame.techcoreplugin.security.Lock;
import de.einfachgame.techcoreplugin.security.Lockable;
import de.einfachgame.techcoreplugin.tile.Owned;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.type.Door.Hinge;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.block.NotePlayEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.util.BoundingBox;

public final class BlockListener implements Listener {
   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void onInteract(PlayerInteractEvent e) {
      if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null) {
         Block clicked = e.getClickedBlock();
         Player p = e.getPlayer();
         ItemStack hand = e.getItem();
         String itemId = Items.id(hand);
         if (!Worlds.active(clicked)) {
            // KiezCraft: außerhalb der TechCore-Welt sind Notenblöcke und Kupfertüren ganz normale Blöcke.
            if (itemId != null && (Content.BLOCKS.containsKey(itemId) || Funkmast.ID.equals(itemId)) && (p.isSneaking() || !clicked.getType().isInteractable())) {
               e.setUseItemInHand(Result.DENY);
               p.sendActionBar(Component.text(Worlds.HINT, NamedTextColor.RED));
            }

            return;
         }

         // KiezCraft: hat ein Schutz (z. B. fremdes Feld) Block und Gegenstand gesperrt, nichts öffnen und nichts setzen.
         boolean blockAllowed = e.useInteractedBlock() != Result.DENY;
         boolean itemAllowed = e.useItemInHand() != Result.DENY;
         if (!blockAllowed && !itemAllowed) {
            return;
         }

         BlockDef clickedDef = Blocks.defOf(clicked);
         if (clicked.getType() == Material.NOTE_BLOCK) {
            e.setUseInteractedBlock(Result.DENY);
         }

         // Funkmast (TechCore 1.4.0): Rechtsklick auf einen der 3 Blöcke zeigt den Status.
         FunkmastTile turm = blockAllowed && clicked.getType() == Material.BARRIER ? Funkmast.turmAn(clicked) : null;
         if (turm != null && (!p.isSneaking() || hand == null || hand.getType().isAir())) {
            e.setCancelled(true);
            if (e.getHand() == EquipmentSlot.HAND) {
               turm.open(p);
            }

            return;
         }

         if (hand != null && hand.getType() == Material.HONEYCOMB && clicked.getType().name().endsWith("COPPER_DOOR")) {
            e.setCancelled(true);
         } else {
            if (clickedDef != null && blockAllowed) {
               boolean main = e.getHand() == EquipmentSlot.HAND;
               Block base = Blocks.base(clicked);
               Tile tile = clickedDef.kind().hasTile() ? TileStore.get().at(base) : null;
               if (clickedDef.kind().hasTile() && tile == null) {
                  tile = TileStore.get().create(base, clickedDef);
               }

               if (clickedDef.kind() == Kind.DOOR) {
                  e.setCancelled(true);
                  if (main && tile != null) {
                     tile.open(p);
                  }

                  return;
               }

               if (Canister.is(hand) && tile instanceof FluidHolder) {
                  FluidHolder holder = (FluidHolder)tile;
                  e.setCancelled(true);
                  if (main) {
                     Canister.use(p, hand, holder);
                  }

                  return;
               }

               switch (clickedDef.kind()) {
                  case TERMINAL:
                     e.setCancelled(true);
                     if (main) {
                        Terminals.report(p, clicked, clickedDef);
                     }

                     return;
                  case REACTOR_TERMINAL:
                     e.setCancelled(true);
                     if (main) {
                        Tile c = Terminals.nearestController(clicked, (double)16.0F);
                        if (c == null) {
                           p.sendActionBar(Component.text("Kein Reaktor-Kontrollblock im Umkreis von 16 Blöcken.", NamedTextColor.RED));
                        } else {
                           c.open(p);
                        }
                     }

                     return;
                  case REACTOR_EMERGENCY:
                     e.setCancelled(true);
                     if (main) {
                        int n = ControllerTile.scramNear(clicked.getLocation().add((double)0.5F, (double)0.5F, (double)0.5F));
                        p.sendActionBar(Component.text("NOTABSCHALTUNG! " + n + " Reaktor(en) abgeschaltet.", NamedTextColor.RED));
                     }

                     return;
                  default:
                     if (tile != null && (!p.isSneaking() || hand == null || hand.getType().isAir())) {
                        e.setCancelled(true);
                        if (tile instanceof ComputerTile pc && Funkmast.brauchtNetz(pc) && !Funkmast.netzBei(base)) {
                           if (main) {
                              p.sendActionBar(Component.text("Kein Netz! Ein Funkmast mit Strom muss in höchstens " + Funkmast.reichweite(base.getWorld()) + " Blöcken stehen.", NamedTextColor.RED));
                           }

                           return;
                        }

                        if (main) {
                           tile.open(p);
                        }

                        return;
                     }
               }
            }

            if (itemId != null && itemAllowed) {
               e.setUseItemInHand(Result.DENY);
               if (Funkmast.ID.equals(itemId)) {
                  e.setCancelled(true);
                  Block base = clicked.isReplaceable() ? clicked : clicked.getRelative(e.getBlockFace());
                  Funkmast.aufstellen(p, hand, e.getHand(), clicked, base);
                  return;
               }

               BlockDef def = (BlockDef)Content.BLOCKS.get(itemId);
               if (def != null) {
                  e.setCancelled(true);
                  Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(e.getBlockFace());
                  if (free(target)) {
                     BlockFace look = p.getFacing();
                     if (def.kind() == Kind.DOOR) {
                        this.placeDoor(e, p, hand, def, clicked, target, look);
                     } else {
                        BlockState before = target.getState();
                        target.setBlockData(def.defaultState().data(), false);
                        BlockPlaceEvent place = new BlockPlaceEvent(target, before, clicked, hand, p, true, e.getHand());
                        if (place.callEvent() && place.canBuild()) {
                           Tile t = Blocks.place(target, def, def.kind() == Kind.POWER_METER ? look : look.getOppositeFace());
                           if (t instanceof Lockable) {
                              Lockable l = (Lockable)t;
                              l.lock().claim(p);
                           }

                           if (t instanceof Owned) {
                              Owned o = (Owned)t;
                              o.setOwner(p.getUniqueId());
                           }

                           consume(p, hand, e.getHand());
                           target.getWorld().playSound(target.getLocation().add((double)0.5F, (double)0.5F, (double)0.5F), Sound.BLOCK_METAL_PLACE, SoundCategory.BLOCKS, 1.0F, 1.0F);
                        } else {
                           before.update(true, false);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean free(Block target) {
      if (target.isReplaceable() && target.getY() < target.getWorld().getMaxHeight() && target.getY() >= target.getWorld().getMinHeight()) {
         BoundingBox box = BoundingBox.of(target);

         for(Entity ent : target.getWorld().getNearbyEntities(box)) {
            if (ent instanceof LivingEntity && ent.getBoundingBox().overlaps(box)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static void consume(Player p, ItemStack hand, EquipmentSlot slot) {
      if (p.getGameMode() != GameMode.CREATIVE) {
         hand.setAmount(hand.getAmount() - 1);
      }

      p.swingHand(slot);
   }

   private void placeDoor(PlayerInteractEvent e, Player p, ItemStack hand, BlockDef def, Block clicked, Block lower, BlockFace look) {
      Block upper = lower.getRelative(BlockFace.UP);
      if (free(upper) && lower.getRelative(BlockFace.DOWN).isSolid()) {
         BlockState before = lower.getState();
         BlockState beforeUp = upper.getState();
         Door d = (Door)def.carrier().createBlockData();
         d.setFacing(look);
         d.setHinge(Hinge.RIGHT);
         d.setHalf(Half.BOTTOM);
         lower.setBlockData(d, false);
         Door u = (Door)d.clone();
         u.setHalf(Half.TOP);
         upper.setBlockData(u, false);
         BlockPlaceEvent place = new BlockPlaceEvent(lower, before, clicked, hand, p, true, e.getHand());
         if (place.callEvent() && place.canBuild()) {
            Tile t = TileStore.get().create(lower, def);
            TileStore.get().touch();
            if (t instanceof Lockable) {
               Lockable l = (Lockable)t;
               l.lock().claim(p);
            }

            consume(p, hand, e.getHand());
            lower.getWorld().playSound(lower.getLocation().add((double)0.5F, (double)1.0F, (double)0.5F), Sound.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.0F, 1.0F);
         } else {
            before.update(true, false);
            beforeUp.update(true, false);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void onBreakCheck(BlockBreakEvent e) {
      BlockDef def = Worlds.active(e.getBlock()) ? Blocks.defOf(e.getBlock()) : null;
      if (def != null) {
         Tile t = TileStore.get().at(Blocks.base(e.getBlock()));
         Player p = e.getPlayer();
         if (t instanceof Lockable) {
            Lockable l = (Lockable)t;
            Lock lock = l.lock();
            boolean admin = p.getGameMode() == GameMode.CREATIVE && p.hasPermission("techcore.admin");
            if (lock.hasCode() && !admin && (!lock.isOwner(p) || !lock.isUnlockedFor(p, System.currentTimeMillis()))) {
               e.setCancelled(true);
               p.sendActionBar(Component.text("Gesperrt – erst mit dem Code entsperren.", NamedTextColor.RED));
            }
         }

      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void onBreak(BlockBreakEvent e) {
      Block b = e.getBlock();
      BlockDef def = Worlds.active(b) ? Blocks.defOf(b) : null;
      if (def != null) {
         Block base = Blocks.base(b);
         if (def.kind() == Kind.DOOR && TileStore.get().at(base) == null) {
            // Gewöhnliche gewachste Kupfertür ohne Code-Tür dahinter: wie eine normale Tür behandeln,
            // sonst wird jede gewachste Kupfertür beim Abbauen zur Code-Tür.
            return;
         }

         e.setDropItems(false);
         Tile t = Blocks.forget(base);
         boolean survival = e.getPlayer().getGameMode() != GameMode.CREATIVE;
         if (survival) {
            ItemStack drop = drop(def, e.getPlayer().getInventory().getItemInMainHand());
            if (drop != null) {
               b.getWorld().dropItemNaturally(b.getLocation().add((double)0.5F, (double)0.5F, (double)0.5F), drop);
            }
         }

         removed(t, b);
         Bukkit.getScheduler().runTask(TechCorePlugin.get(), () -> Blocks.updateArmsAround(b));
      }
   }

   private static ItemStack drop(BlockDef def, ItemStack tool) {
      if (def.kind() == Kind.ORE) {
         Material t = tool == null ? Material.AIR : tool.getType();
         return t != Material.DIAMOND_PICKAXE && t != Material.NETHERITE_PICKAXE ? null : Items.create("reactor_crystal", 1);
      } else {
         return def.id().equals("reactor_debris") ? null : Items.create(def.id(), 1);
      }
   }

   private static void removed(Tile t, Block b) {
      if (t != null) {
         t.removed();

         for(ItemStack s : t.contents()) {
            b.getWorld().dropItemNaturally(b.getLocation().add((double)0.5F, (double)0.5F, (double)0.5F), s);
         }

         List.copyOf(t.getInventory().getViewers()).forEach((v) -> v.closeInventory());
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onDestroy(BlockDestroyEvent e) {
      Block b = e.getBlock();
      BlockDef def = (BlockDef)Content.DOOR_BY_CARRIER.get(b.getType());
      if (def != null && Worlds.active(b)) {
         e.setWillDrop(false);
         BlockData var5 = b.getBlockData();
         if (var5 instanceof Door) {
            Door d = (Door)var5;
            if (d.getHalf() == Half.BOTTOM) {
               Tile t = Blocks.forget(b);
               if (t != null) {
                  b.getWorld().dropItemNaturally(b.getLocation().add((double)0.5F, (double)0.5F, (double)0.5F), Items.create(def.id(), 1));
               }
            }
         }

      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onItemSpawn(ItemSpawnEvent e) {
      // KiezCraft: nur der Abfall einer TechCore-Tür (Trägerblock an dieser Stelle) wird verhindert.
      // Früher verschwand jede gewachste Kupfertür, auch weggeworfene oder aus Kisten.
      Item item = e.getEntity();
      if (Content.DOOR_BY_CARRIER.containsKey(item.getItemStack().getType()) && Worlds.active(e.getLocation()) && item.getThrower() == null && Items.id(item.getItemStack()) == null) {
         Block at = e.getLocation().getBlock();
         if (isCarrier(at) || isCarrier(at.getRelative(BlockFace.DOWN)) || isCarrier(at.getRelative(BlockFace.UP))) {
            e.setCancelled(true);
         }
      }

   }

   private static boolean isCarrier(Block b) {
      return Content.DOOR_BY_CARRIER.containsKey(b.getType());
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onDispenseWax(BlockDispenseEvent e) {
      // Werfer mit Honigwabe würden Kupfertüren wachsen und damit zu Trägerblöcken der Code-Türen machen.
      Block b = e.getBlock();
      if (e.getItem().getType() == Material.HONEYCOMB && Worlds.active(b)) {
         BlockData var3 = b.getBlockData();
         if (var3 instanceof Directional) {
            Directional d = (Directional)var3;
            if (b.getRelative(d.getFacing()).getType().name().endsWith("COPPER_DOOR")) {
               e.setCancelled(true);
            }
         }
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onPlace(BlockPlaceEvent e) {
      if (Content.DOOR_BY_CARRIER.containsKey(e.getBlockPlaced().getType()) && Items.id(e.getItemInHand()) == null && Worlds.active(e.getBlockPlaced())) {
         e.setCancelled(true);
         e.getPlayer().sendActionBar(Component.text("Gewachste Kupfertüren sind in der TechCore-Welt den Code-Türen vorbehalten.", NamedTextColor.RED));
      }

   }

   @EventHandler
   public void onRedstone(BlockRedstoneEvent e) {
      if (Content.DOOR_BY_CARRIER.containsKey(e.getBlock().getType()) && Worlds.active(e.getBlock())) {
         Tile t = TileStore.get().at(Blocks.base(e.getBlock()));
         if (t instanceof Lockable) {
            Lockable l = (Lockable)t;
            if (l.lock().redstone()) {
               return;
            }
         }

         e.setNewCurrent(e.getOldCurrent());
      }
   }

   /** KiezCraft: TechCore-Blöcke, deren Nachbar oben oder unten sich gerade ändert, mit ihrem Zustand davor. */
   private final Map<Block, BlockData> guarded = new HashMap<>();
   private boolean guardClearPlanned;

   /**
    * KiezCraft: Ersatz für Papers serverweites {@code disable-noteblock-updates}, nur in TechCore-Welten.
    * Ändert sich der Block über oder unter einem Notenblock, rechnet Minecraft dessen Instrument neu aus
    * (Form-Update). Das Physik-Ereignis des geänderten Nachbarn kommt davor: dort merken wir uns den
    * TechCore-Block. Das Ereignis des TechCore-Blocks selbst kommt direkt nach seiner Änderung: dort setzen
    * wir den alten Zustand ohne Physik zurück, noch im selben Tick (Spieler bekommen nur den Endstand).
    * Zurückgesetzt wird nur ein reiner Instrumentwechsel, sonst nichts. Redstone am TechCore-Block bricht
    * der Handler wie bisher ab. Vanilla-Notenblöcke bleiben unberührt (TechCore benutzt nie Ton 0).
    */
   @EventHandler(
      priority = EventPriority.LOWEST
   )
   public void onPhysics(BlockPhysicsEvent e) {
      Block b = e.getBlock();
      if (!Worlds.active(b)) {
         return;
      }

      BlockData now = b.getBlockData();
      if (now instanceof NoteBlock note) {
         BlockData before = this.guarded.get(b);
         if (before instanceof NoteBlock old) {
            boolean sameNote = old.getNote().getId() == note.getNote().getId();
            if (sameNote && old.isPowered() == note.isPowered() && !old.getInstrument().equals(note.getInstrument())) {
               this.guarded.remove(b);
               b.setBlockData(before, false);
               e.setCancelled(true);
               return;
            }

            if (!sameNote) {
               // Ein anderer Block steht jetzt dort: nicht zurücksetzen.
               this.guarded.remove(b);
            }
         }

         if (Blocks.stateOf(b) != null) {
            e.setCancelled(true);
            return;
         }
      } else {
         this.guarded.remove(b);
      }

      this.guard(b.getRelative(BlockFace.UP));
      this.guard(b.getRelative(BlockFace.DOWN));
   }

   private void guard(Block n) {
      if (n.getType() == Material.NOTE_BLOCK) {
         BlockData d = n.getBlockData();
         if (d instanceof NoteBlock nb && nb.getNote().getId() != 0 && Blocks.stateOf(n) != null) {
            this.guarded.putIfAbsent(n, d);
            if (!this.guardClearPlanned) {
               this.guardClearPlanned = true;
               Bukkit.getScheduler().runTask(TechCorePlugin.get(), () -> {
                  this.guarded.clear();
                  this.guardClearPlanned = false;
               });
            }
         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onNote(NotePlayEvent e) {
      if (Worlds.active(e.getBlock()) && Blocks.stateOf(e.getBlock()) != null) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onPistonExtend(BlockPistonExtendEvent e) {
      if (!Worlds.active(e.getBlock())) {
         return;
      }

      for(Block b : e.getBlocks()) {
         if (Blocks.defOf(b) != null) {
            e.setCancelled(true);
            return;
         }
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onPistonRetract(BlockPistonRetractEvent e) {
      if (!Worlds.active(e.getBlock())) {
         return;
      }

      for(Block b : e.getBlocks()) {
         if (Blocks.defOf(b) != null) {
            e.setCancelled(true);
            return;
         }
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onBurn(BlockBurnEvent e) {
      if (Worlds.active(e.getBlock()) && Blocks.stateOf(e.getBlock()) != null) {
         e.setCancelled(true);
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onEntityExplode(EntityExplodeEvent e) {
      if (Worlds.active(e.getLocation())) {
         e.blockList().removeIf((b) -> Blocks.defOf(b) != null);
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onBlockExplode(BlockExplodeEvent e) {
      if (Worlds.active(e.getBlock())) {
         e.blockList().removeIf((b) -> Blocks.defOf(b) != null);
      }

   }

   @EventHandler
   public void onCraft(PrepareItemCraftEvent e) {
      Recipe r = e.getRecipe();
      if (r instanceof ShapedRecipe s) {
         if (s.getKey().getNamespace().equals("techcore")) {
            return;
         }
      }

      for(ItemStack s : e.getInventory().getMatrix()) {
         if (Items.id(s) != null) {
            e.getInventory().setResult((ItemStack)null);
            return;
         }
      }

   }
}
