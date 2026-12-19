package de.einfachgame.kiezstory;

import java.util.List;
import java.util.Random;
import net.kyori.adventure.text.Component;
import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Campfire;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.Sign;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.block.data.type.Bed.Part;
import org.bukkit.block.data.type.Slab.Type;
import org.bukkit.block.sign.Side;

final class Build {
   static final int G = 64;
   static final Material CHAIN = mat("iron_chain", "chain");
   static final Material[] NEON_ON;
   static final Material[] NEON_OFF;
   static final int PINK = 0;
   static final int GREEN = 1;
   static final int YELLOW = 2;
   static final int CYAN = 3;
   static final int ORANGE = 4;

   private Build() {
   }

   static void neon(List<int[]> list, World w, int x, int y, int z, int color) {
      set(w, x, y, z, NEON_OFF[color]);
      list.add(new int[]{x, y, z, color});
   }

   static void neonSwitch(World w, int[] p, boolean on) {
      Block b = w.getBlockAt(p[0], p[1], p[2]);
      Material want = on ? NEON_ON[p[3]] : NEON_OFF[p[3]];
      Material other = on ? NEON_OFF[p[3]] : NEON_ON[p[3]];
      if (b.getType() == other) {
         b.setType(want, false);
      }

   }

   static Material mat(String... names) {
      for(String n : names) {
         Material m = Material.matchMaterial(n);
         if (m != null) {
            return m;
         }
      }

      return Material.IRON_BARS;
   }

   static void set(World w, int x, int y, int z, Material m) {
      set(w.getBlockAt(x, y, z), m);
   }

   static void set(Block b, Material m) {
      if (b.getType() != m) {
         b.setType(m, false);
      }

   }

   static void data(World w, int x, int y, int z, BlockData d) {
      w.getBlockAt(x, y, z).setBlockData(d, false);
   }

   static BlockData stairs(Material m, BlockFace facing, boolean top) {
      Stairs s = (Stairs)m.createBlockData();
      s.setFacing(facing);
      s.setHalf(top ? Half.TOP : Half.BOTTOM);
      return s;
   }

   static BlockData slab(Material m, boolean top) {
      Slab s = (Slab)m.createBlockData();
      s.setType(top ? Type.TOP : Type.BOTTOM);
      return s;
   }

   static BlockData faces(Material m, BlockFace... faces) {
      BlockData d = m.createBlockData();
      if (d instanceof MultipleFacing mf) {
         for(BlockFace f : faces) {
            if (mf.getAllowedFaces().contains(f)) {
               mf.setFace(f, true);
            }
         }
      }

      return d;
   }

   static BlockData facing(Material m, BlockFace f) {
      BlockData d = m.createBlockData();
      if (d instanceof Directional dir) {
         if (dir.getFaces().contains(f)) {
            dir.setFacing(f);
         }
      }

      return d;
   }

   static BlockData axis(Material m, Axis a) {
      BlockData d = m.createBlockData();
      if (d instanceof Orientable o) {
         if (o.getAxes().contains(a)) {
            o.setAxis(a);
         }
      }

      return d;
   }

   static BlockData leaves(Material m) {
      BlockData d = m.createBlockData();
      if (d instanceof Leaves l) {
         l.setPersistent(true);
      }

      return d;
   }

   static BlockData trapdoor(Material m, BlockFace f, boolean open, boolean top) {
      TrapDoor t = (TrapDoor)m.createBlockData();
      t.setFacing(f);
      t.setOpen(open);
      t.setHalf(top ? Half.TOP : Half.BOTTOM);
      return t;
   }

   static BlockData campfire() {
      Campfire c = (Campfire)Material.CAMPFIRE.createBlockData();
      c.setLit(true);
      c.setSignalFire(true);
      return c;
   }

   static void door(World w, int x, int y, int z, Material m, BlockFace f, boolean open) {
      Door low = (Door)m.createBlockData();
      low.setFacing(f);
      low.setOpen(open);
      low.setHalf(Half.BOTTOM);
      Door up = (Door)m.createBlockData();
      up.setFacing(f);
      up.setOpen(open);
      up.setHalf(Half.TOP);
      data(w, x, y, z, low);
      data(w, x, y + 1, z, up);
   }

   static void bed(World w, int x, int y, int z, Material m, BlockFace f) {
      Bed foot = (Bed)m.createBlockData();
      foot.setFacing(f);
      foot.setPart(Part.FOOT);
      Bed head = (Bed)m.createBlockData();
      head.setFacing(f);
      head.setPart(Part.HEAD);
      data(w, x, y, z, foot);
      data(w, x + f.getModX(), y, z + f.getModZ(), head);
   }

   static void wallSign(Block b, BlockFace facing, String... lines) {
      BlockData data = Material.OAK_WALL_SIGN.createBlockData();
      ((WallSign)data).setFacing(facing);
      b.setBlockData(data, false);
      write(b, lines);
   }

   static void standingSign(Block b, BlockFace facing, String... lines) {
      BlockData data = Material.OAK_SIGN.createBlockData();
      ((Sign)data).setRotation(facing);
      b.setBlockData(data, false);
      write(b, lines);
   }

