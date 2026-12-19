# TechCore 1.1.0-kc.1 und KiezStory 0.3.0-kc.1 (KiezCraft-Fassung)

Stand 13.12.2026. Deine Plugins TechCore 1.1.0 und KiezStory 0.3.0, überarbeitet für den KiezCraft-Server. Die
Änderungen hat Claude (KI-Assistent von Anthropic) im Auftrag von Christoph gemacht; wo Christoph etwas entschieden
hat, steht es dabei. Fragen bitte an Christoph.

## Was im Paket ist

| Datei | Inhalt |
|---|---|
| `jars/TechCore-1.1.0-kc.1.jar` | genau die Fassung, die seit 13.12. auf dem KiezCraft-Testserver läuft (SHA-256 `40aecbad8ac9fbad…`) |
| `jars/KiezStory-0.3.0-kc.1.jar` | ebenso (SHA-256 `883a8f9c19e6c2d8…`) |
| `aenderungen-kc1.diff` | alle Änderungen gegen dein Original, Zeile für Zeile (68 Dateien) |
| `quellen/` | das ganze Gradle-Projekt mit beiden Modulen, baubar (siehe unten) |

## Wichtig zum Diff

Dein Quellcode lag uns nicht vor. Die Jars wurden mit Fernflower dekompiliert und von Hand wieder lauffähig gemacht.
Der Diff vergleicht mit diesem dekompilierten Stand, nicht mit deinem echten Quelltext. Er enthält deshalb auch reine
Dekompilier-Korrekturen (Generics, Klammern um `case`-Blöcke, Hilfsvariablen wie `var10000`), die du übergehen kannst.

Fast jede echte Änderung trägt einen Kommentar mit `KiezCraft:` (106 Stellen in 36 Dateien). Für deine neue Version
am einfachsten die Abschnitte unten durchgehen und die Stellen per Suche nach „KiezCraft“ finden.

## 1. Fehler behoben (vermutlich auch für dich interessant)

**Dupes**
- Maschinen-Fenster (`gui/Gui`): Klicks mit Bündeln oder unbekannten Klickarten legten fremde Items in Ausgabeplätze,
  die Maschine vermehrte sie (Raffinerie). Jetzt sind nur bekannte Klickarten erlaubt, hineingelegt wird nur, was der
  Platz annimmt. `oil/RefineryTile` stapelt nur noch auf denselben Gegenstand.
- Zapfsäule (`oil/GasPumpTile`): Eine Füllung füllte einen ganzen Kanister-Stapel. Kanister sind jetzt nicht mehr
  stapelbar (`Items`), die Zapfsäule nimmt nur einen.
- Code-Truhe (`security/CodeChestTile`): Blieb das Lager-Fenster beim Entladen des Chunks offen, ließen sich Items aus
  der alten Kopie nehmen. Jetzt schließt `TileStore` alle Fenster, bevor ein Chunk entladen wird.
- Hausanschluss (KiezStory `KiezListener`): Abbauen gab den Hausanschluss zurück, und TechCore warf zusätzlich ein Kabel ab.
- Brennstäbe (`reactor/FuelCell`): Ein Stapel teilte sich den Verschleiß. Jetzt beginnt der nächste Stab bei 100 %.

**Datenverlust**
- `tile/TileStore`: Maschinendaten in Chunks, die in dieser Laufzeit nie geladen wurden, und unbekannte Einträge (z. B.
  aus einer anderen Version) wurden beim Speichern gelöscht. Jetzt bleiben sie unverändert erhalten.
- Rechner- und Datenbankdaten über 65.535 Bytes wurden leer gespeichert (Grenze für Texte im PersistentDataContainer).
  Jetzt werden sie gepackt als Byte-Array gespeichert (`tile/Packed`), unlesbare Daten bleiben roh erhalten
  (`dev/ComputerTile`, `dev/NetDeviceTile`).
- Kaputte JSON-Dateien (`econ/JsonStore`, `econ/Bank`, `dev/Sites`) wurden beim nächsten Speichern mit dem Rest
  überschrieben. Jetzt wird eine Kopie `.kaputt-<Zeit>` angelegt und die Datei bis zum Neustart nicht überschrieben.
