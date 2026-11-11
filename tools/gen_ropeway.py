#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Blockzustände, Rezepte und Texte für die Seilbahnen (TechCore 0.15).

Aufruf vom Projektordner aus:  python3 -I tools/gen_ropeway.py   (danach tools/gen_guide.py)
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
A, D, MOD = G.A, G.D, G.MOD
wj, rj = G.wj, G.rj
TEX = G.TEX
ITEX = G.ITEX

COLORS = [("red", (196, 40, 36)), ("blue", (36, 84, 176)), ("green", (40, 140, 64)), ("yellow", (226, 180, 36)),
          ("white", (226, 228, 232)), ("black", (44, 46, 52)), ("orange", (226, 110, 30)), ("purple", (120, 56, 160))]


def bsave(im, name):
    os.makedirs(TEX, exist_ok=True)
    im.save(TEX + name + ".png")


# ====================================================================== Texturen
def textures():
    # Lack in 8 Farben: Blech mit feinen Paneelfugen und leichtem Glanz
    for name, c in COLORS:
        rnd = random.Random(sum(map(ord, name)))
        im = Image.new("RGB", (32, 32), c)
        for y in range(32):
            for x in range(32):
                n = rnd.randint(-4, 4)
                f = 1.06 if y < 3 else 0.94 if y > 28 else 1.0
                im.putpixel((x, y), tuple(P.clamp(v * f + n) for v in c))
        for x in range(32):
            im.putpixel((x, 0), P.light(c, 0.35))
            im.putpixel((x, 15), P.mul(c, 0.75))
            im.putpixel((x, 16), P.light(c, 0.15))
            im.putpixel((x, 31), P.mul(c, 0.6))
        for y in range(32):
            im.putpixel((0, y), P.light(c, 0.2))
            im.putpixel((31, y), P.mul(c, 0.7))
        bsave(im, "cabin_paint_" + name)
    # Glas: hellblau, durchscheinend, mit Rahmen und Glanzstreifen
    im = Image.new("RGBA", (32, 32), (170, 210, 235, 110))
    for i in range(32):
        for p in ((i, 0), (i, 31), (0, i), (31, i)):
            im.putpixel(p, (52, 56, 64, 255))
    for i in range(10):
        for w in range(2):
            x, y = 6 + i + w, 22 - i
            if 0 < x < 31 and 0 < y < 31:
                im.putpixel((x, y), (235, 248, 255, 170))
    for i in range(5):
        x, y = 16 + i, 24 - i
        im.putpixel((x, y), (235, 248, 255, 150))
    bsave(im, "cabin_glass")
    # Sitzpolster
    rnd = random.Random(5)
    im = Image.new("RGB", (32, 32), (40, 44, 58))
    for y in range(32):
        for x in range(32):
            n = rnd.randint(-5, 5)
            seam = 0.7 if x % 8 == 0 else 1.0
            im.putpixel((x, y), tuple(P.clamp((v + n) * seam) for v in (40, 44, 58)))
    bsave(im, "cabin_seat")
    # Erz-Ladung im Frachtkorb
    rnd = random.Random(9)
    im = Image.new("RGB", (32, 32), (96, 92, 88))
    for _ in range(140):
        x, y = rnd.randrange(32), rnd.randrange(32)
        c = rnd.choice([(70, 66, 64), (128, 124, 118), (150, 110, 80), (190, 140, 90), (60, 60, 64)])
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            if x + dx < 32 and y + dy < 32:
                im.putpixel((x + dx, y + dy), c)
    bsave(im, "cabin_ore")

    # Station: Gehäuse mit Seilbahn-Symbol, Oberseite mit Gitter, Front mit Bedienfeld
    im = P.casing(seed=41)
    P.inset(im, 5, 5, 27, 22, (30, 60, 96))
    rope = P.mask(32, lambda d, s: d.line((12, 40, 116, 20), fill=255, width=5))
    P.shade(im, rope, (40, 42, 46), outline=None, hi=0.2, noise=0)
    cab = P.mask(32, lambda d, s: d.rounded_rectangle((44, 46, 88, 82), radius=8, fill=255))
    P.shade(im, cab, (196, 40, 36), outline=0.35)
    win = P.mask(32, lambda d, s: d.rectangle((50, 52, 82, 64), fill=255))
    P.shade(im, win, (170, 210, 235), outline=None, hi=0.3)
    hanger = P.rect(16, 7, 18, 12)
    P.shade(im, hanger, (60, 62, 68), outline=None)
    P.hazard(im)
    bsave(im, "ropeway_station_side")

    im = P.casing(seed=42)
    P.inset(im, 4, 4, 28, 28, (18, 20, 24))
    for i in range(5, 28, 3):
        for j in range(4, 28):
            P.put(im, i, j, (70, 76, 86))
    arrow = P.mask(32, lambda d, s: d.polygon([(64, 24), (96, 64), (76, 64), (76, 104), (52, 104), (52, 64),
                                               (32, 64)], fill=255))
    P.shade(im, arrow, (236, 184, 40), outline=0.35)
    bsave(im, "ropeway_station_top")

    im = P.casing(seed=43)
    P.inset(im, 5, 5, 27, 15, (14, 30, 18))
    for i, ch in enumerate("0415"):
        P.put(im, 7 + i * 5, 7, (70, 230, 100))
        for k in range(1, 6):
            if (k + i) % 2 == 0:
                P.put(im, 7 + i * 5 + (k % 3), 7 + k, (70, 230, 100))
    P.glow(im, 9, 21, (70, 230, 100), r=1.8)
    P.glow(im, 16, 21, (236, 184, 40), r=1.8)
    P.glow(im, 23, 21, (240, 60, 44), r=1.8)
    P.hazard(im, 25, 28)
    bsave(im, "ropeway_station_front")

    # Werkzeug: Griff, Messingkopf, kleine Gondel am Seil
    def tool_draw():
        handle = P.mask(16, lambda d, s: d.line((8, 58, 30, 36), fill=255, width=9))
        head = P.mask(16, lambda d, s: d.ellipse((24, 14, 46, 36), fill=255))
        rope = P.mask(16, lambda d, s: d.line((26, 8, 62, 8), fill=255, width=4))
        cab = P.mask(16, lambda d, s: d.rectangle((40, 18, 60, 34), fill=255))
        P.item(ITEX + "ropeway_tool.png", [(rope, (60, 62, 68), {"outline": None}),
                                            (handle, (150, 104, 56), {}),
                                            (head, (200, 164, 74), {"grad": 0.3}),
                                            (cab, (196, 40, 36), {})])
    tool_draw()


