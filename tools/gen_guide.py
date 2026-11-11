#!/usr/bin/env python3
"""Erzeugt das Handbuch (Info-Menü) von TechCore.

Schreibt:
  src/client/java/.../client/screen/GuideData.java   (Kapitel, Einträge, Rezepte als Java-Code)
  Sprachdateien: guide.techcore.* (de_de und en_us; en_us bekommt vorerst denselben deutschen Text)
Aufruf vom Projektordner aus:  python3 -I tools/gen_guide.py
"""
import glob
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAIN = ROOT + "/src/main/"
REG = MAIN + "java/de/einfachgame/techcore/registry/"
LANG = MAIN + "resources/assets/techcore/lang/"
RECIPES = MAIN + "resources/data/techcore/recipe/"
OUT = ROOT + "/src/client/java/de/einfachgame/techcore/client/screen/GuideData.java"

CHAPTERS = [
    ("start", "guide_book", "Erste Schritte",
     "Willkommen bei TechCore!\n\n"
     "Die Mod hat zwei getrennte Kraftarten:\n"
     "- Strom: Generator oder Solargenerator erzeugen ihn, Kabel leiten ihn, Maschinen verbrauchen ihn, "
     "der Akku speichert ihn.\n"
     "- Drehung: Handkurbel oder Elektromotor drehen Wellen. Wellen und Zahnräder bringen die Drehung zu "
     "mechanischen Maschinen.\n\n"
     "Erster Aufbau: Generator hinstellen, Kohle hinein, mit Kabel zum Erz-Crusher verbinden. Erz hinein, Barren "
     "heraus.\n\n"
     "Links findest du alle Kapitel. In jedem Maschinenmenü öffnet der ?-Knopf oben rechts direkt die passende "
     "Seite.",
     []),
    ("power", "generator", "Strom",
     "Strom fließt von Erzeugern über Kabel zu Verbrauchern. Alles, was über Kabel verbunden ist, bildet ein "
     "Netz.\n\n"
     "Erzeuger: Generator (Brennstoff), Solargenerator (Tageslicht).\n"
     "Speicher: Akku. Er lädt, wenn zu viel Strom da ist, und hilft aus, wenn zu wenig da ist.\n"
     "Anzeigen: Kontrollpult (Summen) und Kontrollterminal (jede Maschine einzeln).",
     ["generator", "solar_generator", "battery", "cable", "strong_cable", "cable_connector", "cable_drum",
      "control_panel", "terminal"]),
    ("machines", "crusher", "Strom-Maschinen",
     "Diese Maschinen brauchen Strom. Rechtsklick öffnet das Menü: links hinein, rechts heraus.\n\n"
     "Es gibt keine Verdopplung: Aus einem Erz wird genau ein Barren, wie im Ofen.",
     ["crusher", "electric_furnace", "compressor", "sorter"]),
    ("mechanics", "shaft", "Antrieb (Drehung)",
     "Ein Antrieb (Handkurbel oder Elektromotor) dreht alles, was mit ihm verbunden ist: Wellen, Zahnräder, "
     "Getriebe und Maschinen.\n\n"
     "Drehzahl: wie schnell es dreht (U/min). Ein kleines Zahnrad an einem großen halbiert die Drehzahl, "
     "andersherum verdoppelt es sie.\n"
     "Leistung: wie viel der Antrieb schafft. Last: was die Maschinen brauchen. Ist die Last zu groß, ist das "
     "Netz überlastet.\n"
     "Blockiert: Zwei Antriebe drehen gegeneinander oder unterschiedlich schnell.\n\n"
     "Der Drehzahlmesser zeigt alle Werte.",
     ["hand_crank", "motor", "shaft", "gear_small", "gear_large", "gearbox", "clutch", "reverser", "speedometer",
      "gearshift"]),
    ("mech_machines", "mechanical_press", "Mechanische Maschinen",
     "Diese Maschinen laufen mit Drehung statt Strom. Schließe eine Welle an eine beliebige Seite an "
     "(zu sehen an den Messing-Ringen).\n\n"
     "Die meisten brauchen mindestens 16 U/min. Im Menü steht, ob die Drehzahl reicht.",
     ["mechanical_crusher", "mechanical_press", "mechanical_saw", "mechanical_mill", "mechanical_arm",
      "mechanical_drill", "drill_advancer"]),
    ("transport", "conveyor", "Förderung",
     "Förderbänder bewegen Gegenstände ohne Strom.\n\n"
     "Typischer Aufbau: Kiste -> Einlass -> Förderbänder -> Auslass -> Kiste oder Maschine.\n"
     "Verteiler und Filterweiche teilen den Strom der Gegenstände auf. Der Itemschacht bringt sie nach oben "
     "oder unten. Die Rutsche lässt Gegenstände senkrecht fallen, der Item-Sammler saugt herumliegende ein.\n\n"
     "Rechtsklick dreht ein Band. Redstone stoppt Einlass und Steuerband.",
     ["conveyor", "control_conveyor", "belt_inlet", "belt_outlet", "splitter", "filter_switch", "item_shaft",
      "pipe", "chute", "item_collector", "link_tool"]),
    ("rails", "loco_steam", "Schienen und Züge",
     "TechCore-Schienen funktionieren wie Vanilla-Schienen: Kurven, Steigungen und Weichen (Redstone an der "
     "Abzweigung) entstehen von selbst, und jede Lore fährt darauf.\n\n"
     "Der Transportwagen ist eine Lore mit 27 Plätzen. Antriebsschienen beschleunigen mit Strom statt Redstone, "
     "Haltepunkte bremsen (mit Redstone geben sie Schwung), Stationen melden per Redstone, wenn eine Lore da ist. "
     "Der Entladeblock unter einer Schiene leert oder füllt die Lore darüber.\n\n"
     "Züge: Setz eine Lok auf die Schiene, steig ein und fahr mit W/S (Fahrregler), Leertaste bremst. Mit der "
     "Kupplung erst die Lok, dann den Wagen anklicken – so hängst du Wagen an (auch Transportwagen). "
     "Automatik: Schleichen + Rechtsklick mit leerer Hand auf die Lok. Sie hält dann an jeder Station (bzw. nur an "
     "denen im Fahrplan), wartet und fährt weiter; am Prellbock wendet sie. Haltezeit: Schleichen + Rechtsklick mit "
     "einer Uhr. Blocksignale neben dem Gleis zeigen Rot, solange vor ihnen ein Wagen steht – Loks halten davor.",
     ["rail", "curve_rail", "switch_rail", "drive_rail", "stop_rail", "station", "end_stop", "cart", "unloader",
      "cart_loader", "track_detector", "loco_steam", "loco_diesel", "loco_electric", "loco_shunter",
      "passenger_wagon", "tank_wagon", "coupler", "schedule", "rail_signal"]),
    ("communication", "smartphone", "Handy, Geld, TechNet",
     "Telefone verbinden Spieler über die ganze Welt, ohne Strom.\n\n"
     "Jedes Telefon bekommt beim Setzen einen Namen. Im Telefonbuch stehen alle anderen Telefone, die gerade "
     "geladen sind (also bei denen jemand in der Nähe ist). Anrufen, beim anderen klingelt es, dort annehmen, dann "
     "schreibt ihr euch. Wer mehr als 12 Blöcke vom Telefon weggeht, legt auf.\n\n"
     "Der PC (TechOS) hat Rechner, Nachrichten an andere Spieler, Notizen und eine Systemanzeige. Er braucht 100 "
     "Strom pro Sekunde und einen Funkmast mit Strom in höchstens 400 Blöcken. Das Smartphone hat dasselbe "
     "TechOS zum Mitnehmen.\n\n"
     "Geld (Groschen): Erze, Barren und Edelsteine am Bankautomaten einzahlen. Mit der Bank-App überweisen, mit "
     "TechBay Sachen an andere verkaufen. Strom- und Wasserzähler verkaufen Strom und Wasser an andere Spieler; "
     "der Verbrauch wird automatisch vom Konto abgebucht.\n\n"
     "TechNet: Mit einem Webserver (Strom!) baust du im Web-Baukasten eigene Webseiten, die alle im Browser "
     "besuchen können. An der Elektronik-Werkbank entwirfst du eigene Handys und Tablets in 3D.",
     ["phone", "computer", "smartphone", "radio_tower", "atm", "power_meter", "water_meter", "web_server",
      "electronics_bench", "pcb", "cpu", "memory_chip", "battery_cell", "antenna_module", "display_panel",
      "speaker", "led", "phone_case"]),
    ("vehicles", "car", "Elektroauto",
     "Das Elektroauto fährt mit Strom aus seinem Akku (20.000 Energie, 2 Energie je Block).\n\n"
     "Einsteigen: Rechtsklick. Fahren: W Gas, S Bremse und rückwärts, A/D lenken, Leertaste Handbremse, "
     "Schleichen aussteigen. Ein Beifahrer passt auch hinein. Oben siehst du Tempo und Akkustand.\n\n"
     "Laden: Stell das Auto neben eine Ladesäule (höchstens 3 Blöcke), die Strom über ein Kabel bekommt.",
     ["car", "charger"]),
    ("steam", "boiler", "Dampf und Flüssigkeiten",
     "Flüssigkeiten (Wasser, Lava, Dampf) fließen durch Flüssigkeitsrohre von selbst vom Volleren zum Leereren.\n\n"
     "Dampfkraftwerk: Pumpe auf Wasser, Rohr zum Dampfkessel. Den Kessel heizen: Kohle/Holz ins Inventar, Lava "
     "über ein zweites Rohr oder eine Elektroheizung daneben. Ab 100 °C entsteht Dampf. Eine Dampfmaschine direkt "
     "am Kessel gibt Drehung, eine Dampfturbine gibt Strom.\n\n"
     "Wichtig: Wasser und Dampf brauchen getrennte Rohre. Ein Manometer zeigt Temperatur und Druck.",
     ["fluid_pipe", "tank", "pump", "boiler", "heater", "steam_engine", "steam_turbine", "gauge", "condenser", "flow_meter"]),
    ("farming", "harvester", "Landwirtschaft",
     "Automatische Farm: Erntemaschine und Pflanzmaschine an den Rand des Feldes stellen (auf Höhe der "
     "Pflanzen), beide arbeiten im Umkreis von 4 Blöcken. Ein Sprinkler hält den Acker nass und lässt alles "
     "schneller wachsen. Ein Trichter oder Rohr an der Erntemaschine bringt die Ernte weg.\n\n"
     "Holzfäller: mit der Vorderseite vor einen Baum stellen, Setzlinge hinein. Er fällt den Baum und pflanzt neu.",
     ["harvester", "planter", "tree_cutter", "sprinkler"]),
    ("factory", "auto_crafter", "Fabrik und Steuerung",
     "Auto-Werkbank: stellt jedes Werkbank-Rezept selbst her. Zusammen mit Rohren, Armen und Förderbändern "
     "entstehen ganze Produktionsketten (z. B. Erz -> Crusher -> Ofen -> Presse -> Auto-Werkbank).\n\n"
     "Upgrades: Rechtsklick mit einem Upgrade auf eine Industriemaschine baut es ein (bis 4 je Art). Beim Abbauen "
     "fallen sie wieder heraus.\n\n"
     "Fehler: Schleichen + Rechtsklick auf eine Industriemaschine zeigt ihren Zustand. Der Fabrik-Scanner zeigt "
     "ganze Netze und listet alle Probleme in der Nähe.\n\n"
     "Funk: Funksender und -empfänger auf denselben Kanal stellen. Der Empfänger gibt Redstone aus, Maschinen "
     "gehen bei Redstone aus. So steuerst du Maschinen aus der Ferne, auch mit der Fernbedienung.",
     ["auto_crafter", "blueprint", "builder", "scanner", "speed_upgrade", "efficiency_upgrade", "capacity_upgrade", "range_upgrade",
      "wireless_sender", "wireless_receiver", "remote_control", "redstone_timer", "level_switch", "mixer", "assembler",
      "packager", "deployer", "item_counter", "logic_gate", "motion_sensor", "production_upgrade",
      "automation_upgrade", "control_upgrade", "steel_blend", "steel_ingot", "steel_sheet", "bronze_blend",
      "bronze_ingot", "bronze_gear", "machine_part", "control_board", "package"]),
    ("deco", "hazard_stripes", "Industrie-Deko",
     "Blöcke, damit die Fabrik auch nach Fabrik aussieht.",
     ["steel_plate", "steel_grate", "machine_casing", "hazard_stripes", "industrial_lamp", "industrial_glass",
      "metal_floor", "tech_wall", "cable_duct", "valve", "industrial_fan", "industrial_door"]),
    ("movers", "anchor", "Bewegliche Bauwerke",
     "Baue aus Konstruktionsrahmen ein Gerüst und setze den Bauwerksanker daran. Verbundene Rahmen fahren "
     "gemeinsam.\n\n"
     "Der Anker braucht Strom. Rechtsklick öffnet die Steuerung. Der Pfeil zeigt die Fahrtrichtung.\n"
     "Frachtrahmen haben ein kleines Inventar, das mitfährt.\n\n"
     "Mechanischer Kolben: wird mit Drehung angetrieben und mit Redstone gesteuert. Er schiebt eine Reihe Blöcke "
     "(mit Inhalt) oder ein ganzes Rahmen-Bauwerk und zieht es wieder zurück.",
     ["frame", "cargo_frame", "anchor", "mechanical_piston", "bearing"]),
    ("ropeways", "ropeway_station", "Seilbahn und Ski",
     "Seilbahnen bringen Spieler und Fracht über Berge und Täler: Gondelbahn, Sessellift, Schlepplift, "
     "Pendelbahn oder Materialseilbahn.\n\n"
     "So baust du eine: 1. Stationen in den Bahnsteig setzen (die Kabinen halten links und rechts davon, der "
     "Kabinenboden ist auf Höhe der Oberkante). 2. Masten bauen und oben einen Stützenkopf setzen (mindestens 4 "
     "Blöcke über dem Boden, das Seil hängt 3 Blöcke über dem Kabinenboden). 3. Mit dem Seilbahn-Bauwerkzeug die "
     "erste Station anklicken, dann der Reihe nach Stützen und Mittelstationen, zum Schluss mit Schleichen die "
     "letzte Station. 4. Die erste Station ist der Antrieb: Kabel anschließen, Rechtsklick, Start.\n\n"
     "In der Antriebsstation stellst du Kabinenart, Anzahl, Tempo, Haltezeit, Farbe und Seile ein. Ein "
     "Redstone-Signal an der Antriebsstation hält die Bahn an (Not-Halt). Aussteigen: Schleichen (am besten an "
     "einer Station!). Aus Sesseln und Schleppbügeln steigst du an den Endstationen von selbst aus.\n\n"
     "Fracht: Kabinenart Frachtkorb. An jeder Station stellst du ein, ob dort beladen, entladen oder beides wird. "
     "Das Lager der Station füllst du mit Trichtern, Armen oder Förderbändern. Mit „Liftkarte nötig“ darf nur "
     "einsteigen, wer eine Liftkarte dabeihat.\n\n"
     "Wintersport: Zieh Ski oder ein Snowboard an (Fußplatz). Auf Schnee und Eis gleitest du in Blickrichtung, "
     "bergab wirst du schneller. S bremst, W schiebt an (mit Skistöcken kräftiger). Die Schneekanone macht "
     "Schnee für deine Piste, Pistenmarkierungen zeigen Skifahrern die Schwierigkeit.",
     ["ropeway_station", "ropeway_pylon", "ropeway_tool", "lift_pass", "ski", "snowboard", "ski_poles",
      "snow_cannon", "piste_marker_blue", "piste_marker_red", "piste_marker_black"]),
    ("security", "code_chest", "Sicherheit",
     "Zahlenschlösser schützen Kisten und Türen. Wer den Block setzt, ist Besitzer und legt beim ersten Öffnen "
     "einen Code mit 3 bis 8 Ziffern fest. Andere müssen den Code eingeben; erst dann öffnet sich die Kiste bzw. "
     "die Tür. Gesperrt lassen sich die Blöcke nicht abbauen, Trichter kommen nicht an den Kisteninhalt.\n\n"
     "Im Zahlenschloss kann der Besitzer den Code ändern, wieder sperren, die Autosperre einstellen (nach so vielen "
     "Sekunden wird automatisch gesperrt bzw. die Tür geschlossen), Redstone für Türen erlauben und Spieler "
     "freigeben (Namen eingeben). Freigegebene Spieler öffnen ohne Code. Nach 5 falschen Versuchen ist das Schloss "
     "30 Sekunden gesperrt.\n\n"
     "Die Atombombe: Startcode festlegen, mit dem Code scharf schalten – nach 15 Sekunden gibt es eine riesige "
     "Explosion mit Krater (Radius 36), Feuer und Pilzwolke. Während des Countdowns entschärft der Code sie wieder. "
     "Sie funktioniert nur, wenn die Spielregel tntExplodes an ist.",
     ["code_chest", "industrial_code_chest", "code_door", "industrial_code_door", "reinforced_code_door",
      "factory_code_door", "nuke"]),
    ("oil", "oil_derrick", "Öl und Tankstelle",
     "Unter vielen Chunks liegt Rohöl (unsichtbar im Boden). Die Öl-Erkennungsmaschine zeigt per Rechtsklick, "
     "wie viel Öl im Chunk ist und wo das größte Vorkommen in der Nähe liegt. Darauf setzt du eine Öl-Pumpe oder "
     "den stärkeren Ölbohrturm (beide brauchen Strom). Ist ein Vorkommen leer, ist es leer.\n\n"
     "Rohöl läuft durch Rohre in einen Öl-Speicher und dann in die Raffinerie (Strom). Sie macht daraus Benzin "
     "(oben), Diesel (links), Schmieröl (rechts) sowie Kunststoff und Teer im Menü. Mit dem Knopf \"Ziel\" "
     "stellst du ein, ob sie alles macht oder nur Benzin, nur Diesel oder nur Schmieröl (dann deutlich mehr "
     "davon). Ist ein Ausgang voll, läuft sie trotzdem weiter; der Überschuss geht verloren.\n\n"
     "Tankstelle: Benzintank neben oder unter die Zapfsäule. Sportwagen bis 4 Blöcke heranfahren, im Menü "
     "\"Tanken\" drücken. Die Diesel-Zapfsäule tankt Dieselloks. Mit dem Kanister kannst du Sprit tragen. "
     "Teer + Kies ergibt Asphalt, auf dem man schneller ist.",
     ["oil_scanner", "oil_pump", "oil_derrick", "oil_storage", "refinery", "oil_terminal", "gas_station_tank",
      "gas_pump", "diesel_pump", "station_terminal", "station_roof", "station_sign", "oil_barrel", "asphalt",
      "canister", "plastic", "tar", "sports_car"]),
    ("reactor", "reactor_controller", "Kernreaktor",
     "Ein rein fiktiver Reaktor, der aus Wärme Dampf und damit Strom macht. Grundstoff ist der sehr seltene "
     "TechCore-Reaktorkristall tief unter Y -40.\n\n"
     "Aufbau: ein geschlossener Kasten aus Reaktor-Gehäuse (innen höchstens 5x5x5). In die Wände kommen der "
     "Kontrollblock (nicht an eine Kante), mindestens ein Kühlwasser-Einlass und ein Dampf-Auslass, gern auch "
     "Verstärkung und eine Notabschaltung. Innen: Kerne, Steuerstäbe, Kühlrohre und Wärmetauscher (oder Luft). "
     "Im Kontrollblock \"Prüfen\" zeigt Fehler mit Position.\n\n"
     "Betrieb: Brennelemente einlegen, Wasser in den Einlass pumpen, Start. Steuerstäbe weiter rein = weniger "
     "Wärme. Ab 800 °C gibt es Alarm, ab 1000 °C schaltet die Auto-Abschaltung ab. Wird es trotzdem über 1200 °C "
     "heiß, explodiert der Reaktor: Schutt bleibt liegen, der Reaktor muss neu aufgebaut werden. Am Auslass hängt "
     "die Reaktorturbine, die Strom ins Netz gibt.",
     ["reactor_crystal_ore", "reactor_crystal", "reactor_fuel_cell", "reactor_casing", "reactor_reinforced", "reactor_controller",
      "reactor_core", "reactor_control_rod", "reactor_coolant_tube", "reactor_heat_exchanger", "reactor_inlet",
      "reactor_outlet", "reactor_emergency_stop", "reactor_turbine", "reactor_terminal", "reactor_debris"]),
    ("lifts", "winch", "Kran und Aufzug",
     "Eine Winde hält ein Seil, am Ende hängt ein Haken. Alles, was am Haken hängt (zum Beispiel eine "
     "Lastplattform), fährt hoch und runter.\n\n"
     "Winde: braucht Drehung. Motorwinde: braucht Strom und hat Haltepunkte im Menü.\n"
     "Kran: Kranarm als Bahn, darunter der Laufwagen mit Winde.\n"
     "Hubanschläge neben der Bahn bestimmen, wo die Fahrt hält.",
     ["winch", "motor_winch", "rope", "hook", "load_platform", "crane_arm", "trolley", "lift_stop"]),
]

