# KiezStory 0.4.0 + TechCore 1.1.0-kc.2

Stand: 13.12.2026. Grundlage ist die fehlerbereinigte KiezCraft-Fassung (KiezStory 0.3.0-kc.1, TechCore 1.1.0-kc.1).
Dazu kommen alle Bausteine aus den anderen Chats und neu: **jeder Spieler hat seine eigene Welt mit seiner Stadt**.

Gebaut mit Java 25 gegen Paper-API 26.3 Build 175, ohne Fehler. **Im Spiel noch nicht getestet** (siehe unten).

## Was im Paket ist

| Datei | Was |
|---|---|
| `KiezStory-0.4.0.jar` | das große Story-Plugin mit allen Bausteinen |
| `TechCore-1.1.0-kc.2.jar` | fehlerbereinigtes TechCore + Funkmast aus TechCore 1.4.0 |
| `KiezStory-0.4.0-Quellcode.zip` | das ganze Gradle-Projekt (beide Plugins), diese Anleitung liegt darin |

Warum nicht TechCore 1.4.0? Die 1.4.0 baut auf der alten 1.3er-Fassung auf (ohne die Fehlerkorrekturen).
Deshalb steckt der Funkmast jetzt in der fehlerbereinigten Fassung. Neuere Dinge aus 1.3 (Ankaufstation,
Umfüllpumpe, Bildschirme, neue Fenster-Hintergründe) sind **nicht** darin.

## Einbauen auf dem Server

1. Server stoppen.
2. Im Ordner `plugins` die alten Dateien `TechCore-…jar` und `KiezStory-…jar` löschen (oder woanders hin verschieben).
3. `TechCore-1.1.0-kc.2.jar` und `KiezStory-0.4.0.jar` in den Ordner `plugins` legen.
4. Einstellungen: Ein laufender Server ergänzt seine alten Dateien nicht von selbst.
   Am einfachsten im Ordner `plugins/KiezStory` die Dateien `config.yml`, `shop.yml` und `quests.yml`
   umbenennen (z. B. in `config-alt.yml`). Beim Start entstehen neue mit allen Abschnitten.
   In `plugins/TechCore/config.yml` unten anfügen:
   ```
   funkmast:
     reichweite: 400
     kiez-welten: 100
     pc-braucht-netz: true
   ```
5. Ports freigeben: **8163** (TechCore-Paket) und **8164** (Kiez-Paket mit Dashboard und Kiosk-Bildern).
6. Server starten. Im Spiel: `/techcore` (oder `/kiez`).

Achtung bei bestehenden Spielständen: Städte aus der alten gemeinsamen Welt werden **nicht** übernommen.
Kapitel, Aufträge und Kiezmark bleiben, die Stadt wird beim nächsten `/techcore` in der eigenen Welt neu gebaut.

## Wie es jetzt zusammenhängt

- **Eigene Welt:** Beim ersten `/techcore` bekommt der Spieler eine eigene Welt (`kiez_<UUID>`), flaches Ödland mit Erzen
  im Boden. Darauf baut **KiezMap** die Cyberpunk-Stadt (ca. 390 × 390 Blöcke). Der Spieler kann beim Bauen zuschauen
  (Leiste oben). Weltgrenze 512 × 512. Leere Welten werden nach 5 Minuten entladen (`welt-entladen-minuten`).
- **Die Stadt wächst mit der Story:** Stufe der Stadt = geschaffte Kapitel (0 bis 6). Neue Bezirke werden aufgebaut,
  es wird heller, später Neon, Hochbahn, Schwebeautos.
  **Maschinen, Kabel, Rohre, volle Kisten und Hausanschlüsse überschreibt der Stadtbau nie.** Normale Blöcke außerhalb
  der Bauplätze und Versorgungsgänge können beim Aufstufen verschwinden (der Spieler bekommt einmal einen Hinweis).
- **Häuser:** Jeder Wohnviertel-Block (W) hat 4 Wohnhäuser. Der Hausanschluss jedes Hauses liegt **unter** dem Haus in
  der Hausanschluss-Kammer der Versorgungsgänge (Einstieg: Falltür an jeder Kreuzung). `/techcore anschluss` zeigt den Weg.
