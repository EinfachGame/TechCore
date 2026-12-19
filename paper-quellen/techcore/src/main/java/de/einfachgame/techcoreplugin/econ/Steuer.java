package de.einfachgame.techcoreplugin.econ;

import java.util.UUID;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * KiezCraft (Christoph 13.12.2026): "Wir reduzieren die Steuern auf 2% wie überall auf dem Server."
 *
 * Wie auf dem restlichen Server: Verkäufe tragen Steuer (dort die Shopkiste, economy.steuer.shop = 2 %), Überweisungen
 * zwischen Spielern sind steuerfrei (wie /pay). In TechCore sind Verkäufe die Bezahl- und Kaufknöpfe auf Webseiten;
 * die 10 % Provision des App Stores sind mit dem App Store weggefallen. Der Käufer zahlt den vollen Preis, der Verkäufer
 * bekommt den Preis abzüglich Steuer, die Steuer verschwindet aus dem Spiel (keine Serverkasse, wie im Modul economy).
 * Kiezmark sind ganze Zahlen: Die Steuer wird abgerundet, bei 2 % fällt unter 50 Kiezmark keine an.
 */
public final class Steuer {
   private static int prozent = 2;

   private Steuer() {
   }

   public static void load(FileConfiguration c) {
      prozent = Math.max(0, Math.min(50, c.getInt("rechner.steuer-prozent", 2)));
   }

   public static int prozent() {
      return prozent;
   }

   /** Steuer auf einen Verkauf über {@code betrag} Kiezmark, abgerundet. */
   public static long von(long betrag) {
      return betrag <= 0L ? 0L : betrag * (long)prozent / 100L;
   }

   /**
    * Verkauf: {@code kaeufer} zahlt {@code betrag}, {@code verkaeufer} bekommt {@code betrag} minus Steuer.
    *
    * @return die abgezogene Steuer (0 oder mehr), oder -1, wenn nichts gebucht wurde (zu wenig Geld, Betrag ungültig,
    *         Käufer = Verkäufer)
    */
   public static long verkauf(UUID kaeufer, UUID verkaeufer, long betrag, String textKaeufer, String textVerkaeufer) {
      if (betrag > 0L && !kaeufer.equals(verkaeufer) && Bank.balance(kaeufer) >= betrag) {
         long steuer = von(betrag);
         Bank.add(kaeufer, -betrag, textKaeufer);
         Bank.add(verkaeufer, betrag - steuer, textVerkaeufer + (steuer > 0L ? " (abzüglich " + steuer + " Steuer)" : ""));
         return steuer;
      } else {
         return -1L;
      }
   }
}
