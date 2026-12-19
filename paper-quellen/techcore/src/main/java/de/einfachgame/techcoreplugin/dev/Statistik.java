package de.einfachgame.techcoreplugin.dev;

import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import de.einfachgame.techcoreplugin.ui.Menu;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * KiezCraft (Christoph 13.12.2026): "Apps uind Websiten sind für RP gedacht, das haben wir nicht und können das bei uns
 * weglassen. Dafür setzen wir Statistiken ein, wv einwohner / strom / gas usw wir haben".
 *
 * Statt App Store und Abos zeigt der Rechner eine Statistik: die Stadt des Spielers (liefert KiezStory über
 * {@link #setStadt}) und die TechCore-Anlagen im Feld dieses Rechners (Strom, Akkus, Verbraucher, Vorräte in Tanks).
 * Gezählt wird nur, was gerade geladen ist: TechCore kennt nur Blöcke in geladenen Chunks.
 */
public final class Statistik extends Menu {
   /** Zeilen für "Deine Stadt", gesetzt vom Spielmodus (KiezStory). null = kein Spielmodus geladen. */
   private static volatile Function<Player, List<String>> stadt;
   private static final int[] FLUID_SLOTS = new int[]{28, 29, 30, 31, 32, 33, 34};
   private final ComputerTile pc;

   public Statistik(Player p, ComputerTile pc) {
      super(p, "Statistik");
      this.pc = pc;
   }

   /** Der Spielmodus meldet hier seine Stadt-Zeilen an (null beim Abschalten). */
   public static void setStadt(Function<Player, List<String>> lines) {
      stadt = lines;
   }

   protected void draw() {
      this.button(4, Material.SPYGLASS, "Statistik", (Consumer)null, new String[]{"Kontostand: " + Bank.balance(this.player.getUniqueId()) + " Kiezmark", "Anlagen: was in diesem Feld gerade geladen ist"});
      Function<Player, List<String>> f = stadt;
      if (f != null) {
         List<String> lines;
         try {
            lines = f.apply(this.player);
         } catch (RuntimeException ex) {
            lines = List.of("Gerade nicht verfügbar.");
         }

         this.button(10, Material.BRICKS, "Deine Stadt", (Consumer)null, (String[])lines.toArray(new String[0]));
      }

      Location here = this.pc.block().getLocation();
      Map<String, Integer> producers = new LinkedHashMap();
      int output = 0;
      int running = 0;
      int batteries = 0;
      long stored = 0L;
      long storable = 0L;
      int consumers = 0;
      int supplied = 0;
      int machines = 0;
      Map<FluidType, long[]> fluids = new EnumMap(FluidType.class);

      for(Tile t : TileStore.get().all()) {
         if (t.world() != here.getWorld() || !Worlds.guard().canAffect(here, t.block())) {
            continue;
         }

         ++machines;
         switch (t.role()) {
            case PRODUCER:
               producers.merge(t.def().name(), 1, Integer::sum);
               int now = t.leistung();
               output += now;
               if (now > 0) {
                  ++running;
               }
               break;
            case STORAGE:
               if (t.capacity() > 0) {
                  ++batteries;
                  stored += (long)t.energy();
                  storable += (long)t.capacity();
               }
               break;
            case CONSUMER:
               if (t.capacity() > 0) {
                  ++consumers;
                  if (t.energy() > 0) {
                     ++supplied;
                  }
               }
         }

         if (t instanceof FluidHolder h && h.isStorage()) {
            for(Tank tank : h.tanks()) {
               FluidType type = tank.type();
               if (type != null && tank.amount() > 0) {
                  long[] v = (long[])fluids.computeIfAbsent(type, (k) -> new long[3]);
                  v[0] += (long)tank.amount();
                  v[1] += (long)tank.capacity();
                  ++v[2];
               }
            }
         }
      }

      List<String> power = new ArrayList();
      power.add("Leistung jetzt: " + output + " Strom je Tick");
      power.add("Erzeuger: " + producers.values().stream().mapToInt(Integer::intValue).sum() + ", davon laufen " + running);
      producers.forEach((name, n) -> power.add("  " + n + " × " + name));
      this.button(12, Material.REDSTONE, "Strom", (Consumer)null, (String[])power.toArray(new String[0]));
      this.button(13, Material.REDSTONE_BLOCK, "Akkus", (Consumer)null, batteries == 0 ? new String[]{"Keine Akkus"} : new String[]{"Gespeichert: " + stored + " / " + storable + " Strom (" + stored * 100L / Math.max(1L, storable) + " %)", batteries + " Akkus"});
      this.button(14, Material.OBSERVER, "Verbraucher", (Consumer)null, new String[]{"Maschinen mit Strombedarf: " + consumers, "davon mit Strom: " + supplied});
      this.button(16, Material.IRON_BLOCK, "Anlagen", (Consumer)null, new String[]{"TechCore-Blöcke in diesem Feld: " + machines, "Gezählt wird, was gerade geladen ist."});
      if (fluids.isEmpty()) {
         this.button(31, Material.BUCKET, "Vorräte", (Consumer)null, new String[]{"Keine gefüllten Tanks"});
      } else {
         int i = 0;

         for(Map.Entry<FluidType, long[]> e : fluids.entrySet()) {
            if (i >= FLUID_SLOTS.length) {
               break;
            }

            long[] v = (long[])e.getValue();
            FluidType type = (FluidType)e.getKey();
            this.button(FLUID_SLOTS[i++], icon(type), type.label, (Consumer)null, new String[]{"Vorrat: " + v[0] + " mB", "Platz: " + v[1] + " mB in " + v[2] + (v[2] == 1L ? " Tank" : " Tanks")});
         }
      }

      this.button(45, Material.ARROW, "Zurück", (c) -> (new Desktop(this.player, this.pc)).open(), new String[0]);
      this.button(49, Material.CLOCK, "Aktualisieren", (c) -> this.redraw(), new String[0]);
   }

   private static Material icon(FluidType t) {
      Material var10000;
      switch (t) {
         case WATER -> var10000 = Material.WATER_BUCKET;
         case OIL -> var10000 = Material.BLACK_DYE;
         case GASOLINE -> var10000 = Material.YELLOW_DYE;
         case DIESEL -> var10000 = Material.ORANGE_DYE;
         case LUBRICANT -> var10000 = Material.HONEY_BOTTLE;
         case STEAM -> var10000 = Material.WHITE_DYE;
         default -> var10000 = Material.GLASS_BOTTLE;
      }

      return var10000;
   }
}