# Zusätzliche Tipps zu einzelnen Blöcken (werden an den Hilfetext angehängt).
EXTRA = {
    "generator": "Ist sein Energiespeicher voll, pausiert er und spart so Brennstoff.",
    "solar_generator": "Braucht freien Himmel direkt darüber. Nachts und bei Regen liefert er nichts. Ein Akku "
                       "daneben überbrückt die Nacht. Platten, die sich berühren, bilden ein Solarfeld: nur eine "
                       "braucht ein Kabel, das Menü zeigt die Leistung des ganzen Feldes.",
    "battery": "Einfach ins Netz setzen. Das Menü zeigt, ob er lädt oder Strom abgibt. Akkus, die sich berühren, "
               "bilden eine Akku-Gruppe: Die Energie wird gleichmäßig geteilt, nur einer braucht ein Kabel, und das "
               "Menü zeigt die Summe.",
    "cable": "Einfach zwischen Erzeuger und Maschine legen.",
    "cable_connector": "Für lange Wege durch die Luft: zwei Anschlüsse setzen und mit der Kabeltrommel verbinden. "
                       "Höchstens 4 Kabel je Anschluss, jedes bis 24 Blöcke lang. Fahren Anschlüsse auseinander "
                       "(Bohrvortrieb, Anker), dehnt sich das Kabel und reißt ab 32 Blöcken.",
    "cable_drum": "Aus 8 Kabeln und einem Stock: 32 Blöcke Kabel. Die Leiste am Item zeigt, wie viel noch drauf ist. "
                  "Reißt ein Kabel oder baust du einen Anschluss ab, fällt 1 Kabel je 4 Blöcke heraus.",
    "strong_cable": "Für große Netze mit vielen Maschinen oder starken Erzeugern.",
    "control_panel": "Zeigt erzeugten, verbrauchten und gespeicherten Strom des ganzen Netzes.",
    "terminal": "Erkennt auch Motoren, Antriebsschienen, Anker, Motorwinden und Laufwagen.",
    "crusher": "Erz in den Eingang (blauer Pfeil) legen, Barren aus dem Ausgang (orangefarbener Pfeil) nehmen.",
    "electric_furnace": "Funktioniert wie ein Ofen, nur mit Strom statt Kohle.",
    "compressor": "Zum Beispiel 9 Eisenbarren zu einem Eisenblock.",
    "sorter": "Lege einen Gegenstand in den Filterplatz. Passende Teile gehen in den grünen Ausgang, der Rest in "
              "den grauen.",
    "hand_crank": "Ideal zum Testen. Für Dauerbetrieb nimm den Elektromotor.",
    "motor": "Die Welle kommt vorne heraus (Seite mit dem Flansch). Er braucht Strom über Kabel.",
    "shaft": "Wellen verbinden sich nur in ihrer Längsrichtung.",
    "gear_small": "Zahnräder nebeneinander greifen ineinander und drehen gegenläufig. Die Achse geht durch: Du "
                  "kannst ein Zahnrad auch wie eine Welle benutzen.",
    "gear_large": "Großes an kleinem Zahnrad: Drehzahl ändert sich um den Faktor 2. Die Achse geht durch, auch als "
                  "Welle nutzbar.",
    "gearbox": "Praktisch, um eine Welle in mehrere Richtungen zu verzweigen.",
    "clutch": "Mit einem Hebel daneben kannst du Maschinen bequem an- und ausschalten.",
    "reverser": "Nützlich, wenn eine Maschine oder Winde in die andere Richtung drehen soll.",
    "speedometer": "Am besten direkt vor die Maschine setzen, die du prüfen willst.",
    "mechanical_crusher": "Wie der Erz-Crusher, aber ohne Strom.",
    "mechanical_press": "Rezepte: 9 Barren -> Block, 9 Nuggets -> Barren, 4 Lehmbälle -> Lehm, 4 Sand -> Sandstein, "
                        "9 Weizen -> Heuballen und mehr.",
    "mechanical_saw": "Funktioniert mit allen Holzarten, auch Bambus und Nether-Holz.",
    "mechanical_mill": "Weitere Rezepte: Bruchstein -> Kies, Kies -> Sand, Lehm -> 4 Lehmbälle, Lohenrute -> "
                       "Lohenstaub.",
    "mechanical_drill": "Die Antriebswelle kommt nur von hinten (Messing-Ring). Bohrmaschinen nebeneinander mit gleicher Bohrrichtung bilden einen Bohrkopf: Ein Antrieb "
                        "reicht für alle (wenn seine Leistung genügt), und ist eine voll, landet der Fund in den "
                        "anderen. So bohrst du breite Tunnel.",
    "drill_advancer": "Baue das Bohrgerät so, dass alles hinter die Bohrmaschinen passt (sonst stößt es seitlich an). "
                      "Strom muss mitfahren: Generator oder Akku direkt am Motor, kein Kabel zurück zur Basis. Ein "
                      "Spieler, der oben steht, fährt mit. Redstone hält ihn an.",
    "drive_rail": "Alle paar Blöcke eine Antriebsschiene, dann rollt die Lore dauerhaft. Bergauf öfter setzen.",
    "station": "Typischer Bahnhof: Haltepunkt, dahinter Station mit Entladeblock darunter und Kiste daneben. Die "
               "Station kann über Redstone den Haltepunkt nach dem Entladen wieder freigeben.",
    "cart": "Anschieben: einfach dagegen laufen. Abbauen: draufschlagen, dann fällt der Wagen samt Inhalt heraus.",
    "pipe": "Ein Rohr nimmt nichts heraus: Es verteilt nur, was hineinkommt. Trichter, die in ein Rohr zeigen, sind "
            "Eingänge. Die Ausgänge werden reihum gefüllt.",
    "unloader": "Ist er voll mit Strom, schafft er 20 Gegenstände pro Sekunde. Mit einem Rohr daneben gehen die "
                "Sachen gleich weiter.",
    "computer": "TechOS 2.0: Desktop mit Fenstern, Startmenü und Taskleiste. Eingebaut: Dateien, Editor, Rechner, "
                "Nachrichten, App Store, Einstellungen, Task-Manager. Im App Store: Paint, Snake, Minesweeper, 2048, "
                "Tic-Tac-Toe, Wetter, GPS, Stoppuhr, Kalender. Dateien und Apps bleiben im PC gespeichert.",
    "boiler": "Wasser und Dampf brauchen getrennte Rohre. Eine Dampfmaschine oder Turbine direkt am Kessel "
              "bekommt den Dampf ohne Rohr. Temperatur steigt langsam: Geduld beim ersten Anheizen.",
    "pump": "Wasser ist unendlich (die Quelle bleibt). Lava-Quellen werden verbraucht.",
    "tank": "Tanks übereinander laufen nach unten zusammen. Mit Rohren gleicht sich der Füllstand aus.",
    "steam_turbine": "Wirkungsgrad 50 %: 2 mB Dampf ergeben 1 Strom.",
    "harvester": "Erntet auch Kürbisse, Melonen, Zuckerrohr, Kakteen, Bambus, Beeren, Kakao und Netherwarzen.",
    "planter": "Freie Felder: Luft über Ackerboden (oder passendem Boden für Setzlinge).",
    "tree_cutter": "Bis 256 Stämme pro Baum. Laub wird mit abgebaut (für Setzlinge und Äpfel).",
    "sprinkler": "Wasser: über Rohr oder eine Wasserquelle direkt daneben.",
    "auto_crafter": "Menü: Spalten 1-3 sind die Vorlage (wird nicht verbraucht), Spalten 4-8 Zutaten, Spalte 9 "
                    "Ergebnisse. Trichter und Rohre füllen nur Zutaten nach, die in der Vorlage vorkommen.",
    "blueprint": "Kisteninhalte werden nicht kopiert. Die Blaupause bleibt im Item gespeichert und kann beliebig "
                 "oft benutzt werden.",
    "builder": "Das Bauwerk entsteht mittig vor der Vorderseite, auf Höhe des Roboters. Bereits belegte Stellen "
               "werden ausgelassen. Schleichen + Rechtsklick zeigt, was fehlt.",
    "mechanical_piston": "Für große Tore, Brücken und Plattformen: Konstruktionsrahmen vor den Kolbenkopf bauen, "
                         "dann bewegt er das ganze Rahmen-Bauwerk (bis 256 Blöcke). Drehzahl bestimmt das Tempo.",
    "scanner": "Grün = Erzeuger, weiß = Verbraucher, rot = Problem (kurze Partikel über den Maschinen).",
    "wireless_sender": "64 Kanäle (0 bis 63). Mehrere Sender und Empfänger pro Kanal sind erlaubt.",
    "remote_control": "Die Fernbedienung wirkt in der ganzen Dimension. Nach einem Server-Neustart ist ihr Kanal aus.",
    "radio_tower": "Ein Funkmast reicht für alle PCs und Handys in 400 Blöcken Umkreis.",
    "smartphone": "Apps aus dem App Store werden im Handy gespeichert. Zum Verkaufen auf TechBay: Ware in die "
                  "Haupthand, Handy in die Zweithand.",
    "atm": "Kurse zum Beispiel: Kohle 1, Eisenbarren 5, Gold 10, Smaragd 25, Diamant 40, Netheritbarren 250 "
           "Groschen. Die Erzkurse-App zeigt alle.",
    "power_meter": "Der Anbieter setzt den Zähler (Blickrichtung = Ausgang) und stellt mit Rechtsklick den Preis "
                   "ein. Der Kunde macht Rechtsklick und hat damit einen Vertrag. Ohne Geld wird nichts geliefert.",
    "water_meter": "Funktioniert wie der Stromzähler, nur mit Rohren: hinten Wasser vom Anbieter, vorne zum Kunden.",
    "web_server": "Im Web-Baukasten: Neue Webseite, Adresse wählen (z. B. mein-shop.tc), Seiten schreiben. "
                  "Bausteine: # Titel, ## Überschrift, - Liste, [knopf:Text](seite), [bild:diamond], "
                  "[kaufen:Nummer] für TechBay-Angebote, [bezahlen:10:Spenden], [gaestebuch].",
    "electronics_bench": "Links Bauteile wählen und auf die Platine setzen (R dreht, Rechtsklick entfernt), "
                         "Farben für Gehäuse, Rahmen, Platine und Bauteile wählen. Rechts siehst du das Gerät in 3D. "
                         "Mit dem Handy in der Hand kannst du es umbauen: Daten bleiben, alte Bauteile kommen zurück.",
    "mixer": "Produktionskette Stahl: Mischer (2 Eisen + 1 Kohle) -> Stahlmischung -> Ofen -> Stahlbarren -> Presse -> "
             "Stahlblech -> Montagemaschine -> Maschinenteil. Mit Armen und Förderbändern verbunden läuft das von "
             "allein. Zutaten in die oberen zwei Reihen, Ergebnisse unten.",
    "assembler": "Rezepte u. a.: Maschinenteil (2 Stahlblech, 4 Eisennuggets, 1 Redstone), Steuerplatine (Leiterplatte, "
                 "Prozessor, 2 Redstone), Bauteile fürs Handy, Schienen, Eimer, Kolben, Ketten.",
    "logic_gate": "Wie ein Verstärker setzen: Der Pfeil zeigt zum Ausgang. Speicher-Modus: Impuls links = an, "
                  "Impuls rechts = aus (z. B. für Fabrik an/aus mit zwei Knöpfen).",
    "track_detector": "Signal-Strecke: Gleisbelegtmelder am Anfang eines Abschnitts in Fahrtrichtung, sein Signal an die "
                      "Haltestelle davor. Ist der Abschnitt belegt, wartet der nächste Zug.",
    "bearing": "Rahmen auf das Lager setzen und daran bauen (z. B. eine Tür aus Rahmen). Hebel oder Knopf ans Lager: "
               "jeder Impuls dreht um 90°. Die Drehung passiert in einem Schritt (ohne Zwischenbilder).",
    "car": "Ein Schlag (wenn niemand drin sitzt) baut das Auto ab. Achtung: Die Akkuladung geht dabei verloren.",
    "charger": "Rechtsklick zeigt, wie weit das Auto geladen ist.",
    "phone": "Den Namen kann man später nicht ändern (Telefon abbauen und neu setzen).",
    "mechanical_arm": "Funktioniert mit Kisten, Fässern und Maschinen.\n\nMehrere Ziele: Verbindungswerkzeug "
                      "nehmen, Arm anklicken, dann mit Schleichen die Kisten anklicken (1x = Ziel, 2x = Quelle, "
                      "3x = lösen). Schleichen + Klick auf den Arm schaltet zwischen reihum und Priorität. "
                      "Upgrades: Tempo, Kapazität (mehr je Griff), Reichweite (+2 Blöcke).",
    "link_tool": "Schleichen + Rechtsklick in die Luft löscht alle Verknüpfungen des ausgewählten Arms.",
    "level_switch": "Beispiel: Füllstandsschalter an die Ausgabekiste, Signal geht an die Maschine: Ist die Kiste "
                    "zu 90 % voll, hält die Maschine an.",
    "conveyor": "Gegenstände, die auf das Band fallen, werden mitgenommen. Bergauf und bergab: Setze ein "
                "Band eine Ebene höher direkt davor (oder dahinter), dann wird dieses Band zur Rampe, wie bei "
                "Vanilla-Schienen.",
    "belt_inlet": "Der Anfang jeder Förderstrecke.",
    "belt_outlet": "Das Ende jeder Förderstrecke.",
    "splitter": "Gut, um mehrere Maschinen gleichmäßig zu füttern.",
    "item_shaft": "Damit lassen sich Gegenstände senkrecht bewegen.",
    "cargo_frame": "Gut für mitfahrende Vorräte.",
    "winch": "Rechts gedreht hebt sie, links gedreht senkt sie (die Richtungsumkehr hilft).",
    "motor_winch": "Hergestellt aus Winde, Elektromotor und Redstone.",
    "hook": "Rechtsklick auf den Haken ruft den Aufzug zu dir.",
    "crane_arm": "Eine lange Reihe Kranarme ist die Fahrbahn.",
    "trolley": "Rechtsklick öffnet die Steuerung.",
}

