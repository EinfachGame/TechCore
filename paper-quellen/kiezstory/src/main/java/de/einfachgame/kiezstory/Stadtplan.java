package de.einfachgame.kiezstory;

import de.einfachgame.kiezstory.map.City;
import de.einfachgame.kiezstory.map.CityLayout;
import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.KiezMap;
import de.einfachgame.kiezstory.map.build.Underground;
import de.einfachgame.kiezstory.map.structures.PlotCell;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/**
 * Verbindet die Story mit der Cyberpunk-Stadt aus KiezMap:
 * wo die Stadt in der Spielerwelt liegt, wo die Wohnhäuser und ihre Hausanschlüsse sind,
 * wo neue Wohntürme gebaut werden und wo Otto und der Kiosk stehen.
 *
 * Hausanschlüsse: Unter jedem Wohnhaus liegt im Versorgungsgang eine Hausanschluss-Kammer (4 x 4).
 * Darin steht ein Kabelstück – das ist der Hausanschluss. Die Gänge werden beim Aufstufen nie verändert.
 */
public final class Stadtplan {
   private final KiezStoryPlugin plugin;

   Stadtplan(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   private KiezMap map() {
      return this.plugin.map();
   }

   private CityLayout layout() {
      return this.map().layout();
   }

   /** Nordwest-Ecke der Stadt (x und z gleich, mittig im Heimatfeld). */
   public int origin() {
      return Plots.cityOrigin(this.layout().size());
   }

   /** Die Stadt eines Spielers (wird bei Bedarf angelegt, aber nicht gebaut). */
   public City city(PlayerData d) {
      int o = this.origin();
      return this.map().cityFor(d.uuid.toString(), this.plugin.welten().name(d.uuid), o, o);
   }

   /** Stadt eines Spielers, ohne sie anzulegen (oder null). */
   public City existingCity(PlayerData d) {
      return this.map().cities().get(d.uuid.toString());
   }

   /** Zielstufe der Stadt: so viele Kapitel, wie geschafft sind (höchstens 6). */
   public static int targetStage(PlayerData d) {
      return Math.max(0, Math.min(6, d.completedChapters()));
   }

   // ---------------- Orte ----------------

   private int[] workshopCell() {
      CityLayout l = this.layout();
      for (int cx = 0; cx < l.grid(); cx++) {
         for (int cz = 0; cz < l.grid(); cz++) {
            if (l.district(cx, cz) == District.WERKSTATT) {
               return new int[]{cx, cz};
            }
         }
      }

      int mid = l.grid() / 2;
      return new int[]{mid, mid};
   }

   private Location inWorkshopCell(World w, double lx, double lz, float yaw) {
      int[] c = this.workshopCell();
      int o = this.origin();
      return new Location(w, o + CityLayout.cellMin(c[0]) + lx, CityLayout.GROUND, o + CityLayout.cellMin(c[1]) + lz, yaw, 0.0F);
   }

   /** Ankunft: vor der Werkstatt, Blick zum Tor (Süden). */
   public Location spawn(World w) {
      return this.inWorkshopCell(w, 19.5, 2.5, 0.0F);
   }

   /** Ingenieur Otto: links vor dem Werkstatt-Tor, schaut nach Norden zum Ankunftspunkt. */
   public Location ottoSpot(World w) {
      return this.inWorkshopCell(w, 15.5, 5.5, 180.0F);
   }

   /** Ottos Kiosk (Händler): rechts vor dem Tor. */
   public Location traderSpot(World w) {
      return this.inWorkshopCell(w, 23.5, 5.5, 180.0F);
   }

   // ---------------- Wohnhäuser ----------------

   /** Welche Bezirke zählen als Wohnhäuser? config.yml: haeuser-bezirke (Buchstaben der Karte), Standard "W". */
   private List<District> houseDistricts() {
      String letters = this.plugin.getConfig().getString("haeuser-bezirke", "W");
      List<District> list = new ArrayList<>();
      for (char ch : letters.toUpperCase(Locale.ROOT).toCharArray()) {
         District d = District.byLetter(ch);
         if (d != null && !list.contains(d)) {
            list.add(d);
         }
      }

      if (list.isEmpty()) {
         list.add(District.WOHNEN);
      }

      return list;
   }

   /**
    * Alle Wohnhäuser der Stadt mit ihren Hausanschluss-Kammern: pro Wohn-Häuserblock vier Häuser.
    * Reihenfolge: zuerst die Häuser, die am nächsten an der Werkstatt liegen.
    */
   public List<House> mapHouses() {
      CityLayout l = this.layout();
      List<District> districts = this.houseDistricts();
      int o = this.origin();
      int[] ws = this.workshopCell();
      List<House> list = new ArrayList<>();
      List<int[]> cells = new ArrayList<>();
      for (int cx = 0; cx < l.grid(); cx++) {
         for (int cz = 0; cz < l.grid(); cz++) {
            if (districts.contains(l.district(cx, cz))) {
               cells.add(new int[]{cx, cz});
            }
         }
      }

      cells.sort((a, b) -> Integer.compare(Math.abs(a[0] - ws[0]) + Math.abs(a[1] - ws[1]), Math.abs(b[0] - ws[0]) + Math.abs(b[1] - ws[1])));
      for (int[] c : cells) {
         int x0 = o + CityLayout.cellMin(c[0]);
         int z0 = o + CityLayout.cellMin(c[1]);
         for (int q = 0; q < 4; q++) {
            int qx = q % 2;
            int qz = q / 2;
            House h = new House(x0 + qx * 20, z0 + qz * 20, true, false);
            // Hausanschluss-Kammer unter diesem Viertel (siehe Underground: Kammern bei 8 und 28, 4 x 4 groß)
            h.ax = x0 + (qx == 0 ? 8 : 28) + 1;
            h.ay = Underground.FLOOR + 1;
            h.az = z0 + (qz == 0 ? 8 : 28) + 1;
            h.mapHouse = true;
            list.add(h);
         }
      }

      return list;
   }

   /**
    * Nach jedem Bau der Stadt: fehlende Wohnhäuser eintragen und jeden Hausanschluss (Kabelstück in der
    * Kammer) setzen, falls er fehlt. Eigene Gebäude und Neubauten bleiben, wie sie sind.
    */
   public void placeConnections(World w, PlayerData d) {
      List<House> wanted = this.mapHouses();
      for (House want : wanted) {
         House have = null;
         for (House h : d.houses) {
            if (h.ax == want.ax && h.ay == want.ay && h.az == want.az) {
               have = h;
               break;
            }
         }

         if (have == null) {
            d.houses.add(want);
            have = want;
         }

         Block a = have.anschluss(w);
         if (!TechCoreBridge.isTechCore(a)) {
            if (!a.getRelative(BlockFace.DOWN).getType().isSolid()) {
               a.getRelative(BlockFace.DOWN).setType(Material.SMOOTH_STONE, false);
            }

            TechCoreBridge.placeCable(a);
         }

         this.plugin.city().marker(w, have);
      }

      this.plugin.store().save(d);
   }

   // ---------------- Verkehr ----------------

   /**
    * NPC-Autos (Baustein Verkehr) für die Stadt eines Spielers: Straßennetz wie das KiezMap-Raster,
    * zwei Zapfsäulen an der Tankstelle. Freigeschaltet ab Stadtstufe 3 (Tankstelle wieder aufgebaut).
    */
   public void setupTraffic(PlayerData d, int stage) {
      de.einfachgame.kiezstory.verkehr.KiezVerkehr v = this.plugin.verkehr();
      if (v == null) {
         return;
      }

      String name = d.uuid.toString();
      de.einfachgame.kiezstory.verkehr.VerkehrNetz n = v.netz(name);
      boolean changed = false;
      if (n == null) {
         CityLayout l = this.layout();
         int o = this.origin();
         n = v.netzErstellen(name, this.plugin.welten().name(d.uuid));
         n.rasterErzeugen(new org.bukkit.util.Vector(o, CityLayout.GROUND, o), l.grid(), CityLayout.CELL, CityLayout.ROAD);
         for (int cx = 0; cx < l.grid(); cx++) {
            for (int cz = 0; cz < l.grid(); cz++) {
               if (l.district(cx, cz) == District.TANKSTELLE) {
                  int x0 = o + CityLayout.cellMin(cx);
                  int z0 = o + CityLayout.cellMin(cz);
                  de.einfachgame.kiezstory.verkehr.VerkehrNetz.Tankstelle t = n.tankstelle("tanke-" + cx + "-" + cz, true);
                  // Haltepunkte westlich der ersten Zapfsäulen-Insel unter dem Dach (siehe GasStationCell)
                  t.saeulen.add(new de.einfachgame.kiezstory.verkehr.VerkehrNetz.Zapfsaeule(new org.bukkit.util.Vector(x0 + 7.5, CityLayout.GROUND, z0 + 12.5)));
                  t.saeulen.add(new de.einfachgame.kiezstory.verkehr.VerkehrNetz.Zapfsaeule(new org.bukkit.util.Vector(x0 + 7.5, CityLayout.GROUND, z0 + 16.5)));
               }
            }
         }

         changed = true;
      }

      boolean on = stage >= this.plugin.getConfig().getInt("verkehr-ab-stufe", 3);
      if (v.istFreigeschaltet(name) != on) {
         v.freischalten(name, on);
         changed = true;
      }

      if (changed) {
         v.speichern();
      }
   }

   // ---------------- Tutorial ----------------

   /**
    * Punkte für das Tutorial, wenn sie in tutorial.yml noch fehlen. Jede Stadt liegt in ihrer Welt an derselben
    * Stelle, darum passen dieselben Koordinaten für alle Spieler:
    * Otto → Einstieg in die Versorgungsgänge → Generator im Verteilerraum → Kabel bis zum ersten Hausanschluss.
    */
   public void tutorialPunkte(de.einfachgame.kieztutorial.daten.TutorialDaten daten) {
      List<House> houses = this.mapHouses();
      if (houses.isEmpty()) {
         return;
      }

      House first = houses.get(0);
      int o = this.origin();
      int x0 = first.x;
      int z0 = first.z;
      int cx = (x0 - o - CityLayout.ROAD) / CityLayout.PITCH;
      int cz = (z0 - o - CityLayout.ROAD) / CityLayout.PITCH;
      int y = Underground.FLOOR + 1;
      Location otto = this.ottoSpot(null);
      de.einfachgame.kieztutorial.daten.BlockPos ottoPos = new de.einfachgame.kieztutorial.daten.BlockPos(otto.getBlockX(), CityLayout.GROUND, otto.getBlockZ());
      for (de.einfachgame.kieztutorial.daten.TutorialSchritt s : daten.schritte()) {
         if (s.istEingerichtet()) {
            continue;
         }

         switch (s.id().toLowerCase(Locale.ROOT)) {
            case "ankunft", "zurueck_zu_otto" -> s.setZiel(ottoPos);
            // Einstieg (Falltür mit Leiter) an der Nordwest-Ecke der Kreuzung vor dem ersten Wohnblock
            case "tunnel_eingang" -> s.setZiel(new de.einfachgame.kieztutorial.daten.BlockPos(o + cx * CityLayout.PITCH + 1, CityLayout.GROUND, o + cz * CityLayout.PITCH + 1));
            // Generator im Verteilerraum unter der Mitte des Wohnblocks
            case "generator" -> s.positionen().add(new de.einfachgame.kieztutorial.daten.BlockPos(x0 + 19, y, z0 + 17));
            // Kabel: vom Generator nach Norden durch den Kreuzgang, dann nach Westen in die Hausanschluss-Kammer
            case "stromleitung" -> {
               s.positionen().add(new de.einfachgame.kieztutorial.daten.BlockPos(x0 + 19, y, z0 + 16));
               s.positionen().add(new de.einfachgame.kieztutorial.daten.BlockPos(x0 + 19, y, z0 + 9));
               s.positionen().add(new de.einfachgame.kieztutorial.daten.BlockPos(x0 + 10, y, z0 + 9));
            }
            default -> {
            }
         }
      }
   }

   // ---------------- Bauplätze für neue Wohntürme ----------------

   /** Alle Bauplätze der Stadt (17 x 17), als Wohnturm-Bauplatz vorbereitet (Turm 13 breit, mittig). */
   public List<House> lots() {
      CityLayout l = this.layout();
      int o = this.origin();
      List<int[]> cells = new ArrayList<>();
      for (int cz = 0; cz < l.grid(); cz++) {
         for (int cx = 0; cx < l.grid(); cx++) {
            if (l.district(cx, cz) == District.BAUPLATZ) {
               cells.add(new int[]{cx, cz});
            }
         }
      }

      List<House> list = new ArrayList<>();
      for (int[] c : cells) {
         for (int[] off : PlotCell.plotOffsets()) {
            int px = o + CityLayout.cellMin(c[0]) + off[0];
            int pz = o + CityLayout.cellMin(c[1]) + off[1];
            // TowerBuilder räumt x-2..x+14 und z-5..z+14. Mit +2/+3 bleibt alles Gebaute im Bauplatz,
            // nur Rand und Weg davor (2 Reihen) und dahinter (1 Reihe) werden freigeräumt – die zeichnet die Stadt neu.
            list.add(new House(px + 2, pz + 3, true, true));
         }
      }

      return list;
   }

   /** Liegt dieser Bauplatz noch frei (kein Wohnturm, nichts gebaut)? */
   public boolean lotFree(World w, PlayerData d, House lot) {
      for (House h : d.houses) {
         if (h.neubau && h.x == lot.x && h.z == lot.z) {
            return false;
         }
      }

      // Bauplatz-Innenfläche: px..px+16 / pz..pz+16, über dem Boden (y 64 bis 72) muss alles leer sein.
      int px = lot.x - 2;
      int pz = lot.z - 3;
      for (int x = px; x < px + PlotCell.PLOT; x++) {
         for (int z = pz; z < pz + PlotCell.PLOT; z++) {
            for (int y = CityLayout.GROUND; y <= CityLayout.GROUND + 8; y++) {
               if (!w.getBlockAt(x, y, z).getType().isAir()) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   /** Nächster freier Bauplatz für einen Wohnturm oder null. */
   public House nextFreeLot(World w, PlayerData d) {
      for (House lot : this.lots()) {
         if (this.lotFree(w, d, lot)) {
            return lot;
         }
      }

      return null;
   }

   /** Wie viele Bauplätze haben noch keinen Wohnturm? (Ohne Blöcke zu prüfen, nur für die Anzeige.) */
   public int lotsWithoutTower(PlayerData d) {
      int n = 0;
      for (House lot : this.lots()) {
         boolean used = false;
         for (House h : d.houses) {
            if (h.neubau && h.x == lot.x && h.z == lot.z) {
               used = true;
               break;
            }
         }

         if (!used) {
            n++;
         }
      }

      return n;
   }
}
