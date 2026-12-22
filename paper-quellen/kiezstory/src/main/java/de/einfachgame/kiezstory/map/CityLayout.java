package de.einfachgame.kiezstory.map;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Stadtplan: ein Raster aus Häuserblöcken (je 40 x 40) mit 8 Blöcke breiten Straßen dazwischen.
 * Welcher Bezirk wo liegt, steht als Buchstaben-Karte in der config.yml.
 *
 * Maße bei Raster 8:  8 * 48 + 8 = 392 Blöcke pro Seite (plus Stadtmauer außen herum).
 */
public final class CityLayout {

    /** Kantenlänge eines Häuserblocks. */
    public static final int CELL = 40;
    /** Straßenbreite. */
    public static final int ROAD = 8;
    /** Abstand von Straße zu Straße. */
    public static final int PITCH = CELL + ROAD;
    /** Erste Luft-Ebene (auf dieser Höhe steht man). Der Boden liegt eine Ebene tiefer. */
    public static final int GROUND = 64;
    /** Wie weit die Stadtmauer außerhalb liegt. */
    public static final int WALL_OUT = 6;

    public static final String[] DEFAULT_MAP = {
            "IIIOOGKK",
            "IIWWODKK",
            "WWDDDDCC",
            "WWDZHDCP",
            "BBDTZDNN",
            "BBDDDDNN",
            "BBWWPDRR",
            "BBWWPDRR"
    };

    private final int grid;
    private final District[][] cells; // [x][z]

    private CityLayout(District[][] cells) {
        this.grid = cells.length;
        this.cells = cells;
    }

    /**
     * Baut den Plan aus den Zeilen der config.yml. Jede Zeile ist eine Reihe von Norden nach Süden,
     * jeder Buchstabe ein Häuserblock von Westen nach Osten. Leerzeichen werden ignoriert.
     * Bei Fehlern wird die Standard-Karte genommen und eine Warnung zurückgegeben.
     */
    public static CityLayout fromRows(List<String> rows, List<String> warnings) {
        List<String> clean = new ArrayList<>();
        if (rows != null) {
            for (String r : rows) {
                if (r == null) continue;
                String s = r.replace(" ", "").trim();
                if (!s.isEmpty()) clean.add(s);
            }
        }
        if (clean.isEmpty()) {
            return fromRows(List.of(DEFAULT_MAP), warnings);
        }
        int n = clean.size();
        if (n < 3 || n > 10) {
            warnings.add("Bezirks-Karte muss 3 bis 10 Zeilen haben – nehme Standard-Karte.");
            return fromRows(List.of(DEFAULT_MAP), warnings);
        }
        District[][] cells = new District[n][n];
        for (int z = 0; z < n; z++) {
            String row = clean.get(z);
            if (row.length() != n) {
                warnings.add("Zeile " + (z + 1) + " der Bezirks-Karte hat " + row.length()
                        + " Zeichen statt " + n + " – nehme Standard-Karte.");
                return fromRows(List.of(DEFAULT_MAP), warnings);
            }
            for (int x = 0; x < n; x++) {
                District d = District.byLetter(row.charAt(x));
                if (d == null) {
                    warnings.add("Unbekannter Buchstabe '" + row.charAt(x) + "' in Zeile " + (z + 1)
                            + " – wird zu Downtown (D).");
                    d = District.DOWNTOWN;
                }
                cells[x][z] = d;
            }
        }
        return new CityLayout(cells);
    }

    public int grid() { return grid; }

    /** Kantenlänge der ganzen Stadt (ohne Mauer). */
    public int size() { return grid * PITCH + ROAD; }

    public District district(int cx, int cz) {
        if (cx < 0 || cz < 0 || cx >= grid || cz >= grid) return null;
        return cells[cx][cz];
    }

    /** Die mittlere Straße – hier fährt ab Stufe 5 die Hochbahn. */
    public int mainRoad() { return grid / 2; }

    /** Erster Block (Westkante) eines Häuserblocks relativ zum Stadt-Ursprung. */
    public static int cellMin(int c) { return c * PITCH + ROAD; }

    /** Erster Block einer Straße relativ zum Stadt-Ursprung. */
    public static int roadMin(int k) { return k * PITCH; }

    /**
     * "Anker" = erster Block einer zusammenhängenden Gruppe gleicher Bezirke
     * (links und oben ist ein anderer Bezirk). Dort steht das Hauptgebäude.
     */
    public boolean isAnchor(int cx, int cz) {
        District d = district(cx, cz);
        return district(cx - 1, cz) != d && district(cx, cz - 1) != d;
    }

    /** Index der Zelle innerhalb ihrer Bezirks-Gruppe (0 = Anker), für Abwechslung. */
    public int indexInGroup(int cx, int cz) {
        District d = district(cx, cz);
        int i = 0;
        for (int z = 0; z <= cz; z++) {
            for (int x = 0; x < grid; x++) {
                if (z == cz && x >= cx) break;
                if (cells[x][z] == d) i++;
            }
        }
        return i;
    }

    /** Fortlaufende Nummer aller Bauplatz-Zellen (für die Nummerierung der Bauplätze). */
    public int plotCellNumber(int cx, int cz) {
        int i = 0;
        for (int z = 0; z < grid; z++) {
            for (int x = 0; x < grid; x++) {
                if (x == cx && z == cz) return i;
                if (cells[x][z] == District.BAUPLATZ) i++;
            }
        }
        return i;
    }

    /** Bezirk an einer Position relativ zum Ursprung, oder null auf der Straße / außerhalb. */
    public District districtAtRelative(int rx, int rz) {
        if (rx < 0 || rz < 0 || rx >= size() || rz >= size()) return null;
        int cx = rx / PITCH, cz = rz / PITCH;
        if (rx - cx * PITCH < ROAD || rz - cz * PITCH < ROAD) return null;
        return district(cx, cz);
    }

    /** Liefert die Zeilen der aktuellen Karte (zum Anzeigen). */
    public List<String> rows() {
        List<String> out = new ArrayList<>();
        for (int z = 0; z < grid; z++) {
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < grid; x++) sb.append(cells[x][z].letter());
            out.add(sb.toString());
        }
        return out;
    }
}
