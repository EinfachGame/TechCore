# Änderungen

## 0.18.5
- Sportwagen: Motorgeräusch neu. Statt kurzer, abgehackter Töne an der alten Stelle jetzt ein Dauerton, der mit dem Auto mitfährt, mit dem Tempo höher und lauter wird und ohne Fahrer oder Benzin verstummt.

## 0.18.4
- Raffinerie: Knopf "Ziel" im Menü – Alles, nur Benzin (700 mB), nur Diesel (650 mB) oder nur Schmieröl (400 mB) je Eimer Öl.
- Raffinerie bleibt nicht mehr stehen, nur weil eine Sorte (oder Kunststoff/Teer) voll ist; der Überschuss geht verloren.

## 0.18.3
- Reaktor: "Start" fährt die Steuerstäbe jetzt auf 50 % heraus. Vorher blieben sie ganz drin und der Reaktor machte keine Wärme.

## 0.18.2
- Reaktor: Der Kühlwasser-Einlass braucht keinen Strom mehr. In der Wand ist nur eine Seite frei, und die braucht das Rohr.

## 0.18.1 (Fehlerbehebung)
- Behoben: Mit 0.18.0 ließ sich keine Welt erstellen oder laden (fehlerhafte Datei für das Reaktorkristall-Erz).
- Behoben: Fabrik-Rezept für Ketten (Montagemaschine) fand die Kette nicht.

## 0.18.0 (Mega-Update: Sicherheit, Kernenergie, Öl, Tankstelle)
- Neu: Code-Kiste und Industrie-Code-Kiste (27/54 Plätze) mit Zahlenschloss: Besitzer, Code 3-8 Ziffern, Tastenfeld, Autosperre, freigegebene Spieler, 5 Fehlversuche = 30 s Sperre. Gesperrt nicht abbaubar, Trichter kommen nicht heran. Deckel öffnet sich sichtbar.
- Neu: Code-Tür, Industrie-Code-Tür, verstärkte Code-Tür, Fabrik-Code-Tür (öffnet bis zu 2 gleiche Türen daneben mit). Schließen automatisch, Redstone nur wenn erlaubt.
- Neu: Atombombe (Code zum Scharfschalten, 15 s Countdown, entschärfbar). Riesiger Krater (Radius 36), Feuer, Schaden, Pilzwolke. Nur mit Spielregel tntExplodes.
- Neu: Öl: unsichtbare Vorkommen pro Chunk, Öl-Erkennungsmaschine, Öl-Pumpe, Ölbohrturm, Öl-Speicher, Ölfass, Raffinerie (Benzin, Diesel, Schmieröl, Kunststoff, Teer), Öl-Transportterminal.
- Neu: Tankstelle: Benzin- und Diesel-Zapfsäule (Menü, Tanken, Abbrechen, nur aus echtem Vorrat), Benzintank, Tankstellen-Terminal, Dach, Schild, Asphalt. Kanister (10 Eimer).
- Neu: Sportwagen mit Benzin (schneller als das Elektroauto, eigener Motor-Sound, Tankanzeige). Dieselloks lassen sich mit Diesel tanken.
- Neu: Kernreaktor als Mehrblock-Anlage (fiktiv): Gehäuse, Verstärkung, Kern, Steuerstab, Kühlrohr, Wärmetauscher, Kontrollblock, Wasser-Einlass, Dampf-Auslass, Notabschaltung, Reaktorturbine mit Generator, Kontrollterminal, Brennelement. Aufbauprüfung mit Fehlerposition, Temperatur, Alarm, Auto-Abschaltung, Störfall mit Schutt und Neuaufbau.
- Neu: Erz „Reaktorkristall“ – sehr selten, nur tief unter Y -40.
- Tanks und Rohre kennen jetzt Rohöl, Benzin, Diesel und Schmieröl.
- Eigene Geräusche: Motor, Zapfsäule, Reaktor-Alarm, Turbine.
- Handbuch: Kapitel „Sicherheit“, „Öl und Tankstelle“, „Kernreaktor“.

