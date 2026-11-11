#!/usr/bin/env python3
"""Texturen, Modelle, Rezepte, Texte und Weltgenerierung für Öl, Tankstelle, Sportwagen und Kernreaktor
(TechCore 0.18). Aufruf vom Projektordner aus:  python3 -I tools/gen_energy2.py   (danach tools/gen_guide.py)
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402
import pix as P  # noqa: E402
from PIL import Image, ImageDraw, ImageFont  # noqa: E402

S = G.S
el = S.el
A, D = G.A, G.D
wj, rj = G.wj, G.rj
TEX, ITEX = G.TEX, G.ITEX

TEAL = (25, 195, 195)
OIL = (34, 30, 26)
GAS = (232, 197, 71)
DIESEL = (181, 121, 58)
RED = (200, 36, 32)


def bsave(im, name):
    im.save(TEX + name + ".png")


def M16(fn):
    return P.mask(16, fn)


def M32(fn):
    return P.mask(32, fn)


def screen(im, x0, y0, x1, y1, color=TEAL):
    P.inset(im, x0, y0, x1, y1, (10, 16, 20))
    for x in range(x0 + 1, x1 - 1):
        y = int((y0 + y1) / 2 + math.sin(x * 0.7) * (y1 - y0) / 4)
        P.put(im, x, y, color)


# ====================================================================== Texturen
def textures():
    # Flüssigkeiten
    for name, base, swirl, seed in (("fluid_oil", (30, 26, 22), (64, 56, 46), 3),
                                    ("fluid_gasoline", (222, 186, 60), (250, 226, 120), 4),
                                    ("fluid_diesel", (170, 110, 50), (210, 150, 80), 5),
                                    ("fluid_lubricant", (100, 130, 50), (150, 180, 80), 6)):
        G.t_fluid(name, base, swirl, seed)

    # Öl-Pumpe (Pferdekopf), Bohrturm, Erkennung, Speicher, Raffinerie
    for on in ("", "_on"):
        im = P.casing(seed=201)
        P.inset(im, 4, 4, 28, 24, (24, 30, 38))
        beam = M32(lambda d, s: d.line((24, 40, 104, 28), fill=255, width=9))
        head = M32(lambda d, s: d.polygon([(96, 18), (112, 22), (112, 56), (100, 54)], fill=255))
        post = M32(lambda d, s: d.polygon([(56, 92), (64, 36), (72, 92)], fill=255))
        rod = M32(lambda d, s: d.line((106, 56, 106, 92), fill=255, width=3))
        P.shade(im, post, (90, 96, 108), outline=0.4)
        P.shade(im, beam | head, (226, 180, 36), outline=0.4)
        P.shade(im, rod, (60, 62, 68), outline=None)
        P.glow(im, 7, 27.5, (70, 230, 100) if on else (40, 70, 40), r=1.4)
        P.hazard(im, 26, 29, 10, 28)
        bsave(im, "oil_pump_front" + on)
    im = P.casing(seed=202)
    for y in (8, 16, 24):
        for x in range(3, 29):
            P.put(im, x, y, (40, 42, 48))
    bsave(im, "oil_machine_side")
    im = P.casing(seed=203)
    pipe = M32(lambda d, s: d.ellipse((40, 40, 88, 88), fill=255))
    P.shade(im, pipe, (60, 62, 70), outline=0.4)
    P.shade(im, M32(lambda d, s: d.ellipse((52, 52, 76, 76), fill=255)), OIL, outline=None, hi=0.15)
    bsave(im, "oil_machine_top")
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(32):
            if x in (0, 1, 30, 31) or (x + y) % 10 in (0, 1) or (x - y) % 10 in (0, 1):
                im.putpixel((x, y), (200, 60, 40, 255) if (y // 4) % 2 == 0 else (220, 220, 220, 255))
    bsave(im, "oil_derrick_lattice")

    for on in ("", "_on"):
        im = P.casing(seed=204)
        screen(im, 5, 5, 27, 20, (230, 190, 60) if on else TEAL)
        P.glow(im, 9, 25, (230, 190, 60), r=1.6)
        bsave(im, "oil_scanner_front" + on)

    for name, c in (("oil_storage", (60, 64, 72)), ("gas_station_tank", (200, 200, 206)), ("oil_barrel", (30, 80, 140))):
        im = P.casing(c, seed=sum(map(ord, name)))
        for y in range(6, 28, 7):
            for x in range(2, 30):
                P.put(im, x, y, P.mul(c, 0.6))
                P.put(im, x, y + 1, P.light(c, 0.2))
        P.inset(im, 13, 9, 19, 23, (12, 14, 18))
        for y in range(15, 23):
            P.put(im, 15, y, GAS if name != "oil_storage" else (90, 80, 60))
            P.put(im, 16, y, GAS if name != "oil_storage" else (90, 80, 60))
        bsave(im, name + "_side")

    for on in ("", "_on"):
        im = P.casing(seed=205)
        for i, (x, h) in enumerate(((6, 20), (13, 24), (20, 16))):
            col = P.rect(x, 26 - h, x + 5, 26)
            P.shade(im, col, (180, 186, 196), outline=0.4, grad=0.3)
            for y in range(26 - h + 3, 26, 4):
                P.put(im, x + 2, y, (90, 96, 108))
        P.glow(im, 27, 6, (255, 140, 40) if on else (90, 50, 20), r=1.6)
        P.hazard(im, 27, 30, 3, 29)
        bsave(im, "refinery_front" + on)

    for name in ("oil_terminal", "station_terminal", "reactor_terminal"):
        im = P.casing(seed=sum(map(ord, name)))
        screen(im, 4, 4, 28, 22, TEAL if name != "reactor_terminal" else (90, 255, 120))
        for i in range(4):
            P.put(im, 6 + i * 6, 25, (190, 196, 206))
            P.put(im, 7 + i * 6, 25, (120, 126, 136))
        bsave(im, name + "_front")

    # Zapfsäulen
    for name, c in (("gas_pump", RED), ("diesel_pump", (30, 30, 34))):
        im = P.casing(c, seed=sum(map(ord, name)))
        screen(im, 6, 4, 26, 12, (90, 255, 120))
        for i, ch in enumerate("888"):
            P.put(im, 9 + i * 5, 7, (90, 255, 120))
        P.inset(im, 9, 15, 23, 27, P.mul(c, 0.6))
        accent = GAS if name == "gas_pump" else (240, 200, 40)
        P.shade(im, P.rect(10, 16, 22, 19), accent, outline=None)
        bsave(im, name + "_front")
        im = P.casing(c, seed=sum(map(ord, name)) + 1)
        bsave(im, name + "_side")
    im = Image.new("RGB", (32, 32), (24, 24, 26))
    for y in range(32):
        for x in range(32):
            if (x + y * 2) % 9 == 0:
                im.putpixel((x, y), (40, 40, 44))
    bsave(im, "hose")

    # Dach, Schild, Asphalt
    im = Image.new("RGB", (32, 32), (236, 238, 242))
    for x in range(32):
        for y in (0, 31):
            im.putpixel((x, y), (180, 30, 30))
    bsave(im, "station_roof_side")
    im = Image.new("RGB", (32, 32), (250, 252, 255))
    for y in range(32):
        for x in range(32):
            if 12 <= x <= 19:
                im.putpixel((x, y), (255, 255, 230))
    bsave(im, "station_roof_bottom")
    im = Image.new("RGB", (32, 32), (180, 30, 30))
    d = ImageDraw.Draw(im)
    font = ImageFont.load_default()
    d.rectangle((1, 1, 30, 30), outline=(255, 255, 255))
    d.text((3, 4), "TECH", fill=(255, 255, 255), font=font)
    d.text((3, 16), "FUEL", fill=(255, 220, 60), font=font)
    bsave(im, "station_sign_front")
    rnd = random.Random(9)
    im = Image.new("RGB", (32, 32), (46, 46, 50))
    for y in range(32):
        for x in range(32):
            n = rnd.randint(-8, 8)
            if rnd.random() < 0.06:
                n += 25
            im.putpixel((x, y), tuple(P.clamp(v + n) for v in (46, 46, 50)))
    bsave(im, "asphalt")

    # Reaktor
    rnd = random.Random(11)
    im = Image.new("RGB", (32, 32), (58, 60, 66))
    for y in range(32):
        for x in range(32):
            n = rnd.randint(-6, 6)
            im.putpixel((x, y), tuple(P.clamp(v + n) for v in (58, 60, 66)))
    for (cx, cy) in ((16, 16),):
        for y in range(32):
            for x in range(32):
                if abs(x - 16) + abs(y - 16) < 3 and rnd.random() < 0.9:
                    im.putpixel((x, y), (70, 230, 160))
    for _ in range(14):
        x, y = rnd.randrange(2, 30), rnd.randrange(2, 30)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (0, -1)):
            im.putpixel((x + dx, y + dy), (90, 255, 190) if dy >= 0 else (200, 255, 230))
    bsave(im, "reactor_crystal_ore")
    im = P.casing((74, 78, 70), seed=301)
    P.hazard(im, 3, 6, 4, 28)
    P.hazard(im, 26, 29, 4, 28)
    bsave(im, "reactor_casing")
    im = P.casing((90, 92, 98), seed=302)
    for yy in range(4, 30, 6):
        for xx in range(4, 30, 6):
            P.rivet(im, xx, yy, (90, 92, 98))
    bsave(im, "reactor_reinforced")
    im = Image.new("RGB", (32, 32), (16, 40, 46))
    for y in range(32):
        for x in range(32):
            g = (x % 8 in (0, 7)) or (y % 8 in (0, 7))
            im.putpixel((x, y), (40, 60, 66) if g else (60, 230, 230) if (x // 8 + y // 8) % 2 == 0 else (40, 180, 200))
    bsave(im, "reactor_core")
    im = P.casing((150, 154, 162), seed=303)
    bsave(im, "reactor_rod")
    im = Image.new("RGB", (32, 32), (60, 110, 190))
    for y in range(32):
        for x in range(32):
            f = 0.75 + 0.45 * math.sin(math.pi * (x + 0.5) / 32)
            im.putpixel((x, y), tuple(P.clamp(v * f) for v in (60, 110, 190)))
    bsave(im, "reactor_tube")
    im = P.casing((110, 120, 130), seed=304)
    for x in range(3, 29, 3):
        for y in range(3, 29):
            P.put(im, x, y, (60, 66, 74))
    bsave(im, "reactor_exchanger")
    im = P.casing((240, 200, 40), seed=305)
    btn = M32(lambda d, s: d.ellipse((24, 24, 104, 104), fill=255))
    P.shade(im, btn, (220, 30, 30), outline=0.4, grad=0.3)
    bsave(im, "reactor_emergency_stop")
    im = Image.new("RGB", (32, 32), (30, 26, 24))
    for _ in range(160):
        x, y = rnd.randrange(32), rnd.randrange(32)
        im.putpixel((x, y), rnd.choice([(80, 40, 20), (160, 70, 20), (40, 36, 34), (200, 110, 30)]))
    bsave(im, "reactor_debris")
    for on in ("", "_on"):
        im = P.casing((74, 78, 70), seed=306)
        screen(im, 4, 4, 28, 18, (90, 255, 120) if on else (60, 90, 70))
        for i, c in enumerate(((70, 230, 100), (236, 184, 40), (240, 60, 44))):
            P.glow(im, 8 + i * 8, 24, c if on else P.mul(c, 0.3), r=1.6)
        bsave(im, "reactor_controller" + on)
    for name, c in (("reactor_inlet", (60, 110, 190)), ("reactor_outlet", (210, 210, 214))):
        im = P.casing((74, 78, 70), seed=sum(map(ord, name)))
        ring = M32(lambda d, s: d.ellipse((20, 20, 108, 108), fill=255))
        inner = M32(lambda d, s: d.ellipse((40, 40, 88, 88), fill=255))
        P.shade(im, ring - inner, c, outline=0.4)
        P.inset(im, 11, 11, 21, 21, (14, 16, 20))
        bsave(im, name)
    for on in ("", "_on"):
        im = P.casing((90, 96, 108), seed=307)
        P.inset(im, 4, 4, 28, 28, (20, 24, 30))
        for k in range(8):
            a = k * math.pi / 4 + (0.39 if on else 0)
            blade = M32(lambda d, s, a=a: d.polygon(
                [(64, 64), (64 + 44 * math.cos(a), 64 + 44 * math.sin(a)),
                 (64 + 40 * math.cos(a + 0.4), 64 + 40 * math.sin(a + 0.4))], fill=255))
            P.shade(im, blade, (170, 176, 186), outline=None, hi=0.3)
        P.shade(im, M32(lambda d, s: d.ellipse((54, 54, 74, 74), fill=255)), TEAL, outline=0.4)
        bsave(im, "reactor_turbine_front" + on)

    # Sportwagen-Lack
    im = Image.new("RGB", (32, 32), RED)
    for y in range(32):
        for x in range(32):
            f = 1.15 if y < 6 else 0.9 if y > 26 else 1.0
            im.putpixel((x, y), tuple(P.clamp(v * f + rnd.randint(-3, 3)) for v in RED))
    for x in range(32):
        im.putpixel((x, 14), (250, 250, 250))
        im.putpixel((x, 15), (250, 250, 250))
    bsave(im, "sportscar_paint")

    # Items
    P.item(ITEX + "plastic.png", [(M16(lambda d, s: d.rounded_rectangle((8, 16, 56, 48), radius=6, fill=255)),
                                   (230, 236, 240), {"grad": 0.3})])
    P.item(ITEX + "tar.png", [(M16(lambda d, s: d.ellipse((8, 20, 56, 52), fill=255)), (30, 28, 26),
                               {"hi": 0.25})])
    body = M16(lambda d, s: d.rounded_rectangle((12, 14, 52, 60), radius=5, fill=255))
    handle = M16(lambda d, s: d.rectangle((20, 4, 40, 14), outline=255, width=4))
    spout = M16(lambda d, s: d.polygon([(44, 14), (58, 4), (60, 8), (48, 18)], fill=255))
    P.item(ITEX + "canister.png", [(handle | spout, (60, 60, 64), {}), (body, RED, {"grad": 0.25})])
    car = M16(lambda d, s: d.polygon([(4, 44), (12, 34), (28, 30), (40, 30), (54, 36), (60, 44), (60, 50),
                                      (4, 50)], fill=255))
    win = M16(lambda d, s: d.polygon([(18, 34), (28, 32), (38, 32), (44, 36), (20, 37)], fill=255))
    wheels = M16(lambda d, s: [d.ellipse((x, 44, x + 12, 56), fill=255) for x in (10, 42)])
    P.item(ITEX + "sports_car.png", [(car, RED, {}), (win, (170, 210, 235), {"outline": None}),
                                     (wheels, (30, 30, 34), {"outline": 0.6})])
    crystal = M16(lambda d, s: d.polygon([(32, 4), (48, 24), (40, 60), (24, 60), (16, 24)], fill=255))
    im = P.item(ITEX + "reactor_crystal.png", [(crystal, (70, 230, 170), {"hi": 0.5, "grad": 0.3})])
    P.put(im, 7, 3, (230, 255, 245))
    im.save(ITEX + "reactor_crystal.png")
    cell = M16(lambda d, s: d.rectangle((20, 4, 44, 60), fill=255))
    band = M16(lambda d, s: d.rectangle((20, 26, 44, 38), fill=255))
    P.item(ITEX + "reactor_fuel_cell.png", [(cell, (150, 154, 162), {}), (band, (60, 230, 200), {"outline": None,
                                                                                                 "hi": 0.4})])


# ====================================================================== Modelle
def facing_powered(name, base, on=None):
    """Blockzustand mit facing + powered (Front-Modell wechselt, wenn on angegeben)."""
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for p in ("false", "true"):
            m = {"model": "techcore:block/" + (on if (on and p == "true") else base)}
            if y:
                m["y"] = y
            v["facing=%s,powered=%s" % (f, p)] = m
    G.bs(name, {"variants": v})
    wj(A + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + base}})


def facing_only(name, base):
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        m = {"model": "techcore:block/" + base}
        if y:
            m["y"] = y
        v["facing=" + f] = m
    G.bs(name, {"variants": v})
    wj(A + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + base}})


def simple(name, model=None):
    G.bs(name, {"variants": {"": {"model": "techcore:block/" + (model or name)}}})
    wj(A + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + (model or name)}})


def machine_cube(model, front, side="oil_machine_side", top="oil_machine_top"):
    G.cube(model, {"particle": side, "north": front, "south": side, "east": side, "west": side, "up": top,
                   "down": "machine_top"})


def models():
    # Öl-Maschinen
    machine_cube("oil_pump", "oil_pump_front")
    machine_cube("oil_pump_on", "oil_pump_front_on")
    for on in ("", "_on"):
        t = {"front": "oil_pump_front" + on, "side": "oil_machine_side", "top": "oil_machine_top",
             "lattice": "oil_derrick_lattice", "dark": "m_dark"}
        e = [el((0, 0, 0), (16, 12, 16), "side", {"north": "front", "up": "top"}, full=("north",))]
        for x0, z0 in ((1, 1), (13, 1), (1, 13), (13, 13)):
            e.append(el((x0, 12, z0), (x0 + 2, 30, z0 + 2), "dark"))
        e += [el((1, 12, 1), (15, 30, 1.2), "lattice"), el((1, 12, 14.8), (15, 30, 15), "lattice"),
              el((1, 12, 1), (1.2, 30, 15), "lattice"), el((14.8, 12, 1), (15, 30, 15), "lattice"),
              el((0, 30, 0), (16, 32, 16), "dark"), el((7, 12, 7), (9, 30, 9), "dark")]
        for x in e:
            for fc in x["faces"].values():
                fc.pop("cullface", None)
        S.model("oil_derrick" + on, t, e, "oil_machine_side")
    machine_cube("oil_scanner", "oil_scanner_front")
    machine_cube("oil_scanner_on", "oil_scanner_front_on")
    for name in ("oil_storage", "gas_station_tank"):
        G.cube(name, {"particle": name + "_side", "north": name + "_side", "south": name + "_side",
                      "east": name + "_side", "west": name + "_side", "up": "oil_machine_top", "down": "machine_top"})
    S.model("oil_barrel", {"side": "oil_barrel_side", "top": "oil_machine_top"},
            S.cyl_y(0, 16, 8, 8, 7, "side", ends={"up": "top", "down": "top"}), "oil_barrel_side")
    machine_cube("refinery", "refinery_front")
    machine_cube("refinery_on", "refinery_front_on")
    for name in ("oil_terminal", "station_terminal", "reactor_terminal"):
        machine_cube(name, name + "_front", "oil_machine_side", "oil_machine_side")
    # Zapfsäulen mit Schlauch
    for name in ("gas_pump", "diesel_pump"):
        for on in ("", "_on"):
            t = {"front": name + "_front", "side": name + "_side", "hose": "hose", "dark": "m_dark",
                 "steel": "m_steel"}
            e = [el((3, 0, 4), (13, 16, 12), "side", {"north": "front"}, full=("north",)),
                 el((2, 0, 3), (14, 1, 13), "dark"),
                 el((13, 9, 6), (14.5, 11, 10), "steel"),
                 el((14.5, 2, 7.25), (15.5, 10, 8.75), "hose"),
                 el((14, 1, 7), (16, 3, 9), "hose")]
            if on:
                e.append(el((12.5, 5, 3.5), (13.5, 7, 4.5), "steel"))
            S.model(name + on, t, e, name + "_side")
    S.model("station_roof", {"side": "station_roof_side", "bottom": "station_roof_bottom"},
            [el((0, 12, 0), (16, 16, 16), "side", {"down": "bottom"}, full=("down",))], "station_roof_side")
    G.cube("station_sign", {"particle": "station_sign_front", "north": "station_sign_front",
                            "south": "station_sign_front", "east": "station_roof_side", "west": "station_roof_side",
                            "up": "station_roof_side", "down": "station_roof_side"})
    G.cube("asphalt", {"all": "asphalt"}, parent="minecraft:block/cube_all")
    # Reaktor
    for n in ("reactor_casing", "reactor_reinforced", "reactor_core", "reactor_exchanger", "reactor_debris",
              "reactor_crystal_ore", "reactor_inlet", "reactor_outlet"):
        G.cube(n, {"all": n}, parent="minecraft:block/cube_all")
    S.model("reactor_control_rod", {"rod": "reactor_rod", "dark": "m_dark"},
            [el((2, 0, 2), (6, 16, 6), "rod"), el((10, 0, 2), (14, 16, 6), "rod"), el((2, 0, 10), (6, 16, 14), "rod"),
             el((10, 0, 10), (14, 16, 14), "rod"), el((1, 14, 1), (15, 16, 15), "dark")], "reactor_rod")
    S.model("reactor_coolant_tube", {"tube": "reactor_tube", "dark": "m_dark"},
            S.cyl_y(0, 16, 8, 8, 5, "tube") + [el((2, 6, 2), (14, 10, 14), "dark")], "reactor_tube")
    G.cube("reactor_emergency_stop", {"particle": "reactor_casing", "north": "reactor_emergency_stop",
                                      "south": "reactor_emergency_stop", "east": "reactor_emergency_stop",
                                      "west": "reactor_emergency_stop", "up": "reactor_casing",
                                      "down": "reactor_casing"})
    for on in ("", "_on"):
        G.cube("reactor_controller" + on, {"particle": "reactor_casing", "north": "reactor_controller" + on,
                                            "south": "reactor_casing", "east": "reactor_casing", "west": "reactor_casing",
                                            "up": "reactor_casing", "down": "reactor_casing"})
        machine_cube("reactor_turbine" + on, "reactor_turbine_front" + on)

    # Sportwagen: flach, Keilform, Spoiler (Konventionen wie car_front/car_rear)
    t = {"paint": "sportscar_paint", "glass": "car_glass", "light": "car_light", "tail": "car_tail",
         "dark": "m_dark", "chrome": "m_steel"}
    e = [el((0, 2, -5), (30, 7, 27), "paint"),
         el((1, 7, -5), (29, 9, 18), "paint"),
         el((2, 7, 18), (28, 8, 27), "paint"),
         el((1, 2.5, 27), (29, 7, 31), "paint"),
         el((2, 6, 30.6), (9, 7.5, 31.2), "light"), el((21, 6, 30.6), (28, 7.5, 31.2), "light"),
         el((8, 3, 30.8), (22, 5, 31.3), "dark"),
         el((3, 9, -5), (27, 12, 5), "glass"),
         el((4, 12, -5), (26, 14, -1), "glass"),
         el((-0.2, 1.5, 16), (0.4, 8, 27), "dark"), el((29.6, 1.5, 16), (30.2, 8, 27), "dark")]
    S.model("sportscar_front", t, e, "sportscar_paint")
    e = [el((1, 2, 0), (31, 7, 32), "paint"),
         el((2, 7, 4), (30, 9, 32), "paint"),
         el((2, 2.5, -4), (30, 8, 0), "paint"),
         el((3, 6.5, -4.3), (29, 7.5, -3.6), "tail"),
         el((4, 9, 20), (28, 14, 32), "glass"),
         el((5, 9, 10), (27, 12, 20), "glass"),
         el((2, 11, -3), (30, 12, 3), "dark"),
         el((4, 8, -1), (6, 11, 1), "dark"), el((26, 8, -1), (28, 11, 1), "dark"),
         el((0.6, 1.5, 0), (1.2, 8, 11), "dark"), el((30.8, 1.5, 0), (31.4, 8, 11), "dark")]
    S.model("sportscar_rear", t, e, "sportscar_paint")
    t2 = {"tire": "m_rubber", "rim": "car_rim"}
    S.model("sportscar_wheel", t2, S.cyl_x(5, 11, 8, 8, 5.5, "tire", ends={"west": "rim", "east": "rim"}), "m_rubber")


def blockstates():
    facing_powered("oil_pump", "oil_pump", "oil_pump_on")
    facing_powered("oil_derrick", "oil_derrick", "oil_derrick_on")
    facing_powered("oil_scanner", "oil_scanner", "oil_scanner_on")
    for n in ("oil_storage", "gas_station_tank", "oil_barrel"):
        facing_powered(n, n)
    facing_powered("refinery", "refinery", "refinery_on")
    facing_powered("gas_pump", "gas_pump", "gas_pump_on")
    facing_powered("diesel_pump", "diesel_pump", "diesel_pump_on")
    for n in ("oil_terminal", "station_terminal", "reactor_terminal"):
        facing_only(n, n)
    simple("station_roof")
    simple("station_sign")
    simple("asphalt")
    for n in ("reactor_casing", "reactor_reinforced", "reactor_core", "reactor_control_rod", "reactor_coolant_tube",
              "reactor_heat_exchanger", "reactor_emergency_stop", "reactor_debris", "reactor_crystal_ore"):
        simple(n, n if n != "reactor_heat_exchanger" else "reactor_exchanger")
    facing_powered("reactor_controller", "reactor_controller", "reactor_controller_on")
    facing_powered("reactor_inlet", "reactor_inlet")
    facing_powered("reactor_outlet", "reactor_outlet")
    facing_powered("reactor_turbine", "reactor_turbine", "reactor_turbine_on")
    # Hilfsblock Auto: Teile 3-5 = Sportwagen
    d = rj(A + "blockstates/car_part.json")
    d["variants"]["part=3"] = {"model": "techcore:block/sportscar_front"}
    d["variants"]["part=4"] = {"model": "techcore:block/sportscar_rear"}
    d["variants"]["part=5"] = {"model": "techcore:block/sportscar_wheel"}
    wj(A + "blockstates/car_part.json", d)
    for i in ITEMS:
        wj(A + "models/item/" + i + ".json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": "techcore:item/" + i}})
        wj(A + "items/" + i + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + i}})
    # Tank: neue Flüssigkeiten
    t_base = rj(G.MOD + "tank_water_1.json")
    for fluid in ("oil", "gasoline", "diesel", "lubricant"):
        for level in range(1, 9):
            m = rj(G.MOD + "tank_water_%d.json" % level)
            m["textures"]["fluid"] = "techcore:block/fluid_" + fluid
            wj(G.MOD + "tank_%s_%d.json" % (fluid, level), m)
    v = {}
    names = ("none", "water", "lava", "steam", "oil", "gasoline", "diesel", "lubricant")
    for level in range(9):
        for i, fluid in enumerate(names):
            m = "tank_empty" if level == 0 or fluid == "none" else "tank_%s_%d" % (fluid, level)
            v["fluid=%d,level=%d" % (i, level)] = {"model": "techcore:block/" + m}
    G.bs("tank", {"variants": v})
    del t_base


ITEMS = ["plastic", "tar", "canister", "sports_car", "reactor_crystal", "reactor_fuel_cell"]
BLOCKS = ["oil_pump", "oil_derrick", "oil_scanner", "oil_storage", "gas_station_tank", "oil_barrel", "refinery",
          "gas_pump", "diesel_pump", "oil_terminal", "station_terminal", "station_roof", "station_sign", "asphalt",
          "reactor_casing", "reactor_reinforced", "reactor_core", "reactor_control_rod", "reactor_coolant_tube",
          "reactor_heat_exchanger", "reactor_emergency_stop", "reactor_controller", "reactor_inlet", "reactor_outlet",
          "reactor_turbine", "reactor_terminal"]


def data():
    for b in BLOCKS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    wj(D + "loot_table/blocks/reactor_crystal_ore.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:reactor_crystal"}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": "techcore:blocks/reactor_crystal_ore"})
    wj(D + "loot_table/blocks/reactor_debris.json", {"type": "minecraft:block", "pools": [],
                                                      "random_sequence": "techcore:blocks/reactor_debris"})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    for b in BLOCKS + ["reactor_crystal_ore", "reactor_debris"]:
        if "techcore:" + b not in tag["values"]:
            tag["values"].append("techcore:" + b)
    wj(path, tag, indent=2)
    ipath = G.MC + "tags/block/needs_diamond_tool.json"
    try:
        t2 = rj(ipath)
    except FileNotFoundError:
        t2 = {"replace": False, "values": []}
    if "techcore:reactor_crystal_ore" not in t2["values"]:
        t2["values"].append("techcore:reactor_crystal_ore")
    wj(ipath, t2, indent=2)

    # Weltgenerierung: Reaktorkristall (sehr selten, tief, kleine Adern)
    wj(D + "worldgen/feature/reactor_crystal_ore.json", {
        "type": "minecraft:ore", "discard_chance_on_air_exposure": 0.7, "size": 3,
        "targets": [{"state": "techcore:reactor_crystal_ore",
                     "target": {"predicate_type": "minecraft:tag_match",
                                "tag": "minecraft:deepslate_ore_replaceables"}}]})
    wj(D + "worldgen/placed_feature/reactor_crystal_ore.json", {
        "feature": "techcore:reactor_crystal_ore",
        "placement": [{"type": "minecraft:rarity_filter", "chance": 4},
                      {"type": "minecraft:count", "count": 1},
                      {"type": "minecraft:in_square"},
                      {"type": "minecraft:height_range",
                       "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 0},
                                  "max_inclusive": {"absolute": -40}}},
                      {"type": "minecraft:biome"}]})

    sh = G.shaped
    sh("oil_scanner", ["SGS", "CBC", "SMS"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                             "C": "minecraft:compass", "B": "techcore:control_board",
                                             "M": "techcore:machine_part"})
    sh("oil_pump", ["SPS", "GMG", "SPS"], {"S": "techcore:steel_ingot", "P": "minecraft:piston",
                                          "G": "techcore:gear_small", "M": "techcore:motor"})
    sh("oil_derrick", ["B B", "BPB", "SDS"], {"B": "minecraft:iron_bars", "P": "techcore:oil_pump",
                                             "S": "techcore:steel_sheet", "D": "minecraft:diamond_pickaxe"})
    sh("oil_storage", ["SSS", "TTT", "SSS"], {"S": "techcore:steel_sheet", "T": "techcore:tank"})
    sh("gas_station_tank", ["S S", "T T", "SSS"], {"S": "techcore:steel_sheet", "T": "techcore:tank"})
    sh("oil_barrel", ["I", "B", "I"], {"I": "minecraft:iron_ingot", "B": "minecraft:barrel"})
    sh("refinery", ["TFT", "BMB", "SPS"], {"T": "techcore:tank", "F": "minecraft:blast_furnace",
                                          "B": "techcore:control_board", "M": "techcore:machine_part",
                                          "S": "techcore:steel_sheet", "P": "techcore:fluid_pipe"})
    sh("gas_pump", ["SGS", "SBS", "SPS"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                          "B": "techcore:control_board", "P": "techcore:fluid_pipe"})
    sh("diesel_pump", ["SGS", "SBS", "SCS"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                             "B": "techcore:control_board", "C": "minecraft:coal"})
    sh("oil_terminal", ["SGS", "SBS"], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                       "B": "techcore:control_board"})
    sh("station_terminal", ["SGS", "SBS", " R "], {"S": "techcore:steel_ingot", "G": "minecraft:glass_pane",
                                                  "B": "techcore:control_board", "R": "minecraft:red_dye"})
    sh("station_roof", ["SSS", "GGG"], {"S": "techcore:steel_sheet", "G": "minecraft:glowstone"}, 6)
    sh("station_sign", ["RRR", "RGR", "RRR"], {"R": "minecraft:red_concrete", "G": "minecraft:glowstone"}, 2)
    sh("asphalt", ["TGT", "GGG", "TGT"], {"T": "techcore:tar", "G": "minecraft:gravel"}, 8)
    sh("canister", [" I ", "PRP", "PPP"], {"I": "minecraft:iron_nugget", "P": "techcore:plastic",
                                          "R": "minecraft:red_dye"})
    sh("sports_car", ["GPG", "SCS", "PMP"], {"G": "minecraft:glass_pane", "P": "techcore:plastic",
                                            "S": "techcore:steel_sheet", "M": "techcore:motor",
                                            "C": "techcore:car"})
    sh("reactor_casing", ["SLS", "LCL", "SLS"], {"S": "techcore:steel_sheet", "L": "minecraft:iron_ingot",
                                                "C": "minecraft:gray_concrete"}, 4)
    sh("reactor_reinforced", ["OCO", "COC", "OCO"], {"O": "minecraft:obsidian", "C": "techcore:reactor_casing"}, 4)
    sh("reactor_core", ["SKS", "KCK", "SKS"], {"S": "techcore:steel_sheet", "K": "techcore:reactor_crystal",
                                              "C": "techcore:reactor_casing"})
    sh("reactor_control_rod", ["S", "G", "S"], {"S": "techcore:steel_ingot", "G": "minecraft:coal_block"}, 2)
    sh("reactor_coolant_tube", ["C", "P", "C"], {"C": "minecraft:copper_ingot", "P": "techcore:fluid_pipe"}, 4)
    sh("reactor_heat_exchanger", ["CCC", "PSP", "CCC"], {"C": "minecraft:copper_ingot", "P": "techcore:fluid_pipe",
                                                        "S": "techcore:steel_sheet"})
    sh("reactor_emergency_stop", ["B", "C"], {"B": "minecraft:red_concrete", "C": "techcore:reactor_casing"})
    sh("reactor_controller", ["CGC", "BKB", "CRC"], {"C": "techcore:reactor_casing", "G": "minecraft:glass_pane",
                                                    "B": "techcore:control_board", "K": "techcore:reactor_crystal",
                                                    "R": "minecraft:redstone_block"})
    sh("reactor_inlet", ["CPC", "PMP", "CPC"], {"C": "techcore:reactor_casing", "P": "techcore:fluid_pipe",
                                               "M": "techcore:motor"})
    sh("reactor_outlet", ["CPC", "P P", "CPC"], {"C": "techcore:reactor_casing", "P": "techcore:fluid_pipe"})
    sh("reactor_turbine", ["SBS", "GTG", "SCS"], {"S": "techcore:steel_sheet", "B": "techcore:control_board",
                                                 "G": "techcore:gear_large", "T": "techcore:steam_turbine",
                                                 "C": "techcore:cable"})
    sh("reactor_terminal", ["CGC", "CBC"], {"C": "techcore:reactor_casing", "G": "minecraft:glass_pane",
                                           "B": "techcore:control_board"})
    sh("reactor_fuel_cell", ["SKS", "SKS", "SKS"], {"S": "techcore:steel_ingot", "K": "techcore:reactor_crystal"})


DE = {
    "fluid.techcore.oil": "Rohöl", "fluid.techcore.gasoline": "Benzin", "fluid.techcore.diesel": "Diesel",
    "fluid.techcore.lubricant": "Schmieröl",
    "item.techcore.plastic": "Industrie-Kunststoff", "item.techcore.tar": "Teer", "item.techcore.canister": "Kanister",
    "item.techcore.sports_car": "Sportwagen", "item.techcore.reactor_crystal": "TechCore-Reaktorkristall",
    "item.techcore.reactor_fuel_cell": "Reaktor-Brennelement",
    "entity.techcore.sports_car": "Sportwagen",
    "block.techcore.oil_pump": "Öl-Pumpe", "block.techcore.oil_derrick": "Ölbohrturm",
    "block.techcore.oil_scanner": "Öl-Erkennungsmaschine", "block.techcore.oil_storage": "Öl-Speicher",
    "block.techcore.gas_station_tank": "Benzintank", "block.techcore.oil_barrel": "Ölfass",
    "block.techcore.refinery": "Öl-Raffinerie", "block.techcore.gas_pump": "Benzin-Zapfsäule",
    "block.techcore.diesel_pump": "Diesel-Zapfsäule", "block.techcore.oil_terminal": "Öl-Transportterminal",
    "block.techcore.station_terminal": "Tankstellen-Terminal", "block.techcore.station_roof": "Tankstellen-Dach",
    "block.techcore.station_sign": "Tankstellen-Schild", "block.techcore.asphalt": "Asphalt",
    "block.techcore.reactor_crystal_ore": "Reaktorkristall-Erz",
    "block.techcore.reactor_casing": "Reaktor-Gehäuse", "block.techcore.reactor_reinforced": "Reaktor-Verstärkung",
    "block.techcore.reactor_core": "Reaktor-Kern", "block.techcore.reactor_control_rod": "Reaktor-Steuerstab",
    "block.techcore.reactor_coolant_tube": "Reaktor-Kühlrohr", "block.techcore.reactor_heat_exchanger": "Wärmetauscher",
    "block.techcore.reactor_emergency_stop": "Reaktor-Notabschaltung", "block.techcore.reactor_debris": "Reaktorschutt",
    "block.techcore.reactor_controller": "Reaktor-Kontrollblock",
    "block.techcore.reactor_inlet": "Kühlwasser-Einlass", "block.techcore.reactor_outlet": "Dampf-Auslass",
    "block.techcore.reactor_turbine": "Reaktorturbine mit Generator",
    "block.techcore.reactor_terminal": "Reaktor-Kontrollterminal",
    "tooltip.techcore.plastic": "Aus der Raffinerie. Für Kanister, Sportwagen und mehr.",
    "tooltip.techcore.tar": "Aus der Raffinerie. Mit Kies wird daraus Asphalt.",
    "tooltip.techcore.canister": "10 Eimer. Schleichen + Rechtsklick auf Tank/Speicher/Raffinerie: füllen; Rechtsklick: ausgießen; auf Sportwagen oder Diesellok: tanken.",
    "tooltip.techcore.sports_car": "Benzin-Sportwagen (bis ca. 90 km/h, 2 Plätze). W/S/A/D, Leertaste = Handbremse. Tanken an der Benzin-Zapfsäule oder mit Kanister.",
    "tooltip.techcore.reactor_crystal": "Sehr seltener, rein fiktiver Kristall tief unten (unter Y -40). Für Reaktorteile.",
    "tooltip.techcore.reactor_fuel_cell": "Brennstoff für den Reaktor (in die Plätze der Steuerung). Brennt langsam ab.",
    "tooltip.techcore.oil_pump": "Fördert Rohöl aus dem Vorkommen ihres Chunks (Strom: 20/Tick). Gibt es an Rohre/Tanks daneben.",
    "tooltip.techcore.oil_derrick": "Großer Bohrturm: fördert fast dreimal so viel (Strom: 60/Tick).",
    "tooltip.techcore.oil_scanner": "Rechtsklick (2.000 Energie): Öl im Chunk und das größte Vorkommen in 5 Chunks Umkreis mit Richtung.",
    "tooltip.techcore.oil_storage": "Speichert 128 Eimer einer Flüssigkeit. Komparator zeigt den Füllstand.",
    "tooltip.techcore.gas_station_tank": "Speichert 32 Eimer – der Vorrat für Zapfsäulen daneben.",
    "tooltip.techcore.oil_barrel": "Kleiner Speicher (4 Eimer), auch als Deko.",
    "tooltip.techcore.refinery": "Rohöl -> Benzin (oben), Diesel (links), Schmieröl (rechts), Kunststoff und Teer. Im Menü \"Ziel\" wählen: alles oder nur eine Sorte (dann mehr davon). Strom 40/Tick.",
    "tooltip.techcore.gas_pump": "Tankt Sportwagen bis 4 Blöcke entfernt; Benzin aus einem Tank daneben/darunter.",
    "tooltip.techcore.diesel_pump": "Tankt Dieselloks und Kanister; Diesel aus einem Tank daneben/darunter.",
    "tooltip.techcore.oil_terminal": "Rechtsklick: Zustand aller Öl-Anlagen im Umkreis von 24 Blöcken.",
    "tooltip.techcore.station_terminal": "Rechtsklick: Vorrat und Absatz aller Zapfsäulen und Tanks in der Nähe.",
    "tooltip.techcore.station_roof": "Leuchtendes Tankstellendach.",
    "tooltip.techcore.station_sign": "Leuchtendes Tankstellen-Schild.",
    "tooltip.techcore.asphalt": "Straße: man (und Autos) sind darauf schneller.",
    "tooltip.techcore.reactor_crystal_ore": "Sehr selten, nur tief im Tiefenschiefer. Braucht eine Diamantspitzhacke.",
    "tooltip.techcore.reactor_casing": "Hülle des Reaktors (Wände und Kanten).",
    "tooltip.techcore.reactor_reinforced": "Verstärkte Hülle: hält Explosionen aus, speichert mehr Wärme.",
    "tooltip.techcore.reactor_core": "Ins Innere: macht 40 Wärme je Tick (mit Brennstoff).",
    "tooltip.techcore.reactor_control_rod": "Ins Innere: ein Stab regelt einen Kern.",
    "tooltip.techcore.reactor_coolant_tube": "Ins Innere: kühlt 8 Wärme je Tick (mit Wasser).",
    "tooltip.techcore.reactor_heat_exchanger": "Ins Innere: kühlt 16 Wärme je Tick (mit Wasser).",
    "tooltip.techcore.reactor_emergency_stop": "In die Wand: Rechtsklick oder Redstone schaltet alle Reaktoren in der Nähe ab.",
    "tooltip.techcore.reactor_debris": "Reaktorschutt nach einem Störfall. Heiß! Abbauen und Reaktor neu aufbauen.",
    "tooltip.techcore.reactor_controller": "In eine Wand (Bildschirm nach außen). Prüft den Aufbau und steuert den Reaktor.",
    "tooltip.techcore.reactor_inlet": "In die Wand: nimmt Kühlwasser aus einem Rohr davor (kein Strom nötig).",
    "tooltip.techcore.reactor_outlet": "In die Wand: gibt Dampf an Rohre oder Reaktorturbinen daneben.",
    "tooltip.techcore.reactor_turbine": "Dampf -> Strom (1 mB = 2,5 Energie, bis 400 mB/Tick). Kondenswasser kommt unten heraus.",
    "tooltip.techcore.reactor_terminal": "Öffnet die Reaktorsteuerung des nächsten Reaktors (16 Blöcke).",
    "message.techcore.oil_pump.info": "Vorkommen: %1$s von %2$s Eimern · Förderung %3$s mB/s · Tank %4$s mB · Energie %5$s",
    "message.techcore.oil_scanner.no_power": "Zu wenig Energie (eine Messung braucht %1$s).",
    "message.techcore.oil_scanner.here": "Öl in diesem Chunk: %1$s Eimer",
    "message.techcore.oil_scanner.best": "Größtes Vorkommen: %1$s Eimer, %2$s Blöcke Richtung %3$s (bei X %4$s, Z %5$s)",
    "message.techcore.oil_scanner.count": "%1$s von %2$s Chunks in der Nähe haben Öl.",
    "message.techcore.oil_storage.info": "Speicher: %1$s",
    "message.techcore.gas_pump.info": "Zapfsäule: %1$s · insgesamt %2$s Eimer getankt",
    "message.techcore.refinery.info": "Raffinerie: %1$s · Öl %2$s · Benzin %3$s · Diesel %4$s · Schmieröl %5$s mB",
    "message.techcore.terminal.header": "=== %1$s Anlagen im Umkreis von %2$s Blöcken ===",
    "message.techcore.canister.info": "Kanister: %1$s %2$s/%3$s mB",
    "message.techcore.sports_car.hud": "%1$s km/h · Benzin %2$s %%",
    "message.techcore.sports_car.info": "Benzin: %1$s von %2$s mB",
    "message.techcore.sports_car.refueled": "Getankt: %1$s mB (jetzt %2$s/%3$s)",
    "message.techcore.reactor.scram": "NOTABSCHALTUNG! %1$s Reaktor(en) abgeschaltet.",
    "message.techcore.reactor.warn": "⚠ Reaktor-Temperatur %1$s °C!",
    "message.techcore.reactor.meltdown": "☢ STÖRFALL IM REAKTOR! Die Anlage ist zerstört und muss neu aufgebaut werden.",
    "message.techcore.reactor.report": "Reaktor: %1$s · %2$s °C · Stäbe %3$s %% · Dampf %4$s mB/s · Wasser %5$s mB",
    "message.techcore.reactor_port.unlinked": "Nicht mit einem Reaktor verbunden (Aufbau prüfen).",
    "message.techcore.reactor_port.inlet": "Kühlwasser im Reaktor: %1$s",
    "message.techcore.reactor_port.outlet": "Dampf im Reaktor: %1$s",
    "message.techcore.reactor_turbine.info": "Turbine: %1$s Energie/s · Dampf %2$s mB · Speicher %3$s",
    "message.techcore.reactor_terminal.none": "Kein Reaktor-Kontrollblock im Umkreis von 16 Blöcken.",
    "gui.techcore.refinery.status.0": "Bereit", "gui.techcore.refinery.status.1": "Läuft",
    "gui.techcore.refinery.status.2": "Kein Rohöl", "gui.techcore.refinery.status.3": "Kein Strom",
    "gui.techcore.refinery.status.4": "Ausgang voll", "gui.techcore.refinery.status.5": "Redstone: angehalten",
    "gui.techcore.refinery.energy": "Energie %1$s · %2$s/s",
    "gui.techcore.refinery.progress": "Durchgang",
    "gui.techcore.refinery.outputs": "Kunststoff · Teer",
    "gui.techcore.refinery.mode.0": "Ziel: Alles", "gui.techcore.refinery.mode.1": "Ziel: Benzin",
    "gui.techcore.refinery.mode.2": "Ziel: Diesel", "gui.techcore.refinery.mode.3": "Ziel: Schmieröl",
    "gui.techcore.refinery.produced": "Erzeugt: %1$s Eimer",
    "gui.techcore.gas_pump.fill": "Tanken", "gui.techcore.gas_pump.stop": "Abbrechen",
    "gui.techcore.gas_pump.canister": "Kanister", "gui.techcore.gas_pump.filling": "Tankt … %1$s mB",
    "gui.techcore.gas_pump.ready": "Bereit (zuletzt %1$s mB)", "gui.techcore.gas_pump.stock": "Vorrat %1$s / %2$s mB",
    "gui.techcore.gas_pump.no_car": "Kein Sportwagen in der Nähe (4 Blöcke)",
    "gui.techcore.gas_pump.no_loco": "Keine Diesellok in der Nähe (4 Blöcke)",
    "gui.techcore.gas_pump.vehicle": "Fahrzeug: %1$s / %2$s mB", "gui.techcore.gas_pump.total": "Insgesamt: %1$s Eimer",
    "gui.techcore.reactor.status.0": "Aus", "gui.techcore.reactor.status.1": "In Betrieb",
    "gui.techcore.reactor.status.2": "Aufbau fehlerhaft", "gui.techcore.reactor.status.3": "Kein Brennstoff",
    "gui.techcore.reactor.status.4": "Notabschaltung", "gui.techcore.reactor.status.5": "Zerstört – neu aufbauen",
    "gui.techcore.reactor.start": "Start", "gui.techcore.reactor.stop": "Stopp", "gui.techcore.reactor.scram": "NOT-AUS",
    "gui.techcore.reactor.auto_on": "Auto-Aus: an", "gui.techcore.reactor.auto_off": "Auto-Aus: aus",
    "gui.techcore.reactor.rods_out": "-10", "gui.techcore.reactor.rods_in": "+10", "gui.techcore.reactor.check": "Prüfen",
    "gui.techcore.reactor.temp": "Temperatur %1$s °C",
    "gui.techcore.reactor.rods": "Steuerstäbe %1$s %% eingefahren",
    "gui.techcore.reactor.water": "Wasser %1$s mB",
    "gui.techcore.reactor.steam": "Dampf %1$s mB · %2$s mB/s",
    "gui.techcore.reactor.heat": "Wärme: %1$s erzeugt · %2$s abgeführt je Tick",
    "gui.techcore.reactor.parts": "Aufbau OK: %1$s Kerne, %2$s Stäbe, %3$s Rohre, %4$s Tauscher",
    "gui.techcore.reactor.fuel": "Brennstoff: %1$s",
    "gui.techcore.reactor.error.1": "Hülle offen oder Reaktor zu groß (innen max. 5x5x5) bei %1$s %2$s %3$s",
    "gui.techcore.reactor.error.2": "Lücke in der Hülle bei %1$s %2$s %3$s",
    "gui.techcore.reactor.error.3": "Falscher Block im Inneren bei %1$s %2$s %3$s",
    "gui.techcore.reactor.error.4": "Kein Reaktor-Kern im Inneren",
    "gui.techcore.reactor.error.5": "Kein Kühlwasser-Einlass in der Wand",
    "gui.techcore.reactor.error.6": "Kein Dampf-Auslass in der Wand",
    "gui.techcore.reactor.error.7": "Kein Steuerstab im Inneren",
    "gui.techcore.reactor.error.8": "Inneres ist kein Quader (bei %1$s %2$s %3$s)",
    "gui.techcore.reactor.error.9": "Kontrollblock darf nicht an einer Kante sitzen",
    "subtitles.techcore.car_engine": "Motor brummt", "subtitles.techcore.gas_pump": "Zapfsäule läuft",
    "subtitles.techcore.reactor_alarm": "Reaktor-Alarm", "subtitles.techcore.reactor_turbine": "Turbine rauscht",
}
EN = {
    "fluid.techcore.oil": "Crude Oil", "fluid.techcore.gasoline": "Gasoline", "fluid.techcore.diesel": "Diesel",
    "fluid.techcore.lubricant": "Lubricant",
    "item.techcore.plastic": "Industrial Plastic", "item.techcore.tar": "Tar", "item.techcore.canister": "Canister",
    "item.techcore.sports_car": "Sports Car", "item.techcore.reactor_crystal": "TechCore Reactor Crystal",
    "item.techcore.reactor_fuel_cell": "Reactor Fuel Cell", "entity.techcore.sports_car": "Sports Car",
    "block.techcore.oil_pump": "Oil Pump", "block.techcore.oil_derrick": "Oil Derrick",
    "block.techcore.oil_scanner": "Oil Detector", "block.techcore.oil_storage": "Oil Storage",
    "block.techcore.gas_station_tank": "Fuel Tank", "block.techcore.oil_barrel": "Oil Barrel",
    "block.techcore.refinery": "Oil Refinery", "block.techcore.gas_pump": "Gasoline Pump",
    "block.techcore.diesel_pump": "Diesel Pump", "block.techcore.oil_terminal": "Oil Transport Terminal",
    "block.techcore.station_terminal": "Gas Station Terminal", "block.techcore.station_roof": "Gas Station Roof",
    "block.techcore.station_sign": "Gas Station Sign", "block.techcore.asphalt": "Asphalt",
    "block.techcore.reactor_crystal_ore": "Reactor Crystal Ore",
    "block.techcore.reactor_casing": "Reactor Casing", "block.techcore.reactor_reinforced": "Reactor Reinforcement",
    "block.techcore.reactor_core": "Reactor Core", "block.techcore.reactor_control_rod": "Reactor Control Rod",
    "block.techcore.reactor_coolant_tube": "Reactor Coolant Tube", "block.techcore.reactor_heat_exchanger": "Heat Exchanger",
    "block.techcore.reactor_emergency_stop": "Reactor Emergency Stop", "block.techcore.reactor_debris": "Reactor Debris",
    "block.techcore.reactor_controller": "Reactor Controller",
    "block.techcore.reactor_inlet": "Coolant Inlet", "block.techcore.reactor_outlet": "Steam Outlet",
    "block.techcore.reactor_turbine": "Reactor Turbine with Generator",
    "block.techcore.reactor_terminal": "Reactor Control Terminal",
    "tooltip.techcore.plastic": "From the refinery. For canisters, sports cars and more.",
    "tooltip.techcore.tar": "From the refinery. With gravel it becomes asphalt.",
    "tooltip.techcore.canister": "10 buckets. Sneak-right-click a tank/storage/refinery: fill; right-click: pour; on a sports car or diesel loco: refuel.",
    "tooltip.techcore.sports_car": "Gasoline sports car (up to about 90 km/h, 2 seats). W/S/A/D, space = handbrake. Refuel at the gasoline pump or with a canister.",
    "tooltip.techcore.reactor_crystal": "Very rare, purely fictional crystal deep down (below Y -40). For reactor parts.",
    "tooltip.techcore.reactor_fuel_cell": "Reactor fuel (into the controller slots). Burns down slowly.",
    "tooltip.techcore.oil_pump": "Pumps crude oil from the deposit of its chunk (power: 20/tick). Hands it to pipes/tanks nearby.",
    "tooltip.techcore.oil_derrick": "Big derrick: pumps almost three times as much (power: 60/tick).",
    "tooltip.techcore.oil_scanner": "Right-click (2,000 energy): oil in this chunk and the largest deposit within 5 chunks with direction.",
    "tooltip.techcore.oil_storage": "Stores 128 buckets of one fluid. Comparator shows the level.",
    "tooltip.techcore.gas_station_tank": "Stores 32 buckets – the supply for pumps next to it.",
    "tooltip.techcore.oil_barrel": "Small storage (4 buckets), also as decoration.",
    "tooltip.techcore.refinery": "Crude oil -> gasoline (top), diesel (left), lubricant (right), plastic and tar. Pick a \"goal\" in the menu: all, or one kind only (then more of it). Power 40/tick.",
    "tooltip.techcore.gas_pump": "Refuels sports cars up to 4 blocks away; gasoline from a tank next to/below it.",
    "tooltip.techcore.diesel_pump": "Refuels diesel locos and canisters; diesel from a tank next to/below it.",
    "tooltip.techcore.oil_terminal": "Right-click: status of all oil plants within 24 blocks.",
    "tooltip.techcore.station_terminal": "Right-click: stock and sales of all pumps and tanks nearby.",
    "tooltip.techcore.station_roof": "Glowing gas station roof.",
    "tooltip.techcore.station_sign": "Glowing gas station sign.",
    "tooltip.techcore.asphalt": "Road: you (and cars) are faster on it.",
    "tooltip.techcore.reactor_crystal_ore": "Very rare, only deep in deepslate. Needs a diamond pickaxe.",
    "tooltip.techcore.reactor_casing": "Reactor shell (walls and edges).",
    "tooltip.techcore.reactor_reinforced": "Reinforced shell: resists explosions, stores more heat.",
    "tooltip.techcore.reactor_core": "Inside: makes 40 heat per tick (with fuel).",
    "tooltip.techcore.reactor_control_rod": "Inside: one rod controls one core.",
    "tooltip.techcore.reactor_coolant_tube": "Inside: removes 8 heat per tick (with water).",
    "tooltip.techcore.reactor_heat_exchanger": "Inside: removes 16 heat per tick (with water).",
    "tooltip.techcore.reactor_emergency_stop": "In the wall: right-click or redstone shuts down all reactors nearby.",
    "tooltip.techcore.reactor_debris": "Reactor debris after an incident. Hot! Mine it and rebuild the reactor.",
    "tooltip.techcore.reactor_controller": "Into a wall (screen facing out). Checks the build and controls the reactor.",
    "tooltip.techcore.reactor_inlet": "In the wall: takes coolant water from a pipe in front (no power needed).",
    "tooltip.techcore.reactor_outlet": "In the wall: gives steam to pipes or reactor turbines next to it.",
    "tooltip.techcore.reactor_turbine": "Steam -> power (1 mB = 2.5 energy, up to 400 mB/tick). Condensate comes out below.",
    "tooltip.techcore.reactor_terminal": "Opens the controls of the nearest reactor (16 blocks).",
    "message.techcore.oil_pump.info": "Deposit: %1$s of %2$s buckets · rate %3$s mB/s · tank %4$s mB · energy %5$s",
    "message.techcore.oil_scanner.no_power": "Not enough energy (a scan needs %1$s).",
    "message.techcore.oil_scanner.here": "Oil in this chunk: %1$s buckets",
    "message.techcore.oil_scanner.best": "Largest deposit: %1$s buckets, %2$s blocks %3$s (at X %4$s, Z %5$s)",
    "message.techcore.oil_scanner.count": "%1$s of %2$s chunks nearby have oil.",
    "message.techcore.oil_storage.info": "Storage: %1$s",
    "message.techcore.gas_pump.info": "Pump: %1$s · %2$s buckets dispensed in total",
    "message.techcore.refinery.info": "Refinery: %1$s · oil %2$s · gasoline %3$s · diesel %4$s · lubricant %5$s mB",
    "message.techcore.terminal.header": "=== %1$s plants within %2$s blocks ===",
    "message.techcore.canister.info": "Canister: %1$s %2$s/%3$s mB",
    "message.techcore.sports_car.hud": "%1$s km/h · fuel %2$s %%",
    "message.techcore.sports_car.info": "Gasoline: %1$s of %2$s mB",
    "message.techcore.sports_car.refueled": "Refueled: %1$s mB (now %2$s/%3$s)",
    "message.techcore.reactor.scram": "EMERGENCY SHUTDOWN! %1$s reactor(s) shut down.",
    "message.techcore.reactor.warn": "⚠ Reactor temperature %1$s °C!",
    "message.techcore.reactor.meltdown": "☢ REACTOR INCIDENT! The plant is destroyed and must be rebuilt.",
    "message.techcore.reactor.report": "Reactor: %1$s · %2$s °C · rods %3$s %% · steam %4$s mB/s · water %5$s mB",
    "message.techcore.reactor_port.unlinked": "Not linked to a reactor (check the build).",
    "message.techcore.reactor_port.inlet": "Coolant in reactor: %1$s",
    "message.techcore.reactor_port.outlet": "Steam in reactor: %1$s",
    "message.techcore.reactor_turbine.info": "Turbine: %1$s energy/s · steam %2$s mB · storage %3$s",
    "message.techcore.reactor_terminal.none": "No reactor controller within 16 blocks.",
    "gui.techcore.refinery.status.0": "Ready", "gui.techcore.refinery.status.1": "Running",
    "gui.techcore.refinery.status.2": "No crude oil", "gui.techcore.refinery.status.3": "No power",
    "gui.techcore.refinery.status.4": "Output full", "gui.techcore.refinery.status.5": "Redstone: stopped",
    "gui.techcore.refinery.energy": "Energy %1$s · %2$s/s", "gui.techcore.refinery.progress": "Cycle",
    "gui.techcore.refinery.outputs": "Plastic · Tar",
    "gui.techcore.refinery.mode.0": "Goal: all", "gui.techcore.refinery.mode.1": "Goal: gasoline",
    "gui.techcore.refinery.mode.2": "Goal: diesel", "gui.techcore.refinery.mode.3": "Goal: lubricant", "gui.techcore.refinery.produced": "Produced: %1$s buckets",
    "gui.techcore.gas_pump.fill": "Refuel", "gui.techcore.gas_pump.stop": "Cancel",
    "gui.techcore.gas_pump.canister": "Canister", "gui.techcore.gas_pump.filling": "Filling … %1$s mB",
    "gui.techcore.gas_pump.ready": "Ready (last %1$s mB)", "gui.techcore.gas_pump.stock": "Stock %1$s / %2$s mB",
    "gui.techcore.gas_pump.no_car": "No sports car nearby (4 blocks)",
    "gui.techcore.gas_pump.no_loco": "No diesel loco nearby (4 blocks)",
    "gui.techcore.gas_pump.vehicle": "Vehicle: %1$s / %2$s mB", "gui.techcore.gas_pump.total": "Total: %1$s buckets",
    "gui.techcore.reactor.status.0": "Off", "gui.techcore.reactor.status.1": "Running",
    "gui.techcore.reactor.status.2": "Build invalid", "gui.techcore.reactor.status.3": "No fuel",
    "gui.techcore.reactor.status.4": "Emergency shutdown", "gui.techcore.reactor.status.5": "Destroyed – rebuild",
    "gui.techcore.reactor.start": "Start", "gui.techcore.reactor.stop": "Stop", "gui.techcore.reactor.scram": "SCRAM",
    "gui.techcore.reactor.auto_on": "Auto-off: on", "gui.techcore.reactor.auto_off": "Auto-off: off",
    "gui.techcore.reactor.rods_out": "-10", "gui.techcore.reactor.rods_in": "+10", "gui.techcore.reactor.check": "Check",
    "gui.techcore.reactor.temp": "Temperature %1$s °C", "gui.techcore.reactor.rods": "Control rods %1$s %% inserted",
    "gui.techcore.reactor.water": "Water %1$s mB", "gui.techcore.reactor.steam": "Steam %1$s mB · %2$s mB/s",
    "gui.techcore.reactor.heat": "Heat: %1$s made · %2$s removed per tick",
    "gui.techcore.reactor.parts": "Build OK: %1$s cores, %2$s rods, %3$s tubes, %4$s exchangers",
    "gui.techcore.reactor.fuel": "Fuel: %1$s",
    "gui.techcore.reactor.error.1": "Shell open or reactor too big (inside max 5x5x5) at %1$s %2$s %3$s",
    "gui.techcore.reactor.error.2": "Hole in the shell at %1$s %2$s %3$s",
    "gui.techcore.reactor.error.3": "Wrong block inside at %1$s %2$s %3$s",
    "gui.techcore.reactor.error.4": "No reactor core inside", "gui.techcore.reactor.error.5": "No coolant inlet in the wall",
    "gui.techcore.reactor.error.6": "No steam outlet in the wall", "gui.techcore.reactor.error.7": "No control rod inside",
    "gui.techcore.reactor.error.8": "Inside is not a box (at %1$s %2$s %3$s)",
    "gui.techcore.reactor.error.9": "The controller must not sit on an edge",
    "subtitles.techcore.car_engine": "Engine hums", "subtitles.techcore.gas_pump": "Fuel pump runs",
    "subtitles.techcore.reactor_alarm": "Reactor alarm", "subtitles.techcore.reactor_turbine": "Turbine whooshes",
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