# ====================================================================== Modelle
def models():
    t = {"steel": "m_steel", "dark": "m_dark", "hazard": "m_hazard"}
    # Stützenkopf (AXIS=z: Strecke längs z, Querträger längs x)
    e = [el((6, 0, 6), (10, 10, 10), "steel"),
         el((-16, 10, 5), (32, 13, 11), "steel"),
         el((-16, 9, 4), (-11, 10, 12), "dark"), el((27, 9, 4), (32, 10, 12), "dark"),
         el((6, 8, 4), (10, 10, 12), "hazard")]
    for x0, x1 in ((-16, -12), (28, 32)):
        e += [el((x0, 13, 2), (x1, 14, 14), "dark")]
        for z in (4.5, 11.5):
            e += S.cyl_x(x0 + 0.5, x1 - 0.5, 14.2, z, 1.6, "dark")
    S.model("ropeway_pylon", t, e, "m_steel")
    G.cube("ropeway_station", {"particle": "ropeway_station_side", "north": "ropeway_station_front",
                               "south": "ropeway_station_side", "east": "ropeway_station_side",
                               "west": "ropeway_station_side", "up": "ropeway_station_top", "down": "machine_top"})

    # ---- Kabinenteile
    def gondola(x0, x1, z0, z1, h, door_z=(3, 13), panorama=False):
        e = [el((x0, 0, z0), (x1, 2, z1), "paint"),
             el((x0, h - 2, z0), (x1, h, z1), "glass" if panorama else "paint"),
             el((x0 + 1, h - 2.01, z0 + 1), (x1 - 1, h - 1.99, z1 - 1), "paint") if panorama else None,
             el((x0 + 3, h, z0 + 3), (x1 - 3, h + 1, z1 - 3), "dark")]
        low = 4 if panorama else 12
        for zz, za, zb in ((z0, z0, z0 + 1), (z1, z1 - 1, z1)):
            e += [el((x0, 2, za), (x1, low, zb), "paint"),
                  el((x0 + 1, low, za + 0.3), (x1 - 1, h - 2, zb - 0.3), "glass")]
        dz0, dz1 = door_z
        for xa, xb in ((x0, x0 + 1), (x1 - 1, x1)):
            e += [el((xa, 2, z0 + 1), (xb, low, dz0), "paint"), el((xa + 0.3, low, z0 + 1), (xb - 0.3, h - 2, dz0), "glass"),
                  el((xa, 2, dz1), (xb, low, z1 - 1), "paint"), el((xa + 0.3, low, dz1), (xb - 0.3, h - 2, z1 - 1), "glass")]
        for xa, za in ((x0, z0), (x1 - 2, z0), (x0, z1 - 2), (x1 - 2, z1 - 2)):
            e.append(el((xa, 2, za), (xa + 2, h - 2, za + 2), "paint"))
        # Bänke
        e += [el((x0 + 2, 2, z0 + 2), (x1 - 2, 5.6, z0 + 6), "seat"),
              el((x0 + 2, 2, z1 - 6), (x1 - 2, 5.6, z1 - 2), "seat")]
        return [x for x in e if x]

    def chair(x0, x1):
        return [el((x0, 7, -6), (x1, 9, 8), "paint"),
                el((x0, 6, -6), (x1, 7, 8), "dark"),
                el((x0, 9, -8), (x1, 22, -6), "paint"),
                el((x0 - 1, 9, -6), (x0, 13, 6), "dark"), el((x1, 9, -6), (x1 + 1, 13, 6), "dark"),
                el((x0, 0, 10), (x1, 1, 11), "dark"),
                el((x0, 1, 8), (x0 + 1, 7, 10), "dark"), el((x1 - 1, 1, 8), (x1, 7, 10), "dark"),
                el((x0, 22, -8), (x1, 24, -6), "dark"),
                el((6.5, 22, -8), (9.5, 26, -6), "dark")]

    parts = {
        "gondola_4": (gondola(-3, 19, -3, 19, 30), True),
        "gondola_8": (gondola(-6, 22, -8, 24, 34), True),
        "panorama": (gondola(-6, 22, -8, 24, 34, panorama=True), True),
        "chair_2": (chair(-2, 18), True),
        "chair_4": (chair(-8, 24), True),
        "chair_6": (chair(-13, 29), True),
        "door": ([el((-3.6, 2, 3), (-3, 12, 13), "paint"), el((-3.5, 12, 3.3), (-3.1, 28, 12.7), "glass")], True),
        "t_bar": ([el((7, 10, 7), (9, 32, 9), "steel"), el((-4, 8, 7), (20, 10, 9), "dark"),
                   el((-4, 8, 6), (1, 11, 10), "paint"), el((15, 8, 6), (20, 11, 10), "paint")], True),
        "hood": ([el((-13, 28, -8), (29, 29, 10), "glass"), el((-13, 8, 9), (29, 28, 10), "glass"),
                  el((-13, 8, -8), (-12, 28, 9), "glass"), el((28, 8, -8), (29, 28, 9), "glass")], False),
        "cargo": ([el((-2, 0, -2), (18, 1, 18), "dark"),
                   el((-2, 1, -2), (18, 14, -1), "hazard"), el((-2, 1, 17), (18, 14, 18), "hazard"),
                   el((-2, 1, -1), (-1, 14, 17), "steel"), el((17, 1, -1), (18, 14, 17), "steel"),
                   el((-2, 20, 7), (18, 22, 9), "dark"), el((-2, 14, 7), (-1, 20, 9), "dark"),
                   el((17, 14, 7), (18, 20, 9), "dark")], False),
        "grip": ([el((5, 6, 4), (11, 10, 12), "dark"), el((7, 2, 7), (9, 6, 9), "steel")]
                 + S.cyl_x(4.5, 11.5, 10.5, 5.5, 1.6, "steel") + S.cyl_x(4.5, 11.5, 10.5, 10.5, 1.6, "steel"), False),
        "pole": ([el((7, 0, 7), (9, 16, 9), "steel")], False),
    }
    parts["cargo_full"] = (parts["cargo"][0] + [el((-1, 1, -1), (17, 12, 17), "ore"), el((3, 12, 3), (13, 14, 13), "ore")],
                           False)
    base = {"steel": "m_steel", "dark": "m_dark", "hazard": "m_hazard", "glass": "cabin_glass",
            "seat": "cabin_seat", "ore": "cabin_ore"}
    for name, (elements, colored) in parts.items():
        clean = []
        for x in elements:
            # Minecraft erlaubt Koordinaten nur von -16 bis 32
            for k in ("from", "to"):
                x[k] = [max(-16, min(32, v)) for v in x[k]]
            for fc in x["faces"].values():
                fc.pop("cullface", None)
            clean.append(x)
        if colored:
            for cname, _ in COLORS:
                tx = dict(base, paint="cabin_paint_" + cname)
                S.model("cabin_%s_%s" % (name, cname), tx, clean, "cabin_paint_" + cname)
        else:
            S.model("cabin_" + name, dict(base, paint="cabin_paint_red"), clean, "m_steel")