## 0.17.1 (Stabilität und Leistung)
- Abstürze bei Eingaben: Textfelder halten Text und Schreibmarke immer gültig (vorher konnte Tippen nach dem Leeren eines Feldes abstürzen). Fehler in einer TechOS-App, in der Werkbank oder bei einer Eingabe an den Server werden abgefangen und ins Log geschrieben; die App zeigt dann einen Hinweis statt das Spiel zu beenden.
- Leistung: Das Stromnetz wird nicht mehr jeden Tick für jeden Generator, Solarblock und Akku neu abgesucht, sondern höchstens einmal pro Sekunde (sofort neu, wenn ein Kabel gesetzt oder abgebaut wird).
- Leistung: Rohre mit festsitzenden Gegenständen suchen nur noch einmal pro Sekunde nach einem Ausgang; leere Förderbänder prüfen nur jeden zweiten Tick; die Ladesäule sucht nur alle 5 Ticks nach Fahrzeugen; mechanische Netze werden alle 10 statt 5 Ticks berechnet.
- Elektrolok: lässt beim Laden etwas Strom in der Antriebsschiene, damit diese nicht abschaltet und den Zug bremst.

## 0.17.0 (Transport-Update Teil 3: Züge)
- Neu: Dampflok, Diesellok (Brennstoff), Elektrolok und Rangierlok (Akku; laden auf Antriebsschienen mit Strom und an der Ladesäule). Fahren von Hand mit W/S (Fahrregler, auch rückwärts), Leertaste bremst; Anzeige mit Tempo, Regler und Energie.
- Neu: Automatik (Schleichen + Rechtsklick auf die Lok): hält an Stationsschienen, wartet die Haltezeit (Uhr + Schleichen-Klick), fährt weiter, wendet am Prellbock oder Streckenende.
- Neu: Fahrplan (Stationen der Reihe nach anklicken, dann die Lok) – die Lok hält nur an diesen Stationen.
- Neu: Kupplung – Loks, Personenwagen, Kesselwagen und Transportwagen zu Zügen verbinden; Züge fahren vorwärts und rückwärts.
- Neu: Personenwagen (2 Plätze), Kesselwagen (16.000 mB, tauscht Flüssigkeit mit Tank/Pumpe/Rohr unter oder neben der Schiene).
- Neu: Blocksignal – Rot, solange auf den nächsten 24 Blöcken ein Wagen ist; alle TechCore-Loks halten vor Rot (auch von Hand).
- Ladesäule lädt jetzt auch Elektroloks.

## 0.16.0 (Transport-Update Teil 2: Wintersport)
- Neu: Ski und Snowboard (an den Füßen tragen). Auf Schnee und Eis gleitet man in Blickrichtung, bergab schneller, bergauf langsamer; S bremst, W schiebt an. Tempo in km/h wird oben angezeigt. Ski und Snowboard sind unter den Füßen zu sehen.
- Neu: Skistöcke (kräftiger anschieben), Liftkarte, Schneekanone (Strom + Wasser, legt Schnee bis 16 Blöcke weit), Pistenmarkierungen blau/rot/schwarz (Skifahrer sehen die Schwierigkeit).
- Seilbahn: Einstellung „Liftkarte nötig“; Geräusche an den Stationen (Türen, Klemme).
- Handbuch: Kapitel „Seilbahn und Ski“.

