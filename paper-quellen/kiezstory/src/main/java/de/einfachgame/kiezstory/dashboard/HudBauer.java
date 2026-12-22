package de.einfachgame.kiezstory.dashboard;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Baut den Text für die Bossleiste zusammen.
 * Der "Text" besteht aus Bildern (Kasten, Symbole, Balken) aus dem Ressourcenpaket
 * und aus Zeilen in verschobenen Schriften. Mit unsichtbaren Leerzeichen
 * (positive und negative Breite) wird alles an die richtige Stelle geschoben.
 */
final class HudBauer {

    static final Key HUD = Key.key("kiez", "hud");
    static final Key ZEILE1 = Key.key("kiez", "hud_zeile1");
    static final Key ZEILE2 = Key.key("kiez", "hud_zeile2");
    static final Key ZEILE3 = Key.key("kiez", "hud_zeile3");

    // Zeichen aus assets/kiez/font/hud.json
    static final char KASTEN = '';
    static final char SYMBOL_KIEZMARK = '';
    static final char SYMBOL_EINWOHNER = '';
    static final char SYMBOL_STROM = '';
    static final char SYMBOL_STEUER = '';
    static final char SYMBOL_AUFTRAG = '';
    static final char BALKEN_0 = ''; // bis '' (21 Stufen)

    // Breiten (vom Pack-Generator ausgerechnet, Bildbreite + 1)
    static final int KASTEN_BREITE = 221;
    static final int SYMBOL_BREITE = 10;
    static final int BALKEN_BREITE = 161;

    private final TextComponent.Builder out = Component.text();
    private int x;

    /** Ein Bild-Zeichen aus der HUD-Schrift (ohne Schatten, damit die Farben sauber bleiben). */
    HudBauer bild(char c, int breite) {
        out.append(Component.text(String.valueOf(c))
                .font(HUD)
                .color(NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none()));
        x += breite;
        return this;
    }

    /** Normaler Text in einer der drei Zeilen-Schriften. */
    HudBauer text(String s, Key zeile, TextColor farbe) {
        out.append(Component.text(s).font(zeile).color(farbe));
        x += TextBreite.von(s);
        return this;
    }

    /** Springt an eine Position (in Pixeln, gemessen vom linken Rand des Kastens). */
    HudBauer gehe(int ziel) {
        return schiebe(ziel - x);
    }

    /** Schiebt um dx Pixel nach rechts (positiv) oder links (negativ). */
    HudBauer schiebe(int dx) {
        if (dx == 0) {
            return this;
        }
        StringBuilder sb = new StringBuilder();
        int rest = Math.abs(dx);
        char basis = dx < 0 ? '' : '';
        for (int bit = 8; bit >= 0; bit--) {
            int wert = 1 << bit;
            while (rest >= wert) {
                sb.append((char) (basis + bit));
                rest -= wert;
            }
        }
        out.append(Component.text(sb.toString()).font(HUD));
        x += dx;
        return this;
    }

    int position() {
        return x;
    }

    Component fertig() {
        // Am Ende genau am rechten Kastenrand stehen, damit alles mittig bleibt
        gehe(KASTEN_BREITE);
        return out.build();
    }
}
