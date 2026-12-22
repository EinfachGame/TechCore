package de.einfachgame.kiezstory;

import org.bukkit.Location;
import org.bukkit.block.Block;

/**
 * KiezCraft: Felder wie bei Prison und Echo. Ein Feld ist 512 x 512 Blöcke groß (genau eine Regionsdatei).
 * Die Felder um den Nullpunkt (-1..0 in x und z) sind für den Spawn reserviert.
 * Die Stadt (240 x 240) steht mittig im Feld, am Feldrand bleiben 2 Blöcke frei, damit Wasser,
 * Redstone und Trichter nie an das Nachbarfeld grenzen.
 *
 * Eine Feldnummer (int, in PlayerData.plot) verschlüsselt die Feldkoordinaten: (fx + 1024) * 2048 + (fz + 1024).
 * -1 heißt: kein Feld.
 */
public final class Plots {
   public static final int FIELD = 512;
   public static final int MARGIN = 2;
   public static final int SIZE = 240;
   public static final int TOWN_OFFSET = (FIELD - SIZE) / 2;
   public static final int GROUND = 64;
   private static final int SHIFT = 1024;
   private static final int SPAN = 2048;

   /**
    * KiezStory: Jeder Spieler hat seine eigene Welt. Seine Stadt liegt dort immer im Feld 0,0
    * (Blöcke 0 bis 511), die Weltgrenze ist der Feldrand.
    */
   public static final int HOME = (0 + SHIFT) * SPAN + (0 + SHIFT);

   private Plots() {
   }

   /** Nordwest-Ecke einer Stadt dieser Größe, mittig im Heimatfeld. */
   public static int cityOrigin(int citySize) {
      return (FIELD - citySize) / 2;
   }

   public static int index(int fx, int fz) {
      return (fx + SHIFT) * SPAN + (fz + SHIFT);
   }

   public static int fieldX(int n) {
      return n / SPAN - SHIFT;
   }

   public static int fieldZ(int n) {
      return n % SPAN - SHIFT;
   }

   public static boolean valid(int n) {
      return n >= 0 && n < SPAN * SPAN;
   }

   /** Reservierte Felder um den Nullpunkt (Spawn). */
   public static boolean reserved(int fx, int fz) {
      return fx >= -1 && fx <= 0 && fz >= -1 && fz <= 0;
   }

   /** Ring um die vier Spawnfelder: 0 = Spawnfelder, 1 = die zwölf Felder drumherum usw. */
   public static int ring(int fx, int fz) {
      return Math.max(fx >= 0 ? fx : -fx - 1, fz >= 0 ? fz : -fz - 1);
   }

   public static int minX(int n) {
      return fieldX(n) * FIELD;
   }

   public static int minZ(int n) {
      return fieldZ(n) * FIELD;
   }

   /** Nordwest-Ecke der alten 240er-Stadt (nicht mehr benutzt). */
   public static int originX(int n) {
      return minX(n) + TOWN_OFFSET;
   }

   public static int originZ(int n) {
      return minZ(n) + TOWN_OFFSET;
   }

   public static double centerX(int n) {
      return minX(n) + FIELD / 2.0;
   }

   public static double centerZ(int n) {
      return minZ(n) + FIELD / 2.0;
   }

   /** Feldnummer an dieser Stelle (jede Stelle gehört zu genau einem Feld). */
   public static int fieldAt(int x, int z) {
      int fx = Math.floorDiv(x, FIELD);
      int fz = Math.floorDiv(z, FIELD);
      return fx >= -SHIFT && fx < SHIFT && fz >= -SHIFT && fz < SHIFT ? index(fx, fz) : -1;
   }

   public static int fieldAt(Location l) {
      return fieldAt(l.getBlockX(), l.getBlockZ());
   }

   public static int fieldAt(Block b) {
      return fieldAt(b.getX(), b.getZ());
   }

   /** Liegt x/z im Feld n (mit Rand)? */
   public static boolean inField(int n, int x, int z) {
      return n >= 0 && fieldAt(x, z) == n;
   }

   /** Liegt x/z in der Baufläche von Feld n (Feld ohne die 2 Randblöcke)? */
   public static boolean inPlot(int n, int x, int z) {
      if (n < 0) {
         return false;
      } else {
         int ox = minX(n);
         int oz = minZ(n);
         return x >= ox + MARGIN && x < ox + FIELD - MARGIN && z >= oz + MARGIN && z < oz + FIELD - MARGIN;
      }
   }

   /** Feldnummer, wenn x/z in einer Baufläche liegt, sonst -1. */
   public static int plotAt(int x, int z) {
      int n = fieldAt(x, z);
      return inPlot(n, x, z) ? n : -1;
   }

   public static String name(int n) {
      return fieldX(n) + "," + fieldZ(n);
   }
}