## 0.15.0 (Transport-Update Teil 1: Seilbahnen)
- Neu: Seilbahnstation, Seilbahnstütze (Stützenkopf mit Rollenbatterien) und Seilbahn-Bauwerkzeug.
- Strecken mit bis zu 32 Punkten (Stationen und Stützen), Abschnitte bis 96 Blöcke, Steigungen bis etwa 50 Grad, Kurven an Stützen.
- 10 Kabinenarten: Gondel 4er und 8er, Panoramagondel, Pendelkabine (16 Plätze), Sessel 2er/4er/6er, Bubble-Sessel mit Haube, Schleppbügel (folgt dem Boden), Frachtkorb.
- Kabinen fahren automatisch, bremsen an Stationen, fahren mit offenen Türen langsam um das Seilrad, schließen die Türen und fahren wieder an. Mittelstationen werden in beide Richtungen angefahren.
- Einstellbar an der Antriebsstation: Art, Anzahl (bis 48), Tempo (1-10 Blöcke/s), Haltezeit, Farbe (8), Anzahl Seile (1-3). Redstone = Not-Halt.
- Frachtkörbe laden und entladen an jeder Station (je Station einstellbar) aus dem Stationslager (18 Plätze, mit Trichter/Arm/Förderband füllbar).
- Seile werden gezeichnet; das Zugseil läuft sichtbar mit, die Seilräder an den Endstationen drehen sich, Kabinen pendeln beim Anfahren und Bremsen.
- Die Antriebsstation braucht Strom und hält ihren Chunk geladen, solange die Bahn läuft. Kabinen werden nicht gespeichert, sondern von der Station gesetzt: keine doppelten Kabinen, keine verlorene Fracht.
- Handbuch: neues Kapitel „Seilbahnen“.

## 0.14.1 (Fehlerbehebung und neue Texturen)
- Handy, Tablet, PC und Elektronik-Werkbank: Tippen funktioniert wieder (Texteingabe wird beim Öffnen eingeschaltet).
- Alle Texturen aus 0.13/0.14 neu gezeichnet: dunkles Maschinengehäuse mit vertieftem Fenster, Schatten und Lichtkanten; Items mit Kontur und Schattierung im Vanilla-Stil.

## 0.14.0 (Industrie-Ausbau: Produktion, Steuerung, Flüssigkeiten, Züge, Drehlager)
- Produktion: Mischer und Montagemaschine (Rezepte mit mehreren Zutaten), Verpackungsmaschine (Pakete mit bis zu 9 Stapeln, Rechtsklick packt aus), Einsetzer (setzt Blöcke/Samen, benutzt Knochenmehl).
- Produktionskette Stahl: Eisen + Kohle (Mischer) -> Stahlmischung -> Ofen -> Stahlbarren -> Presse -> Stahlblech -> Montage -> Maschinenteil. Dazu Bronze, Bronzezahnrad, Steuerplatine.
- Neue Upgrades: Produktion (Chance auf Extra-Ergebnis), Automatisierung (Ergebnisse selbst in Kisten daneben, auch bei Erntemaschine und Holzfäller), Steuerung (Redstone-Regel umgekehrt).
- Steuerung: Schaltgetriebe (Redstone kehrt die Drehrichtung um), Logikmodul (UND, ODER, XODER, NICHT, NUND, Speicher), Bewegungsmelder.
- Flüssigkeiten: Kondensator (Dampf -> Wasser), Durchflussmesser (mB/s, Komparator).
- Züge: Verladestation (Wagen be-/entladen, Redstone wenn fertig), Gleisbelegtmelder (Streckensignal für mehrere Züge).
- Statistik: Produktionszähler (Stück pro Minute, Redstone nach Durchsatz).
- Bewegung: Drehlager dreht Rahmen-Bauwerke in 90°-Schritten.

## 0.13.0 (Industrie-Ausbau Phase 1: Logistik und Steuerung)
- Mechanischer Arm ausgebaut: mit dem neuen Verbindungswerkzeug bis zu 8 Quellen und 8 Ziele in Reichweite verknüpfen; Verteilung reihum (Round-Robin) oder nach Priorität; Item-Filter (bis 9 Gegenstände, Rechtsklick mit dem Gegenstand); Redstone-Signal hält ihn an; Upgrades: Tempo, Kapazität (mehr je Griff), Reichweite. Ohne Verknüpfung arbeitet er wie bisher.
- Neu: Rutsche (schneller senkrechter Itemweg), Item-Sammler (saugt herumliegende Gegenstände ein), Redstone-Taktgeber (einstellbarer Impuls), Füllstandsschalter (Redstone ab einstellbarer Füllung, umkehrbar).
- Entwicklungsplan für die weiteren Phasen in ENTWICKLUNGSPLAN.md.

