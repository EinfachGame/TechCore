# TechCore – Bestandsaufnahme und Entwicklungsplan (Stand 0.18.0, Minecraft 26.3)

## 1. Was es schon gibt (nicht doppelt bauen)

| Bereich | Vorhanden |
|---|---|
| Strom | Generator, Solar, Kabel, Starkstromkabel, Kabelanschluss + Kabeltrommel, Akku, Ladegerät, Kontrollpult, Terminal |
| Mechanik (Drehung) | Welle, Zahnrad klein/groß, Getriebe, Kupplung, Richtungsumkehr, Drehzahlmesser, Handkurbel, Elektromotor |
| Mechanische Maschinen | Zerkleinerer, Presse, Säge, Mühle, Bohrer + Bohrvorschub, **Mechanischer Arm (ab 0.13 mit Zielen, Filter, Modi, Upgrades)** |
| Strom-Maschinen | Crusher, Elektro-Ofen, Kompressor, Sortierer, Auto-Werkbank |
| Logistik | Förderband, Steuerband, Einlass/Auslass, Verteiler, Filterweiche, Itemschacht, Trichterrohr/Entlader, **Rutsche, Item-Sammler (0.13)** |
| Dampf/Flüssigkeit | Flüssigkeitsrohr, Tank, Pumpe, Dampfkessel, Dampfmaschine, Dampfturbine, Heizer, Anzeige |
| Bewegliche Bauten | Mechanischer Kolben + Kolbenstange, Rahmen, Frachtrahmen, Anker, Seilwinde, Motorwinde, Kranarm, Laufkatze, Lastplattform, Aufzugstopp |
| Bauen | Blaupause, Bauroboter |
| Landwirtschaft | Erntemaschine, Pflanzmaschine, Holzfäller, Sprinkler |
| Schienen | Schiene, Kurve, Weiche, Antriebsschiene, Haltestelle, Bahnhof, Prellbock, Wagen |
| Steuerung | Funksender/-empfänger, Fernbedienung, Fabrik-Scanner, Upgrades (Tempo, Effizienz, Kapazität, Reichweite), **Taktgeber, Füllstandsschalter (0.13)** |
| Deko | Stahlplatte, Gitter, Maschinengehäuse, Warnstreifen, Industrielampe, Industrieglas, Metallboden, Technikwand, Kabelkanal, Ventil, Industrieventilator, Industrietür |
| Sicherheit (0.18) | Code-Kisten, vier Code-Türen, Atombombe |
| Öl und Tankstelle (0.18) | Erkennung, Pumpe, Bohrturm, Speicher, Raffinerie, Zapfsäulen, Kanister, Sportwagen, Asphalt |
| Kernreaktor (0.18) | Mehrblock-Reaktor mit Turbine, Reaktorkristall-Erz |
| Sonstiges | Elektroauto, Telefon, PC (TechOS), Funkmast, Handy/Tablet (TechOS Mobile), Bank, TechBay, Strom-/Wasserzähler, TechNet (Webserver, Browser, Web-Baukasten), Elektronik-Werkbank (3D), Handbuch |

## 2. Stand der Phasen

