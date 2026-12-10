# TechCore – Paper-Plugin 1.1.0 (Minecraft 26.3)

TechCore für Server **ohne Mod auf dem Client**. Spieler bekommen beim Betreten automatisch ein Ressourcenpaket
mit allen Texturen und Modellen aus der Mod.

## Installation (Server)
1. `techcore-plugin-1.1.0.jar` (alte JAR löschen) in den Ordner `plugins` eines **Paper-26.3**-Servers legen.
2. Server starten. TechCore setzt in `config/paper-global.yml` den Eintrag `disable-noteblock-updates: true`
   und meldet sich in der Konsole → **Server einmal neu starten**.
3. Port **8163** (TCP) freigeben – darüber laden die Spieler das Ressourcenpaket.
   Alternativ in `plugins/TechCore/config.yml` bei `url` eine eigene Download-Adresse eintragen.
4. Für die Atombombe muss die Spielregel `tnt_explodes` an sein (Standard).

## Inhalt
- **Strom:** Generator, Solargenerator, Akku, Kabel, Erz-Crusher, Elektroofen, Maschinengehäuse
- **Sicherheit:** Zahlencode-Kiste (27) und Industrie-Code-Kiste (54), Code-Tür, Industrie-, verstärkte und
  Fabrik-Code-Tür, **Atombombe** (Code = scharf, 15 s Countdown, Code nochmal = entschärft)
- **Öl:** Öl-Erkennungsmaschine, Öl-Pumpe, Ölbohrturm, Wasserpumpe, Flüssigkeitsrohre, Öl-Speicher, Benzintank,
  Ölfass, Raffinerie (Ziel: Alles/Benzin/Diesel/Schmieröl), Terminals
- **Tankstelle:** Benzin- und Diesel-Zapfsäule, Kanister, Dach, Schild, Asphalt (macht schneller), **Sportwagen**
- **Kernreaktor:** alle Teile wie in der Mod, Turbine, Reaktorkristall-Erz (neue Chunks, tief unter Y -40)
- **Gas (1.1):** Gas-Detektor, Gas-Pumpe, Gasbohrturm, Gasrohr (nur Gase, eigenes Netz), Gasspeicher,
  Gas-Raffinerie (Industriegas oben, Brenngas seitlich, Chemische Rohstoffe in Kiste darunter oder per Klick),
  Gas-Kompressor (Strom oder Eigenantrieb), Gas- und Brennstoff-Verteiler, Gas-Terminal
- **Kraftwerk (1.1):** Öl-Generator, Gas-Generator (verbrennen nur, wenn Strom gebraucht wird), Öl-Pumpe mit
  Eigenantrieb, Industrie-Treibstofftank, Kraftwerks-Terminal
- **Stromzähler (1.1):** Menü mit Abgabe (±1, ±10, eigener Wert bis 10.000, Regler, Voreinstellungen 1–1000),
  Mindestabgabe, Priorität 1–5, An/Aus, Preis, Verkauf oder eigener Regler, Statistik, Überlast
- **Geld (1.1):** Groschen (Spielgeld, kein echtes Geld), Bankautomat kauft Erze/Barren an, `/techcore konto`
- **Rechner (1.1):** PC, Industrie-Computer, Laptop, Programmier-Terminal, Server, Internet-Terminal; Router,
  Switch, Monitor, Tastatur, Maus, Datenbank, Programmspeicher. TechOS als Kisten-Menü: Programmieren,
  App-Baukasten, Meine Apps, App Store, Browser (Buch), Web-Baukasten, Abos, Bank, Posteingang, Netzwerk
- **Formel-1-Wagen (1.1):** 1 Platz, bis ca. 140 km/h, Tank 6 Eimer Benzin

Rezepte wie in der Mod; Zwischenprodukte, die es im Plugin nicht gibt, sind ersetzt
(Stahl → Eisenbarren, Platine → Komparator, Motor → Kolben, Maschinenteil/großes Zahnrad → Eisenblock,
Tank → Eimer, Dampfturbine → Hochofen, Elektroauto → Lore).

## Bedienung (kurz)
- Maschinen: Rechtsklick öffnet das Menü. Schleichen + Gegenstand in der Hand = daran bauen.
- Kanister: Schleichen + Rechtsklick auf Speicher/Raffinerie/Zapfsäule füllt, Rechtsklick gießt hinein,
  Rechtsklick auf den Sportwagen tankt.
- Sportwagen: Rechtsklick = einsteigen, W/S/A/D fahren, Leertaste bremst, Schleichen steigt aus,
  Schleichen + Rechtsklick hebt ihn auf (Benzin bleibt drin).
- Raffinerie: Benzin oben, Diesel links, Schmieröl rechts (von vorne gesehen). Speicher behalten die Sorte der
  ersten Flüssigkeit (so verstopft nichts).
- Reaktor: Aufbau wie in der Mod. Start fährt die Steuerstäbe auf 50 %. Der Einlass braucht keinen Strom.

## Neu in 1.1 – Bedienung
- Programmieren: oben das Programm (Seiten mit ◀ ▶), darunter die Palette. Palette anklicken = hinter dem
  gewählten Baustein einfügen. Baustein: Links = wählen, Rechts = Felder (Eingabefenster), Umschalt+Links =
  nach oben, Umschalt+Rechts = löschen. Läuft auf dem Server mit Schritt-Grenze (kein Lag, kein fremder Code).
  Im Plugin schalten "Maschine an/aus" und "Redstone" über Koordinaten (Maschine bzw. Hebel), nicht über Funk.
- App-Baukasten: Werkzeug unten wählen, freies Feld anklicken; Baustein anklicken = einstellen.
  Export/Import als Text im Eingabefenster (kopieren mit Strg+A, Strg+C).
- Webseiten brauchen einen Server (Block) mit Strom, 3 Webseiten je Server. Abos mit `[abo]`, Inhalte nur für
  Abonnenten mit `[nur:Stufe] … [/nur]`. Automatische Abbuchung nur mit ausdrücklicher Wahl, kündbar jederzeit.
- Daten liegen in `plugins/TechCore/` (bank.json, posteingang.json, webseiten.json, abos.json, apps.json).
  Die Provision im App Store steht in apps.json bei "commission" (0–50, Standard 10).

## Befehle
- `/techcore liste` · `/techcore pack` · `/techcore konto` · `/techcore web <adresse>`
- Admin: `/techcore geld <Spieler> <Betrag>` (Groschen buchen, auch negativ)
- Admin: `/techcore give <Spieler> <Block> [Anzahl]`, `/techcore setzen <Block> <x> <y> <z>`,
  `/techcore info <x> <y> <z>`, `/techcore fuellen <x> <y> <z>` (Strom bzw. Brennstoff auffüllen)

## Grenzen (ehrlich)
- Normale Notenblöcke lassen sich nicht mehr stimmen; gewachste Kupfertüren gibt es nicht mehr
  (sie sind die Code-Türen). Schon vorhandene gestimmte Notenblöcke können wie TechCore-Blöcke aussehen.
- Menüs sind Kisten-Menüs. Trichter füllen keine TechCore-Maschinen.
- Tankstellen-Dach und -Schild leuchten nicht. Not-Aus reagiert nur auf Rechtsklick, nicht auf Redstone.
- Der Sportwagen besteht aus Anzeige-Modellen – Fahren ist nicht ganz so weich wie in der Mod.
- Diesel-Zapfsäule füllt nur Kanister (Züge gibt es im Plugin nicht).