## 0.12.1 (Fehlerbehebung Handy)
- Handy öffnete sich als großer PC-Bildschirm und speicherte nichts (installierte Apps waren nach dem Schließen weg). Ursache: Das interne Erkennungszeichen des Handys wurde beim Senden verfälscht. Behoben.
- Hinter dem Handy wird die Welt nicht mehr abgedunkelt.

## 0.12.0 (TechOS Mobile, TechNet, Elektronik-Werkbank)
- Handy-System komplett neu (TechOS Mobile) statt PC-Look: Sperrbildschirm mit Uhr, Startbildschirm mit Seiten (wischen oder Mausrad) und Dock (Bank, TechBay, Browser, Nachrichten), Apps im Vollbild mit App-Leiste, unten Zurück / Start / Übersicht der offenen Apps, oben Statusleiste mit Netz-Balken und Benachrichtigungen zum Herunterziehen (Hintergrund, Ton, Nachrichten).
- Das Handy setzt sich nicht mehr zurück: Beim nächsten Öffnen geht es genau da weiter, wo man war (offene Apps, Texte, Spielstände).
- Bank und TechBay liegen fest im Dock.
- TechBay: Beim Verkaufen wählt man den Gegenstand direkt aus dem Inventar aus, mit Anzahl.
- TechNet: Webserver-Block (20 Strom/s, 3 Webseiten je Server). Browser-App mit Adresszeile, Zurück/Vor, Lesezeichen, Verlauf und der Startseite "TechSuche" (alle Webseiten, durchsuchbar). Web-Baukasten-App: eigene Webseiten (name.tc) mit bis zu 20 Seiten in TechML bauen, mit Vorschau. Bausteine: Überschriften, Text mit Fett, Listen, Hinweisboxen, Links, Knöpfe, Bilder von Gegenständen, Farben, Hintergrund, TechBay-Kaufen-Knöpfe, Bezahl-Knöpfe und Gästebuch.
- Elektronik-Werkbank: eigene Handys und Tablets bauen. Bauteile (Leiterplatte, Prozessor, Speicherchip, Akkuzelle, Antennenmodul, Display, Lautsprecher, LED, Gehäuse) werden gecraftet und auf der Platine platziert, Gehäuse, Rahmen, Platine und Bauteile frei bemalt. Das Gerät dreht sich in 3D (innen, geschlossen, Explosionsansicht). Die Bauteile wirken: mehr Prozessoren = mehr offene Apps, mehr Speicherchips = mehr Speicher, mehr Antennen = mehr Reichweite, Lautsprecher = Töne, LED = Benachrichtigungslicht. Vorhandene Handys lassen sich umbauen (Daten bleiben).
- Tablets: größeres Querformat-TechOS.
- Neue Apps: Browser, Web-Baukasten, Karte (Umgebung von oben mit Markierungen), Flappy Vogel, Sudoku, Wecker, Klavier (mit Aufnahme), Quiz, Galgenraten.

## 0.11.0 (Handy und Geld, Minecraft 26.3)
- Funkmast ist jetzt 3 Blöcke hoch (Gittermast, Schüsseln, Antennen, rote Lampe) und reicht 400 statt 200 Blöcke.
- Smartphone: TechOS im Inventar. Rechtsklick öffnet es (Hochformat, Startbildschirm, Home-Knopf). Netz vom Funkmast. Apps und Daten werden im Handy gespeichert.
- Geld (Groschen): Bankautomat nimmt Erze, Barren und Edelsteine an (Kohle 1, Eisen 5, Gold 10, Smaragd 25, Diamant 40, Netherit 250 ...).
- Bank-App: Kontoauszug und Überweisungen an andere Spieler.
- TechBay: Marktplatz. Sachen einstellen, kaufen, eigene Angebote zurücknehmen. Der Verkäufer bekommt das Geld sofort.
- Stromzähler und Wasserzähler: Strom und Wasser an andere Spieler verkaufen. Der Verbrauch wird automatisch vom Konto des Kunden abgebucht. Ohne Geld wird nichts geliefert.
- Neue Apps: Bank, TechBay, Verträge, Erzkurse, Pong, Memory, Blöcke, Würfel, Reaktionstest, Umrechner.

