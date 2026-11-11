package de.einfachgame.techcore.electronics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bauplan eines selbst gebauten Handys oder Tablets aus der Elektronik-Werkbank: Form, Farben, Name und welche
 * Bauteile wo auf der Platine sitzen. Wird als JSON im Gerät gespeichert. Gilt für Server und Client gleich.
 *
 * <p>Was die Bauteile bewirken:
 * <ul>
 *   <li>Prozessor: mehr gleichzeitig offene Apps (2 + 2 je Prozessor)</li>
 *   <li>Speicherchip: mehr Speicher für Dateien und Apps</li>
 *   <li>Antennenmodul: +100 Blöcke Reichweite zum Funkmast je Modul (höchstens 3)</li>
 *   <li>Akkuzelle: Pflicht (das Gerät braucht Strom)</li>
 *   <li>Lautsprecher: Klick- und Nachrichtentöne</li>
 *   <li>LED: Benachrichtigungslicht am Gehäuse</li>
 * </ul>
 */
public final class PhoneDesign {

    public static final int FORM_PHONE = 0;
    public static final int FORM_TABLET = 1;

    /** Bauteile, die auf die Platine gesetzt werden. */
    public static final String[] PARTS = {"cpu", "memory", "battery", "antenna", "speaker", "led"};
    public static final String[] PART_NAMES = {"Prozessor", "Speicherchip", "Akkuzelle", "Antennenmodul",
            "Lautsprecher", "LED"};
    /** Grundfarbe der Bauteile (lässt sich umfärben). */
    public static final int[] PART_COLORS = {0xFF2B2F36, 0xFF1C1C20, 0xFF3E7BD6, 0xFFC9A227, 0xFF3A3A40, 0xFFE53935};
    /** Größe in Feldern (Breite, Tiefe) ohne Drehung. */
    private static final int[][] SIZES = {{2, 2}, {2, 1}, {3, 4}, {1, 2}, {2, 1}, {1, 1}};

    public static final int MAX_NAME = 24;

    public static final class Part {
        public String type;
        public int x;
        public int y;
        public boolean rotated;
        public int color;

        public Part(String type, int x, int y, boolean rotated, int color) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.rotated = rotated;
            this.color = color;
        }

        public int w() {
            int[] s = SIZES[index(type)];
            return rotated ? s[1] : s[0];
        }

        public int h() {
            int[] s = SIZES[index(type)];
            return rotated ? s[0] : s[1];
        }