GUIDE_TEXT = {
    "guide.techcore.title": "TechCore-Handbuch",
    "guide.techcore.help": "Anleitung öffnen",
    "guide.techcore.recipe": "Rezept",
    "guide.techcore.shapeless": "Anordnung egal",
    "guide.techcore.count": "ergibt %s",
    "guide.techcore.back": "Zurück",
    "guide.techcore.page": "Seite %1$s / %2$s",
    "guide.techcore.no_recipe": "Kein Werkbank-Rezept",
    "item.techcore.guide_book": "TechCore-Handbuch",
    "tooltip.techcore.guide_book": "Rechtsklick öffnet die Anleitung zu allen TechCore-Blöcken.",
}


def field_map():
    m = {}
    for f in glob.glob(REG + "*.java"):
        s = open(f, encoding="utf-8").read()
        cls = os.path.basename(f)[:-5]
        for fld, name in re.findall(r'public static final (?:Block|Item) (\w+) = (?:\w+\.)?(?:registerBlock|registerItem|register|part|item|cartItem|door)\(\s*"(\w+)"', s):
            m[name] = cls + "." + fld
    m["guide_book"] = "ModGuide.GUIDE_BOOK"
    m["car"] = "ModCars.CAR_ITEM"
    m["industrial_door"] = "ModDeco.INDUSTRIAL_DOOR"
    return m


