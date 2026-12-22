package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.TechCorePlugin;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.energy.EnergyGrid;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import de.einfachgame.techcoreplugin.tile.Tile.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;

public final class TechCoreBridge {
   private static final BlockFace[] FACES;

   private TechCoreBridge() {
   }

   public static ItemStack item(String id, int amount) {
      if (id.startsWith("minecraft:")) {
         Material m = Material.matchMaterial(id);
         return m == null ? null : new ItemStack(m, amount);
      } else {
         try {
            return Items.create(id, amount);
         } catch (Exception var3) {
            return null;
         }
      }
   }

   public static String idOf(ItemStack stack) {
      if (stack != null && stack.getType() != Material.AIR) {
         try {
            return Items.id(stack);
         } catch (Exception var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void placeCable(Block b) {
      try {
         Blocks.place(b, TechCorePlugin.block("cable"), BlockFace.NORTH);
      } catch (Exception var2) {
         b.setType(Material.WAXED_CHISELED_COPPER, false);
      }

   }

   /** KiezCraft: Block ohne Abfall entfernen, TechCore-Daten aufräumen und Kabelarme ringsum anpassen. */
   public static void removeSilently(Block b) {
      Tile t = Blocks.forget(b);
      if (t != null) {
         t.removed();
      }

      b.setType(Material.AIR, false);
      Bukkit.getScheduler().runTask(TechCorePlugin.get(), () -> Blocks.updateArmsAround(b));
   }

   /** TechCore-Kennung des Blocks (z. B. "cable", "generator") oder null. */
   public static String idAt(Block b) {
      try {
         BlockDef def = Blocks.defOf(b);
         return def == null ? null : def.id();
      } catch (Exception e) {
         return null;
      }
   }

   public static boolean isTechCore(Block b) {
      try {
         return Blocks.defOf(b) != null;
      } catch (Exception var2) {
         return false;
      }
   }

   public static List<Tile> tilesInPlot(World w, int plot) {
      List<Tile> list = new ArrayList();
      TileStore store = TileStore.get();
      if (store == null) {
         return list;
      } else {
         for(Tile t : store.all()) {
            if (t.world() == w) {
               Block b = t.block();
               if (Plots.inPlot(plot, b.getX(), b.getZ())) {
                  list.add(t);
               }
            }
         }

         return list;
      }
   }

   public static String idOf(Tile t) {
      BlockDef def = t.def();
      return def == null ? "" : def.id();
   }

   // ---- KiezCraft: eine Modus-Währung. Kiezmark liegen auf dem TechCore-Konto (Bank). ----

   /** Kontostand in Kiezmark. */
   public static long kiezmark(UUID id) {
      return Bank.balance(id);
   }

   /** Gutschrift (Startgeld, Steuern, Belohnungen). Negative Beträge werden nie unter 0 gebucht. */
   public static void credit(UUID id, String name, long amount, String text) {
      if (name != null) {
         Bank.rememberName(id, name);
      }

      if (amount > 0L) {
         Bank.add(id, amount, text);
      } else if (amount < 0L) {
         Bank.add(id, -Math.min(-amount, Bank.balance(id)), text);
      }

   }

   /** Gutschrift, die sich mit der letzten gleichen Buchung zusammenfasst (Steuern alle paar Minuten). */
   public static void creditMerged(UUID id, long amount, String text) {
      if (amount > 0L) {
         Bank.addMerged(id, amount, text);
      }

   }

   /** Abbuchung, false wenn das Geld nicht reicht. */
   public static boolean debit(UUID id, long amount, String text) {
      return amount <= 0L || Bank.add(id, -amount, text);
   }

   public static boolean supply(Block anschluss, int need) {
      BlockDef own = Blocks.defOf(anschluss);
      if (own != null && own.kind().electric()) {
         return take(EnergyGrid.tilesFrom(anschluss), need);
      } else {
         for(BlockFace face : FACES) {
            Block n = anschluss.getRelative(face);
            BlockDef def = Blocks.defOf(n);
            if (def != null && def.kind().electric()) {
               List<Tile> net = EnergyGrid.tilesFrom(n);
               if (take(net, need)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static boolean take(List<Tile> net, int need) {
      long available = 0L;

      for(Tile t : net) {
         if (t.role() == Role.STORAGE || t.role() == Role.PRODUCER) {
            available += (long)t.energy();
         }
      }

      if (available >= (long)need && available > 0L) {
         int rest = need;

         for(Tile.Role role : new Tile.Role[]{Role.STORAGE, Role.PRODUCER}) {
            for(Tile t : net) {
               if (rest <= 0) {
                  return true;
               }

               if (t.role() == role && t.energy() > 0) {
                  int part = Math.min(rest, t.energy());
                  t.addEnergy(-part);
                  rest -= part;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static {
      FACES = new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN};
   }
}