| Phase | Inhalt | Status |
|---|---|---|
| 1 Logistik & Steuerung | Arm mit Zielen/Filter/Modi/Upgrades, Verbindungswerkzeug, Rutsche, Item-Sammler, Taktgeber, Füllstandsschalter | fertig (0.13.0) |
| 2 Produktion | Mischer, Montagemaschine, Verpackungsmaschine (Pakete), Einsetzer, Stahl-/Bronze-Kette, Produktions-/Automatisierungs-/Steuerungs-Upgrade | fertig (0.14.0) |
| 4 Steuerung II | Schaltgetriebe, Logikmodul (UND/ODER/XODER/NICHT/NUND/Speicher), Bewegungsmelder | fertig (0.14.0) |
| 5 Flüssigkeiten | Kondensator (Dampf -> Wasser), Durchflussmesser | fertig (0.14.0) |
| 6 Züge | Verladestation (be-/entladen), Gleisbelegtmelder (Streckensignal) | fertig (0.14.0) |
| 7 Bewegung | Drehlager (90°-Schritte) | fertig (0.14.0), ohne flüssige Drehung |
| 9 Statistik | Produktionszähler (Stück/min), Durchflussmesser, Scanner-Zeilen | fertig (0.14.0) |
| offen | Ablage mit sichtbarem Gegenstand, Mengenfilter, Drehzahlregler, Sequenz-Getriebe, Flüssigkeitsfilter/-mischer, Fahrpläne, Flüssigkeitswagen, Gantry/Linearachse, Tunnelbohrmaschine, Diagramme im Terminal, sichtbare Arm-Animation, flüssig drehende Bauwerke, animierte Handbuch-Tutorials | geplant |

## 3. Transport-Update (Auftrag „XXXL Transport“)

Schon vorher da: Schienen (Vanilla-Technik: Kurven, Steigungen, Weichen per Redstone), Antriebsschiene, Haltestelle,
Bahnhof, Prellbock, Transportwagen (Kistenlore), Verladestation, Gleisbelegtmelder, Förderbänder aller Art,
Elektroauto, Seilwinde/Kran/Aufzug.

| Teil | Inhalt | Status |
|---|---|---|
| T1 Seilbahnen | Station, Stütze, Bauwerkzeug, 10 Kabinenarten (Gondeln, Pendel, Sessel, Bubble, Schlepplift, Fracht), Türen, Seile, Fracht | fertig (0.15.0) |
| T2 Wintersport | Ski und Snowboard (fahrbar), Skistöcke, Schneekanone, Pistenmarkierungen, Liftkarte | fertig (0.16.0); Helm, Skischuhe, Pistenraupe, Skiverleih noch offen |
| T3 Züge | Dampf-, Diesel-, Elektro-, Rangierlok (Hand + Automatik), Kupplung, Fahrplan, Blocksignal mit Zugsicherung, Personen- und Kesselwagen | fertig (0.17.0); Loks sehen aus wie Loren mit Aufbau, Signale überwachen nur gerade Strecken |
| T4 Stadtverkehr | Straßenbahn mit Oberleitung, Haltestellenanzeige, Rolltreppe, Ticketautomat | geplant |
| T5 Übersicht | Transport-Terminal (alle Bahnen und Züge, Zustand, ein/aus) | geplant |

Ehrliche Grenzen: Unterschiedliche Seilbahn-Namen (Einseil-, Zweiseil-, Dreiseilumlaufbahn, Funitel …) unterscheiden
sich hier nur in Kabinenart und Seilzahl, nicht in eigener Technik. Monorail, Magnetbahn und U-Bahn würden auf den
gleichen Zügen aufbauen und kommen erst nach T3. Eigene Sounds (Aufnahmen) gibt es noch nicht; benutzt werden
Vanilla-Geräusche.

## 3b. Mega-Update 0.18 (Sicherheit, Kernenergie, Öl)

Fertig programmiert (kompiliert, im Spiel noch nicht getestet). Ehrliche Grenzen: Türen öffnen ohne Animation (wie
Vanilla), der Zapfschlauch ist starr, Turbine und Generator sind ein Block, Ölvorkommen sind unsichtbar (pro Chunk),
die Atombombe ist bewusst begrenzt (Radius 36, verteilt über viele Ticks), damit der Server nicht einfriert.

## 4. Regeln für jede Phase
1. Code prüfen, Fehler beheben, kompilieren.
2. Vorhandene Funktionen bleiben erhalten.
3. Neue Funktionen im Handbuch und im CHANGELOG dokumentieren.
4. JAR bauen und ehrlich sagen, was nur kompiliert und was im Spiel getestet ist.
