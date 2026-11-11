#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Rezepte und Texte für den Wintersport (TechCore 0.16).

Aufruf vom Projektordner aus:  python3 -I tools/gen_winter.py   (danach tools/gen_guide.py)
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


def bsave(im, name):
    im.save(TEX + name + ".png")


def ipath(name):
    return ITEX + name + ".png"


def M16(fn):
    return P.mask(16, fn)


def textures():
    # ---- Items
    ski_a = M16(lambda d, s: d.polygon([(6, 58), (40, 6), (46, 6), (14, 60)], fill=255))
    ski_b = M16(lambda d, s: d.polygon([(18, 60), (52, 8), (58, 10), (26, 62)], fill=255))
    im = P.item(ipath("ski"), [(ski_a, (210, 40, 40), {}), (ski_b, (210, 40, 40), {})])
    for (x, y) in ((6, 8), (9, 9)):  # Bindungen
        P.put(im, x, y, (40, 40, 44))
        P.put(im, x + 1, y, (40, 40, 44))
    im.save(ipath("ski"))

    board = M16(lambda d, s: d.rounded_rectangle((8, 20, 56, 44), radius=11, fill=255))
    im = P.item(ipath("snowboard"), [(board, (40, 120, 200), {"grad": 0.3})])
    for x in range(4, 12):
        P.put(im, x, 8, (240, 200, 40))
    for (x, y) in ((5, 7), (10, 7)):
        P.put(im, x, y, (30, 30, 34))
        P.put(im, x, y + 1, (30, 30, 34))
    im.save(ipath("snowboard"))

    p1 = M16(lambda d, s: d.line((12, 60, 30, 6), fill=255, width=4))
    p2 = M16(lambda d, s: d.line((34, 60, 52, 6), fill=255, width=4))
    g1 = M16(lambda d, s: d.line((28, 12, 32, 0), fill=255, width=7))
    g2 = M16(lambda d, s: d.line((50, 12, 54, 0), fill=255, width=7))
    r1 = M16(lambda d, s: d.ellipse((6, 50, 20, 58), outline=255, width=3))
    r2 = M16(lambda d, s: d.ellipse((28, 50, 42, 58), outline=255, width=3))
    P.item(ipath("ski_poles"), [(p1 | p2, (170, 176, 186), {}), (g1 | g2, (40, 40, 44), {}),
                                (r1 | r2, (60, 60, 66), {"outline": None})])

    card = M16(lambda d, s: d.rounded_rectangle((4, 14, 60, 50), radius=6, fill=255))
    im = P.item(ipath("lift_pass"), [(card, (236, 236, 240), {"grad": 0.1})])
    for x in range(2, 14):
        P.put(im, x, 5, (36, 84, 176))
        P.put(im, x, 6, (36, 84, 176))
    for x in range(4, 10):
        P.put(im, x, 8, (60, 62, 68))
    for (x, y) in ((6, 9), (7, 9), (6, 10), (7, 10)):
        P.put(im, x, y, (196, 40, 36))
    P.put(im, 11, 10, (226, 180, 36))
    P.put(im, 12, 10, (226, 180, 36))
    im.save(ipath("lift_pass"))

    # ---- Ski-Modelle (Belag, Bindung)
    rnd = random.Random(3)
    for name, c in (("ski_top", (210, 40, 40)), ("snowboard_top", (40, 120, 200))):
        im = Image.new("RGB", (32, 32), c)
        for y in range(32):
            for x in range(32):
                n = rnd.randint(-5, 5)
                stripe = (240, 240, 240) if 13 <= x <= 18 and name == "ski_top" else None
                stripe = (240, 200, 40) if (y // 4) % 4 == 0 and name == "snowboard_top" and 8 < x < 24 else stripe
                base = stripe or c
                im.putpixel((x, y), tuple(P.clamp(v + n) for v in base))
        bsave(im, name)

    # ---- Schneekanone: Seite und Front (Lüfterrad)
    im = P.casing((210, 214, 220), seed=61)
    for y in (8, 14, 20):
        P.inset(im, 5, y, 27, y + 2, (60, 64, 72))
    P.hazard(im, 25, 28)
    bsave(im, "snow_cannon_side")
    for on in (False, True):
        im = P.casing((210, 214, 220), seed=62)
        ring = P.mask(32, lambda d, s: d.ellipse((10, 10, 118, 118), fill=255))
        inner = P.mask(32, lambda d, s: d.ellipse((22, 22, 106, 106), fill=255))
        P.shade(im, ring - inner, (60, 64, 72), outline=0.4)
        P.inset(im, 7, 7, 25, 25, (24, 26, 30))
        import math
        for k in range(6):
            a = k * math.pi / 3 + (0.3 if on else 0)
            blade = P.mask(32, lambda d, s, a=a: d.polygon(
                [(64, 64), (64 + 40 * math.cos(a), 64 + 40 * math.sin(a)),
                 (64 + 36 * math.cos(a + 0.5), 64 + 36 * math.sin(a + 0.5))], fill=255))
            P.shade(im, blade, (170, 176, 186), outline=None, hi=0.3)
        hub = P.mask(32, lambda d, s: d.ellipse((54, 54, 74, 74), fill=255))
        P.shade(im, hub, (36, 84, 176), outline=0.4)
        if on:
            rnd = random.Random(7)
            for _ in range(30):
                P.put(im, rnd.randrange(8, 24), rnd.randrange(8, 24), (245, 250, 255))
        bsave(im, "snow_cannon_front" + ("_on" if on else ""))

    # ---- Pistenmarkierungen: Stab mit farbigen Ringen
    for name, c in (("blue", (36, 84, 200)), ("red", (206, 40, 36)), ("black", (34, 34, 38))):
        im = Image.new("RGB", (32, 32), (236, 236, 236))
        for y in range(32):
            band = (y // 6) % 2 == 0
            for x in range(32):
                base = c if band else (236, 236, 236)
                shade = 1.1 if x < 10 else 0.85 if x > 22 else 1.0
                im.putpixel((x, y), tuple(P.clamp(v * shade) for v in base))
        bsave(im, "piste_marker_" + name)


def models():
    t = {"top": "ski_top", "dark": "m_dark"}
    # Vorne ist -z (siehe SkiLayer). Fuß bei x=8, y=0.
    e = []
    for x0, x1 in ((3, 6.5), (9.5, 13)):
        e += [el((x0, 0, -12), (x1, 1, 18), "top", {"up": "top"}, full=("up",)),
              el((x0, 1, -14), (x1, 2, -12), "top"),
              el((x0, 2, -15), (x1, 3, -14), "top"),
              el((x0, 1, 2), (x1, 2.5, 7), "dark")]
    S.model("ski_pair", t, e, "ski_top")
    t = {"top": "snowboard_top", "dark": "m_dark"}
    e = [el((2.5, 0, -8), (13.5, 1, 24), "top", {"up": "top"}, full=("up",)),
         el((3, 1, -10), (13, 2, -8), "top"), el((3, 1, 24), (13, 2, 26), "top"),
         el((3.5, 1, -2), (12.5, 2.5, 2), "dark"), el((3.5, 1, 12), (12.5, 2.5, 16), "dark")]
    S.model("snowboard", t, e, "snowboard_top")
    for name in ("ski_pair", "snowboard"):
        path = G.MOD + name + ".json"
        d = rj(path)
        for x in d["elements"]:
            for fc in x["faces"].values():
                fc.pop("cullface", None)
        wj(path, d)

    for on in ("", "_on"):
        t = {"side": "snow_cannon_side", "front": "snow_cannon_front" + on, "dark": "m_dark", "steel": "m_steel"}
        e = [el((2, 0, 2), (14, 3, 14), "dark"),
             el((6, 3, 6), (10, 7, 10), "steel"),
             el((3, 6, 2), (13, 15, 14), "side", {"north": "front"}, full=("north",),
                rot={"angle": 22.5, "axis": "x", "origin": [8, 9, 8]}),
             el((5, 8, 0), (11, 13, 2), "steel", rot={"angle": 22.5, "axis": "x", "origin": [8, 9, 8]})]
        S.model("snow_cannon" + on, t, e, "snow_cannon_side")
    for c in ("blue", "red", "black"):
        S.model("piste_marker_" + c, {"pole": "piste_marker_" + c},
                [el((7, 0, 7), (9, 16, 9), "pole"), el((6.5, 13, 6.5), (9.5, 16, 9.5), "pole")], "piste_marker_" + c)


def blockstates():
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for p in ("false", "true"):
            m = {"model": "techcore:block/snow_cannon" + ("_on" if p == "true" else "")}
            if y:
                m["y"] = y
            v["facing=%s,powered=%s" % (f, p)] = m
    G.bs("snow_cannon", {"variants": v})
    for c in ("blue", "red", "black"):
        G.bs("piste_marker_" + c, {"variants": {"": {"model": "techcore:block/piste_marker_" + c}}})
    G.bs("ski_part", {"variants": {"part=0": {"model": "techcore:block/ski_pair"},
                                   "part=1": {"model": "techcore:block/snowboard"}}})
    for b in BLOCKS:
        wj(A + "items/" + b + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + b}})
    for i in ITEMS:
        wj(A + "models/item/" + i + ".json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": "techcore:item/" + i}})
        wj(A + "items/" + i + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + i}})