## 0.10.0 (Minecraft 26.3)
- TechCore läuft ab jetzt nur noch auf Minecraft 26.3 (Fabric Loader 0.20.1, Fabric API 0.166.0+26.3, Java 25).
- Der ganze Code wurde auf die neuen Mojang-Namen umgestellt und an die geänderten Schnittstellen angepasst (Zeichnen von Menüs, Kreativ-Tab, Netzwerk, Beutetabellen, Auto- und Kabel-Darstellung).
- Inhalt wie in 0.9.0, keine neuen Blöcke. Die letzte Version für 1.21.10 ist 0.9.0.

## 0.9.0 (Industrie-Update)
- Flüssigkeiten: Flüssigkeitsrohr, Tank (mit sichtbarem Füllstand, Eimer rein/raus), Pumpe (Wasser endlos, Lava verbraucht die Quelle).
- Dampf: Dampfkessel (Brennstoff, Lava oder Elektroheizung; Temperatur und Druck), Dampfmaschine (Drehung, Leistung 48), Dampfturbine (Strom, bis 10 pro Tick), Elektroheizung, Manometer.
- Landwirtschaft: Erntemaschine (erntet und pflanzt neu), Pflanzmaschine (mit Hacke auch Ackerboden), Holzfäller (ganzer Baum, pflanzt neu), Sprinkler (bewässert, schnelleres Wachstum).
- Auto-Werkbank: craftet jedes Werkbank-Rezept automatisch, passt zu Rohren, Trichtern, Armen.
- Upgrades: Tempo, Effizienz, Kapazität, Reichweite (bis 4 je Art, verändern die Werte wirklich).
- Funksteuerung: Funksender, Funkempfänger (64 Kanäle, 256 Blöcke), Fernbedienung.
- Fabrik-Scanner: Strom- und Antriebsnetze, Engpässe, Fehlerliste aller Maschinen im Umkreis.
- Fehleranzeige: Schleichen + Rechtsklick auf Industriemaschinen zeigt den Zustand.
- Deko: Stahlplatte, Stahlgitter, Maschinengehäuse, Warnstreifen, Industrielampe, Industriefenster, Riffelblech-Boden, Technikwand, Kabelkanal, Ventil, Industrieventilator, Industrietür.
- Mechanischer Kolben: mit Drehung angetrieben, Redstone fährt aus (bis 16 Blöcke) und ein. Schiebt und zieht eine Reihe von Blöcken samt Inhalt oder ein ganzes Rahmen-Bauwerk (Tore, Brücken, Plattformen).
- Blaupause (speichert Bauwerke bis 16x16x16 dauerhaft im Item, zeigt Materialliste) und Bauroboter (baut die Blaupause Block für Block mit Material aus seinem Inventar).
- Handbuch: 4 neue Kapitel, Kapitel-Liste kompakter.

## 0.8.1
- Kabelanschluss ist kleiner (dünner Isolator), das Kabel hängt jetzt tiefer an der Spitze.
- Elektroauto: Die vordere Hälfte wurde nicht gezeichnet (Modell ragte über die erlaubte Größe hinaus). Repariert.
- TechOS 2.0: Desktop mit Hintergrund und App-Symbolen (Doppelklick öffnet, Rechtsklick-Menü), Fenster zum Verschieben, Minimieren, Maximieren und Schließen, Taskleiste mit Startmenü, offenen Programmen, Netz, Energie und Uhr, Startbildschirm und Fehlerbildschirm ohne Strom/Netz.
- Eingebaute Apps: Dateien (neu, öffnen, umbenennen, löschen), Editor (Strg+S), Rechner (auch per Tastatur), Nachrichten, App Store, Einstellungen (Name, Hintergrund, Akzentfarbe, Systeminfo), Task-Manager (Programme beenden, Energieverlauf).
- App Store: Paint, Snake, Minesweeper, 2048, Tic-Tac-Toe, Wetter, GPS mit Kompass, Stoppuhr, Kalender. Installieren/Entfernen jederzeit.
- Dateien, installierte Apps, Einstellungen und Rekorde werden im PC gespeichert (bleiben nach Neustart erhalten).