- Ein Fehler beim Speichern brach den ganzen TechCore-Takt ab (`TechCorePlugin`).

**Spielregeln**
- Reaktor (`reactor/ControllerTile`): Ausgeschaltet heizte er weiter, ohne Brennstoff zu verbrauchen (ein Stab lieferte
  endlos Dampf und Strom). Die Kernschmelze hatte keine Obergrenze, ein riesiger Reaktor legte den Server lahm; die
  Explosion ist jetzt auf Stärke 10 begrenzt.
- Stromzähler (`energy/MeterTile`): Er lieferte vor dem Bezahlen, Kündigen löschte die offene Rechnung, und
  Preisänderungen galten sofort für laufende Verträge. Jetzt wird nur geliefert, was gedeckt ist, beim Kündigen wird der
  Rest abgerechnet, und es gilt der Preis bei Vertragsschluss.
- Eine normale gewachste Kupfertür wurde zur Code-Tür, auch per Werfer (`block/BlockListener`).
- Maschinen und Autos ließen sich benutzen, obwohl ein anderes Plugin den Klick abgelehnt hatte (`BlockListener`, `car/CarManager`).
- Menütexte über 30 Zeilen und überlange Wörter ohne Leerzeichen (`ui/Menu`).
- Ein Wohnturm-Neubau riss Maschinen und volle Kisten ab (KiezStory `TowerBuilder`).
- Reaktorkristall-Erz entstand in allen Welten (`TechCorePlugin`), jetzt nur in neuen Chunks der TechCore-Welt.

## 2. Rechner und Webseiten: Grenzen

- Browser (`dev/Browser`): höchstens 50 Buchseiten und 60 Links je Anzeige. Vorher wurde ab Seite 50 ein Puffer nie
  geleert, jede weitere Seite enthielt alles davor. Lange Absätze werden auf Seiten verteilt (vorher nach etwa 260
  Zeichen abgeschnitten), höchstens eine Seite je Sekunde und Spieler, Klick-Knöpfe verfallen früher (Paper hält jeden
  Klick bis zum Ablauf im Speicher), ein zu großes Buch gibt eine Meldung statt eines Fehlers im Log.
- Programme (`dev/DevNet`, `dev/ProgramVm`, `dev/ComputerTile`): Rechengrenze von 1.200 Schritten je Spieler und 8.000
  insgesamt je Takt. `monitor` läuft über das Netz (Bandbreite), Funktionen mit Koordinaten laden keine Chunks mehr,
  Router haben höchstens 64 Kanäle, ihre Postfächer verschwinden mit dem Router. Programme haben höchstens 12.000
  Zeichen. `user` zeigt keine Zuschauer und keine unsichtbaren Spieler.
- Fremde Rechner (`dev/Desktop`, `dev/ComputerTile`): Stoppen, Konsole, Variablen sowie Programme öffnen und kopieren
  nur noch für den Besitzer oder einen Admin.
- Nachrichten (`econ/Inbox`): höchstens 5 je Minute an denselben Empfänger und 20 je Minute an einen Empfänger
  insgesamt, 240 Zeichen je Zeile. Eingaben werden bereinigt (`ui/Ask`: Steuer-, Richtungs- und private Zeichen),
  Menünamen haben höchstens 60 Zeichen.
- Webseiten (`dev/Sites`, `dev/Desktop`): Der Besitzer kann Gästebucheinträge löschen (vorher gar nicht). Besuche
  zählen einmal je Spieler, Seite und Tag.
- Ein Monitor erzeugte nach dem Laden des Chunks eine zweite Textanzeige (`dev/NetDeviceTile`).
- Werkzeuge für das Team (`dev/Moderation`): `/techcoreadmin webseiten | webseite … | posteingang …`.
- Bank (`econ/Bank`): Ein Name gehört nur einem Konto. Überweisungen landen nach einem Namenswechsel beim richtigen Spieler.

## 3. Notenblock-Schutz statt Paper-Einstellung

Das Original schrieb beim Start `disable-noteblock-updates: true` in die Paper-Config. Das wirkt serverweit:
Notenblock-Musik und Redstone an Notenblöcken gehen dann in keiner Welt mehr. Jetzt schützt TechCore seine Blöcke
selbst (`BlockListener.onPhysics`, nur in TechCore-Welten). Ändert sich der Block darüber oder darunter, setzt es den
alten Zustand im selben Tick zurück. Die Paper-Einstellung wird nur noch gelesen, ist sie an, steht ein Hinweis im Log.