BLOCKS = ["snow_cannon", "piste_marker_blue", "piste_marker_red", "piste_marker_black"]
ITEMS = ["ski", "snowboard", "ski_poles", "lift_pass"]


def data():
    for b in BLOCKS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "condition": {"type": "minecraft:survives_explosion"}}
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    if "techcore:snow_cannon" not in tag["values"]:
        tag["values"].append("techcore:snow_cannon")
    wj(path, tag, indent=2)
    sh = G.shaped
    sh("ski", ["P P", "P P", "I I"], {"P": "minecraft:oak_planks", "I": "minecraft:iron_nugget"})
    sh("snowboard", ["PPP", "I I"], {"P": "minecraft:oak_planks", "I": "minecraft:iron_nugget"})
    sh("ski_poles", ["I I", "S S", "S S"], {"I": "minecraft:iron_nugget", "S": "minecraft:stick"})
    sh("lift_pass", ["PG"], {"P": "minecraft:paper", "G": "minecraft:gold_nugget"}, 4)
    sh("snow_cannon", ["IPI", "SMS", "ICI"], {"I": "minecraft:iron_ingot", "P": "techcore:fluid_pipe",
                                             "S": "minecraft:snow_block", "M": "techcore:motor",
                                             "C": "minecraft:copper_ingot"})
    for c in ("blue", "red", "black"):
        sh("piste_marker_" + c, ["D", "S", "S"], {"D": "minecraft:%s_dye" % c, "S": "minecraft:stick"}, 4)


