package de.einfachgame.kiezstory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;
import org.bukkit.Axis;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public final class TownBuilder {
   static final int AV = 112;
   static final int AV_END = 124;

   private TownBuilder() {
   }

   public static List<House> oldHouses(int plot) {
      int ox = Plots.originX(plot);
      int oz = Plots.originZ(plot);
      List<House> list = new ArrayList();

      for(int z : new int[]{136, 172}) {
         for(int x : new int[]{8, 46, 84}) {
            list.add(new House(ox + x, oz + z, true, false));
         }
      }

      return list;
   }

   public static List<House> lots(int plot) {
      int ox = Plots.originX(plot);
      int oz = Plots.originZ(plot);
      List<House> list = new ArrayList();

      for(int x : new int[]{8, 46, 84}) {
         list.add(new House(ox + x, oz + 208, true, true));
      }

      for(int x : new int[]{134, 162}) {
         list.add(new House(ox + x, oz + 196, true, true));
      }

      return list;
   }

   public static List<int[]> freeZones(int plot) {
      int ox = Plots.originX(plot);
      int oz = Plots.originZ(plot);
      return List.of(new int[]{ox + 134, oz + 134, ox + 177, oz + 177}, new int[]{ox + 186, oz + 134, ox + 229, oz + 177});
   }

   public static Location spawn(World w, int plot) {
      return new Location(w, (double)Plots.originX(plot) + (double)172.5F, (double)65.0F, (double)Plots.originZ(plot) + (double)64.5F, 180.0F, 0.0F);
   }

   public static Location ottoSpot(World w, int plot) {
      return new Location(w, (double)Plots.originX(plot) + (double)172.5F, (double)65.0F, (double)Plots.originZ(plot) + (double)60.5F, 0.0F, 0.0F);
   }

   public static Location traderSpot(World w, int plot) {
      return new Location(w, (double)Plots.originX(plot) + (double)146.5F, (double)65.0F, (double)Plots.originZ(plot) + (double)95.5F, 0.0F, 0.0F);
   }

   public static List<Block> streetLamps(World w, int plot) {
      int ox = Plots.originX(plot);
      int oz = Plots.originZ(plot);
      List<Block> list = new ArrayList();

      for(int k = 8; k < 240; k += 16) {
         if (k <= 100 || k >= 136) {
            list.add(w.getBlockAt(ox + k, 70, oz + 109));
            list.add(w.getBlockAt(ox + k, 70, oz + 127));
            list.add(w.getBlockAt(ox + 109, 70, oz + k));
            list.add(w.getBlockAt(ox + 127, 70, oz + k));
         }
      }

      return list;
   }

   public static void buildTown(final Plugin plugin, World w, int plot, PlayerData d, Runnable done) {
      int ox = Plots.originX(plot);
      int oz = Plots.originZ(plot);
      Random r = new Random((long)plot * 7919L + 13L);
      List<int[]> neon = new ArrayList();
      List<House> houses = new ArrayList();
      final List<Runnable> steps = new ArrayList();

      for(int row = 0; row < 240; row += 8) {
         final int reihe = row;
         steps.add((Runnable)() -> ground(w, ox, oz, reihe, Math.min(240, reihe + 8), r));
      }

      steps.add((Runnable)() -> cityWall(w, ox, oz, neon));
      steps.add((Runnable)() -> avenues(w, ox, oz, r, neon));
      steps.add((Runnable)() -> alleys(w, ox, oz, r));

      for(House h : oldHouses(plot)) {
         steps.add((Runnable)() -> {
            TowerBuilder.build(w, h, r, 6 + r.nextInt(4), false);
            houses.add(h);
         });
      }

      for(House h : lots(plot)) {
         steps.add((Runnable)() -> buildLot(w, h, r));
      }

      steps.add((Runnable)() -> freeZone(w, (int[])freeZones(plot).get(0), r, neon, false));
      steps.add((Runnable)() -> freeZone(w, (int[])freeZones(plot).get(1), r, neon, true));

      for(int part = 0; part < 4; ++part) {
         final int teil = part;
         steps.add((Runnable)() -> headquarters(w, ox, oz, r, neon, teil));
      }

      steps.add((Runnable)() -> plaza(w, ox, oz, r, neon));
      steps.add((Runnable)() -> market(w, ox, oz, neon));

      for(int[] t : new int[][]{{200, 10, 13}, {218, 44, 10}, {136, 12, 11}, {218, 80, 8}}) {
         steps.add((Runnable)() -> {
            House deco = new House(ox + t[0], oz + t[1], false, true);
            TowerBuilder.build(w, deco, r, t[2], true);
            neon.addAll(deco.neon);
            billboard(w, deco.x - 1, 72 + r.nextInt(10), deco.z + 3, BlockFace.WEST, r, neon);
         });
      }

      steps.add((Runnable)() -> factoryHall(w, ox, oz, r, neon));
      steps.add((Runnable)() -> factoryYard(w, ox, oz, r));
      steps.add((Runnable)() -> gasStation(w, ox + 186, oz + 186, r, neon));
      steps.add((Runnable)() -> monorail(w, ox, oz, r, neon));
      steps.add((Runnable)() -> streetFurniture(w, ox, oz, plot, r, neon));
      steps.add((Runnable)() -> {
         d.houses.clear();
         d.houses.addAll(houses);
         d.cityNeon = neon;
      });
      steps.add(done);
      (new BukkitRunnable() {
         int i = 0;

         public void run() {
            if (this.i >= steps.size()) {
               this.cancel();
            } else {
               try {
                  ((Runnable)steps.get(this.i++)).run();
               } catch (Exception e) {
                  Logger var10000 = plugin.getLogger();
                  int var10001 = this.i;
                  var10000.warning("Fehler beim Bauen der Stadt (Schritt " + var10001 + "): " + String.valueOf(e));
                  e.printStackTrace();
               }

            }
         }
      }).runTaskTimer(plugin, 1L, 1L);
   }

   public static void buildHouse(World w, House h, Random r) {
      TowerBuilder.build(w, h, r, 10 + r.nextInt(3), false);
   }

   private static void ground(World w, int ox, int oz, int fromZ, int toZ, Random r) {
      for(int x = 0; x < 240; ++x) {
         for(int z = fromZ; z < toZ; ++z) {
            for(int y = 65; y <= 68; ++y) {
               Block b = w.getBlockAt(ox + x, y, oz + z);
               if (!b.getType().isAir()) {
                  b.setType(Material.AIR, false);
               }
            }

            int roll = r.nextInt(100);
            Material m = roll < 55 ? Material.STONE_BRICKS : (roll < 75 ? Material.POLISHED_ANDESITE : (roll < 85 ? Material.CRACKED_STONE_BRICKS : (roll < 93 ? Material.ANDESITE : Material.COBBLESTONE)));
            Build.set(w, ox + x, 64, oz + z, m);
            if (roll == 99) {
               Build.set(w, ox + x, 65, oz + z, Material.DEAD_BUSH);
               Build.set(w, ox + x, 64, oz + z, Material.COARSE_DIRT);
            } else if (roll >= 96) {
               Build.set(w, ox + x, 65, oz + z, Material.MOSS_CARPET);
            }
         }
      }

   }

   private static void cityWall(World w, int ox, int oz, List<int[]> neon) {
      for(int k = 0; k < 240; ++k) {
         if (k < 108 || k > 128) {
            for(int[] p : new int[][]{{k, 0}, {k, 239}, {0, k}, {239, k}}) {
               for(int y = 65; y <= 68; ++y) {
                  Build.set(w, ox + p[0], y, oz + p[1], k % 12 == 0 ? Material.POLISHED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS);
               }

               if (k % 4 == 0) {
                  Build.neon(neon, w, ox + p[0], 69, oz + p[1], k / 12 % 2 == 0 ? 3 : 0);
               } else {
                  w.getBlockAt(ox + p[0], 69, oz + p[1]).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false), false);
               }
            }
         }
      }

   }

   private static void avenues(World w, int ox, int oz, Random r, List<int[]> neon) {
      for(int k = 0; k < 240; ++k) {
         for(int s = 112; s <= 124; ++s) {
            road(w, ox + k, oz + s, r);
            road(w, ox + s, oz + k, r);
         }

         boolean crossing = k >= 108 && k <= 128;
         if (!crossing) {
            Build.set(w, ox + k, 64, oz + 118, Material.POLISHED_BLACKSTONE);
            Build.set(w, ox + 118, 64, oz + k, Material.POLISHED_BLACKSTONE);
            if (k % 3 == 0) {
               Build.neon(neon, w, ox + k, 64, oz + 118, 3);
               Build.neon(neon, w, ox + 118, 64, oz + k, 0);
            }

            if (k % 6 < 3) {
               Build.set(w, ox + k, 64, oz + 115, Material.WHITE_CONCRETE);
               Build.set(w, ox + k, 64, oz + 121, Material.WHITE_CONCRETE);
               Build.set(w, ox + 115, 64, oz + k, Material.WHITE_CONCRETE);
               Build.set(w, ox + 121, 64, oz + k, Material.WHITE_CONCRETE);
            }

            for(int s : new int[]{108, 109, 110, 111, 125, 126, 127, 128}) {
               boolean curb = s == 111 || s == 125;
               Material m = curb ? Material.POLISHED_BLACKSTONE_BRICKS : (r.nextInt(10) == 0 ? Material.CRACKED_DEEPSLATE_TILES : Material.DEEPSLATE_TILES);
               walk(w, ox + k, oz + s, m);
               walk(w, ox + s, oz + k, m);
            }
         }
      }

      for(int s = 112; s <= 124; ++s) {
         for(int k : new int[]{104, 105, 131, 132}) {
            if (s % 2 == 0) {
               Build.set(w, ox + k, 64, oz + s, Material.WHITE_CONCRETE);
               Build.set(w, ox + s, 64, oz + k, Material.WHITE_CONCRETE);
            }
         }
      }

      for(int k = 0; k < 16; ++k) {
         int a = r.nextInt(240);
         int b = 112 + r.nextInt(13);
         if (a <= 100 || a >= 136) {
            boolean main = r.nextBoolean();
            Build.set(w, main ? ox + a : ox + b, 64, main ? oz + b : oz + a, Material.WATER);
         }
      }

   }

   private static void road(World w, int x, int z, Random r) {
      int roll = r.nextInt(50);
      Build.set(w, x, 64, z, roll == 0 ? Material.COBBLED_DEEPSLATE : (roll == 1 ? Material.GRAY_CONCRETE : Material.BLACK_CONCRETE));
      Build.set(w, x, 65, z, Material.AIR);
      Build.set(w, x, 66, z, Material.AIR);
   }

   private static void walk(World w, int x, int z, Material m) {
      Build.set(w, x, 64, z, m);
      Build.set(w, x, 65, z, Material.AIR);
      Build.set(w, x, 66, z, Material.AIR);
   }

   private static void alleys(World w, int ox, int oz, Random r) {
      for(int x = 2; x < 107; ++x) {
         for(int z : new int[]{153, 154, 155, 189, 190, 191}) {
            Build.set(w, ox + x, 64, oz + z, r.nextInt(6) == 0 ? Material.COBBLED_DEEPSLATE : Material.POLISHED_DEEPSLATE);
         }
      }

      for(int z = 129; z < 238; ++z) {
         for(int x : new int[]{29, 30, 31, 67, 68, 69}) {
            Build.set(w, ox + x, 64, oz + z, r.nextInt(6) == 0 ? Material.COBBLED_DEEPSLATE : Material.POLISHED_DEEPSLATE);
         }
      }

      for(int k = 0; k < 10; ++k) {
         int x = ox + 4 + r.nextInt(100);
         int z = oz + 154;

         for(int y = 65; y <= 67; ++y) {
            Build.set(w, x, y, z + (k % 2 == 0 ? -1 : 1), y == 67 ? Material.LIGHTNING_ROD : Material.IRON_BARS);
         }
      }

      for(int k = 0; k < 14; ++k) {
         int x = ox + 4 + r.nextInt(100);
         int z = oz + (k % 2 == 0 ? 152 : 192);
         Block b = w.getBlockAt(x, 65, z);
         if (b.getType().isAir()) {
            b.setType(r.nextBoolean() ? Material.BARREL : Material.COMPOSTER, false);
         }
      }

   }

   private static void buildLot(World w, House h, Random r) {
      int s = 13;

      for(int i = -1; i <= s; ++i) {
         for(int j = -1; j <= s; ++j) {
            boolean edge = i == -1 || j == -1 || i == s || j == s;
            Build.set(w, h.x + i, 64, h.z + j, edge ? ((i + j) % 2 == 0 ? Material.YELLOW_CONCRETE : Material.BLACK_CONCRETE) : (r.nextInt(3) == 0 ? Material.GRAVEL : Material.SMOOTH_STONE));
         }
      }

      for(int[] c : new int[][]{{0, 0}, {s - 1, 0}, {0, s - 1}, {s - 1, s - 1}}) {
         for(int y = 65; y <= 69; ++y) {
            Build.set(w, h.x + c[0], y, h.z + c[1], Material.SCAFFOLDING);
         }
      }

      Build.set(w, h.x + 3, 65, h.z + 4, Material.IRON_BLOCK);
      Build.set(w, h.x + 4, 65, h.z + 4, Material.IRON_BLOCK);
      Build.set(w, h.x + 3, 66, h.z + 4, Material.IRON_BLOCK);
      Build.set(w, h.x + 8, 65, h.z + 7, Material.BARREL);
      Build.standingSign(w.getBlockAt(h.x + 6, 65, h.z - 2), BlockFace.NORTH, "Bauplatz", "Neuer Wohnturm", "beim Händler", "kaufen");
   }

   private static void freeZone(World w, int[] zone, Random r, List<int[]> neon, boolean crane) {
      int x1 = zone[0];
      int z1 = zone[1];
      int x2 = zone[2];
      int z2 = zone[3];

      for(int x = x1; x <= x2; ++x) {
         for(int z = z1; z <= z2; ++z) {
            boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
            Build.set(w, x, 64, z, edge ? ((x + z) / 2 % 2 == 0 ? Material.YELLOW_CONCRETE : Material.BLACK_CONCRETE) : Material.SMOOTH_STONE);
            Build.set(w, x, 65, z, Material.AIR);
         }
      }

      for(int[] c : new int[][]{{x1, z1}, {x2, z1}, {x1, z2}, {x2, z2}}) {
         for(int y = 65; y <= 71; ++y) {
            Build.set(w, c[0], y, c[1], Material.POLISHED_BLACKSTONE_WALL);
         }

         Build.neon(neon, w, c[0], 72, c[1], 3);
      }

      Build.standingSign(w.getBlockAt(x1 + 4, 65, z1 - 1), BlockFace.NORTH, "Freie Baufläche", "Hier darfst du", "selbst bauen!", "Hausanschluss: Händler");
      Build.standingSign(w.getBlockAt(x1 - 1, 65, z1 + 4), BlockFace.WEST, "Freie Baufläche", "Hier darfst du", "selbst bauen!", "Hausanschluss: Händler");

      for(int k = 0; k < 3; ++k) {
         int x = x1 + 3 + k * 2;
         int z = z2 - 3;
         Build.set(w, x, 65, z, k == 0 ? Material.IRON_BLOCK : (k == 1 ? Material.BLACK_CONCRETE : Material.GLASS));
      }

      if (crane) {
         int cx = x2 - 4;
         int cz = z2 - 4;

         for(int y = 65; y <= 92; ++y) {
            for(int dx = 0; dx < 2; ++dx) {
               for(int dz = 0; dz < 2; ++dz) {
                  Build.set(w, cx + dx, y, cz + dz, y % 4 == 0 ? Material.YELLOW_CONCRETE : Material.YELLOW_STAINED_GLASS);
               }
            }
         }

         for(int x = cx - 22; x <= cx + 6; ++x) {
            Build.set(w, x, 93, cz, Material.YELLOW_CONCRETE);
            if (x % 3 == 0) {
               Build.set(w, x, 94, cz, Material.YELLOW_STAINED_GLASS);
            }
         }

         for(int x = cx + 3; x <= cx + 6; ++x) {
            Build.set(w, x, 92, cz, Material.IRON_BLOCK);
         }

         for(int y = 82; y <= 92; ++y) {
            w.getBlockAt(cx - 16, y, cz).setBlockData(Build.axis(Build.CHAIN, Axis.Y), false);
         }

         Build.set(w, cx - 16, 81, cz, Material.IRON_BLOCK);
         Build.neon(neon, w, cx - 22, 93, cz, 4);
         Build.neon(neon, w, cx, 94, cz, 4);
      }

   }

   private static void headquarters(World w, int ox, int oz, Random r, List<int[]> neon, int part) {
      int x0 = ox + 160;
      int z0 = oz + 30;
      int x1 = ox + 184;
      int z1 = oz + 54;
      int floors = 15;
      int fromFloor = part * 4;
      int toFloor = Math.min(floors, fromFloor + 4);

      for(int f = fromFloor; f < toFloor; ++f) {
         int base = 64 + f * 4;

         for(int x = x0; x <= x1; ++x) {
            for(int z = z0; z <= z1; ++z) {
               boolean edgeX = x == x0 || x == x1;
               boolean edgeZ = z == z0 || z == z1;
               Build.set(w, x, base + 4, z, !edgeX && !edgeZ ? Material.LIGHT_GRAY_CONCRETE : Material.BLACK_CONCRETE);
               if (f == 0) {
                  Build.set(w, x, 64, z, Material.POLISHED_DIORITE);
               }

               if (!edgeX && !edgeZ) {
                  for(int y = base + 1; y <= base + 3; ++y) {
                     Build.set(w, x, y, z, Material.AIR);
                  }
               } else {
                  boolean pillar = edgeX && edgeZ || edgeX && (z - z0) % 6 == 0 || edgeZ && (x - x0) % 6 == 0;

                  for(int y = base + 1; y <= base + 3; ++y) {
                     if (pillar) {
                        Build.set(w, x, y, z, Material.POLISHED_BLACKSTONE);
                     } else {
                        w.getBlockAt(x, y, z).setBlockData(edgeX ? Build.faces(Material.CYAN_STAINED_GLASS_PANE, BlockFace.NORTH, BlockFace.SOUTH) : Build.faces(Material.CYAN_STAINED_GLASS_PANE, BlockFace.EAST, BlockFace.WEST), false);
                     }
                  }
               }
            }
         }

         for(int y = base + 1; y <= base + 4; ++y) {
            w.getBlockAt(x1 - 1, y, z0 + 1).setBlockData(Build.facing(Material.LADDER, BlockFace.SOUTH), false);
         }
      }

      if (part == 0) {
         for(int x = ox + 170; x <= ox + 174; ++x) {
            for(int y = 65; y <= 67; ++y) {
               Build.set(w, x, y, z1, Material.AIR);
            }

            w.getBlockAt(x, 68, z1 + 1).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, true), false);
            w.getBlockAt(x, 68, z1 + 2).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, true), false);
            Build.neon(neon, w, x, 68, z1 + 3, 3);
         }

         for(int x = ox + 168; x <= ox + 176; ++x) {
            Build.set(w, x, 65, oz + 40, Material.POLISHED_BLACKSTONE);
         }

         Build.set(w, ox + 172, 66, oz + 40, Material.LECTERN);
         Build.set(w, ox + 165, 67, oz + 45, Material.LANTERN);
         Build.set(w, ox + 179, 67, oz + 45, Material.LANTERN);
         Build.wallSign(w.getBlockAt(ox + 172, 69, z1 + 1), BlockFace.SOUTH, "KIEZ-WERKE", "Energie fuer", "Neo-Kiez", "seit 2062");
      }

      if (part == 3) {
         int top = 64 + floors * 4;

         for(int y = 69; y <= top; ++y) {
            for(int[] c : new int[][]{{x0 - 1, z0}, {x1 + 1, z0}, {x0 - 1, z1}, {x1 + 1, z1}}) {
               Build.neon(neon, w, c[0], y, c[1], 3);
            }
         }

         for(int x = x0 + 2; x <= x1 - 2; ++x) {
            Build.neon(neon, w, x, top - 6, z1 + 1, 0);
            Build.neon(neon, w, x, top - 2, z1 + 1, 0);
         }

         for(int y = top - 5; y <= top - 3; ++y) {
            for(int x = x0 + 2; x <= x1 - 2; ++x) {
               Build.set(w, x, y, z1 + 1, (x - x0) % 4 == 0 ? Material.BLACK_CONCRETE : Material.GRAY_CONCRETE);
            }

            Build.neon(neon, w, x0 + 2, y, z1 + 1, 0);
            Build.neon(neon, w, x1 - 2, y, z1 + 1, 0);
         }

         for(int x = x0 + 6; x <= x0 + 14; ++x) {
            for(int z = z0 + 8; z <= z0 + 16; ++z) {
               double d = Math.hypot((double)(x - (x0 + 10)), (double)(z - (z0 + 12)));
               Build.set(w, x, top + 1, z, d < 4.6 && d > 3.4 ? Material.YELLOW_CONCRETE : Material.GRAY_CONCRETE);
            }
         }

         for(int[] a : new int[][]{{x1 - 3, z0 + 3, 14}, {x1 - 6, z0 + 3, 9}, {x1 - 3, z1 - 3, 11}}) {
            for(int y = top + 1; y <= top + a[2]; ++y) {
               Build.set(w, a[0], y, a[1], Material.IRON_BARS);
            }

            Build.set(w, a[0], top + a[2] + 1, a[1], Material.LIGHTNING_ROD);
            Build.neon(neon, w, a[0], top + a[2], a[1] + 1, 0);
         }

         for(int x = x0; x <= x1; ++x) {
            for(int z : new int[]{z0, z1}) {
               w.getBlockAt(x, top + 1, z).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false), false);
            }
         }

         for(int x = x1 + 3; x <= x1 + 7; ++x) {
            for(int z = z1 - 6; z <= z1 - 2; ++z) {
               for(int y = 65; y <= 67; ++y) {
                  Build.set(w, x, y, z, Material.GRAY_CONCRETE);
               }

               Build.set(w, x, 68, z, Material.IRON_BLOCK);
            }
         }

         Build.wallSign(w.getBlockAt(x1 + 5, 66, z1 - 1), BlockFace.SOUTH, "Vorsicht", "Hochspannung", "(abgeschaltet)", "");
      }

   }

   private static void plaza(World w, int ox, int oz, Random r, List<int[]> neon) {
      for(int x = ox + 134; x <= ox + 236; ++x) {
         for(int z = oz + 58; z <= oz + 105; ++z) {
            if (w.getBlockAt(x, 65, z).getType().isAir()) {
               Build.set(w, x, 64, z, (x + z) % 2 == 0 ? Material.POLISHED_DIORITE : Material.POLISHED_ANDESITE);
            }
         }
      }

      int cx = ox + 190;
      int cz = oz + 80;

      for(int dx = -4; dx <= 4; ++dx) {
         for(int dz = -4; dz <= 4; ++dz) {
            double d = Math.hypot((double)dx, (double)dz);
            if (d <= 4.4) {
               Build.set(w, cx + dx, 64, cz + dz, d > 3.4 ? Material.POLISHED_BLACKSTONE_BRICKS : Material.WATER);
               if (d > 3.4) {
                  Build.set(w, cx + dx, 65, cz + dz, Material.POLISHED_BLACKSTONE_BRICK_WALL);
               }
            }
         }
      }

      for(int y = 65; y <= 70; ++y) {
         Build.set(w, cx, y, cz, Material.TINTED_GLASS);
      }

      for(int y = 66; y <= 70; y += 2) {
         Build.neon(neon, w, cx, y, cz, 3);
      }

      Build.neon(neon, w, cx, 71, cz, 0);

      for(int k = 0; k < 6; ++k) {
         int x = ox + 140 + k * 15;

         for(int dx = 0; dx < 3; ++dx) {
            w.getBlockAt(x + dx, 65, oz + 104).setBlockData(Build.stairs(Material.POLISHED_BLACKSTONE_BRICK_STAIRS, BlockFace.NORTH, false), false);
         }

         Build.set(w, x + 5, 65, oz + 104, Material.POLISHED_BLACKSTONE_BRICKS);
         w.getBlockAt(x + 5, 66, oz + 104).setBlockData(Build.leaves(Material.AZALEA_LEAVES), false);
      }

      billboardOnPole(w, ox + 205, oz + 66, r, neon);
      billboardOnPole(w, ox + 150, oz + 66, r, neon);
   }

   private static void market(World w, int ox, int oz, List<int[]> neon) {
      Material[][] awnings = new Material[][]{{Material.MAGENTA_WOOL, Material.BLACK_WOOL}, {Material.CYAN_WOOL, Material.BLACK_WOOL}, {Material.YELLOW_WOOL, Material.BLACK_WOOL}, {Material.LIME_WOOL, Material.BLACK_WOOL}};
      int[] colors = new int[]{0, 3, 2, 1};

      for(int k = 0; k < 4; ++k) {
         int x0 = ox + 138 + k * 10;
         int z0 = oz + 86;

         for(int x = x0; x <= x0 + 6; ++x) {
            for(int z = z0; z <= z0 + 7; ++z) {
               boolean back = z == z0;
               boolean side = x == x0 || x == x0 + 6;

               for(int y = 65; y <= 67; ++y) {
                  Build.set(w, x, y, z, !back && (!side || z >= z0 + 5) ? Material.AIR : Material.POLISHED_BLACKSTONE_BRICKS);
               }

               Build.set(w, x, 68, z, awnings[k][(x - x0) % 2]);
            }

            w.getBlockAt(x, 65, z0 + 6).setBlockData(Build.slab(Material.DARK_OAK_SLAB, true), false);
            Build.neon(neon, w, x, 68, z0 + 8, colors[k]);
         }

         Build.set(w, x0 + 1, 65, z0 + 1, Material.BARREL);
         Build.set(w, x0 + 2, 65, z0 + 1, Material.BARREL);
         Build.set(w, x0 + 5, 65, z0 + 1, Material.CHEST);
         Build.set(w, x0 + 3, 66, z0 + 6, Material.LANTERN);
      }

      Build.wallSign(w.getBlockAt(ox + 146, 67, oz + 95), BlockFace.SOUTH, "NEON-MARKT", "Technik gegen", "Kiezmark", "");
   }

   private static void billboard(World w, int x, int y0, int z0, BlockFace facing, Random r, List<int[]> neon) {
      int c1 = r.nextInt(5);
      int c2 = r.nextInt(5);

      for(int k = 0; k < 7; ++k) {
         for(int y = y0; y < y0 + 5; ++y) {
            boolean frame = k == 0 || k == 6 || y == y0 || y == y0 + 4;
            int z = z0 + k;
            if (frame) {
               Build.set(w, x, y, z, Material.BLACK_CONCRETE);
            } else if ((k * 3 + y) % 4 != 0) {
               Build.neon(neon, w, x, y, z, y - y0 == 2 ? c2 : c1);
            } else {
               Build.set(w, x, y, z, Material.GRAY_CONCRETE);
            }
         }
      }

   }

   private static void billboardOnPole(World w, int x, int z, Random r, List<int[]> neon) {
      for(int y = 65; y <= 72; ++y) {
         Build.set(w, x, y, z, Material.POLISHED_BLACKSTONE_WALL);
      }

      int c1 = r.nextInt(5);
      int c2 = r.nextInt(5);

      for(int k = -5; k <= 5; ++k) {
         for(int y = 73; y <= 78; ++y) {
            boolean frame = k == -5 || k == 5 || y == 73 || y == 78;
            if (frame) {
               Build.set(w, x + k, y, z, Material.BLACK_CONCRETE);
            } else if ((k + y) % 3 != 0) {
               Build.neon(neon, w, x + k, y, z, y >= 76 ? c1 : c2);
            } else {
               Build.set(w, x + k, y, z, Material.GRAY_CONCRETE);
            }
         }
      }

   }

   private static void factoryHall(World w, int ox, int oz, Random r, List<int[]> neon) {
      int x0 = ox + 8;
      int z0 = oz + 14;
      int x1 = ox + 68;
      int z1 = oz + 44;
      int wallTop = 76;

      for(int x = x0; x <= x1; ++x) {
         for(int z = z0; z <= z1; ++z) {
            Build.set(w, x, 64, z, r.nextInt(5) == 0 ? Material.CRACKED_STONE_BRICKS : Material.SMOOTH_STONE);
            boolean edgeX = x == x0 || x == x1;
            boolean edgeZ = z == z0 || z == z1;
            if (edgeX || edgeZ) {
               boolean pillar = edgeZ && (x - x0) % 6 == 0 || edgeX && (z - z0) % 6 == 0 || edgeX && edgeZ;

               for(int y = 65; y <= wallTop; ++y) {
                  Material m;
                  if (pillar) {
                     m = Material.POLISHED_DEEPSLATE;
                  } else if (y >= 69 && y <= 73) {
                     m = Material.IRON_BARS;
                  } else {
                     m = r.nextInt(6) == 0 ? Material.CRACKED_DEEPSLATE_BRICKS : Material.DEEPSLATE_BRICKS;
                  }

                  if (x < x0 + 14 && z < z0 + 9 && y > 67 + (x - x0) / 2) {
                     m = Material.AIR;
                  }

                  if (m == Material.IRON_BARS) {
                     w.getBlockAt(x, y, z).setBlockData(edgeX ? Build.faces(Material.IRON_BARS, BlockFace.NORTH, BlockFace.SOUTH) : Build.faces(Material.IRON_BARS, BlockFace.EAST, BlockFace.WEST), false);
                  } else {
                     Build.set(w, x, y, z, m);
                  }
               }
            }
         }
      }

      for(int z = oz + 26; z <= oz + 32; ++z) {
         for(int y = 65; y <= 71; ++y) {
            Build.set(w, x1, y, z, Material.AIR);
         }
      }

      for(int x = x0; x <= x1; ++x) {
         for(int z = z0; z <= z1; ++z) {
            int k = (z - z0) % 6;
            boolean collapsed = x > x0 + 20 && x < x0 + 32 || x < x0 + 14 && z < z0 + 9;
            if (!collapsed || r.nextInt(4) <= 0) {
               int y = wallTop + 1 + k / 2;
               Build.set(w, x, y, z, k == 5 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.MUD_BRICKS);
            }
         }
      }

      for(int x = x0 + 21; x < x0 + 32; x += 3) {
         for(int z = z0; z <= z1; ++z) {
            w.getBlockAt(x, wallTop + 1, z).setBlockData(Build.axis(Material.STRIPPED_DARK_OAK_LOG, Axis.Z), false);
         }
      }

      chimney(w, ox + 12, oz + 4, 104, r);
      chimney(w, ox + 24, oz + 4, 97, r);
      chimney(w, ox + 36, oz + 4, 90, r);

      for(int x = x0 + 3; x < x1 - 3; ++x) {
         Build.set(w, x, 65, oz + 29, Material.RAIL);
      }

      for(int k = 0; k < 9; ++k) {
         int mx = x0 + 4 + k * 6;
         int mz = oz + 22;
         Build.set(w, mx, 65, mz, Material.BLAST_FURNACE);
         Build.set(w, mx + 1, 65, mz, Material.IRON_BLOCK);
         Build.set(w, mx + 1, 66, mz, Material.HOPPER);
         Build.set(w, mx, 66, mz, r.nextBoolean() ? Material.COBWEB : Material.ANVIL);
         Build.set(w, mx, 65, mz + 14, Material.SMITHING_TABLE);
         Build.set(w, mx + 1, 65, mz + 14, Material.BARREL);
      }

      for(int k = 0; k < 60; ++k) {
         int x = x0 + 1 + r.nextInt(x1 - x0 - 1);
         int z = z0 + 1 + r.nextInt(z1 - z0 - 1);
         Block b = w.getBlockAt(x, 65, z);
         if (b.getType().isAir()) {
            b.setType((new Material[]{Material.GRAVEL, Material.COBBLED_DEEPSLATE_SLAB, Material.MOSS_CARPET, Material.COBWEB})[r.nextInt(4)], false);
         }
      }

      for(int z = oz + 24; z <= oz + 34; ++z) {
         Build.neon(neon, w, x1 + 1, 73, z, 4);
      }

      Build.wallSign(w.getBlockAt(x1 + 1, 72, oz + 29), BlockFace.EAST, "Kiez-Metall", "Werk 1", "", "Kapitel 2");
   }

   private static void chimney(World w, int x, int z, int top, Random r) {
      for(int y = 65; y <= top; ++y) {
         for(int dx = 0; dx < 3; ++dx) {
            for(int dz = 0; dz < 3; ++dz) {
               if (dx == 1 && dz == 1 && y > 65) {
                  Build.set(w, x + dx, y, z + dz, Material.AIR);
               } else if (y <= top - 3 || r.nextInt(3) != 0) {
                  Build.set(w, x + dx, y, z + dz, (y - 64) % 8 == 0 ? Material.POLISHED_DEEPSLATE : Material.BRICKS);
               }
            }
         }
      }

   }

   private static void factoryYard(World w, int ox, int oz, Random r) {
      for(int[] s : new int[][]{{82, 14}, {96, 14}}) {
         int cx = ox + s[0];
         int cz = oz + s[1];

         for(int y = 65; y <= 82; ++y) {
            for(int dx = -4; dx <= 4; ++dx) {
               for(int dz = -4; dz <= 4; ++dz) {
                  double d = Math.hypot((double)dx, (double)dz);
                  if (d <= 4.2 && d > 3.2) {
                     Build.set(w, cx + dx, y, cz + dz, y % 5 == 0 ? Material.IRON_BLOCK : Material.LIGHT_GRAY_TERRACOTTA);
                  } else if (y == 82 && d <= 3.2) {
                     Build.set(w, cx + dx, y, cz + dz, Material.SMOOTH_STONE_SLAB);
                  }
               }
            }
         }
      }

      Material[] colors = new Material[]{Material.RED_TERRACOTTA, Material.BLUE_TERRACOTTA, Material.GREEN_TERRACOTTA, Material.ORANGE_TERRACOTTA, Material.CYAN_TERRACOTTA, Material.PURPLE_TERRACOTTA};

      for(int k = 0; k < 12; ++k) {
         int cx = ox + 10 + k % 6 * 15;
         int cz = oz + 54 + k / 6 * 16;
         int stack = 1 + r.nextInt(3);

         for(int level = 0; level < stack; ++level) {
            Material c = colors[r.nextInt(colors.length)];

            for(int dx = 0; dx < 8; ++dx) {
               for(int dz = 0; dz < 3; ++dz) {
                  for(int y = 65 + level * 3; y <= 67 + level * 3; ++y) {
                     Build.set(w, cx + dx, y, cz + dz, c);
                  }
               }
            }
         }

         for(int dz = 0; dz < 3; ++dz) {
            w.getBlockAt(cx + 8, 66, cz + dz).setBlockData(Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.EAST, true, false), false);
         }
      }

      BlockData barsX = Build.faces(Material.IRON_BARS, BlockFace.EAST, BlockFace.WEST);

      for(int x = ox + 2; x <= ox + 104; ++x) {
         if (r.nextInt(7) > 0 && (x < ox + 50 || x > ox + 58)) {
            w.getBlockAt(x, 65, oz + 104).setBlockData(barsX, false);
            w.getBlockAt(x, 66, oz + 104).setBlockData(barsX, false);
         }
      }

   }

   private static void gasStation(World w, int x0, int z0, Random r, List<int[]> neon) {
      for(int x = x0; x <= x0 + 48; ++x) {
         for(int z = z0; z <= z0 + 48; ++z) {
            Build.set(w, x, 64, z, r.nextInt(12) == 0 ? Material.CRACKED_DEEPSLATE_TILES : Material.BLACK_CONCRETE);
            Build.set(w, x, 65, z, Material.AIR);
         }
      }

      for(int[] p : new int[][]{{10, 10}, {34, 10}, {10, 26}, {34, 26}}) {
         for(int y = 65; y <= 70; ++y) {
            Build.set(w, x0 + p[0], y, z0 + p[1], Material.POLISHED_BLACKSTONE);
         }
      }

      for(int x = x0 + 7; x <= x0 + 37; ++x) {
         for(int z = z0 + 7; z <= z0 + 29; ++z) {
            boolean edge = x == x0 + 7 || x == x0 + 37 || z == z0 + 7 || z == z0 + 29;
            boolean hole = x > x0 + 26 && x < x0 + 33 && z > z0 + 14 && z < z0 + 21;
            if (!hole || edge) {
               if (edge) {
                  Build.neon(neon, w, x, 71, z, 0);
               } else {
                  Build.set(w, x, 71, z, Material.BLACK_CONCRETE);
               }
            }
         }
      }

      for(int px : new int[]{18, 26}) {
         for(int z = z0 + 14; z <= z0 + 22; ++z) {
            w.getBlockAt(x0 + px, 65, z).setBlockData(Build.slab(Material.SMOOTH_STONE_SLAB, false), false);
         }

         for(int pz : new int[]{15, 21}) {
            Build.set(w, x0 + px, 65, z0 + pz, Material.BLACK_CONCRETE);
            Build.neon(neon, w, x0 + px, 66, z0 + pz, 3);
            Build.set(w, x0 + px, 67, z0 + pz, Material.BLACK_CONCRETE);
         }
      }

      for(int x = x0 + 6; x <= x0 + 20; ++x) {
         for(int z = z0 + 34; z <= z0 + 44; ++z) {
            boolean edge = x == x0 + 6 || x == x0 + 20 || z == z0 + 34 || z == z0 + 44;

            for(int y = 65; y <= 68; ++y) {
               if (!edge) {
                  Build.set(w, x, y, z, Material.AIR);
               } else if (z == z0 + 34 && (y == 66 || y == 67) && x > x0 + 6 && x < x0 + 20) {
                  w.getBlockAt(x, y, z).setBlockData(Build.faces(Material.BLACK_STAINED_GLASS_PANE, BlockFace.EAST, BlockFace.WEST), false);
               } else {
                  Build.set(w, x, y, z, Material.GRAY_CONCRETE);
               }
            }

            Build.set(w, x, 69, z, edge ? Material.BLACK_CONCRETE : Material.GRAY_CONCRETE);
         }
      }

      for(int x = x0 + 7; x <= x0 + 19; ++x) {
         Build.neon(neon, w, x, 69, z0 + 33, 2);
      }

      Build.set(w, x0 + 13, 65, z0 + 34, Material.AIR);
      Build.set(w, x0 + 13, 66, z0 + 34, Material.AIR);

      for(int y = 65; y <= 74; ++y) {
         Build.set(w, x0 + 44, y, z0 + 4, Material.IRON_BARS);
      }

      for(int z = z0 + 2; z <= z0 + 6; ++z) {
         for(int y = 75; y <= 79; ++y) {
            boolean frame = z == z0 + 2 || z == z0 + 6 || y == 75 || y == 79;
            if (frame) {
               Build.set(w, x0 + 44, y, z, Material.BLACK_CONCRETE);
            } else {
               Build.neon(neon, w, x0 + 44, y, z, y == 77 ? 0 : 2);
            }
         }
      }

      Build.car(w, x0 + 19, z0 + 16, false, Material.WHITE_TERRACOTTA, r);
      Build.standingSign(w.getBlockAt(x0 + 24, 65, z0 - 1), BlockFace.NORTH, "Tankstelle", "kein Strom", "kein Benzin", "Kapitel 3");
   }

   private static void monorail(World w, int ox, int oz, Random r, List<int[]> neon) {
      int deck = 78;

      for(int x = 0; x < 240; ++x) {
         boolean broken = x > 196 && x < 206;
         if (!broken) {
            for(int z = 116; z <= 120; ++z) {
               boolean rail = z == 116 || z == 120;
               w.getBlockAt(ox + x, deck, oz + z).setBlockData(Build.slab(Material.POLISHED_DEEPSLATE_SLAB, false), false);
               if (rail) {
                  w.getBlockAt(ox + x, deck + 1, oz + z).setBlockData(Build.faces(Material.IRON_BARS, BlockFace.EAST, BlockFace.WEST), false);
               }
            }

            if (x % 4 == 0) {
               Build.neon(neon, w, ox + x, deck - 1, oz + 118, 0);
            }

            if (x % 24 == 6 && (x < 106 || x > 130)) {
               for(int y = 65; y < deck; ++y) {
                  for(int dz = 117; dz <= 119; ++dz) {
                     if (dz == 118 || y > deck - 3) {
                        Build.set(w, ox + x, y, oz + dz, Material.POLISHED_DEEPSLATE);
                     }
                  }
               }
            }
         }
      }

      for(int k = 0; k < 30; ++k) {
         Build.set(w, ox + 196 + r.nextInt(11), 65 + r.nextInt(2), oz + 114 + r.nextInt(9), r.nextBoolean() ? Material.POLISHED_DEEPSLATE : Material.COBBLED_DEEPSLATE);
      }

      for(int x = ox + 30; x <= ox + 52; ++x) {
         boolean gap = (x - ox) % 8 == 6;

         for(int z = 117; z <= 119; ++z) {
            for(int y = deck + 1; y <= deck + 3; ++y) {
               Material m;
               if (gap) {
                  m = y == deck + 2 && z == 118 ? Material.BLACK_CONCRETE : Material.AIR;
               } else if (y == deck + 3) {
                  m = Material.LIGHT_GRAY_CONCRETE;
               } else if (y == deck + 2 && z != 118) {
                  m = Material.CYAN_STAINED_GLASS;
               } else {
                  m = Material.WHITE_CONCRETE;
               }

               Build.set(w, x, y, oz + z, m);
            }
         }

         if (!gap) {
            Build.neon(neon, w, x, deck + 1, oz + 117, 3);
         }
      }

   }

   private static void streetFurniture(World w, int ox, int oz, int plot, Random r, List<int[]> neon) {
      for(Block lamp : streetLamps(w, plot)) {
         for(int y = 65; y < lamp.getY(); ++y) {
            Build.set(w, lamp.getX(), y, lamp.getZ(), Material.POLISHED_BLACKSTONE_WALL);
         }

         Build.set(lamp, Material.REDSTONE_LAMP);
         w.getBlockAt(lamp.getX(), lamp.getY() + 1, lamp.getZ()).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false), false);
         Build.neon(neon, w, lamp.getX(), lamp.getY() - 2, lamp.getZ(), 3);
      }

      int[][] cars = new int[][]{{30, 113, 1}, {150, 121, 1}, {210, 113, 1}, {113, 40, 0}, {121, 170, 0}, {113, 210, 0}};
      Material[] paints = new Material[]{Material.MAGENTA_TERRACOTTA, Material.BLACK_CONCRETE, Material.WHITE_TERRACOTTA, Material.YELLOW_TERRACOTTA};

      for(int k = 0; k < cars.length; ++k) {
         int[] c = cars[k];
         boolean alongX = c[2] == 1;
         Build.car(w, ox + c[0], oz + c[1], alongX, paints[k % paints.length], r);

         for(int l = 1; l <= 2; ++l) {
            Build.neon(neon, w, ox + c[0] + (alongX ? l : 0), 64, oz + c[1] + (alongX ? 0 : l), 0);
         }
      }

   }
}