def item_ref(item_id, fields):
    ns, name = item_id.split(":")
    if ns == "minecraft":
        if name.endswith("_dye"):
            # Ab Minecraft 26 sind Farbstoffe eine Sammlung: Items.DYE.yellow() usw.
            parts = name[:-4].split("_")
            return "Items.DYE." + parts[0] + "".join(x.capitalize() for x in parts[1:]) + "()"
        if name.endswith("_concrete"):
            parts = name[:-9].split("_")
            return "Items.CONCRETE." + parts[0] + "".join(x.capitalize() for x in parts[1:]) + "()"
        return "Items." + name.upper()
    return fields[name]


def recipe(block, fields):
    p = RECIPES + block + ".json"
    if not os.path.exists(p):
        return None
    d = json.load(open(p))
    grid = ["null"] * 9
    if d["type"] == "minecraft:crafting_shaped":
        pat = d["pattern"]
        for r, row in enumerate(pat):
            for c, ch in enumerate(row):
                if ch != " ":
                    ing = d["key"][ch]
                    ing = ing if isinstance(ing, str) else ing.get("item")
                    grid[r * 3 + c] = item_ref(ing, fields)
        shapeless = "false"
    else:
        for i, ing in enumerate(d["ingredients"]):
            ing = ing if isinstance(ing, str) else ing.get("item")
            grid[i] = item_ref(ing, fields)
        shapeless = "true"
    return "new Recipe(new ItemLike[]{%s}, %d, %s)" % (", ".join(grid), d["result"].get("count", 1), shapeless)


