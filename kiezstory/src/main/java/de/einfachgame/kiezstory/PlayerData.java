package de.einfachgame.kiezstory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Alles, was KiezStory pro Spieler speichert (Datei: plugins/KiezStory/spieler/<uuid>.json). */
public class PlayerData {

    public UUID uuid;
    public String name;

    public int plot = -1;          // Nummer des Grundstücks, -1 = noch keins
    public boolean built;          // Stadt fertig gebaut
    public long kiezmark;

    public int chapter = 1;        // aktuelles Kapitel
    public int quest;              // Nummer des Auftrags im Kapitel
    public int progress;           // Fortschritt bei Gespräch / Liefern
    public boolean questStarted;   // Auftragstext schon gezeigt (und Geschenke gegeben)

    public List<House> houses = new ArrayList<>();
    public int lotsUsed;           // bebaute Bauplätze
    public int neubauten;          // gekaufte Wohntürme
    public List<int[]> cityNeon = new ArrayList<>(); // Neon der Stadt (Werbetafeln, Hochbahn ...)

    public int taxSeconds = -1;    // Sekunden bis zur nächsten Steuerzahlung
    public long taxTotal;          // insgesamt erhaltene Steuern

    // letzte Position in der Kiez-Welt
    public boolean hasLast;
    public double lastX, lastY, lastZ;
    public float lastYaw, lastPitch;

    // wird nicht gespeichert, nur berechnet
    public transient int powered;
    public transient int residents;
    public transient int customPowered;
    public transient boolean cityOn;
    public transient boolean cityLightsSet;
    public transient boolean cityReady; // erste Prüfung nach dem Betreten schon gelaufen

    public int completedChapters() {
        return chapter - 1;
    }
}
