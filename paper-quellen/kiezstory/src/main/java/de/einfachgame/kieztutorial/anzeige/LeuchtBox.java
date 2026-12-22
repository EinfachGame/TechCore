package de.einfachgame.kieztutorial.anzeige;

import de.einfachgame.kieztutorial.daten.BlockPos;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.joml.Matrix4f;

/**
 * Eine leuchtende, umrandete Box genau an der Stelle, wo ein Block hin soll.
 * Sie pulsiert sanft und kann kurz rot (falsch) blinken.
 */
public final class LeuchtBox {

    private static final Color ROT = Color.fromRGB(0xFF3030);

    private final BlockDisplay anzeige;
    private final BlockData normalBlock;
    private final Color normalFarbe;
    private int blinkTicks;

    public LeuchtBox(Player spieler, World welt, BlockPos pos, Material boxBlock, Color farbe) {
        this.normalBlock = boxBlock.createBlockData();
        this.normalFarbe = farbe;
        this.anzeige = AnzeigeHelfer.block(spieler, pos.ecke(welt), normalBlock, farbe);
        anzeige.setTransformationMatrix(form(0.98f));
    }

    private static Matrix4f form(float s) {
        return new Matrix4f()
                .translate(0.5f, 0.5f, 0.5f)
                .scale(s)
                .translate(-0.5f, -0.5f, -0.5f);
    }

    /** Sanftes Pulsieren zwischen gross und klein. */
    public void puls(boolean gross) {
        if (!anzeige.isValid()) return;
        anzeige.setInterpolationDelay(0);
        anzeige.setInterpolationDuration(20);
        anzeige.setTransformationMatrix(form(gross ? 1.0f : 0.82f));
    }

    public void blinkeFalsch() {
        blinke(Material.RED_STAINED_GLASS, ROT);
    }

    private void blinke(Material m, Color c) {
        if (!anzeige.isValid()) return;
        anzeige.setBlock(m.createBlockData());
        anzeige.setGlowColorOverride(c);
        blinkTicks = 20;
    }

    /** Jeden Tick aufrufen, setzt das Blinken wieder zurueck. */
    public void tick() {
        if (blinkTicks > 0 && --blinkTicks == 0 && anzeige.isValid()) {
            anzeige.setBlock(normalBlock);
            anzeige.setGlowColorOverride(normalFarbe);
        }
    }

    public boolean gueltig() {
        return anzeige.isValid();
    }

    public void entfernen() {
        AnzeigeHelfer.weg(anzeige);
    }
}
