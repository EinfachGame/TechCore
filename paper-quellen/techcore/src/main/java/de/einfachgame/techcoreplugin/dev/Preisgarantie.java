package de.einfachgame.techcoreplugin.dev;

import org.bukkit.configuration.file.FileConfiguration;

/**
 * KiezCraft (Christoph 13.12.2026): "Der Preis sollte fix sein wenn man sich das angebot anschaut und dann kauft.
 * [...] solange man im Menü ist und sich den Preis anschaut, darf sich der Preis nicht ändern. Geht man aus dem
 * Menü / zu einem anderen Ort darf sich der Preis ändern."
 *
 * Der angezeigte Preis gilt, solange der Spieler im selben Menü bleibt, höchstens {@code rechner.preisgarantie-minuten}
 * (Standard 5). Wird es inzwischen billiger, gilt der niedrigere Preis. Danach muss der aktuelle Preis neu bestätigt
 * werden. Gilt für Bezahl- und Kaufknöpfe auf Webseiten und (in KiezStory) für den Wohnturm beim Händler. App Store
 * und Abos, für die das auch galt, sind seit dem 13.12.2026 ausgebaut.
 */
public final class Preisgarantie {
   private static long millis = 5L * 60_000L;

   private Preisgarantie() {
   }

   public static void load(FileConfiguration c) {
      millis = (long)Math.max(1, Math.min(60, c.getInt("rechner.preisgarantie-minuten", 5))) * 60_000L;
   }

   /** Gilt der Preis, der seit {@code seit} (System.currentTimeMillis) angezeigt wird, noch? */
   public static boolean gilt(long seit) {
      return System.currentTimeMillis() - seit <= millis;
   }

   public static int minuten() {
      return (int)(millis / 60_000L);
   }
}
