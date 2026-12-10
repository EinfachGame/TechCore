# KiezStory 0.3.0 – Story-Spielmodus für TechCore (Paper 26.3)

Story-Spielmodus „Neo-Kiez“ für das TechCore-Paper-Plugin. Nach dem großen Blackout baut jeder Spieler
seine eigene Cyberpunk-Stadt wieder auf: Aufträge von Ingenieur Otto, eigene Währung **Kiezmark**,
Shop beim Händler, Einwohner und Steuern, freie Bauflächen zum Selberbauen.

## Voraussetzungen
- Paper-Server 26.3 mit **TechCore-Plugin 1.1.0** (liegt in `../paper-plugin/`)
- Java 25

## Installation
1. `KiezStory-0.3.0.jar` in den Ordner `plugins` legen (neben die TechCore-JAR).
2. Server komplett neu starten. Die Welt `kiez` wird beim ersten Start automatisch erstellt.
3. Im Spiel `/kiez` eingeben.

## Bauen
- Konsole im Ordner `kiezstory` öffnen und `gradlew build` eingeben (Windows: `gradlew.bat build`).
- Die fertige Datei liegt danach in `build/libs/KiezStory-0.3.0.jar`.
- Java 25 wird bei Bedarf automatisch heruntergeladen.

## Befehle
- `/kiez` – in die eigene Stadt (beim ersten Mal wird sie gebaut)
- `/kiez verlassen` · `/kiez shop` · `/kiez auftrag` · `/kiez anschluss` · `/kiez info`
- Admin: `/kiez admin geld|kapitel|auftrag|figuren <Spieler> …`, `/kiez admin neuladen`

## Einstellungen
In `plugins/KiezStory/`: `config.yml` (Steuern, Einwohner, Preise, Tag-Nacht), `shop.yml` (Angebote,
Freischaltung je Kapitel), `quests.yml` (Kapitel und Aufträge).

## Stand
- Getestet auf einem Paper-26.3-Testserver ohne Spieler: Stadt bauen, Hausanschluss, Strom, Schilder, Figuren.
- Nicht ohne echten Spieler testbar: Shop-Klicks, Aufträge, Seitenleiste, gekaufter Hausanschluss.