- **Otto und Ottos Kiosk** stehen vor der Werkstatt. Der Kiosk ist der KiezShop-Baustein (Seiten, Blättern,
  Kauf-Bestätigung, mit Kiez-Paket eigener Hintergrund) mit den Waren aus `shop.yml`. Neue Wohntürme kommen auf
  freie Bauplätze.
- **Bedarf:** Strom, Wasser (ab Kapitel 2, Pumpe und Rohre gibt es jetzt in Kapitel 2) und Gas (ab Kapitel 4).
  Mehr erfüllte Bedürfnisse = mehr Steuern.
- **Netz:** Stadt-Webseite (`/webseite`), Internet über Funkmasten (`/funkmast`). Zuschlag und Abzug sind jetzt direkt
  in der Steuer drin (eine Buchung auf dem TechCore-Konto).
- **Dashboard:** Kasten oben in der Mitte (`/kiezhud`). Ohne Paket die Seitenleiste.
- **Tutorial:** startet beim ersten Mal in der fertigen Stadt: Otto → Einstieg in die Gänge → Generator →
  Kabel zum ersten Hausanschluss → zurück zu Otto. Die Punkte rechnet das Plugin selbst aus dem Stadtplan aus.
- **Verkehr:** NPC-Autos ab Stadtstufe 3 auf den Straßen, sie tanken an der Tankstelle. Pro Liter bekommt der
  Stadtbesitzer Kiezmark (`tanken-kiezmark-pro-liter`). Die Autos von KiezMap selbst sind dafür aus.
- **Neue Auftrags-Typen** für `quests.yml`: `WASSER`, `GAS`, `WEBSEITE`, `WEBSEITE_UMZUG`, `FUNKMAST`.
  In Kapitel 2 gibt es einen neuen Auftrag „Versorge 2 Häuser mit Wasser“.

## Befehle

| Befehl | Wer | Was |
|---|---|---|
| `/techcore` (`/kiez`) | alle | in die eigene Stadt; `hilfe` zeigt alles (verlassen, besuchen, shop, auftrag, anschluss, info, konto …) |
| `/webseite` (`/ws`), `/funkmast` (`/fm`) | alle | Stadt-Webseite, Funkmasten |
| `/kiezhud an\|aus\|neu` | alle | Dashboard |
| `/ktut start\|stopp\|weiter …` | alle / Team | Tutorial |
| `/techcore admin …` | Team | Geld, Kapitel, Auftrag überspringen, Figuren, `welt <spieler>`, `stufe <spieler>` |
| `/kiezmap …` (`/km`) | Team | Stadt bauen/aufstufen (`/km tp <spieler>`, `/km stufe <spieler> <0-6>`) |
| `/kverkehr …` (`/kv`) | Team | Straßennetze und Autos |

## Alle geänderten Dateien

Pfade relativ zum Projektordner `quellen`.

**TechCore (`techcore/…`)**

| Datei | Ordner | Neu / ersetzt |
|---|---|---|
| `Funkmast.java`, `FunkmastTile.java`, `FunkmastListener.java` | `src/main/java/de/einfachgame/techcoreplugin/funk/` | neu (aus TechCore 1.4.0) |
| `Kind.java` | `…/techcoreplugin/block/` | ersetzt: Art `RADIO_TOWER` (braucht Strom) |
| `BlockDef.java`, `Blocks.java`, `BlockListener.java` | `…/techcoreplugin/block/` | ersetzt: Funkmast aufstellen, anklicken, PC ohne Netz gesperrt |
| `TileStore.java` | `…/techcoreplugin/tile/` | ersetzt: Funkmast laden; Maschinen speichern, wenn eine Welt entladen wird |
| `TechCorePlugin.java` | `…/techcoreplugin/` | ersetzt: Funkmast-Listener, Welt-Entladen |
| `Worlds.java` | `…/techcoreplugin/` | ersetzt: Welten mit Namensanfang (`kiez_…`) zählen als TechCore-Welten |
| `content.json`, `config.yml`, `techcore-pack.zip` | `src/main/resources/` | ersetzt: Funkmast (Gegenstand, Rezept, Modelle, Reichweite) |
| `build.gradle.kts` | `techcore/` | ersetzt: Version 1.1.0-kc.2 |