## 0.8.0 (großes Update)
- Item-Rohre: Gegenstände hinein (Trichter, Förderband, Arm oder Rechtsklick), sie sausen durch das Rohrnetz in das nächste Inventar mit Platz.
- Entladeblock: unter einer Schiene, entlädt (oder belädt) jede Lore darüber in die Kiste darunter/daneben. 1 Strom je Gegenstand.
- Telefone: Name beim ersten Setzen, Telefonbuch, Anrufen (klingelt), Annehmen, Schreiben, Auflegen. Kein Strom.
- Zahnräder: neue 3D-Modelle mit Zähnen; Räder im Eingriff drehen sichtbar gegenläufig, kleine Räder mit versetzten Zähnen. Die Achse geht durch (auch als Welle nutzbar).
- Bohrmaschine: Antriebswelle nur noch von hinten.
- Transportwagen ist jetzt eine echte Lore (27 Plätze), fährt flüssig wie eine Kistenlore. Alte Wagen-Blöcke werden beim Laden automatisch zur Lore (mit Inhalt).
- Alle TechCore-Schienen funktionieren jetzt wie Vanilla-Schienen (Kurven, Steigungen, Weichen von selbst). Antriebsschiene: wie Vanilla, aber mit TechCore-Strom. Haltepunkt: bremst, mit Redstone gibt er Schwung. Station: Sensorschiene. Endanschlag: fester Prellbock. Achtung: Bereits gelegte Schienen stehen nach dem Update evtl. gerade und müssen neu gesetzt werden.
- PC mit TechOS (Rechner, Nachrichten an Spieler, Notizen, System), 100 Strom pro Sekunde, braucht einen Funkmast mit Strom in 200 Blöcken.
- Funkmast (40 Strom pro Sekunde).
- Elektroauto (Tesla-Stil, Fahrer + Beifahrer, W/A/S/D, Leertaste Handbremse, Tempo- und Akkuanzeige) und Ladesäule.
- Handbuch: neue Kapitel Kommunikation und Elektroauto, Seiten für alle neuen Blöcke.

## 0.6.0
- Bohrmaschine: Der Bohrkopf dreht sich sichtbar, solange sie bohrt (eigener Zustand "running" mit bewegter Textur).
- Neu: Hängende Kabel. Kabelanschluss (Isolator, Rezept: Kabel, Lehmball, Eisenbarren = 2 Stück) und Kabeltrommel (8 Kabel + Stock = 32 Blöcke Kabel). Mit der Trommel zwei Anschlüsse nacheinander anklicken: Das Kabel hängt durch, schwingt leicht im Wind und leitet Strom wie ein Kabel. Höchstens 4 Kabel je Anschluss, bis 24 Blöcke lang.
- Elastisch: Fahren Anschlüsse auseinander (Bohrvortrieb, Bauwerksanker), fährt das Kabel mit, wird straffer und reißt ab 32 Blöcken. Beim Reißen oder Abbauen fällt 1 Kabel je 4 Blöcke heraus (nie mehr als hineingesteckt). Hocken und Rechtsklick mit der Trommel nimmt die Kabel ab und wickelt sie auf.
- Handbuch: Seiten zu Kabelanschluss und Kabeltrommel.

## 0.5.0
- Neuer Block: Bohrvortrieb (Rezept: Eisen, Kolben, kleine Zahnräder, Konstruktionsrahmen, Redstone). Er schiebt das ganze verbundene Bohrgerät (Bohrmaschinen, Motor, Generator, Akkus, Solargeneratoren, Handkurbel, Wellen, Zahnräder, Kabel, Rahmen) von selbst einen Block weiter, sobald der Weg frei gebohrt ist. Rechtsklick zeigt den Zustand, Redstone hält ihn an. Kein eigener Strom nötig.
- Bohrkopf: Bohrmaschinen nebeneinander mit gleicher Bohrrichtung teilen sich den Antrieb und das Lager (ist eine voll, landet der Fund in den anderen).
- Akku-Gruppe: Akkus, die sich berühren, teilen die Energie gleichmäßig (nur einer braucht ein Kabel). Das Menü zeigt die Summe der Gruppe.
- Solarfeld: Solargeneratoren, die sich berühren, teilen die Energie (nur einer braucht ein Kabel). Das Menü zeigt die Leistung des ganzen Feldes.
- Motor, Generator, Akku, Solargenerator, Handkurbel und Bohrmaschine können jetzt mitfahren (Inhalt und Energie wandern mit, nichts wird verdoppelt).
- Handbuch: Seite zum Bohrvortrieb, Hinweise zu Gruppen.

