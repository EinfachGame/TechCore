package de.einfachgame.kieztutorial.anzeige;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein schwebender 3D-Pfeil vor dem Spieler, der immer zum Ziel zeigt.
 * Er besteht aus drei leuchtenden Block-Stuecken: Schaft + zwei Spitzen-Balken.
 */
public final class Wegpfeil {

    private static final float DICKE = 0.13f;

    private final Player spieler;
    private final BlockData block;
    private final Color farbe;
    private final float groesse;
    private final double abstand;

    private final List<BlockDisplay> teile = new ArrayList<>();
    private final List<Matrix4f> formen = new ArrayList<>();

    public Wegpfeil(Player spieler, Material block, Color farbe, float groesse, double abstand) {
        this.spieler = spieler;
        this.block = block.createBlockData();
        this.farbe = farbe;
        this.groesse = groesse;
        this.abstand = abstand;

        // Pfeil zeigt in seiner Grundform nach +Z.
        // Schaft
        formen.add(teil(new Vector3f(0, 0, -0.15f), 0f, new Vector3f(DICKE, DICKE, 0.9f)));
        // Spitze: zwei Balken, die sich vorne bei z = 0.6 treffen
        float halbLaenge = 0.25f;
        float s = (float) Math.sin(Math.toRadians(45)) * halbLaenge;
        formen.add(teil(new Vector3f(s, 0, 0.6f - s), (float) Math.toRadians(135), new Vector3f(DICKE, DICKE, 0.5f)));
        formen.add(teil(new Vector3f(-s, 0, 0.6f - s), (float) Math.toRadians(-135), new Vector3f(DICKE, DICKE, 0.5f)));
    }

    /** Form eines Teils: verschieben, um Y drehen, skalieren, Block-Mitte auf 0 setzen. */
    private Matrix4f teil(Vector3f pos, float drehungY, Vector3f mass) {
        return new Matrix4f()
                .scale(groesse)
                .translate(pos)
                .rotateY(drehungY)
                .scale(mass)
                .translate(-0.5f, -0.5f, -0.5f);
    }

    /** Pfeil vor den Spieler setzen und auf das Ziel ausrichten. */
    public void zeigeAuf(Location ziel, long tick) {
        Location auge = spieler.getEyeLocation();
        Vector blick = auge.getDirection().setY(0);
        if (blick.lengthSquared() < 1.0E-4) blick = new Vector(0, 0, 1);
        blick.normalize();

        // leichtes Auf-und-Ab-Schweben
        double schweben = Math.sin(tick / 8.0) * 0.06;
        Location ort = auge.clone().add(blick.multiply(abstand)).add(0, -0.75 + schweben, 0);

        Vector richtung = ziel.toVector().subtract(ort.toVector());
        if (richtung.lengthSquared() < 1.0E-4) return;
        richtung.normalize();
        Quaternionf drehung = new Quaternionf().rotationTo(
                new Vector3f(0, 0, 1),
                new Vector3f((float) richtung.getX(), (float) richtung.getY(), (float) richtung.getZ()));

        boolean neu = teile.isEmpty() || !teile.get(0).isValid()
                || teile.get(0).getWorld() != ort.getWorld();
        if (neu) {
            entfernen();
            for (int i = 0; i < formen.size(); i++) {
                BlockDisplay d = AnzeigeHelfer.block(spieler, ort, block, farbe);
                d.setTeleportDuration(2);
                teile.add(d);
            }
        }

        for (int i = 0; i < teile.size(); i++) {
            BlockDisplay d = teile.get(i);
            Matrix4f m = new Matrix4f().rotate(drehung).mul(formen.get(i));
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(neu ? 0 : 3);
            d.setTransformationMatrix(m);
            if (!neu) d.teleport(ort.clone().setDirection(new Vector(0, 0, 1)));
        }
    }

    public boolean sichtbar() {
        return !teile.isEmpty();
    }

    public void entfernen() {
        teile.forEach(AnzeigeHelfer::weg);
        teile.clear();
    }
}