PART_NAMES = ["gondola_4", "gondola_8", "panorama", "chair_2", "chair_4", "chair_6", "hood", "t_bar", "cargo",
              "cargo_full", "door", "grip", "pole"]
COLORED = {"gondola_4", "gondola_8", "panorama", "chair_2", "chair_4", "chair_6", "door", "t_bar"}


def blockstates():
    G.bs("ropeway_station", {"variants": {"facing=%s" % f: dict({"model": "techcore:block/ropeway_station"},
                                                                **({"y": y} if y else {}))
                                          for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    G.bs("ropeway_pylon", {"variants": {"axis=z": {"model": "techcore:block/ropeway_pylon"},
                                        "axis=x": {"model": "techcore:block/ropeway_pylon", "y": 90}}})
    v = {}
    for p, name in enumerate(PART_NAMES):
        for c, (cname, _) in enumerate(COLORS):
            model = "cabin_%s_%s" % (name, cname) if name in COLORED else "cabin_" + name
            v["color=%d,part=%d" % (c, p)] = {"model": "techcore:block/" + model}
    G.bs("cabin_part", {"variants": v})
    for b in ("ropeway_station", "ropeway_pylon"):
        wj(A + "items/" + b + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + b}})
    wj(A + "models/item/ropeway_tool.json", {"parent": "minecraft:item/handheld",
                                             "textures": {"layer0": "techcore:item/ropeway_tool"}})
    wj(A + "items/ropeway_tool.json", {"model": {"type": "minecraft:model", "model": "techcore:item/ropeway_tool"}})


BLOCKS = ["ropeway_station", "ropeway_pylon"]


def data():
    for b in BLOCKS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "condition": {"type": "minecraft:survives_explosion"}}
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    for b in BLOCKS:
        if "techcore:" + b not in tag["values"]:
            tag["values"].append("techcore:" + b)
    wj(path, tag, indent=2)
    sh = G.shaped
    sh("ropeway_station", ["SMS", "GCG", "SPS"], {"S": "techcore:steel_ingot", "M": "techcore:motor",
                                                 "G": "techcore:gear_large", "C": "techcore:control_board",
                                                 "P": "techcore:machine_part"})
    sh("ropeway_pylon", ["SSS", "GIG", " I "], {"S": "techcore:steel_ingot", "G": "techcore:gear_small",
                                               "I": "minecraft:iron_bars"}, 2)
    sh("ropeway_tool", ["  C", " I ", "I  "], {"C": "minecraft:compass", "I": "minecraft:iron_ingot"})