## 0.4.1
- Förderband und Schiene können jetzt bergauf und bergab gehen, wie Vanilla-Schienen: Liegt eine Ebene höher direkt davor (oder beim Band: dahinter, in Laufrichtung) ein weiteres Band bzw. eine Schiene, wird das untere Teil zur Rampe. Gegenstände gleiten die Rampe hinauf oder hinunter, der Transportwagen fährt eine Ebene hoch oder runter.
- Gilt für das normale Förderband und die gerade Schiene (nicht für Steuerband, Weiche, Kurve, Antriebsschiene, Haltepunkt).
- Handbuch-Seiten von Förderband und Schiene erklären die Rampen.

## 0.4.0
- Neu: TechCore-Handbuch (Item, Rezept: Buch + Kupferbarren, auch im Kreativ-Tab). Rechtsklick öffnet ein Info-Menü mit 9 Kapiteln (Erste Schritte, Strom, Strom-Maschinen, Antrieb, Mechanische Maschinen, Förderung, Schienen, Bewegliche Bauwerke, Kran und Aufzug). Zu jedem der 52 Blöcke gibt es eine Seite mit Erklärung, Tipp und dem Werkbank-Rezept als Bild.
- Jedes Maschinenmenü hat oben rechts einen ?-Knopf, der direkt die passende Handbuch-Seite öffnet.
- Weitere 8 Blöcke mit eigener 3D-Form: Mechanischer Arm (Drehteller, Greifer, gelbe/blaue Seite), Bohrmaschine (Bohrkopf vorne), Winde und Motorwinde (Seiltrommel), Bauwerksanker (Warnrahmen, großer Pfeil), Konstruktionsrahmen (offenes Trägergitter), Frachtrahmen (Gitter mit Kiste), Hubanschlag (Warnpfosten mit Lampe).
- Alle älteren Texturen im neuen Materialstil: Förderbänder mit Gummi-Rillen, Schienen im Schotterbett, Metallflächen mit Korn und Kratzern.
- Werkzeuge im Ordner tools/: shapes.py (Formen und Texturen), gen_guide.py (Handbuch aus Rezepten), restyle_old.py (Stil für ältere Texturen, nur einmal ausführen).

## 0.3.3
- 16 Blöcke haben jetzt eine eigene 3D-Form statt eines Würfels: Elektromotor (Rippen-Gehäuse, Lüfterkappe, Klemmenkasten, Welle vorne), Handkurbel (Lagerbock auf Holzsockel, Kurbel hinten), Generator (Feuerraum, Manometer, Schornstein), Akku (Pole + und -, Ladeanzeige), Solargenerator (schräge Platte auf Ständer), Kontrollterminal (Säule mit vier Bildschirmen), Kontrollpult (Tasten, Bildschirm, grüne Lampe), Elektroofen (glühende Heizwendel, Abzug), Zerkleinerer und Mechanischer Zerkleinerer (Trichter mit Mahlwalzen), Mechanische Presse (Säulen, Stempel), Mechanische Säge (Sägeblatt auf Werkbank), Mechanische Mühle (Mahlsteine), Getriebe (Rahmen mit Anschlüssen), Kompressor (zwei Drucktanks), Sortiermaschine (Trichter, drei Farbkanäle).
- Neue Materialtexturen (Stahl, dunkles Metall, Warnstreifen, Kupferwicklung, Messing, Holz, Stein, Lüftungsgitter, Rohr) und Motiv-Texturen für diese Blöcke.
- Mechanische Maschinen zeigen Messing-Flansche an den Seiten, wo Wellen angeschlossen werden.
- Diese Blöcke blenden Nachbarflächen nicht mehr aus (sonst könnte man durch die Welt sehen). Die Hitbox bleibt ein ganzer Block.

