package de.einfachgame.techcoreplugin.security;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;

public class DoorTile extends Tile implements Lockable {
   private static final int OPEN_TICKS = 100;
   private final Lock lock = new Lock();
   private int closeIn;

   public DoorTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Lock lock() {
      return this.lock;
   }

   public String lockTitle() {
      return this.def.name();
   }

   public boolean usesRedstone() {
      return true;
   }

   public Tile.Role role() {
      return Tile.Role.STORAGE;
   }

   public int capacity() {
      return 0;
   }

   public boolean managedGui() {
      return false;
   }

   public List<Component> status() {
      return List.of();
   }

   public void open(Player player) {
      if (this.isOpen()) {
         this.setOpen(false, true);
      } else {
         Keypad.use(player, this, this);
      }
   }

   public void onUnlocked(Player player) {
      this.setOpen(true, true);
   }

   public void tick(long time) {
      if (this.closeIn > 0 && --this.closeIn == 0) {
         this.setOpen(false, true);
      }

   }

   public boolean isOpen() {
      BlockData var2 = this.block().getBlockData();
      boolean var10000;
      if (var2 instanceof Door d) {
         if (d.isOpen()) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   public void setOpen(boolean open, boolean neighbours) {
      Block lower = this.block();
      BlockData var5 = lower.getBlockData();
      if (var5 instanceof Door d) {
         if (d.isOpen() != open) {
            for(Block half : new Block[]{lower, lower.getRelative(BlockFace.UP)}) {
               BlockData var10 = half.getBlockData();
               if (var10 instanceof Door) {
                  Door h = (Door)var10;
                  h.setOpen(open);
                  half.setBlockData(h, false);
               }
            }

            this.closeIn = open ? 100 : 0;
            this.world.playSound(this.center(), open ? Sound.BLOCK_IRON_DOOR_OPEN : Sound.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.0F, 1.0F);
            if (neighbours && this.def.id().startsWith("factory")) {
               BlockFace facing = d.getFacing();

               for(BlockFace side : new BlockFace[]{rotate(facing), rotate(facing).getOppositeFace()}) {
                  Block n = lower;

                  for(int i = 0; i < 2; ++i) {
                     n = n.getRelative(side);
                     if (Blocks.defOf(n) != this.def) {
                        break;
                     }

                     BlockData var13 = n.getBlockData();
                     if (!(var13 instanceof Door)) {
                        break;
                     }

                     Door nd = (Door)var13;
                     if (nd.getHalf() != Half.BOTTOM) {
                        break;
                     }

                     Tile var14 = TileStore.get().at(n);
                     if (var14 instanceof DoorTile) {
                        DoorTile other = (DoorTile)var14;
                        other.setOpen(open, false);
                     }
                  }
               }
            }

            return;
         }
      }

      this.closeIn = open ? 100 : 0;
   }

   private static BlockFace rotate(BlockFace f) {
      BlockFace var10000;
      switch (f) {
         case NORTH -> var10000 = BlockFace.EAST;
         case EAST -> var10000 = BlockFace.SOUTH;
         case SOUTH -> var10000 = BlockFace.WEST;
         default -> var10000 = BlockFace.NORTH;
      }

      return var10000;
   }

   public void save(PersistentDataContainer c) {
      this.lock.save(c);
   }

   public void load(PersistentDataContainer c) {
      this.lock.load(c);
   }
}
