package de.einfachgame.kieztutorial.anzeige;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Erzeugt Anzeige-Figuren (Display-Entities), die NUR der eine Spieler sieht.
 * Sie werden nicht gespeichert und verschwinden beim Neustart von selbst.
 */
public final class AnzeigeHelfer {

    private static Plugin plugin;
    private static NamespacedKey markierung;

    private AnzeigeHelfer() {}

    public static void init(Plugin p) {
        plugin = p;
        markierung = new NamespacedKey(p, "anzeige");
    }

    public static BlockDisplay block(Player sp, Location ort, BlockData block, Color leuchtFarbe) {
        Location l = ort.clone();
        l.setYaw(0);
        l.setPitch(0);
        BlockDisplay d = l.getWorld().spawn(l, BlockDisplay.class, e -> {
            grundEinstellungen(e);
            e.setBlock(block);
            if (leuchtFarbe != null) {
                e.setGlowing(true);
                e.setGlowColorOverride(leuchtFarbe);
            }
        });
        sp.showEntity(plugin, d);
        return d;
    }

    public static TextDisplay text(Player sp, Location ort) {
        Location l = ort.clone();
        l.setYaw(0);
        l.setPitch(0);
        TextDisplay d = l.getWorld().spawn(l, TextDisplay.class, e -> {
            grundEinstellungen(e);
            e.setBillboard(Display.Billboard.CENTER);
            e.setSeeThrough(true);
            e.setShadowed(true);
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB(150, 0, 0, 0));
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.setLineWidth(240);
        });
        sp.showEntity(plugin, d);
        return d;
    }

    private static void grundEinstellungen(Display e) {
        e.setVisibleByDefault(false);   // nur fuer den einen Spieler
        e.setPersistent(false);         // nicht in der Welt speichern
        e.setBrightness(new Display.Brightness(15, 15)); // immer voll hell
        e.setViewRange(2.0f);
        e.setShadowRadius(0f);
        e.setShadowStrength(0f);
        e.getPersistentDataContainer().set(markierung, PersistentDataType.BYTE, (byte) 1);
    }

    /** Ist das eine Anzeige von diesem Plugin? (fuer Aufraeumen) */
    public static boolean istAnzeige(Entity e) {
        return markierung != null && e.getPersistentDataContainer().has(markierung, PersistentDataType.BYTE);
    }

    public static void weg(Entity e) {
        if (e != null && e.isValid()) e.remove();
    }
}