KINDS_DE = {"gondola_4": "Gondel (4 Plätze)", "gondola_8": "Gondel (8 Plätze)", "panorama": "Panoramagondel (10)",
            "tram": "Pendelkabine (16)", "chair_2": "Sessel (2er)", "chair_4": "Sessel (4er)", "chair_6": "Sessel (6er)",
            "bubble_6": "Bubble-Sessel (6er)", "t_bar": "Schleppbügel", "cargo": "Frachtkorb"}
KINDS_EN = {"gondola_4": "Gondola (4 seats)", "gondola_8": "Gondola (8 seats)", "panorama": "Panorama gondola (10)",
            "tram": "Tram cabin (16)", "chair_2": "Chair (2)", "chair_4": "Chair (4)", "chair_6": "Chair (6)",
            "bubble_6": "Bubble chair (6)", "t_bar": "T-bar", "cargo": "Cargo bucket"}
COL_DE = {"red": "Rot", "blue": "Blau", "green": "Grün", "yellow": "Gelb", "white": "Weiß", "black": "Schwarz",
          "orange": "Orange", "purple": "Lila"}

DE = {
    "block.techcore.ropeway_station": "TechCore-Seilbahnstation",
    "block.techcore.ropeway_pylon": "TechCore-Seilbahnstütze",
    "item.techcore.ropeway_tool": "Seilbahn-Bauwerkzeug",
    "entity.techcore.ropeway_cabin": "Seilbahnkabine",
    "tooltip.techcore.ropeway_station": "Tal-, Mittel- oder Bergstation. Die erste Station einer Strecke ist der Antrieb (braucht Strom). Kabinen halten links und rechts, Boden auf Höhe der Oberkante.",
    "tooltip.techcore.ropeway_pylon": "Stützenkopf: oben auf einen Mast setzen (mind. 4 Blöcke hoch). Das Seil läuft knapp darüber.",
    "tooltip.techcore.ropeway_tool": "Station anklicken = Strecke beginnen, dann Stützen und Stationen der Reihe nach, mit Schleichen auf die letzte Station = fertig. Schleichen in die Luft = verwerfen.",
    "message.techcore.ropeway.cargo": "Frachtkorb: %1$s Gegenstände",
    "message.techcore.ropeway.only_drive": "Das stellst du an der Antriebsstation (der ersten Station) ein.",
    "message.techcore.ropeway.no_route": "Diese Station gehört noch zu keiner Seilbahn.",
    "message.techcore.ropeway.member": "Station einer Seilbahn, Antrieb bei %1$s %2$s %3$s",
    "message.techcore.ropeway.info": "Seilbahn: %1$s Punkte, %2$s Blöcke, Höhe %3$s, %4$s × %5$s, Umlauf %6$s s",
    "message.techcore.ropeway.tool.cancel": "Angefangene Strecke verworfen.",
    "message.techcore.ropeway.tool.start_at_station": "Eine Strecke beginnt an einer Seilbahnstation.",
    "message.techcore.ropeway.tool.started": "Strecke begonnen. Jetzt Stützen und Stationen der Reihe nach anklicken, die letzte Station mit Schleichen.",
    "message.techcore.ropeway.tool.twice": "Dieser Punkt ist schon in der Strecke.",
    "message.techcore.ropeway.tool.too_many": "Höchstens %1$s Punkte je Strecke.",
    "message.techcore.ropeway.tool.too_long": "Abschnitt zu lang (%1$s Blöcke, höchstens %2$s). Stell eine Stütze dazwischen.",
    "message.techcore.ropeway.tool.too_steep": "Abschnitt zu steil (höchstens etwa 50 Grad) oder zu kurz.",
    "message.techcore.ropeway.tool.added": "Punkt %1$s: %2$s, %3$s Blöcke, Höhe %4$s",
    "message.techcore.ropeway.tool.station": "Station",
    "message.techcore.ropeway.tool.pylon": "Stütze",
    "message.techcore.ropeway.tool.lost_start": "Die erste Station ist nicht mehr da. Bitte neu beginnen.",
    "message.techcore.ropeway.tool.done": "Seilbahn fertig! Antriebsstation mit Strom versorgen, Rechtsklick, Start.",
    "gui.techcore.ropeway.color": "Farbe: %1$s",
    "gui.techcore.ropeway.ropes": "Seile: %1$s",
    "gui.techcore.ropeway.cargo.none": "Fracht: nichts",
    "gui.techcore.ropeway.cargo.load": "Fracht: beladen",
    "gui.techcore.ropeway.cargo.unload": "Fracht: entladen",
    "gui.techcore.ropeway.cargo.both": "Fracht: beides",
    "gui.techcore.ropeway.status.no_route": "Keine Strecke",
    "gui.techcore.ropeway.status.off": "Aus",
    "gui.techcore.ropeway.status.running": "Fährt",
    "gui.techcore.ropeway.status.no_power": "Kein Strom",
    "gui.techcore.ropeway.status.broken": "Strecke unterbrochen!",
    "gui.techcore.ropeway.status.passive": "Station einer Seilbahn",
    "gui.techcore.ropeway.status.redstone": "Not-Halt (Redstone)",
    "gui.techcore.ropeway.line": "%1$s Blöcke · %2$s Punkte · %3$s Stationen · Höhe %4$s",
    "gui.techcore.ropeway.loop": "Umlauf %1$s s · Fahrgäste %2$s",
    "gui.techcore.ropeway.cabins_short": "Kabinen",
    "gui.techcore.ropeway.speed": "Tempo %1$s",
    "gui.techcore.ropeway.dwell": "Halt %1$s s",
    "gui.techcore.ropeway.member_hint": "Einstellungen an der Antriebsstation.",
    "gui.techcore.ropeway.store": "Stationslager (für Frachtkörbe)",
}
EN = {
    "block.techcore.ropeway_station": "TechCore Ropeway Station",
    "block.techcore.ropeway_pylon": "TechCore Ropeway Tower Head",
    "item.techcore.ropeway_tool": "Ropeway Builder",
    "entity.techcore.ropeway_cabin": "Ropeway Cabin",
    "tooltip.techcore.ropeway_station": "Valley, middle or top station. The first station of a line is the drive (needs power). Cabins stop left and right, floor at the top edge.",
    "tooltip.techcore.ropeway_pylon": "Tower head: put it on top of a mast (at least 4 blocks high). The rope runs just above it.",
    "tooltip.techcore.ropeway_tool": "Click a station = start line, then towers and stations in order, sneak-click the last station = done. Sneak into the air = discard.",
    "message.techcore.ropeway.cargo": "Cargo bucket: %1$s items",
    "message.techcore.ropeway.only_drive": "Set this at the drive station (the first station).",
    "message.techcore.ropeway.no_route": "This station is not part of a ropeway yet.",
    "message.techcore.ropeway.member": "Station of a ropeway, drive at %1$s %2$s %3$s",
    "message.techcore.ropeway.info": "Ropeway: %1$s points, %2$s blocks, height %3$s, %4$s × %5$s, loop %6$s s",
    "message.techcore.ropeway.tool.cancel": "Line discarded.",
    "message.techcore.ropeway.tool.start_at_station": "A line starts at a ropeway station.",
    "message.techcore.ropeway.tool.started": "Line started. Now click towers and stations in order, sneak-click the last station.",
    "message.techcore.ropeway.tool.twice": "This point is already part of the line.",
    "message.techcore.ropeway.tool.too_many": "At most %1$s points per line.",
    "message.techcore.ropeway.tool.too_long": "Span too long (%1$s blocks, max %2$s). Add a tower in between.",
    "message.techcore.ropeway.tool.too_steep": "Span too steep (max about 50 degrees) or too short.",
    "message.techcore.ropeway.tool.added": "Point %1$s: %2$s, %3$s blocks, height %4$s",
    "message.techcore.ropeway.tool.station": "station",
    "message.techcore.ropeway.tool.pylon": "tower",
    "message.techcore.ropeway.tool.lost_start": "The first station is gone. Please start again.",
    "message.techcore.ropeway.tool.done": "Ropeway done! Power the drive station, right-click, start.",
    "gui.techcore.ropeway.color": "Color: %1$s",
    "gui.techcore.ropeway.ropes": "Ropes: %1$s",
    "gui.techcore.ropeway.cargo.none": "Cargo: nothing",
    "gui.techcore.ropeway.cargo.load": "Cargo: load",
    "gui.techcore.ropeway.cargo.unload": "Cargo: unload",
    "gui.techcore.ropeway.cargo.both": "Cargo: both",
    "gui.techcore.ropeway.status.no_route": "No line",
    "gui.techcore.ropeway.status.off": "Off",
    "gui.techcore.ropeway.status.running": "Running",
    "gui.techcore.ropeway.status.no_power": "No power",
    "gui.techcore.ropeway.status.broken": "Line broken!",
    "gui.techcore.ropeway.status.passive": "Station of a ropeway",
    "gui.techcore.ropeway.status.redstone": "Emergency stop (redstone)",
    "gui.techcore.ropeway.line": "%1$s blocks · %2$s points · %3$s stations · height %4$s",
    "gui.techcore.ropeway.loop": "Loop %1$s s · riders %2$s",
    "gui.techcore.ropeway.cabins_short": "cabins",
    "gui.techcore.ropeway.speed": "Speed %1$s",
    "gui.techcore.ropeway.dwell": "Stop %1$s s",
    "gui.techcore.ropeway.member_hint": "Settings are at the drive station.",
    "gui.techcore.ropeway.store": "Station storage (for cargo buckets)",
}
for k, v in KINDS_DE.items():
    DE["gui.techcore.ropeway.kind." + k] = v
    EN["gui.techcore.ropeway.kind." + k] = KINDS_EN[k]
for k, v in COL_DE.items():
    DE["gui.techcore.ropeway.color." + k] = v
    EN["gui.techcore.ropeway.color." + k] = k.capitalize()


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
