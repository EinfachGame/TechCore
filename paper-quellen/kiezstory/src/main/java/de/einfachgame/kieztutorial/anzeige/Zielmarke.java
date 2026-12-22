package de.einfachgame.kieztutorial.anzeige;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/**
 * Markiert ein Ziel: eine duenne leuchtende Lichtsaeule nach oben
 * (durch Waende sichtbar) und ein Schild mit Name und Entfernung.
 */
public final class Zielmarke {

    private final Player spieler;
    private final float hoehe;

    private BlockDisplay saeule;
    private TextDisplay schild;
    private Location ziel;
    private Color farbe;
    private Material saeulenBlock;

    public Zielmarke(Player spieler, float hoehe) {
        this.spieler = spieler;
        this.hoehe = hoehe;
    }

    /**
     * @param fuss Punkt, an dem die Saeule unten startet (Mitte des Zielblocks)
     */
    public void setze(Location fuss, Color farbe, Material saeulenBlock, Component text) {
        boolean ortGeaendert = ziel == null || ziel.getWorld() != fuss.getWorld()
                || ziel.distanceSquared(fuss) > 0.01;
        boolean aussehenGeaendert = !farbe.equals(this.farbe) || saeulenBlock != this.saeulenBlock;

        if (saeule == null || !saeule.isValid() || schild == null || !schild.isValid()
                || aussehenGeaendert || (ortGeaendert && ziel != null && ziel.getWorld() != fuss.getWorld())) {
            entfernen();
            this.farbe = farbe;
            this.saeulenBlock = saeulenBlock;
            saeule = AnzeigeHelfer.block(spieler, fuss, saeulenBlock.createBlockData(), farbe);
            saeule.setTransformationMatrix(new Matrix4f()
                    .translate(-0.08f, 0.6f, -0.08f)
                    .scale(0.16f, hoehe, 0.16f));
            schild = AnzeigeHelfer.text(spieler, fuss.clone().add(0, 1.6, 0));
            schild.setTransformationMatrix(new Matrix4f().scale(1.3f));
            ziel = fuss.clone();
        } else if (ortGeaendert) {
            saeule.teleport(fuss);
            schild.teleport(fuss.clone().add(0, 1.6, 0));
            ziel = fuss.clone();
        }
        schild.text(text);
    }

    public void entfernen() {
        AnzeigeHelfer.weg(saeule);
        AnzeigeHelfer.weg(schild);
        saeule = null;
        schild = null;
        ziel = null;
    }
}