**KiezStory (`kiezstory/…`)**, Ordner `src/main/java/de/einfachgame/kiezstory/` wenn nicht anders genannt

| Datei | Neu / ersetzt |
|---|---|
| `KiezWelten.java`, `Stadtplan.java` | neu: eigene Welt pro Spieler; Häuser, Bauplätze, Otto, Tutorial-Punkte, Verkehr aus dem Stadtplan |
| `map/…` (ganzer Ordner) | neu: KiezMap (angepasst: keine gemeinsame Welt, Schutz für Maschinen beim Aufstufen, Erze) |
| `bedarf/…`, `netz/…`, `dashboard/…`, `verkehr/…` | neu: die Bausteine (angepasst an eigene Welten und TechCore-Konto) |
| `de/einfachgame/kieztutorial/…` | neu: Tutorial als Teil von KiezStory (Ordner `src/main/java/de/einfachgame/kieztutorial/`) |
| `KiezStoryPlugin.java`, `FieldGuard.java`, `KiezListener.java`, `CityManager.java`, `DataStore.java`, `PlayerData.java`, `House.java`, `Plots.java`, `QuestManager.java`, `TechCoreCommand.java`, `TechCoreBridge.java` | ersetzt: eigene Welten, Steuern mit Bedarf und Netz, Stadt wächst mit den Kapiteln |
| `Shop.java` | ersetzt: Ottos Kiosk (KiezShop-Oberfläche mit den Story-Waren) |
| `Sidebar.java` | ersetzt: Dashboard oder Seitenleiste |
| `TownBuilder.java`, `KiezGenerator.java` | **entfernt** (die alte 240er-Stadt; jetzt baut KiezMap) |
| `config.yml`, `plugin.yml`, `quests.yml`, `shop.yml` (`src/main/resources/`) | ersetzt |
| `karte.yml`, `netz.yml`, `tutorial.yml`, `tutorial-einstellungen.yml`, `verkehr-einstellungen.yml`, `kiez-dashboard-pack.zip` (`src/main/resources/`) | neu (das Paket enthält jetzt auch die Kiosk-Bilder) |
| `build.gradle.kts` (`kiezstory/`) | ersetzt: Version 0.4.0 |

`TowerBuilder.java` (Wohntürme) ist unverändert und baut jetzt auf den Bauplätzen der KiezMap-Stadt.

## Selbst bauen

IntelliJ: Ordner `quellen` öffnen → rechts **Gradle** → `kiezcraft-techcore` → `Tasks` → `build` → **build** doppelklicken.
Oder im Ordner `quellen` in der Konsole: `gradlew.bat build` (Windows) bzw. `./gradlew build`.
Die Jars liegen danach in `techcore/build/libs/` und `kiezstory/build/libs/`. Java 25 muss installiert sein.

## Noch offen / bitte beim Testen darauf achten

- **Nicht im Spiel getestet.** Am besten zuerst auf dem Testserver: `/techcore`, zuschauen, wie die Stadt gebaut wird,
  dann Tutorial und Kapitel 1 durchspielen. Fehlermeldungen aus der Konsole (`logs/latest.log`) bitte mitschicken.
- **KiezNPC (Otto mit Skin, Sprechblasen) fehlt** – der Baustein war nicht bei den hochgeladenen Dateien.
  Otto und der Kiosk sind deshalb weiter Dorfbewohner.
- Häuser in nicht geladenen Chunks zahlen keine Steuern (war schon vorher so); die Stadt ist größer als früher.
- Die Zapfsäulen für die NPC-Autos und die Wohnturm-Bauplätze sind aus den KiezMap-Maßen berechnet, nicht im Spiel
  ausprobiert. Ein Wohnturm räumt die Randreihe des Bauplatzes frei; beim nächsten Aufstufen zeichnet die Stadt sie neu.
- Von den 6 Kapiteln sind weiterhin 2 geschrieben.
- Eine geänderte Bezirks-Karte (`karte.yml`) verschiebt Häuser bestehender Städte – erst ändern, bevor gespielt wird.
- Das Kiez-Paket macht weiße Bossleisten unsichtbar (wie beim Dashboard-Baustein).
