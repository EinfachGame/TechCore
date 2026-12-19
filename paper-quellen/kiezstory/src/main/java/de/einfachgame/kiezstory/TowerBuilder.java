package de.einfachgame.kiezstory;

import java.util.Random;
import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;

final class TowerBuilder {
   static final int SIZE = 13;
   private final World w;
   private final House h;
   private final Random r;
   private final boolean old;
   private final boolean decor;
   private final int floors;
   private final Style s;
   private final BlockFace front;
   private final int[] colors;

   private TowerBuilder(World w, House h, Random r, int floors, boolean decor) {
      this.w = w;
      this.h = h;
      this.r = r;
      this.old = !h.neubau;
      this.decor = decor;
      this.floors = floors;
      this.front = h.north ? BlockFace.NORTH : BlockFace.SOUTH;
      int v = Math.floorMod(Math.floorDiv(h.x, 20) * 7 + Math.floorDiv(h.z, 20) * 3 + floors, 4);
      Material var10000;
      switch (v) {
         case 0 -> var10000 = Material.CYAN_STAINED_GLASS_PANE;
         case 1 -> var10000 = Material.LIGHT_BLUE_STAINED_GLASS_PANE;
         case 2 -> var10000 = Material.PURPLE_STAINED_GLASS_PANE;
         default -> var10000 = Material.BLACK_STAINED_GLASS_PANE;
      }

      Material glass = var10000;
      if (this.old) {
         glass = v % 2 == 0 ? Material.GRAY_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE;
      }

      Style var10001;
      switch (v) {
         case 0 -> var10001 = new Style(Material.POLISHED_BLACKSTONE, Material.GRAY_CONCRETE, this.old ? Material.CRACKED_DEEPSLATE_BRICKS : Material.DEEPSLATE_BRICKS, (BlockData)null, glass);
         case 1 -> var10001 = new Style(Material.BLACK_CONCRETE, Material.LIGHT_GRAY_CONCRETE, this.old ? Material.CYAN_TERRACOTTA : Material.LIGHT_GRAY_CONCRETE, (BlockData)null, glass);
         case 2 -> var10001 = new Style(Material.POLISHED_DEEPSLATE, Material.BLACK_CONCRETE, this.old ? Material.GRAY_TERRACOTTA : Material.GRAY_CONCRETE, (BlockData)null, glass);
         default -> var10001 = new Style(Material.POLISHED_BASALT, Material.SMOOTH_BASALT, this.old ? Material.TUFF_BRICKS : Material.POLISHED_TUFF, (BlockData)null, glass);
      }

      this.s = var10001;
      this.colors = new int[]{Math.floorMod(v + h.x / 7, 5), Math.floorMod(v + 2 + h.z / 5, 5), Math.floorMod(v + 4, 5)};
   }

   static void build(World w, House h, Random r, int floors, boolean decor) {
      (new TowerBuilder(w, h, r, floors, decor)).build();
   }