DE = {
    "item.techcore.ski": "Ski",
    "item.techcore.snowboard": "Snowboard",
    "item.techcore.ski_poles": "Skistöcke",
    "item.techcore.lift_pass": "Liftkarte",
    "block.techcore.snow_cannon": "TechCore-Schneekanone",
    "block.techcore.piste_marker_blue": "Pistenmarkierung (blau)",
    "block.techcore.piste_marker_red": "Pistenmarkierung (rot)",
    "block.techcore.piste_marker_black": "Pistenmarkierung (schwarz)",
    "tooltip.techcore.ski": "Anziehen (Rechtsklick, Fußplatz). Auf Schnee und Eis gleitest du: bergab schneller, mit der Maus lenken, S bremst, W schiebt an.",
    "tooltip.techcore.snowboard": "Wie Ski, nur als Brett: etwas schneller bergab, bremst schlechter.",
    "tooltip.techcore.ski_poles": "In der Hand: Auf flachen Stücken schiebst du mit W deutlich kräftiger an.",
    "tooltip.techcore.lift_pass": "Für Seilbahnen und Lifte, an denen „Liftkarte nötig“ eingestellt ist. Sie muss nur im Inventar sein.",
    "tooltip.techcore.snow_cannon": "Braucht Strom und Wasser (Rohr oder Wasserblock daneben). Legt bis 16 Blöcke vor sich Schnee (bis 4 Schichten). Rechtsklick: ein/aus. Redstone hält sie an.",
    "tooltip.techcore.piste_marker_blue": "Pistenrand, leichte Piste. Skifahrer in der Nähe sehen die Schwierigkeit.",
    "tooltip.techcore.piste_marker_red": "Pistenrand, mittlere Piste.",
    "tooltip.techcore.piste_marker_black": "Pistenrand, schwere Piste.",
    "message.techcore.on": "an",
    "message.techcore.off": "aus",
    "message.techcore.snow_cannon.state": "Schneekanone %1$s · Wasser %2$s mB · Energie %3$s · Schnee gemacht: %4$s",
    "message.techcore.ski.hud": "%1$s km/h",
    "message.techcore.ski.hud_piste": "%1$s km/h · %2$s",
    "message.techcore.ski.piste.0": "Piste leicht (blau)",
    "message.techcore.ski.piste.1": "Piste mittel (rot)",
    "message.techcore.ski.piste.2": "Piste schwer (schwarz)",
    "message.techcore.ropeway.ticket": "Hier brauchst du eine Liftkarte.",
    "gui.techcore.ropeway.ticket.on": "Liftkarte: nötig",
    "gui.techcore.ropeway.ticket.off": "Liftkarte: nicht nötig",
}
EN = {
    "item.techcore.ski": "Skis",
    "item.techcore.snowboard": "Snowboard",
    "item.techcore.ski_poles": "Ski Poles",
    "item.techcore.lift_pass": "Lift Pass",
    "block.techcore.snow_cannon": "TechCore Snow Cannon",
    "block.techcore.piste_marker_blue": "Piste Marker (blue)",
    "block.techcore.piste_marker_red": "Piste Marker (red)",
    "block.techcore.piste_marker_black": "Piste Marker (black)",
    "tooltip.techcore.ski": "Wear them (right-click, feet slot). On snow and ice you glide: faster downhill, steer with the mouse, S brakes, W pushes.",
    "tooltip.techcore.snowboard": "Like skis, as a board: a bit faster downhill, brakes worse.",
    "tooltip.techcore.ski_poles": "In hand: on flat parts W pushes you much harder.",
    "tooltip.techcore.lift_pass": "For ropeways and lifts set to 'lift pass required'. It only has to be in your inventory.",
    "tooltip.techcore.snow_cannon": "Needs power and water (pipe or water block next to it). Puts snow up to 16 blocks in front (max 4 layers). Right-click: on/off. Redstone stops it.",
    "tooltip.techcore.piste_marker_blue": "Piste edge, easy run. Skiers nearby see the difficulty.",
    "tooltip.techcore.piste_marker_red": "Piste edge, medium run.",
    "tooltip.techcore.piste_marker_black": "Piste edge, difficult run.",
    "message.techcore.on": "on",
    "message.techcore.off": "off",
    "message.techcore.snow_cannon.state": "Snow cannon %1$s · water %2$s mB · energy %3$s · snow made: %4$s",
    "message.techcore.ski.hud": "%1$s km/h",
    "message.techcore.ski.hud_piste": "%1$s km/h · %2$s",
    "message.techcore.ski.piste.0": "Easy run (blue)",
    "message.techcore.ski.piste.1": "Medium run (red)",
    "message.techcore.ski.piste.2": "Difficult run (black)",
    "message.techcore.ropeway.ticket": "You need a lift pass here.",
    "gui.techcore.ropeway.ticket.on": "Lift pass: required",
    "gui.techcore.ropeway.ticket.off": "Lift pass: not required",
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
