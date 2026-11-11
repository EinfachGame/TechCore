# TechCore 0.8.0

Eine einfache Technik-Mod für Minecraft Java 1.21.10 (Fabric). Alles zeigt seinen Zustand als Zahl, Balken und Klartext. Nichts verdoppelt Gegenstände und nichts erzeugt Energie aus dem Nichts.

**Wichtig:** Dieser Stand baut fehlerfrei (Java 21, Gradle 9.2.1, Fabric Loom 1.14.10, Fabric API 0.138.3+1.21.10). Im Spiel wurde bisher nur Version 0.3.1 gestartet, sie stürzte beim Betreten einer Welt ab (Ursache gefunden, in 0.3.2 behoben). **0.3.2 bis 0.8.0 wurden noch nicht im Spiel getestet.** Die Testliste unten ist dafür gedacht.

## Voraussetzungen

- Minecraft Java 1.21.10 mit Fabric Loader 0.17.2 oder neuer
- Fabric API 0.138.3+1.21.10
- Java 21

## Bauen ohne IntelliJ (Doppelklick)

Voraussetzung: Java 21 (JDK) ist installiert und Internet ist da. Doppelklick auf `BAUEN.bat` im Projektordner. Die Datei lädt beim ersten Mal Gradle 9.2.1 herunter, baut die Mod und legt die fertige JAR in `READY-TO-COPY`. Das Protokoll steht in `build-log.txt`.

## Bauen (IntelliJ IDEA)

1. Ordner dieses Projekts in IntelliJ öffnen (Datei → Öffnen → Ordner mit `build.gradle` wählen).
2. Einstellungen → Build, Execution, Deployment → Build Tools → Gradle → "Gradle JVM" auf Java 21 stellen.
3. Rechts im Gradle-Fenster auf "Alle Gradle-Projekte neu laden" klicken (Kreispfeile) und warten.
4. Gradle → techcore → Tasks → build → **build** doppelklicken.
5. Die fertige Datei liegt in `build/libs/techcore-0.8.0.jar`. **Nicht** die Datei mit `-sources` im Namen.
6. Diese JAR zusammen mit der Fabric API in den `mods`-Ordner von Minecraft legen.

Zum Ausprobieren ohne JAR: Gradle → techcore → Tasks → fabric → **runClient**.

Dieses Projekt enthält keinen Gradle-Wrapper (`gradlew`). Meldet IntelliJ deshalb ein Problem mit der Gradle-Version, erzeuge auf https://fabricmc.net/develop/template eine Vorlage für 1.21.10 und kopiere daraus den Ordner `gradle` sowie die Dateien `gradlew` und `gradlew.bat` in dieses Projekt. Meldet Gradle einen Fehler bei `yarn_mappings`, trage in `gradle.properties` die Version ein, die auf https://fabricmc.net/develop für 1.21.10 steht.

## Was drin ist (52 Blöcke, alle im Kreativ-Tab "TechCore" und im Überleben craftbar)

- **Strom:** Generator, Solargenerator, Akku, Kabel, Verstärktes Kabel, Kontrollpult, Kontrollterminal, Elektromotor
- **Strom-Maschinen:** Erz-Crusher, Elektroofen, Kompressor, Sortiermaschine
- **Mechanik (Drehung statt Strom):** Handkurbel, Welle, Kleines und Großes Zahnrad, Getriebe, Kupplung, Richtungsumkehr, Drehzahlmesser, Mechanischer Zerkleinerer, Mechanische Presse, Säge und Mühle, Mechanischer Arm, Bohrmaschine
- **Fördertechnik:** Förderband, Steuerband, Einlass, Auslass, Verteiler, Filterweiche, Itemschacht
- **Schienen und Wagen:** Schiene, Kurvenschiene, Weiche, Haltepunkt, Endanschlag, Antriebsschiene, Station, Transportwagen
- **Bewegliche Bauwerke:** Konstruktionsrahmen, Frachtrahmen, Bauwerksanker
- **Seilzüge und Kräne:** Seil, Haken, Lastplattform, Winde, Motorwinde, Kranarm, Laufwagen, Hubanschlag

Strom (Kabelnetz) und Drehung (Wellen und Zahnräder) sind getrennt. Der Elektromotor ist die einzige Brücke: Er wandelt Strom in Drehung um. Alle Rezepte stehen in `docs/HANDBUCH-REZEPTE.md`. Jeder Gegenstand hat einen grauen Hilfetext.

## Testliste für den ersten Start

1. Spiel startet ohne Absturz, Kreativ-Tab "TechCore" zeigt 52 Blöcke.
2. Handkurbel + Welle + Mechanischer Zerkleinerer: Erz einlegen, kurbeln, Barren kommt heraus.
3. Presse mit 4 Lehmbällen, Säge mit Eichenstamm, Mühle mit Knochen. Trichter oben hinein und unten heraus.
4. Generator + Kabel + Elektroofen: Anzeige zeigt Zahl und Balken. Terminal listet die Maschinen.
5. Elektromotor + Welle + Bohrmaschine auf Stein gesetzt. Mit nur der Handkurbel muss "Überlastet" erscheinen.
6. Kiste → Mechanischer Arm → Ofen. Rechtsklick auf den Arm zeigt den Zustand.
7. Förderband mit Einlass und Auslass. Wagen auf Schiene mit Station.
8. Bauwerksanker mit Rahmen bewegt sich, Mitfahrer werden mitgenommen.
9. Winde, Seil, Haken, Lastplattform: heben und senken. Laufwagen am Kranarm.
10. Welt speichern, beenden, laden: Inhalte und Energie sind noch da. Zu zweit auf einem Server: Oberflächen öffnen sich bei beiden.

## Bekannte Grenzen

- Gebaut, aber 0.3.2 bis 0.8.0 noch nicht im Spiel getestet (siehe oben).
- Bohrmaschine: gerade Linie bis 24 Blöcke, keine Erfahrungspunkte, keine Werkzeug-Verzauberung, hält vor Behältern, Maschinen und TechCore-Blöcken an.
- Mechanischer Arm: nur Behälter direkt davor und dahinter, bis 4 Gegenstände je Schwung.
- Seil, Aufzug und Kran bewegen sich Block für Block. Mitfahrer werden dabei Block für Block versetzt. Es gibt keinen eigenen Aufzugsblock.
- Das Kontrollterminal sieht nur das Stromnetz, nicht die mechanischen Maschinen.
- Nicht umgesetzt: verbesserter Erzverarbeiter, automatischer Handwerker, Flüssigkeitstanks. Phase 2 (Stabilisierung von 0.2.0) wurde auf Wunsch übersprungen.
