package de.einfachgame.kiezstory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerData {
   /** KiezCraft: 2 = Feld im 512er-Raster (vorher 256er-Raster mit Straßen). */
   public static final int FIELD_VERSION = 2;
   public UUID uuid;
   public String name;
   public int plot = -1;
   public int fieldVersion;
   public boolean built;
   /** Alt: Kiezmark lagen früher hier. Seit der KiezCraft-Fassung liegen sie auf dem TechCore-Konto (Bank). */
   public long kiezmark;
   /** Startgeld schon gebucht? */
   public boolean startPaid;
   public int chapter = 1;
   public int quest;
   public int progress;
   public boolean questStarted;
   public List<House> houses = new ArrayList();
   public int lotsUsed;
   public int neubauten;
   public List<int[]> cityNeon = new ArrayList();
   public int taxSeconds = -1;
   public long taxTotal;
   public boolean hasLast;
   public double lastX;
   public double lastY;
   public double lastZ;
   public float lastYaw;
   public float lastPitch;
   /** KiezCraft: Besuche abgelehnt (/techcore besuch aus). */
   public boolean visitsOff;
   /** KiezCraft: hierher führt /techcore verlassen (die Stelle vor dem Betreten der TechCore-Welt). */
   public String backWorld;
   public double backX;
   public double backY;
   public double backZ;
   public float backYaw;
   public float backPitch;
   public transient int powered;
   public transient int residents;
   public transient int customPowered;
   public transient boolean cityOn;
   public transient boolean cityLightsSet;
   public transient boolean cityReady;
   /** Letzter gemessener Auftragsfortschritt (für Seitenleiste und TAB, ohne neu zu zählen). */
   public transient int lastProgress = -1;

   public int completedChapters() {
      return this.chapter - 1;
   }
}
