package de.einfachgame.techcore.client.os;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Der "Festplatteninhalt" eines PCs: Benutzername, Hintergrund, installierte Apps und Dateien. Er liegt im PC-Block
 * (auf dem Server) als JSON-Text und wird beim Öffnen geladen und nach Änderungen gespeichert.
 */
public final class OsStorage {

    public static final int MAX_FILES = 40;
    public static final int MAX_FILE_LENGTH = 2000;

    public String user = "Benutzer";
    public int wallpaper = 0;
    public int accent = 0;
    public final Set<String> apps = new LinkedHashSet<>();
    public final Map<String, String> files = new LinkedHashMap<>();
    public int highscoreSnake = 0;
    public int highscore2048 = 0;
    /** Daten weiterer Apps (Lesezeichen, Rekorde, Einstellungen ...). */
    public JsonObject data = new JsonObject();

    public static OsStorage parse(String json) {
        OsStorage s = new OsStorage();
        try {
            JsonObject o = JsonParser.parseString(json == null || json.isBlank() ? "{}" : json).getAsJsonObject();
            if (o.has("user")) {
                s.user = o.get("user").getAsString();
            }
            if (o.has("wallpaper")) {
                s.wallpaper = o.get("wallpaper").getAsInt();
            }
            if (o.has("accent")) {
                s.accent = o.get("accent").getAsInt();
            }
            if (o.has("snake")) {
                s.highscoreSnake = o.get("snake").getAsInt();
            }
            if (o.has("2048")) {
                s.highscore2048 = o.get("2048").getAsInt();
            }
            if (o.has("data") && o.get("data").isJsonObject()) {
                s.data = o.getAsJsonObject("data");
            }
            if (o.has("apps")) {
                for (JsonElement e : o.getAsJsonArray("apps")) {
                    s.apps.add(e.getAsString());
                }
            }
            if (o.has("files")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("files").entrySet()) {
                    s.files.put(e.getKey(), e.getValue().getAsString());
                }
            }
            if (!o.has("files")) {
                s.files.put("Willkommen.txt", "Willkommen bei TechOS!\n\nDoppelklick auf ein Symbol öffnet eine App. "
                        + "Fenster kannst du an der Titelleiste verschieben. Im App Store gibt es weitere Apps.\n"
                        + "Rechtsklick auf den Desktop zeigt ein Menü.");
            }
        } catch (RuntimeException e) {
            // kaputter Speicher: mit leerem PC weitermachen
        }
        return s;
    }

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("user", user);
        o.addProperty("wallpaper", wallpaper);
        o.addProperty("accent", accent);
        o.addProperty("snake", highscoreSnake);
        o.addProperty("2048", highscore2048);
        JsonArray a = new JsonArray();
        apps.forEach(a::add);
        o.add("apps", a);
        JsonObject f = new JsonObject();
        files.forEach(f::addProperty);
        o.add("files", f);
        o.add("data", data);
        return o.toString();
    }

    public int getInt(String key, int def) {
        return data.has(key) ? data.get(key).getAsInt() : def;
    }

    public void putInt(String key, int value) {
        data.addProperty(key, value);
    }

    public String getString(String key, String def) {
        return data.has(key) ? data.get(key).getAsString() : def;
    }

    public void putString(String key, String value) {
        data.addProperty(key, value);
    }

    /** Neuen freien Dateinamen finden ("Neu.txt", "Neu 2.txt", ...). */
    public String freeName(String base, String ext) {
        String name = base + ext;
        int i = 2;
        while (files.containsKey(name)) {
            name = base + " " + i + ext;
            i++;
        }
        return name;
    }
}
