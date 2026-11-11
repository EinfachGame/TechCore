#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Rezepte und Texte für Züge (TechCore 0.17).

Aufruf vom Projektordner aus:  python3 -I tools/gen_trains.py   (danach tools/gen_guide.py)
"""
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402
import pix as P  # noqa: E402
from PIL import Image  # noqa: E402

S = G.S
el = S.el
A, D = G.A, G.D
wj, rj = G.wj, G.rj
TEX, ITEX = G.TEX, G.ITEX


def ipath(n):
    return ITEX + n + ".png"


def M16(fn):
    return P.mask(16, fn)


def poly(pts):
    return lambda d, s: d.polygon(pts, fill=255)


def loco_icon(name, body, extra):
    wheels = M16(lambda d, s: [d.ellipse((x, 44, x + 14, 58), fill=255) for x in (8, 26, 44)])
    frame = M16(lambda d, s: d.rectangle((4, 40, 60, 46), fill=255))
    layers = [(frame, (50, 52, 58), {}), (wheels, (40, 40, 44), {"outline": 0.6})] + extra
    layers.insert(1, (M16(body), None, {}))
    out = []
    for m, c, o in layers:
        if c is None:
            continue
        out.append((m, c, o))
    P.item(ipath(name), out)


def textures():
    red, green, yellow, blue = (196, 40, 36), (40, 140, 64), (226, 180, 36), (36, 84, 176)
    # Dampflok: Kessel, Schornstein, Führerhaus
    boiler = M16(poly([(6, 24), (40, 24), (40, 42), (6, 42)]))
    chimney = M16(poly([(10, 10), (18, 10), (18, 26), (10, 26)]))
    cab = M16(poly([(38, 14), (60, 14), (60, 42), (38, 42)]))
    win = M16(poly([(44, 18), (54, 18), (54, 26), (44, 26)]))
    loco_icon("loco_steam", lambda d, s: None, [(boiler, (44, 46, 52), {}), (chimney, (30, 30, 34), {}),
                                                 (cab, red, {}), (win, (170, 210, 235), {"outline": None})])
    hood = M16(poly([(6, 24), (36, 24), (36, 42), (6, 42)]))
    loco_icon("loco_diesel", lambda d, s: None, [(hood, red, {}), (cab, red, {}),
                                                  (win, (170, 210, 235), {"outline": None})])
    body = M16(poly([(4, 16), (60, 16), (60, 42), (4, 42)]))
    pant = M16(lambda d, s: (d.line((22, 16, 32, 4), fill=255, width=3), d.line((42, 16, 32, 4), fill=255, width=3),
                             d.line((22, 4, 42, 4), fill=255, width=3)))
    w1 = M16(poly([(8, 20), (18, 20), (18, 28), (8, 28)]))
    w2 = M16(poly([(46, 20), (56, 20), (56, 28), (46, 28)]))
    loco_icon("loco_electric", lambda d, s: None, [(pant, (60, 62, 68), {"outline": None}), (body, green, {}),
                                                    (w1 | w2, (170, 210, 235), {"outline": None})])
    small = M16(poly([(30, 18), (56, 18), (56, 42), (30, 42)]))
    shood = M16(poly([(8, 28), (32, 28), (32, 42), (8, 42)]))
    w3 = M16(poly([(36, 22), (50, 22), (50, 30), (36, 30)]))
    loco_icon("loco_shunter", lambda d, s: None, [(shood, yellow, {}), (small, yellow, {}),
                                                   (w3, (170, 210, 235), {"outline": None})])
    wagon = M16(poly([(4, 14), (60, 14), (60, 42), (4, 42)]))
    ws = M16(lambda d, s: [d.rectangle((x, 20, x + 10, 28), fill=255) for x in (8, 26, 44)])
    loco_icon("passenger_wagon", lambda d, s: None, [(wagon, blue, {}), (ws, (170, 210, 235), {"outline": None})])
    tank = M16(lambda d, s: d.rounded_rectangle((4, 18, 60, 42), radius=10, fill=255))
    dome = M16(poly([(28, 10), (36, 10), (36, 20), (28, 20)]))
    loco_icon("tank_wagon", lambda d, s: None, [(dome, (200, 202, 208), {}), (tank, (210, 212, 218), {"grad": 0.3})])

    # Kupplung: Haken mit Kettenglied
    hook = M16(lambda d, s: d.arc((14, 22, 46, 54), 0, 200, fill=255, width=7))
    shaft = M16(lambda d, s: d.line((46, 38, 46, 8), fill=255, width=7))
    link = M16(lambda d, s: d.ellipse((36, 2, 58, 16), outline=255, width=5))
    P.item(ipath("coupler"), [(shaft | hook, (120, 124, 132), {}), (link, (70, 72, 78), {})])
    # Fahrplan: Blatt mit Zeilen und Uhr
    paper = M16(poly([(10, 4), (50, 4), (54, 10), (54, 60), (10, 60)]))
    im = P.item(ipath("schedule"), [(paper, (236, 232, 218), {"grad": 0.1})])
    for y in (4, 6, 8, 10, 12):
        for x in range(4, 11):
            if (x + y) % 5 != 0:
                P.put(im, x, y, (90, 96, 110))
    clock = M16(lambda d, s: d.ellipse((30, 30, 52, 52), fill=255))
    P.shade(im, clock, (226, 180, 36), outline=0.4)
    P.put(im, 10, 10, (40, 40, 44))
    P.put(im, 10, 9, (40, 40, 44))
    P.put(im, 11, 10, (40, 40, 44))
    im.save(ipath("schedule"))

    # Blöcke: Kessel, Tank, Signal
    rnd = random.Random(4)
    im = Image.new("RGB", (32, 32), (40, 42, 48))
    for y in range(32):
        for x in range(32):
            n = rnd.randint(-4, 4)
            band = (y % 10) in (0, 1)
            c = (200, 164, 74) if band else (40, 42, 48)
            im.putpixel((x, y), tuple(P.clamp(v + n) for v in c))
    im.save(TEX + "loco_boiler.png")
    im = Image.new("RGB", (32, 32), (214, 216, 222))
    for y in range(32):
        for x in range(32):
            n = rnd.randint(-4, 4)
            c = (226, 110, 30) if 14 <= y <= 17 else (214, 216, 222)
            f = 1.08 if y < 8 else 0.9 if y > 25 else 1.0
            im.putpixel((x, y), tuple(P.clamp(v * f + n) for v in c))
    im.save(TEX + "tank_wagon_side.png")
    for name, lit in (("signal_lamp_red", (255, 50, 40)), ("signal_lamp_green", (60, 255, 90))):
        im = P.casing((36, 38, 44), seed=91)
        for k, (cy, col) in enumerate(((10, (255, 50, 40)), (22, (60, 255, 90)))):
            on = col == lit
            P.inset(im, 10, cy - 5, 22, cy + 5, (14, 15, 18))
            P.glow(im, 16, cy, col if on else P.mul(col, 0.22), r=3.6 if on else 3.2)
        im.save(TEX + name + ".png")


def models():
    tx = {"red": "cabin_paint_red", "green": "cabin_paint_green", "yellow": "cabin_paint_yellow",
          "blue": "cabin_paint_blue", "glass": "cabin_glass", "dark": "m_dark", "steel": "m_steel",
          "boiler": "loco_boiler", "tank": "tank_wagon_side", "hazard": "m_hazard", "seat": "cabin_seat"}

    def cab(x0, x1, z0, z1, y0, y1, paint):
        return [el((x0, y0, z0), (x1, y0 + 6, z1), paint),
                el((x0 + 0.5, y0 + 6, z0 + 0.5), (x1 - 0.5, y1 - 2, z1 - 0.5), "glass"),
                el((x0, y0 + 6, z0), (x0 + 1.5, y1 - 2, z0 + 1.5), paint),
                el((x1 - 1.5, y0 + 6, z0), (x1, y1 - 2, z0 + 1.5), paint),
                el((x0, y0 + 6, z1 - 1.5), (x0 + 1.5, y1 - 2, z1), paint),
                el((x1 - 1.5, y0 + 6, z1 - 1.5), (x1, y1 - 2, z1), paint),
                el((x0 - 0.5, y1 - 2, z0 - 0.5), (x1 + 0.5, y1, z1 + 0.5), paint)]

    parts = {
        "train_steam": S.cyl_z(-10, 14, 8, 11, 6, "boiler") + [
            el((5.5, 16, -8), (10.5, 26, -3), "dark"), el((4.5, 25, -9), (11.5, 27, -2), "dark"),
            el((6, 16, 3), (10, 19, 7), "steel"), el((2, 4, -12), (14, 6, 26), "dark"),
            el((3, 5, -13), (13, 9, -11), "red")] + cab(1, 15, 14, 26, 6, 26, "red"),
        "train_diesel": [el((3, 5, -12), (13, 17, 12), "red"), el((3.5, 17, -10), (12.5, 18, 10), "dark"),
                         el((7, 17, -8), (9, 20, -6), "dark"), el((2, 4, -13), (14, 6, 26), "dark")]
                        + cab(1, 15, 12, 26, 5, 26, "red"),
        "train_electric": [el((1, 4, -12), (15, 12, 28), "green"),
                           el((1.5, 12, -11.5), (14.5, 20, 27.5), "glass"),
                           el((1, 12, -6), (15, 20, 22), "green"),
                           el((0.5, 20, -12.5), (15.5, 22, 28.5), "green"),
                           el((7, 22, 6), (9, 28, 10), "dark"), el((2, 28, 7), (14, 29, 9), "dark"),
                           el((4, 24, 5), (12, 25, 11), "steel")],
        "train_shunter": [el((5, 5, -10), (11, 13, 4), "yellow"), el((4, 4, -11), (12, 5, 20), "hazard")]
                         + cab(2, 14, 4, 20, 5, 24, "yellow"),
        "train_passenger": [el((0, 0, -2), (16, 10, 18), "blue"), el((1, 1, 1), (15, 4, 5), "seat"),
                            el((1, 1, 11), (15, 4, 15), "seat"), el((1, 4, 7), (15, 12, 9), "seat"),
                            el((0, 10, -2), (1, 22, -1), "blue"), el((15, 10, -2), (16, 22, -1), "blue"),
                            el((0, 10, 17), (1, 22, 18), "blue"), el((15, 10, 17), (16, 22, 18), "blue"),
                            el((-0.5, 22, -2.5), (16.5, 24, 18.5), "blue")],
        "train_tank": S.cyl_z(-8, 24, 8, 10, 8, "tank") + [el((5, 17, 5), (11, 20, 11), "steel"),
                                                           el((2, 0, -8), (14, 3, 24), "dark")],
    }
    for name, elements in parts.items():
        for x in elements:
            for k in ("from", "to"):
                x[k] = [max(-16, min(32, v)) for v in x[k]]
            for fc in x["faces"].values():
                fc.pop("cullface", None)
        S.model(name, tx, elements, "m_dark")
    for c in ("red", "green"):
        S.model("rail_signal_" + c, {"steel": "m_steel", "dark": "m_dark", "lamp": "signal_lamp_" + c},
                [el((7, 0, 7), (9, 9, 9), "steel"),
                 el((5, 8, 6), (11, 16, 10), "dark", {"south": "lamp"}, full=("south",)),
                 el((4.5, 15.5, 5.5), (11.5, 16.5, 10.5), "dark")], "m_steel")


def blockstates():
    names = ["train_steam", "train_diesel", "train_electric", "train_shunter", "train_passenger", "train_tank"]
    G.bs("train_part", {"variants": {"part=%d" % i: {"model": "techcore:block/" + n} for i, n in enumerate(names)}})
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for clear in ("false", "true"):
            m = {"model": "techcore:block/rail_signal_" + ("green" if clear == "true" else "red")}
            if y:
                m["y"] = y
            v["clear=%s,facing=%s" % (clear, f)] = m
    G.bs("rail_signal", {"variants": v})
    wj(A + "items/rail_signal.json", {"model": {"type": "minecraft:model", "model": "techcore:block/rail_signal_red"}})
    for i in ITEMS:
        wj(A + "models/item/" + i + ".json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": "techcore:item/" + i}})
        wj(A + "items/" + i + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + i}})


ITEMS = ["loco_steam", "loco_diesel", "loco_electric", "loco_shunter", "passenger_wagon", "tank_wagon", "coupler",
         "schedule"]


def data():
    pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:rail_signal"}],
            "condition": {"type": "minecraft:survives_explosion"}}
    wj(D + "loot_table/blocks/rail_signal.json", {"type": "minecraft:block", "pools": [pool],
                                                   "random_sequence": "techcore:blocks/rail_signal"})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    if "techcore:rail_signal" not in tag["values"]:
        tag["values"].append("techcore:rail_signal")
    wj(path, tag, indent=2)
    sh = G.shaped
    M = "minecraft:minecart"
    sh("loco_steam", ["B  ", "FTF", "SMS"], {"B": "minecraft:iron_bars", "F": "minecraft:furnace",
                                            "T": "techcore:tank", "S": "techcore:steel_ingot", "M": M})
    sh("loco_diesel", ["SGS", "PMP", "SCS"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                             "P": "minecraft:piston", "M": M, "C": "minecraft:coal_block"})
    sh("loco_electric", ["SGS", "TMT", "SBS"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                               "T": "techcore:motor", "M": M, "B": "techcore:battery"})
    sh("loco_shunter", ["GS", "TM"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                       "T": "techcore:motor", "M": M})
    sh("passenger_wagon", ["GGG", "WMW"], {"G": "minecraft:glass_pane", "W": "minecraft:oak_slab", "M": M})
    sh("tank_wagon", ["T", "M"], {"T": "techcore:tank", "M": M})
    sh("coupler", [" C", "I "], {"C": "minecraft:iron_chain", "I": "minecraft:iron_ingot"})
    sh("schedule", ["PC"], {"P": "minecraft:paper", "C": "minecraft:clock"})
    sh("rail_signal", ["R", "G", "S"], {"R": "minecraft:redstone_lamp", "G": "minecraft:observer",
                                        "S": "minecraft:iron_bars"}, 2)


DE = {
    "item.techcore.loco_steam": "Dampflok", "item.techcore.loco_diesel": "Diesellok",
    "item.techcore.loco_electric": "Elektrolok", "item.techcore.loco_shunter": "Rangierlok",
    "item.techcore.passenger_wagon": "Personenwagen", "item.techcore.tank_wagon": "Kesselwagen",
    "item.techcore.coupler": "Kupplung", "item.techcore.schedule": "Fahrplan",
    "block.techcore.rail_signal": "TechCore-Blocksignal",
    "entity.techcore.loco_steam": "Dampflok", "entity.techcore.loco_diesel": "Diesellok",
    "entity.techcore.loco_electric": "Elektrolok", "entity.techcore.loco_shunter": "Rangierlok",
    "entity.techcore.passenger_wagon": "Personenwagen", "entity.techcore.tank_wagon": "Kesselwagen",
    "tooltip.techcore.loco_steam": "Bis 32 km/h. Brennstoff: Rechtsklick mit Kohle, Holzkohle, Kohleblock, Lohenrute oder Lavaeimer.",
    "tooltip.techcore.loco_diesel": "Bis 40 km/h, zieht kräftiger an. Brennstoff wie die Dampflok.",
    "tooltip.techcore.loco_electric": "Bis 50 km/h. Akku lädt auf Antriebsschienen mit Strom und an der Ladesäule.",
    "tooltip.techcore.loco_shunter": "Rangierlok mit Akku: langsam (20 km/h), aber sehr kräftig.",
    "tooltip.techcore.passenger_wagon": "Zwei Sitzplätze. Mit der Kupplung an eine Lok hängen.",
    "tooltip.techcore.tank_wagon": "16.000 mB. Steht er, tauscht er Flüssigkeit mit Tank/Pumpe/Rohr unter oder neben der Schiene. Schleichen + Rechtsklick: beladen/entladen.",
    "tooltip.techcore.coupler": "Erst das vordere Fahrzeug anklicken, dann das hintere. Schleichen + Klick löst eine Kupplung.",
    "tooltip.techcore.schedule": "Stationsschienen anklicken (Reihenfolge = Fahrplan), dann die Lok. Schleichen in die Luft = löschen.",
    "tooltip.techcore.rail_signal": "Neben das Gleis, Blick in Fahrtrichtung. Rot, solange auf den nächsten 24 Blöcken ein Wagen ist (oder mit Redstone). Loks halten vor Rot.",
    "message.techcore.coupler.first": "Vorderes Fahrzeug gewählt – jetzt das hintere anklicken.",
    "message.techcore.coupler.done": "Gekuppelt!",
    "message.techcore.coupler.released": "Kupplung gelöst.",
    "message.techcore.coupler.too_far": "Zu weit auseinander (höchstens 3 Blöcke).",
    "message.techcore.coupler.loop": "Das würde einen Kreis ergeben.",
    "message.techcore.coupler.not_coupleable": "Diese Lore kann nicht angekuppelt werden (nur TechCore-Wagen).",
    "message.techcore.loco.fuel": "Brennstoff für %1$s:%2$s min",
    "message.techcore.loco.fuel_short": "Brennstoff %1$s:%2$s",
    "message.techcore.loco.battery": "Akku %1$s %%",
    "message.techcore.loco.schedule": "Fahrplan mit %1$s Halten übernommen.",
    "message.techcore.loco.auto": "Automatik: Die Lok fährt allein.",
    "message.techcore.loco.manual": "Handbetrieb.",
    "message.techcore.loco.dwell": "Haltezeit: %1$s Sekunden",
    "message.techcore.loco.mode_auto": "Automatik",
    "message.techcore.loco.mode_manual": "Hand",
    "message.techcore.loco.throttle": "Regler %1$s %%",
    "message.techcore.loco.hud": "%1$s km/h · %2$s · %3$s",
    "message.techcore.loco.red": " · Signal ROT",
    "message.techcore.loco.waiting": " · Halt noch %1$s s",
    "message.techcore.loco.info": "%1$s · %2$s · %3$s · Fahrplan %4$s Halte",
    "message.techcore.tank_wagon.info": "Kesselwagen: %1$s · %2$s",
    "message.techcore.tank_wagon.load": "beladen",
    "message.techcore.tank_wagon.unload": "entladen",
    "message.techcore.schedule.added": "Halt %1$s: Station bei %2$s %3$s %4$s",
    "message.techcore.schedule.removed": "Station entfernt (%1$s Halte).",
    "message.techcore.schedule.full": "Höchstens 16 Halte.",
    "message.techcore.schedule.cleared": "Fahrplan gelöscht.",
    "message.techcore.schedule.count": "Fahrplan: %1$s Halte. Klick auf eine Lok gibt ihn ihr.",
}
EN = {
    "item.techcore.loco_steam": "Steam Locomotive", "item.techcore.loco_diesel": "Diesel Locomotive",
    "item.techcore.loco_electric": "Electric Locomotive", "item.techcore.loco_shunter": "Shunting Locomotive",
    "item.techcore.passenger_wagon": "Passenger Wagon", "item.techcore.tank_wagon": "Tank Wagon",
    "item.techcore.coupler": "Coupler", "item.techcore.schedule": "Timetable",
    "block.techcore.rail_signal": "TechCore Block Signal",
    "entity.techcore.loco_steam": "Steam Locomotive", "entity.techcore.loco_diesel": "Diesel Locomotive",
    "entity.techcore.loco_electric": "Electric Locomotive", "entity.techcore.loco_shunter": "Shunting Locomotive",
    "entity.techcore.passenger_wagon": "Passenger Wagon", "entity.techcore.tank_wagon": "Tank Wagon",
    "tooltip.techcore.loco_steam": "Up to 32 km/h. Fuel: right-click with coal, charcoal, coal block, blaze rod or lava bucket.",
    "tooltip.techcore.loco_diesel": "Up to 40 km/h, accelerates harder. Fuel like the steam locomotive.",
    "tooltip.techcore.loco_electric": "Up to 50 km/h. Battery charges on powered drive rails and at the charger.",
    "tooltip.techcore.loco_shunter": "Shunter with battery: slow (20 km/h) but very strong.",
    "tooltip.techcore.passenger_wagon": "Two seats. Attach it to a locomotive with the coupler.",
    "tooltip.techcore.tank_wagon": "16,000 mB. When stopped it exchanges fluid with a tank/pump/pipe under or next to the rail. Sneak-right-click: load/unload.",
    "tooltip.techcore.coupler": "Click the front vehicle first, then the rear one. Sneak-click releases a coupling.",
    "tooltip.techcore.schedule": "Click station rails (order = timetable), then the locomotive. Sneak into the air = clear.",
    "tooltip.techcore.rail_signal": "Next to the track, facing the direction of travel. Red while a cart is on the next 24 blocks (or with redstone). Locomotives stop at red.",
    "message.techcore.coupler.first": "Front vehicle selected – now click the rear one.",
    "message.techcore.coupler.done": "Coupled!",
    "message.techcore.coupler.released": "Coupling released.",
    "message.techcore.coupler.too_far": "Too far apart (max 3 blocks).",
    "message.techcore.coupler.loop": "That would make a loop.",
    "message.techcore.coupler.not_coupleable": "This cart cannot be coupled (TechCore wagons only).",
    "message.techcore.loco.fuel": "Fuel for %1$s:%2$s min",
    "message.techcore.loco.fuel_short": "Fuel %1$s:%2$s",
    "message.techcore.loco.battery": "Battery %1$s %%",
    "message.techcore.loco.schedule": "Timetable with %1$s stops loaded.",
    "message.techcore.loco.auto": "Automatic: the locomotive drives by itself.",
    "message.techcore.loco.manual": "Manual mode.",
    "message.techcore.loco.dwell": "Stop time: %1$s seconds",
    "message.techcore.loco.mode_auto": "Automatic",
    "message.techcore.loco.mode_manual": "Manual",
    "message.techcore.loco.throttle": "Throttle %1$s %%",
    "message.techcore.loco.hud": "%1$s km/h · %2$s · %3$s",
    "message.techcore.loco.red": " · signal RED",
    "message.techcore.loco.waiting": " · stop %1$s s",
    "message.techcore.loco.info": "%1$s · %2$s · %3$s · timetable %4$s stops",
    "message.techcore.tank_wagon.info": "Tank wagon: %1$s · %2$s",
    "message.techcore.tank_wagon.load": "load",
    "message.techcore.tank_wagon.unload": "unload",
    "message.techcore.schedule.added": "Stop %1$s: station at %2$s %3$s %4$s",
    "message.techcore.schedule.removed": "Station removed (%1$s stops).",
    "message.techcore.schedule.full": "At most 16 stops.",
    "message.techcore.schedule.cleared": "Timetable cleared.",
    "message.techcore.schedule.count": "Timetable: %1$s stops. Click a locomotive to give it.",
}


def lang():
    for code, extra in (("de_de", DE), ("en_us", EN)):
        path = A + "lang/" + code + ".json"
        d = rj(path)
        d.update(extra)
        wj(path, d, indent=2)


if __name__ == "__main__":
    textures()
    models()
    blockstates()
    data()
    lang()
    print("fertig")
