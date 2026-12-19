package de.einfachgame.techcoreplugin.block;

import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.gas.FuelGeneratorTile;
import de.einfachgame.techcoreplugin.gas.GasMachineTile;
import de.einfachgame.techcoreplugin.oil.GasPumpTile;
import de.einfachgame.techcoreplugin.oil.OilPumpTile;
import de.einfachgame.techcoreplugin.oil.RefineryTile;
import de.einfachgame.techcoreplugin.oil.StorageTile;
import de.einfachgame.techcoreplugin.reactor.ControllerTile;
import de.einfachgame.techcoreplugin.reactor.TurbineTile;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public final class Terminals {
   private Terminals() {
   }

   static void report(Player p, Block at, BlockDef def) {
      boolean station = def.id().equals("station_terminal");
      boolean gas = def.id().equals("gas_terminal");
      boolean power = def.id().equals("power_plant_terminal");
      List<Tile> found = new ArrayList();

      for(Tile t : TileStore.get().all()) {
         if (t.world() == at.getWorld() && !(t.center().distanceSquared(at.getLocation()) > (double)576.0F) && Worlds.guard().canAffect(at.getLocation(), t.block())) {
            boolean match = power ? t.role() == Tile.Role.PRODUCER : (gas ? t instanceof GasMachineTile || t instanceof StorageTile || t instanceof FuelGeneratorTile : (station ? t instanceof GasPumpTile || t instanceof StorageTile : t instanceof OilPumpTile || t instanceof RefineryTile || t instanceof StorageTile || t instanceof GasPumpTile || t instanceof ControllerTile || t instanceof TurbineTile));
            if (match) {
               found.add(t);
            }
         }
      }

      found.sort(Comparator.comparingDouble((tx) -> tx.center().distanceSquared(at.getLocation())));
      p.sendMessage(Component.text("=== " + found.size() + " Anlagen im Umkreis von 24 Blöcken ===", NamedTextColor.AQUA));

      for(Tile t : found) {
         String var10000;
         if (t instanceof ControllerTile c) {
            var10000 = c.report();
         } else {
            var10000 = String.join(" · ", t.status().stream().map((cx) -> PlainTextComponentSerializer.plainText().serialize(cx)).toList());
         }

         String line = var10000;
         String var10001 = t.def().name();
         p.sendMessage(Component.text(var10001 + " (" + t.block().getX() + " " + t.block().getY() + " " + t.block().getZ() + "): ", NamedTextColor.GOLD).append(Component.text(line, NamedTextColor.GRAY)));
      }

   }

   static Tile nearestController(Block at, double radius) {
      Tile best = null;
      double bd = radius * radius;

      for(Tile t : TileStore.get().all()) {
         if (t instanceof ControllerTile && t.world() == at.getWorld() && Worlds.guard().canAffect(at.getLocation(), t.block())) {
            double d = t.center().distanceSquared(at.getLocation());
            if (d <= bd) {
               bd = d;
               best = t;
            }
         }
      }

      return best;
   }
}