   /**
    * KiezCraft: Was ein Wohnturm auf diesem Bauplatz zerstören würde (TechCore-Blöcke, nicht leere
    * Behälter), als Text mit Position, oder null, wenn der Platz frei ist. Geprüft wird die ganze
    * Fläche, die build() räumt, bis zur höchsten möglichen Turmhöhe.
    */
   static String blocked(World w, House h) {
      for(int i = -2; i <= 14; ++i) {
         for(int j = -5; j <= 14; ++j) {
            int x = h.x + i;
            int z = h.north ? h.z + j : h.z + 13 - 1 - j;

            for(int y = 65; y <= 64 + 12 * 4 + 10; ++y) {
               Block b = w.getBlockAt(x, y, z);
               if (!b.getType().isAir()) {
                  if (TechCoreBridge.isTechCore(b)) {
                     return "TechCore-Block bei " + x + " " + y + " " + z;
                  }

                  BlockState s = b.getState(false);
                  if (s instanceof Container) {
                     Container c = (Container)s;
                     if (!c.getInventory().isEmpty()) {
                        return "Behälter mit Inhalt bei " + x + " " + y + " " + z;
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private int X(int i) {
      return this.h.x + i;
   }

   private int Z(int j) {
      return this.h.north ? this.h.z + j : this.h.z + 13 - 1 - j;
   }

   private Block at(int i, int y, int j) {
      return this.w.getBlockAt(this.X(i), y, this.Z(j));
   }

   private void put(int i, int y, int j, Material m) {
      Build.set(this.at(i, y, j), m);
   }

   private void put(int i, int y, int j, BlockData d) {
      this.at(i, y, j).setBlockData(d, false);
   }

   private void neon(int i, int y, int j, int color) {
      if (this.old && this.r.nextInt(100) < 12) {
         this.put(i, y, j, Material.BLACK_CONCRETE);
      } else {
         Build.neon(this.h.neon, this.w, this.X(i), y, this.Z(j), color);
      }
   }

   private boolean chance(int p) {
      return this.r.nextInt(100) < p;
   }

   private void build() {
      this.h.lamps.clear();
      this.h.neon.clear();
      int top = 64 + this.floors * 4;

      for(int i = -2; i <= 14; ++i) {
         for(int j = -5; j <= 14; ++j) {
            for(int y = 65; y <= top + 10; ++y) {
               Block b = this.at(i, y, j);
               if (!b.getType().isAir()) {
                  b.setType(Material.AIR, false);
               }
            }

            boolean plaza = j < 0;
            this.put(i, 64, j, (Material)(plaza ? (this.chance(15) ? Material.CRACKED_STONE_BRICKS : Material.POLISHED_ANDESITE) : Material.SMOOTH_STONE));
         }
      }

      this.shell(top);
      this.entrance();
      this.roof(top);
      this.neonDecor(top);
      if (this.old) {
         this.decay(top);
      }

      if (!this.decor) {
         this.anschluss();
      }

   }

   private void shell(int top) {
      for(int f = 0; f < this.floors; ++f) {
         int base = 64 + f * 4;

         for(int i = 0; i < 13; ++i) {
            for(int j = 0; j < 13; ++j) {
               boolean edgeI = i == 0 || i == 12;
               boolean edgeJ = j == 0 || j == 12;
               this.put(i, base + 4, j, !edgeI && !edgeJ ? Material.GRAY_CONCRETE : this.s.band);
               if (f == 0) {
                  this.put(i, 64, j, (Material)Material.POLISHED_ANDESITE);
               }

               if (edgeI || edgeJ) {
                  boolean pillar = edgeI && edgeJ || edgeI && j % 4 == 0 || edgeJ && i % 4 == 0;

                  for(int y = base + 1; y <= base + 3; ++y) {
                     if (pillar) {
                        this.put(i, y, j, Build.axis(this.s.frame, Axis.Y));
                     } else if (y <= base + 2) {
                        this.window(i, y, j, edgeI);
                     } else {
                        this.put(i, y, j, this.s.wall);
                     }
                  }
               }
            }
         }

         this.put(6, base + 4, 6, (Material)Material.REDSTONE_LAMP);
         this.h.lamps.add(new int[]{this.X(6), base + 4, this.Z(6)});

         for(int y = base + 1; y <= base + 4; ++y) {
            this.put(1, y, 11, (BlockData)Build.facing(Material.LADDER, this.front));
         }
      }

   }

   private void window(int i, int y, int j, boolean inSideWall) {
      if (this.old && this.chance(30)) {
         this.put(i, y, j, Material.AIR);
      } else {
         this.put(i, y, j, inSideWall ? Build.faces(this.s.glassMat, BlockFace.NORTH, BlockFace.SOUTH) : Build.faces(this.s.glassMat, BlockFace.EAST, BlockFace.WEST));
      }
   }

   private void entrance() {
      for(int i = 5; i <= 7; ++i) {
         for(int y = 65; y <= 67; ++y) {
            this.put(i, y, 0, (Material)Material.AIR);
         }
      }

      if (!this.old) {
         this.put(5, 65, 0, (BlockData)Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
         this.put(5, 66, 0, (BlockData)Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
         this.put(7, 65, 0, (BlockData)Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
         this.put(7, 66, 0, (BlockData)Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
      }

      for(int i = 3; i <= 9; ++i) {
         for(int j = -2; j <= -1; ++j) {
            this.put(i, 68, j, (BlockData)Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false));
         }

         this.neon(i, 68, -3, this.colors[0]);
      }

      this.put(6, 65, 4, (Material)Material.POLISHED_BLACKSTONE);
      this.put(5, 65, 4, (Material)Material.POLISHED_BLACKSTONE);
      this.put(7, 65, 4, (Material)Material.POLISHED_BLACKSTONE);

      for(int i : new int[]{2, 10}) {
         this.put(i, 65, -2, (Material)Material.POLISHED_BLACKSTONE_BRICKS);
         this.put(i, 66, -2, (Material)(this.old ? Material.DEAD_BUSH : Material.FLOWERING_AZALEA));
      }

   }

   private void roof(int top) {
      for(int i = 0; i < 13; ++i) {
         for(int j = 0; j < 13; ++j) {
            if (i == 0 || j == 0 || i == 12 || j == 12) {
               this.put(i, top + 1, j, Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false));
            }
         }
      }

      for(int[] p : new int[][]{{3, 3}, {8, 4}, {4, 9}}) {
         this.put(p[0], top + 1, p[1], Material.IRON_BLOCK);
         this.put(p[0] + 1, top + 1, p[1], Material.IRON_BLOCK);
         this.put(p[0], top + 2, p[1], Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.NORTH, false, false));
         this.put(p[0] + 1, top + 2, p[1], Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.NORTH, false, false));
      }

      int ah = 4 + this.r.nextInt(6);

      for(int y = top + 1; y <= top + ah; ++y) {
         this.put(10, y, 10, (Material)Material.IRON_BARS);
      }

      this.put(10, top + ah + 1, 10, (Material)Material.LIGHTNING_ROD);
      this.neon(10, top + ah, 9, 0);
      if (!this.old && !this.chance(50)) {
         for(int i = 2; i <= 6; ++i) {
            for(int j = 6; j <= 10; ++j) {
               this.put(i, top + 1, j, Material.MOSS_BLOCK);
            }
         }

         this.put(4, top + 2, 8, (BlockData)Build.leaves(Material.FLOWERING_AZALEA_LEAVES));
         this.put(3, top + 2, 7, (Material)Material.FLOWERING_AZALEA);
      } else {
         for(int i = 6; i <= 8; ++i) {
            for(int j = 7; j <= 9; ++j) {
               this.put(i, top + 1, j, i != 7 && j != 8 ? Material.DARK_OAK_FENCE : Material.AIR);

               for(int y = top + 2; y <= top + 4; ++y) {
                  this.put(i, y, j, Material.SPRUCE_PLANKS);
               }
            }
         }
      }

      if (!this.old) {
         this.put(2, top + 1, 2, (BlockData)Build.campfire());
         this.put(2, top + 2, 2, (BlockData)Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.NORTH, true, false));
      }

   }

   private void neonDecor(int top) {
      for(int y = 69; y <= top; ++y) {
         this.neon(-1, y, 0, this.colors[0]);
         this.neon(13, y, 0, this.colors[0]);
      }

      for(int i = 0; i < 13; ++i) {
         this.neon(i, top, -1, this.colors[1]);
         this.neon(i, top, 13, this.colors[1]);
      }

      for(int j = 0; j < 13; ++j) {
         this.neon(-1, top, j, this.colors[1]);
         this.neon(13, top, j, this.colors[1]);
      }

      int y0 = 73 + (this.floors > 8 ? 4 : 0);

      for(int i = 2; i <= 10; ++i) {
         for(int y = y0; y <= y0 + 2; ++y) {
            Block b = this.at(i, y, -1);
            if ((i + y) % 3 != 0 && y != y0 + 1) {
               b.setType(Material.BLACK_CONCRETE, false);
            } else {
               Build.neon(this.h.neon, this.w, b.getX(), b.getY(), b.getZ(), y == y0 + 1 ? this.colors[2] : this.colors[1]);
            }
         }
      }

      for(int f = 1; f < this.floors; f += 2) {
         Block side = this.at(13, 64 + f * 4 + 2, 2 + this.r.nextInt(9));
         if (side.getType().isAir()) {
            side.setBlockData(Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.EAST, true, false), false);
         }
      }

   }

   private void decay(int top) {
      int cut = top - 4 + this.r.nextInt(3);
      int corner = this.r.nextInt(2);

      for(int i = 0; i < 13; ++i) {
         for(int j = 0; j < 13; ++j) {
            boolean inCorner = corner == 0 ? i + j < 9 : i - j > 4;
            if (inCorner) {
               for(int y = cut + i % 3; y <= top + 12; ++y) {
                  Block b = this.at(i, y, j);
                  if (!b.getType().isAir()) {
                     b.setType(Material.AIR, false);
                  }
               }
            }
         }
      }

      for(int k = 0; k < this.floors * 2; ++k) {
         int y = 65 + this.r.nextInt(this.floors * 4);
         Block b = this.at(1 + this.r.nextInt(11), y, 1 + this.r.nextInt(11));
         if (b.getType().isAir()) {
            b.setType(this.chance(50) ? Material.COBWEB : Material.MOSS_CARPET, false);
         }
      }

      for(int k = 0; k < 14; ++k) {
         int i = this.r.nextBoolean() ? -1 : 13;
         int j = 1 + this.r.nextInt(11);
         BlockFace face = i < 0 ? BlockFace.EAST : BlockFace.WEST;
         int start = 65 + this.r.nextInt(10);

         for(int y = start + 6; y >= start; --y) {
            Block b = this.at(i, y, j);
            if (b.getType().isAir()) {
               b.setBlockData(Build.faces(Material.VINE, face), false);
            }
         }
      }

      for(int f = 1; f < this.floors - 1; ++f) {
         int y = 64 + f * 4;

         for(int j = 3; j <= 8; ++j) {
            this.put(13, y, j, (BlockData)Build.slab(Material.POLISHED_DEEPSLATE_SLAB, true));
            this.put(14, y + 1, j, (BlockData)Build.faces(Material.IRON_BARS, BlockFace.NORTH, BlockFace.SOUTH));
         }

         for(int y2 = y + 1; y2 <= y + 4; ++y2) {
            this.put(13, y2, 8, (BlockData)Build.facing(Material.LADDER, BlockFace.EAST));
         }
      }

      for(int k = 0; k < 6; ++k) {
         int i = this.r.nextInt(13);
         int j = -1 - this.r.nextInt(3);
         if (i != 10 && this.at(i, 65, j).getType() == Material.AIR) {
            this.put(i, 65, j, (Material)(this.chance(50) ? Material.COBBLED_DEEPSLATE_SLAB : Material.GRAVEL));
         }
      }

   }

   private void anschluss() {
      Block a = this.at(10, 65, -1);
      this.h.ax = a.getX();
      this.h.ay = a.getY();
      this.h.az = a.getZ();
      Build.set(a.getRelative(BlockFace.DOWN), Material.POLISHED_BLACKSTONE_BRICKS);
      Build.set(a.getRelative(this.front), Material.AIR);
      Build.set(a.getRelative(BlockFace.UP), Material.AIR);
      TechCoreBridge.placeCable(a);
      Build.set(this.at(10, 65, 0), Material.WAXED_CHISELED_COPPER);
      Build.wallSign(this.at(10, 66, -1), this.front, "Hausanschluss", "Kabel hier", "anlegen", this.h.neubau ? "(Neubau)" : "");
      Build.set(this.at(11, 65, -1), Material.AIR);
      Build.set(this.at(9, 65, -1), Material.AIR);
   }

   private static record Style(Material frame, Material band, Material wall, BlockData glass, Material glassMat) {
   }
}
