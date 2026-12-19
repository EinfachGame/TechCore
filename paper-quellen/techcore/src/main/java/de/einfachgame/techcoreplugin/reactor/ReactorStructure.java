package de.einfachgame.techcoreplugin.reactor;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

public final class ReactorStructure {
   public static final int MAX_INNER = 5;
   public static final String[] ERRORS = new String[]{"OK", "Hülle offen oder Reaktor zu groß (innen max. 5x5x5)", "Lücke in der Hülle", "Falscher Block im Inneren", "Kein Reaktor-Kern im Inneren", "Kein Kühlwasser-Einlass in der Wand", "Kein Dampf-Auslass in der Wand", "Kein Steuerstab im Inneren", "Inneres ist kein Quader", "Kontrollblock darf nicht an einer Kante sitzen"};
   public int error = 1;
   public Block errorAt;
   public int cores;
   public int rods;
   public int tubes;
   public int exchangers;
   public int reinforced;
   public int volume;
   public final List<Block> inlets = new ArrayList();
   public final List<Block> outlets = new ArrayList();
   public final List<Block> interior = new ArrayList();
   public final List<Block> shell = new ArrayList();

   public boolean valid() {
      return this.error == 0;
   }

   public String errorText() {
      String s = ERRORS[this.error];
      if (this.errorAt != null && this.error != 0 && this.error != 4 && this.error != 5 && this.error != 6 && this.error != 7) {
         s = s + " bei " + this.errorAt.getX() + " " + this.errorAt.getY() + " " + this.errorAt.getZ();
      }

      return s;
   }

   private static String id(Block b) {
      BlockDef d = Blocks.defOf(b);
      return d == null ? "" : d.id();
   }

   private static boolean shellBlock(Block b) {
      boolean var10000;
      switch (id(b)) {
         case "reactor_controller":
         case "reactor_inlet":
         case "reactor_outlet":
         case "reactor_casing":
         case "reactor_reinforced":
         case "reactor_emergency_stop":
            var10000 = true;
            break;
         default:
            var10000 = false;
      }

      return var10000;
   }

   private static boolean edgeBlock(Block b) {
      String i = id(b);
      return i.equals("reactor_casing") || i.equals("reactor_reinforced");
   }

   public static ReactorStructure check(Block controller, BlockFace facing) {
      ReactorStructure r = new ReactorStructure();
      World w = controller.getWorld();
      Block seed = controller.getRelative(facing.getOppositeFace());
      if (shellBlock(seed)) {
         r.error = 1;
         r.errorAt = seed;
         return r;
      } else {
         Set<Long> seen = new HashSet();
         ArrayDeque<Block> queue = new ArrayDeque();
         seen.add(seed.getBlockKey());
         queue.add(seed);
         int minX = seed.getX();
         int maxX = minX;
         int minY = seed.getY();
         int maxY = minY;
         int minZ = seed.getZ();
         int maxZ = minZ;

         while(!queue.isEmpty()) {
            Block p = (Block)queue.poll();
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
            if (maxX - minX >= 5 || maxY - minY >= 5 || maxZ - minZ >= 5 || seen.size() > 125) {
               r.error = 1;
               r.errorAt = p;
               return r;
            }

            for(BlockFace d : Blocks.FACES) {
               Block n = p.getRelative(d);
               if (!seen.contains(n.getBlockKey()) && !shellBlock(n)) {
                  seen.add(n.getBlockKey());
                  queue.add(n);
               }
            }
         }

         for(int x = minX; x <= maxX; ++x) {
            for(int y = minY; y <= maxY; ++y) {
               for(int z = minZ; z <= maxZ; ++z) {
                  Block p = w.getBlockAt(x, y, z);
                  if (!seen.contains(p.getBlockKey())) {
                     r.error = 8;
                     r.errorAt = p;
                     return r;
                  }

                  r.interior.add(p);
                  if (!p.getType().isAir()) {
                     switch (id(p)) {
                        case "reactor_core":
                           ++r.cores;
                           break;
                        case "reactor_control_rod":
                           ++r.rods;
                           break;
                        case "reactor_coolant_tube":
                           ++r.tubes;
                           break;
                        case "reactor_heat_exchanger":
                           ++r.exchangers;
                           break;
                        default:
                           r.error = 3;
                           r.errorAt = p;
                           return r;
                     }
                  }
               }
            }
         }

         r.volume = r.interior.size();
         int x = minX - 1;

         int faces;
         Block p;
         label189:
         while(true) {
            if (x > maxX + 1) {
               if (r.cores == 0) {
                  r.error = 4;
               } else if (r.rods == 0) {
                  r.error = 7;
               } else if (r.inlets.isEmpty()) {
                  r.error = 5;
               } else if (r.outlets.isEmpty()) {
                  r.error = 6;
               } else {
                  r.error = 0;
               }

               return r;
            }

            for(int y = minY - 1; y <= maxY + 1; ++y) {
               for(int z = minZ - 1; z <= maxZ + 1; ++z) {
                  boolean bx = x == minX - 1 || x == maxX + 1;
                  boolean by = y == minY - 1 || y == maxY + 1;
                  boolean bz = z == minZ - 1 || z == maxZ + 1;
                  faces = (bx ? 1 : 0) + (by ? 1 : 0) + (bz ? 1 : 0);
                  if (faces != 0) {
                     p = w.getBlockAt(x, y, z);
                     if (faces >= 2) {
                        if (!edgeBlock(p)) {
                           break label189;
                        }
                     } else if (!shellBlock(p)) {
                        break label189;
                     }

                     r.shell.add(p);
                     switch (id(p)) {
                        case "reactor_inlet":
                           r.inlets.add(p);
                           break;
                        case "reactor_outlet":
                           r.outlets.add(p);
                           break;
                        case "reactor_reinforced":
                           ++r.reinforced;
                     }
                  }
               }
            }

            ++x;
         }

         r.error = faces >= 2 && id(p).equals("reactor_controller") ? 9 : 2;
         r.errorAt = p;
         return r;
      }
   }
}