        public boolean covers(int cx, int cy) {
            return cx >= x && cx < x + w() && cy >= y && cy < y + h();
        }
    }

    public int form = FORM_PHONE;
    public String name = "";
    public int caseColor = 0xFF2C3E50;
    public int frameColor = 0xFFB0B8C4;
    public int boardColor = 0xFF1E7A3C;
    public final List<Part> parts = new ArrayList<>();

    public static int index(String type) {
        for (int i = 0; i < PARTS.length; i++) {
            if (PARTS[i].equals(type)) {
                return i;
            }
        }
        return -1;
    }

    public static int sizeW(String type, boolean rotated) {
        int[] s = SIZES[index(type)];
        return rotated ? s[1] : s[0];
    }

    public static int sizeH(String type, boolean rotated) {
        int[] s = SIZES[index(type)];
        return rotated ? s[0] : s[1];
    }

    /** Platinengröße in Feldern. */
    public int boardW() {
        return form == FORM_TABLET ? 16 : 8;
    }

    public int boardH() {
        return form == FORM_TABLET ? 10 : 14;
    }

    public int count(String type) {
        int n = 0;
        for (Part p : parts) {
            if (p.type.equals(type)) {
                n++;
            }
        }
        return n;
    }

    public Part at(int cx, int cy) {
        for (Part p : parts) {
            if (p.covers(cx, cy)) {
                return p;
            }
        }
        return null;
    }

    /** Passt ein Bauteil an diese Stelle (innerhalb der Platine, nichts im Weg)? */
    public boolean fits(String type, int x, int y, boolean rotated, Part ignore) {
        int w = sizeW(type, rotated);
        int h = sizeH(type, rotated);
        if (x < 0 || y < 0 || x + w > boardW() || y + h > boardH()) {
            return false;
        }
        for (Part p : parts) {
            if (p == ignore) {
                continue;
            }
            if (x < p.x + p.w() && x + w > p.x && y < p.y + p.h() && y + h > p.y) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Werte

    public static final int BASE_STORAGE = 28000;

    /** Speicherplatz in Zeichen. */
    public int storageLimit() {
        return Math.min(BASE_STORAGE, 4000 + 6000 * count("memory"));
    }

    public int rangeBonus() {
        return 100 * Math.min(3, count("antenna"));
    }

    public int maxApps() {
        return 2 + 2 * count("cpu");
    }

    public boolean hasSpeaker() {
        return count("speaker") > 0;
    }

    public int ledColor() {
        for (Part p : parts) {
            if (p.type.equals("led")) {
                return p.color;
            }
        }
        return 0;
    }

    /** Was für den Bau gebraucht wird: Kennung des Gegenstands -> Anzahl. */
    public Map<String, Integer> cost() {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("pcb", 1);
        m.put("phone_case", form == FORM_TABLET ? 2 : 1);
        m.put("display_panel", form == FORM_TABLET ? 2 : 1);
        String[] items = {"cpu", "memory_chip", "battery_cell", "antenna_module", "speaker", "led"};
        for (int i = 0; i < PARTS.length; i++) {
            int n = count(PARTS[i]);
            if (n > 0) {
                m.merge(items[i], n, Integer::sum);
            }
        }
        return m;
    }

    /** Fehlerbeschreibung oder null, wenn der Bauplan in Ordnung ist. */
    public String problem() {
        if (count("cpu") < 1) {
            return "Es fehlt ein Prozessor.";
        }
        if (count("memory") < 1) {
            return "Es fehlt ein Speicherchip.";
        }
        if (count("battery") < 1) {
            return "Es fehlt eine Akkuzelle.";
        }
        if (count("antenna") < 1) {
            return "Es fehlt ein Antennenmodul (für das Netz).";
        }
        if (parts.size() > 40) {
            return "Zu viele Bauteile (höchstens 40).";
        }
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            if (index(p.type) < 0 || !fits(p.type, p.x, p.y, p.rotated, p)) {
                return "Ein Bauteil liegt falsch.";
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ JSON

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("form", form);
        o.addProperty("name", name);
        o.addProperty("case", caseColor);
        o.addProperty("frame", frameColor);
        o.addProperty("board", boardColor);
        JsonArray a = new JsonArray();
        for (Part p : parts) {
            JsonObject j = new JsonObject();
            j.addProperty("t", p.type);
            j.addProperty("x", p.x);
            j.addProperty("y", p.y);
            j.addProperty("r", p.rotated);
            j.addProperty("c", p.color);
            a.add(j);
        }
        o.add("parts", a);
        return o.toString();
    }

    public static PhoneDesign parse(String json) {
        PhoneDesign d = new PhoneDesign();
        if (json == null || json.isBlank()) {
            return d;
        }
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            d.form = o.has("form") && o.get("form").getAsInt() == FORM_TABLET ? FORM_TABLET : FORM_PHONE;
            d.name = o.has("name") ? o.get("name").getAsString() : "";
            if (d.name.length() > MAX_NAME) {
                d.name = d.name.substring(0, MAX_NAME);
            }
            d.caseColor = 0xFF000000 | (o.has("case") ? o.get("case").getAsInt() : d.caseColor);
            d.frameColor = 0xFF000000 | (o.has("frame") ? o.get("frame").getAsInt() : d.frameColor);
            d.boardColor = 0xFF000000 | (o.has("board") ? o.get("board").getAsInt() : d.boardColor);
            if (o.has("parts")) {
                for (JsonElement e : o.getAsJsonArray("parts")) {
                    JsonObject j = e.getAsJsonObject();
                    String t = j.get("t").getAsString();
                    if (index(t) < 0) {
                        continue;
                    }
                    d.parts.add(new Part(t, j.get("x").getAsInt(), j.get("y").getAsInt(),
                            j.has("r") && j.get("r").getAsBoolean(), 0xFF000000 | j.get("c").getAsInt()));
                    if (d.parts.size() >= 60) {
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            return new PhoneDesign();
        }
        return d;
    }

    /** Ein sinnvoller Startbauplan (damit man nicht bei null anfangen muss). */
    public static PhoneDesign starter(int form) {
        PhoneDesign d = new PhoneDesign();
        d.form = form;
        if (form == FORM_TABLET) {
            d.parts.add(new Part("cpu", 7, 4, false, PART_COLORS[0]));
            d.parts.add(new Part("memory", 10, 4, false, PART_COLORS[1]));
            d.parts.add(new Part("battery", 1, 3, false, PART_COLORS[2]));
            d.parts.add(new Part("antenna", 15, 0, false, PART_COLORS[3]));
        } else {
            d.parts.add(new Part("cpu", 3, 3, false, PART_COLORS[0]));
            d.parts.add(new Part("memory", 3, 6, false, PART_COLORS[1]));
            d.parts.add(new Part("battery", 2, 8, false, PART_COLORS[2]));
            d.parts.add(new Part("antenna", 7, 0, false, PART_COLORS[3]));
        }
        return d;
    }
}