## 4. Ressourcenpaket

- Zwei Teile (`pack/PackServer`): Teil 1 (Items im Namensraum `techcore`) bekommt jeder beim Login, Teil 2 (Notenblock
  und gewachste Kupfertüren unter `assets/minecraft`) nur in der TechCore-Welt; beim Verlassen wird er entfernt. So
  sehen Notenblöcke und Kupfertüren in den anderen Welten normal aus.
- Feste Zeitstempel im Zip: Das Paket hat nach jedem Neustart dieselbe Prüfsumme, der Client lädt es nicht neu.
- Der Webserver bindet an `server-ip`, wenn eine gesetzt ist. `/techcoreadmin pack info` zeigt Port und Adresse,
  `pack port <zahl>` wechselt den Port im laufenden Betrieb.

## 5. Nur für KiezCraft (für dich vermutlich nicht passend)

- TechCore wirkt nur in eigenen Welten (`Worlds`, Config `welten`). Das Inventar ist serverweit gemeinsam, Teile lassen
  sich handeln, funktionieren aber nur dort.
- KiezStory: eigene Welt `techcore` statt `kiez`, Felder von 512 × 512 Blöcken (eine Regionsdatei je Feld) wie in
  unserem Prison-Modus, Feldschutz `FieldGuard` (nichts wirkt über die Feldgrenze: Wasser, Lava, Feuer, Kolben,
  Explosionen, Atombombe, Kernschmelze, Autos, Programme, Router, Terminals), eine eigene Weltgrenze je Spieler,
  Besuche (`/techcore besuchen`, `besuch an|aus`). Der Befehl heißt `/techcore` statt `/kiez`, TechCores eigener
  Befehl `/techcoreadmin`. Städte werden nacheinander gebaut, nie zwei gleichzeitig.
- Eine Währung für den ganzen Modus: Kiezmark auf dem TechCore-Konto (Bank, Geldautomat), getrennt von der
  Server-Währung Groschen. Alte KiezStory-Kiezmark werden einmal aufs Konto gebucht.
- Rechner: App Store, eigene Apps und Abos ausgebaut (Christoph: „Apps uind Websiten sind für RP gedacht, das haben wir
  nicht“, danach „Websiten beibehalten, abos entfernen.“). Dafür gibt es eine Statistik (Stadt, Strom, Akkus,
  Verbraucher, Tanks im eigenen Feld, neue Methode `Tile.leistung()`).
- 2 % Steuer auf Verkäufe über Webseiten (`econ/Steuer`), wie bei der Shopkiste auf unserem Server.
- Preisgarantie (`dev/Preisgarantie`): Der angezeigte Preis gilt, solange man im selben Menü bleibt (höchstens 5 Minuten).
- PlaceholderAPI-Platzhalter `%techcore_…%` für das Scoreboard (`TechCorePlaceholder`).

## 6. Noch offen

- Autos fahren durch Wände.
- Maschinen laden beim Arbeiten Chunks.
- Beim Abbauen einer Maschine gehen Flüssigkeiten und Rohstoffe im Inneren verloren.
- Der Generator verbrennt jeden Brennstoff gleich lang.
- Steuern für Häuser in nicht geladenen Chunks.
- LAUFEN-Aufträge sind nur über einen Zeitversatz entschärft.
- Reste von Autos und Figuren können liegen bleiben.
- Von den 6 Kapiteln sind 2 vorhanden.

Ein Bedrock-Paket mit Geyser-Zuordnungen, erzeugt aus deinem Ressourcenpaket, gibt es ebenfalls. Es ist nicht in
diesem Paket und noch nirgends eingebaut. Bei Bedarf bei Christoph fragen.

## Bauen

Java 25. Im Ordner `quellen`: `gradlew build`. Die Jars liegen danach in `techcore/build/libs/` und
`kiezstory/build/libs/`. Gebaut wird gegen Paper-API 26.3 Build 175, einen anderen Build wählst du mit
`-PpaperApi=<Version>`.