def main():
    fields = field_map()
    de = json.load(open(LANG + "de_de.json", encoding="utf-8"))
    en = json.load(open(LANG + "en_us.json", encoding="utf-8"))
    texts = dict(GUIDE_TEXT)
    seen = set()
    chapters_java = []
    for cid, icon, title, intro, blocks in CHAPTERS:
        texts["guide.techcore.chapter." + cid] = title
        texts["guide.techcore.chapter." + cid + ".text"] = intro
        entries = []
        for b in blocks:
            assert b in fields, b
            assert b not in seen, b
            seen.add(b)
            tip = de.get("tooltip.techcore." + b, "")
            body = tip + ("\n\n" + EXTRA[b] if b in EXTRA else "")
            texts["guide.techcore.entry." + b] = body
            r = recipe(b, fields) or "null"
            entries.append('                new Entry("%s", %s, %s)' % (b, fields[b], r))
        chapters_java.append('        new Chapter("%s", %s, List.of(\n%s))' % (
            cid, fields[icon], ",\n".join(entries)))
    missing = [k[len("tooltip.techcore."):] for k in de if k.startswith("tooltip.techcore.")
               and k[len("tooltip.techcore."):] not in seen and k != "tooltip.techcore.guide_book"]
    assert not missing, missing

    for k, v in texts.items():
        de[k] = v
        if k not in en or k.startswith("guide.") or k.endswith("guide_book"):
            en[k] = v
    for path, data in ((LANG + "de_de.json", de), (LANG + "en_us.json", en)):
        with open(path, "w", encoding="utf-8") as fh:
            json.dump(data, fh, ensure_ascii=False, indent=2)
            fh.write("\n")

    java = '''package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.registry.ModBlocks;
import de.einfachgame.techcore.registry.ModCables;
import de.einfachgame.techcore.registry.ModCars;
import de.einfachgame.techcore.registry.ModComputers;
import de.einfachgame.techcore.registry.ModConstruct;
import de.einfachgame.techcore.registry.ModDeco;
import de.einfachgame.techcore.registry.ModEconomy;
import de.einfachgame.techcore.registry.ModElectronics;
import de.einfachgame.techcore.registry.ModLogistics;
import de.einfachgame.techcore.registry.ModFactory;
import de.einfachgame.techcore.registry.ModControl;
import de.einfachgame.techcore.registry.ModRopeways;
import de.einfachgame.techcore.registry.ModWinter;
import de.einfachgame.techcore.registry.ModTrains;
import de.einfachgame.techcore.registry.ModSecurity;
import de.einfachgame.techcore.registry.ModOil;
import de.einfachgame.techcore.registry.ModReactor;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.registry.ModGuide;
import de.einfachgame.techcore.registry.ModIndustry;
import de.einfachgame.techcore.registry.ModLifts;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.registry.ModMechanics;
import de.einfachgame.techcore.registry.ModMovers;
import de.einfachgame.techcore.registry.ModPhones;
import de.einfachgame.techcore.registry.ModPipes;
import de.einfachgame.techcore.registry.ModRails;
import de.einfachgame.techcore.registry.ModSteam;
import de.einfachgame.techcore.registry.ModTransport;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * Inhalt des Handbuchs: Kapitel, Einträge und Werkbank-Rezepte.
 * NICHT von Hand ändern: wird von tools/gen_guide.py aus den Rezeptdateien erzeugt.
 * Die Texte stehen in den Sprachdateien (guide.techcore.*).
 */
final class GuideData {

    private GuideData() {
    }

    /** Ein Werkbank-Rezept: 9 Felder (null = leer), Anzahl, und ob die Anordnung egal ist. */
    record Recipe(ItemLike[] grid, int count, boolean shapeless) {
    }

    record Entry(String id, ItemLike icon, Recipe recipe) {
    }

    record Chapter(String id, ItemLike icon, List<Entry> entries) {
    }

    static final List<Chapter> CHAPTERS = List.of(
%s);

    /** Sucht einen Eintrag nach seiner Block-Kennung, oder null. */
    static Entry find(String id) {
        for (Chapter chapter : CHAPTERS) {
            for (Entry entry : chapter.entries()) {
                if (entry.id().equals(id)) {
                    return entry;
                }
            }
        }
        return null;
    }

    /** Das Kapitel, in dem ein Eintrag steht (oder das erste Kapitel). */
    static Chapter chapterOf(String id) {
        for (Chapter chapter : CHAPTERS) {
            for (Entry entry : chapter.entries()) {
                if (entry.id().equals(id)) {
                    return chapter;
                }
            }
        }
        return CHAPTERS.get(0);
    }
}
''' % (",\n".join(chapters_java))
    with open(OUT, "w", encoding="utf-8") as fh:
        fh.write(java)
    print("Kapitel:", len(CHAPTERS), "Einträge:", len(seen), "Texte:", len(texts))


if __name__ == "__main__":
    main()
