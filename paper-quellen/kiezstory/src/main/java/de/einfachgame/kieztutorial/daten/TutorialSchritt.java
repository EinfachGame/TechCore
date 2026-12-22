package de.einfachgame.kieztutorial.daten;

import org.bukkit.Color;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Ein Schritt aus der tutorial.yml. */
public final class TutorialSchritt {

    private final String id;
    private final SchrittTyp typ;
    private final String titel;
    private final String text;
    private final double radius;

    /** Was gesetzt werden soll (Name fuer Anzeigen, z. B. "Stromkabel"). */
    private final String bauName;
    private final String symbol;
    private final Color farbe;
    private final Material boxBlock;
    private final Set<Material> materialien;
    /** TechCore-Kennungen, die als richtig zaehlen (z. B. "cable"). */
    private final Set<String> techcore;

    /** GEHE_ZU: Ziel. */
    private BlockPos ziel;
    /** BAUEN: einzelne Bloecke. LEITUNG: Routenpunkte. */
    private final List<BlockPos> positionen = new ArrayList<>();

    public TutorialSchritt(String id, SchrittTyp typ, String titel, String text, double radius,
                           String bauName, String symbol, Color farbe, Material boxBlock,
                           Set<Material> materialien, Set<String> techcore) {
        this.techcore = techcore;
        this.id = id;
        this.typ = typ;
        this.titel = titel;
        this.text = text;
        this.radius = radius;
        this.bauName = bauName;
        this.symbol = symbol;
        this.farbe = farbe;
        this.boxBlock = boxBlock;
        this.materialien = materialien;
    }

    /** Alle Bloecke, die gefuellt werden muessen (bei LEITUNG die ganze Strecke). */
    public List<BlockPos> zielBloecke() {
        return switch (typ) {
            case BAUEN -> new ArrayList<>(positionen);
            case LEITUNG -> BlockPos.route(positionen);
            case GEHE_ZU -> List.of();
        };
    }

    public boolean istEingerichtet() {
        return typ == SchrittTyp.GEHE_ZU ? ziel != null : !positionen.isEmpty();
    }

    public String id() { return id; }
    public SchrittTyp typ() { return typ; }
    public String titel() { return titel; }
    public String text() { return text; }
    public double radius() { return radius; }
    public String bauName() { return bauName; }
    public String symbol() { return symbol; }
    public Color farbe() { return farbe; }
    public Material boxBlock() { return boxBlock; }
    public Set<Material> materialien() { return materialien; }
    public Set<String> techcore() { return techcore; }

    /** Ist dieser Block richtig fuer den Schritt? */
    public boolean passt(org.bukkit.block.Block b) {
        if (materialien.contains(b.getType())) return true;
        if (techcore.isEmpty()) return false;
        String id = de.einfachgame.kieztutorial.KiezTutorialPlugin.techcoreId.apply(b);
        return id != null && techcore.contains(id);
    }

    /** Fuer Standard-Punkte aus dem Stadtplan (nur im Speicher, nicht in tutorial.yml). */
    public boolean hatEigenePunkte() { return istEingerichtet(); }
    public BlockPos ziel() { return ziel; }
    public void setZiel(BlockPos ziel) { this.ziel = ziel; }
    public List<BlockPos> positionen() { return positionen; }
}