## 0.3.2
- Absturz behoben: Beim Betreten einer Welt mit Motor und beim Platzieren von Blöcken stürzte das Spiel ab (AbstractMethodError in MechanicalNetwork.solve). Ursache: Die eigenen Schnittstellen MechanicalSource und MechanicalConsumer hatten eine Methode namens getPos(), die im fertigen Spiel nicht mit Minecrafts umbenannter Methode zusammenpasst. Sie heißen jetzt sourcePos() und consumerPos().
- Betroffen waren Motor, Handkurbel, Mechanischer Zerkleinerer, Presse, Säge, Mühle, Mechanischer Arm, Bohrmaschine und Winde.
- Die fertige JAR wird jetzt auf solche Fehler geprüft: Jede Schnittstellen-Methode muss in jeder Klasse, die sie benutzt, auch wirklich vorhanden sein. Das alte JAR (0.3.1) zeigt genau die 9 Stellen, die neue (0.3.2) keine.
- Aufgeräumt: überflüssige javac-Datei aus dem Projekt entfernt.

## 0.3.1
- Alle Block-Texturen neu: 32x32 statt 16x16, mit Licht und Schatten, Kanten, Schrauben, gebürstetem Metall und leuchtenden Anzeigen.
- Besser erkennbar: Zahnräder (klein = Kupfer, groß = Stahl), Welle mit Passfeder, Elektromotor mit Blitz, Kupplung, Richtungsumkehr, Drehzahlmesser mit Zeiger, Handkurbel, Konstruktionsrahmen als Gitter, Kranarm als Fachwerk, Haken, Wagen mit Rädern, Lastplattform aus Riffelblech, Getriebe mit zwei Zahnrädern.
- Alle Menüs neu: dunkler Metall-Hintergrund mit Rahmen und Kopfleiste, drei Farbthemen (Strom blau, Mechanik bronze, Bewegung grün), vertiefte Plätze, Balken mit Skala, leuchtende Statuslampe.
- Leere Plätze zeigen jetzt ein Symbol: blauer Pfeil nach unten = Eingang, orangefarbener Pfeil nach oben = Ausgang, Flamme = Brennstoff, Trichter = Filter, grüner Haken = passt, graues Kreuz = Rest.

## 0.3.0
- Phase 1: Bestandsaufnahme von 0.2.0.
- Phase 2: übersprungen (auf Wunsch).
- Phase 3: Fördertechnik (Förderband, Steuerband, Einlass, Auslass, Verteiler, Filterweiche, Itemschacht).
- Phase 4: Mechanischer Antrieb (Handkurbel, Wellen, Zahnräder, Getriebe, Kupplung, Richtungsumkehr, Drehzahlmesser, Elektromotor, Mechanischer Zerkleinerer).
- Phase 5: Schienen und Wagen (Schienen, Weiche, Haltepunkt, Endanschlag, Antriebsschiene, Station, Transportwagen).
- Phase 6: Bewegliche Bauwerke (Konstruktionsrahmen, Frachtrahmen, Bauwerksanker).
- Phase 7: Seilzüge, Kräne und Aufzüge (Seil, Haken, Lastplattform, Winde, Motorwinde, Kranarm, Laufwagen, Hubanschlag).
- Phase 8: Mechanische Presse, Säge, Mühle, Mechanischer Arm, Bohrmaschine.
- Phase 9: Terminal erkennt Motor, Antriebsschiene, Anker, Motorwinde, Laufwagen. Hilfetexte für alle 52 Blöcke. Rezept-Handbuch.
- Phase 10: README mit Bauanleitung und Testliste, Version 0.3.0.
- Erster echter Build auf dem PC (Java 21, Gradle 9.2.1, Loom 1.14.10): fehlerfrei. Einzige Korrektur: ItemTooltipCallback kommt aus net.fabricmc.fabric.api.client.item.v1. Neu: BAUEN.bat (Doppelklick baut die JAR).