   private static void write(Block b, String... lines) {
      BlockState var3 = b.getState();
      if (var3 instanceof org.bukkit.block.Sign sign) {
         for(int var4 = 0; var4 < Math.min(4, lines.length); ++var4) {
            sign.getSide(Side.FRONT).line(var4, Component.text(lines[var4]));
         }

         sign.setWaxed(true);
         sign.update(true, false);
      }
   }

   static void tree(World w, int x, int z, Random r, boolean dead) {
      int h = 4 + r.nextInt(3);
      Material log = dead ? Material.STRIPPED_OAK_LOG : (r.nextInt(3) == 0 ? Material.BIRCH_LOG : Material.OAK_LOG);
      Material leaf = log == Material.BIRCH_LOG ? Material.BIRCH_LEAVES : Material.OAK_LEAVES;

      for(int y = 65; y <= 64 + h; ++y) {
         set(w, x, y, z, log);
      }

      if (dead) {
         BlockFace f = (new BlockFace[]{BlockFace.EAST, BlockFace.WEST, BlockFace.NORTH, BlockFace.SOUTH})[r.nextInt(4)];
         data(w, x + f.getModX(), 64 + h - 1, z + f.getModZ(), axis(Material.STRIPPED_OAK_LOG, f.getModX() != 0 ? Axis.X : Axis.Z));
      } else {
         BlockData leaves = leaves(leaf);

         for(int dy = -2; dy <= 1; ++dy) {
            int rad = dy >= 0 ? 1 : 2;

            for(int dx = -rad; dx <= rad; ++dx) {
               for(int dz = -rad; dz <= rad; ++dz) {
                  if ((dx != 0 || dz != 0 || dy >= 1) && (Math.abs(dx) != rad || Math.abs(dz) != rad || r.nextInt(3) <= 0)) {
                     Block b = w.getBlockAt(x + dx, 64 + h + dy, z + dz);
                     if (b.getType() == Material.AIR) {
                        b.setBlockData(leaves, false);
                     }
                  }
               }
            }
         }

      }
   }

   static void bush(World w, int x, int z, Random r) {
      BlockData leaves = leaves(r.nextBoolean() ? Material.OAK_LEAVES : Material.AZALEA_LEAVES);
      data(w, x, 65, z, leaves);
      if (r.nextBoolean()) {
         data(w, x + 1, 65, z, leaves);
      }

      if (r.nextInt(3) == 0) {
         data(w, x, 66, z, leaves);
      }

   }

   static void car(World w, int x, int z, boolean alongX, Material paint, Random r) {
      int dx = alongX ? 1 : 0;
      int dz = alongX ? 0 : 1;
      int sx = alongX ? 0 : 1;
      int sz = alongX ? 1 : 0;

      for(int l = 0; l < 4; ++l) {
         for(int s = 0; s < 2; ++s) {
            int bx = x + dx * l + sx * s;
            int bz = z + dz * l + sz * s;
            boolean wheel = l == 0 || l == 3;
            data(w, bx, 65, bz, wheel ? Material.POLISHED_BLACKSTONE.createBlockData() : paint.createBlockData());
            if (wheel) {
               data(w, bx, 65, bz, slab(Material.POLISHED_BLACKSTONE_SLAB, false));
               data(w, bx, 66, bz, slab(slabOf(paint), false));
            } else {
               BlockFace side = alongX ? (s == 0 ? BlockFace.NORTH : BlockFace.SOUTH) : (s == 0 ? BlockFace.WEST : BlockFace.EAST);
               BlockData glass = r.nextInt(4) == 0 ? Material.AIR.createBlockData() : faces(Material.GRAY_STAINED_GLASS_PANE, alongX ? BlockFace.EAST : BlockFace.NORTH, alongX ? BlockFace.WEST : BlockFace.SOUTH);
               data(w, bx, 66, bz, glass);
               data(w, bx, 67, bz, slab(slabOf(paint), false));
               if (side == BlockFace.NORTH && r.nextInt(5) == 0) {
                  set(w, bx, 67, bz, Material.AIR);
               }
            }
         }
      }

   }

   private static Material slabOf(Material paint) {
      Material var10000;
      switch (paint) {
         case RED_TERRACOTTA:
         case RED_CONCRETE:
            var10000 = Material.RED_NETHER_BRICK_SLAB;
            break;
         case BLUE_TERRACOTTA:
         case LIGHT_BLUE_TERRACOTTA:
            var10000 = Material.WARPED_SLAB;
            break;
         case WHITE_TERRACOTTA:
         case WHITE_CONCRETE:
            var10000 = Material.SMOOTH_QUARTZ_SLAB;
            break;
         case YELLOW_TERRACOTTA:
            var10000 = Material.SMOOTH_SANDSTONE_SLAB;
            break;
         default:
            var10000 = Material.MUD_BRICK_SLAB;
      }

      return var10000;
   }

   static {
      NEON_ON = new Material[]{Material.PEARLESCENT_FROGLIGHT, Material.VERDANT_FROGLIGHT, Material.OCHRE_FROGLIGHT, Material.SEA_LANTERN, Material.SHROOMLIGHT};
      NEON_OFF = new Material[]{Material.MAGENTA_TERRACOTTA, Material.GREEN_TERRACOTTA, Material.YELLOW_TERRACOTTA, Material.CYAN_TERRACOTTA, Material.ORANGE_TERRACOTTA};
   }
}
