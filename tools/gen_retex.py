#!/usr/bin/env python3
"""Überarbeitete Texturen für die Blöcke und Items aus 0.13/0.14 (ab 0.14.1).

Aufruf vom Projektordner aus:  python3 -I tools/gen_retex.py
(gen_factory.py und gen_logistics.py rufen das automatisch mit auf.)
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pix as P  # noqa: E402
from PIL import ImageDraw, ImageFont  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = ROOT + "/src/main/resources/assets/techcore/textures/block/"
ITEX = ROOT + "/src/main/resources/assets/techcore/textures/item/"

STEEL = (150, 158, 170)
STEEL_D = (104, 112, 124)
BRONZE = (205, 127, 50)
BRASS = (200, 164, 74)
COPPER = (196, 112, 64)
CARD = (196, 150, 92)
TAPE = (150, 104, 56)
GREEN_PCB = (36, 124, 64)
GOLD = (226, 186, 70)
WATER = (64, 132, 218)
LIT = (255, 64, 44)
OFF = (96, 30, 26)
LED_G = (70, 230, 100)


def bsave(im, name):
    os.makedirs(TEX, exist_ok=True)
    im.save(TEX + name + ".png")


def ipath(name):
    os.makedirs(ITEX, exist_ok=True)
    return ITEX + name + ".png"


def poly(pts):
    return lambda d, s: d.polygon(pts, fill=255)


def ell(box):
    return lambda d, s: d.ellipse(box, fill=255)


def M16(fn):
    return P.mask(16, fn)


def M32(fn):
    return P.mask(32, fn)


def gear_pts(cx, cy, r_out, r_in, teeth, rot=0.0):
    pts = []
    for i in range(teeth * 4):
        a = rot + i * math.pi * 2 / (teeth * 4)
        r = r_out if (i % 4) in (1, 2) else r_in
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


# ====================================================================== Items (16x16)
def items():
    # Mischpulver: Häufchen mit Körnern
    for name, base, fleck in (("steel_blend", (128, 132, 140), (70, 72, 80)),
                              ("bronze_blend", (196, 128, 62), (120, 70, 40))):
        pile = M16(poly([(4, 56), (10, 40), (22, 28), (32, 22), (42, 28), (54, 40), (60, 56)]))
        im = P.item(ipath(name), [(pile, base, {"grad": 0.3})])
        for (x, y, c) in ((5, 10, fleck), (9, 9, fleck), (7, 12, P.light(base, 0.4)), (10, 12, fleck),
                          (6, 8, P.light(base, 0.35)), (11, 11, P.light(base, 0.3)), (8, 7, fleck),
                          (4, 12, fleck), (12, 13, P.light(base, 0.2))):
            P.put(im, x, y, c)
        im.save(ipath(name))

    # Barren: drei Flächen wie Vanilla
    for name, base in (("steel_ingot", (150, 158, 172)), ("bronze_ingot", BRONZE)):
        whole = M16(poly([(4, 40), (18, 24), (60, 24), (60, 34), (46, 50), (4, 50)]))
        top = M16(poly([(8, 40), (20, 28), (56, 28), (44, 40)]))
        side = M16(poly([(48, 42), (58, 30), (58, 34), (48, 46)]))
        P.item(ipath(name), [(whole, P.mul(base, 0.9), {"grad": 0.0}),
                             (top, P.light(base, 0.18), {"outline": None, "hi": 0.35, "lo": 0.85}),
                             (side, P.mul(base, 0.62), {"outline": None, "hi": 0.0, "lo": 0.9})])

    # Stahlblech: flache Platte mit Glanzstreifen
    plate = M16(poly([(2, 44), (22, 18), (62, 18), (42, 44)]))
    edge = M16(poly([(2, 44), (42, 44), (62, 18), (62, 24), (42, 50), (2, 50)]))
    im = P.item(ipath("steel_sheet"), [(edge | plate, (112, 120, 132), {"grad": 0.0}),
                                       (plate, (176, 184, 196), {"outline": None, "hi": 0.3})])
    for i in range(5):
        P.put(im, 5 + i, 9 - i // 2 + 0, P.light((176, 184, 196), 0.6))
    im.save(ipath("steel_sheet"))

    # Bronzezahnrad
    g = M16(poly(gear_pts(32, 32, 30, 22, 8, 0.2)))
    hole = M16(ell((24, 24, 40, 40)))
    im = P.item(ipath("bronze_gear"), [(g - hole, BRONZE, {"grad": 0.25})])
    for (x, y) in hole:
        im.putpixel((x, y), (0, 0, 0, 0))
    im.save(ipath("bronze_gear"))

    # Maschinenteil: Stahlwinkel mit Zahnrad und Schrauben
    bracket = M16(poly([(6, 30), (58, 30), (58, 56), (6, 56)]))
    g = M16(poly(gear_pts(30, 26, 22, 15, 7, 0.1)))
    hub = M16(ell((24, 20, 36, 32)))
    im = P.item(ipath("machine_part"), [(bracket, STEEL_D, {}), (g, BRONZE, {"grad": 0.2}),
                                        (hub, (70, 72, 78), {"outline": None})])
    for (x, y) in ((3, 12), (13, 12)):
        P.put(im, x, y, (50, 52, 58))
        P.put(im, x, y - 1, P.light(STEEL_D, 0.4))
    im.save(ipath("machine_part"))

    # Steuerplatine: grüne Platine, Chip, Leiterbahnen, Goldkontakte
    board = M16(poly([(4, 10), (60, 10), (60, 54), (4, 54)]))
    chip = M16(poly([(26, 20), (46, 20), (46, 40), (26, 40)]))
    im = P.item(ipath("control_board"), [(board, GREEN_PCB, {"grad": 0.1}), (chip, (44, 46, 54), {})])
    for x in range(2, 14, 2):
        P.put(im, x, 13, GOLD)
    for (x0, y) in ((2, 4), (2, 7), (2, 10)):
        for x in range(x0, 6):
            P.put(im, x, y, (110, 200, 120))
    P.put(im, 12, 4, (240, 70, 60))
    P.put(im, 13, 4, (255, 140, 120))
    for y in range(5, 10):
        P.put(im, 6, y, P.mul((44, 46, 54), 0.6))
        P.put(im, 11, y, GOLD if y % 2 else (44, 46, 54))
    im.save(ipath("control_board"))

    # Paket: Karton mit Klebeband
    top = M16(poly([(8, 22), (32, 10), (56, 22), (32, 34)]))
    left = M16(poly([(8, 22), (32, 34), (32, 60), (8, 48)]))
    right = M16(poly([(56, 22), (32, 34), (32, 60), (56, 48)]))
    im = P.item(ipath("package"), [(top | left | right, CARD, {"grad": 0.0}),
                                   (top, P.light(CARD, 0.2), {"outline": None}),
                                   (right, P.mul(CARD, 0.72), {"outline": None, "hi": 0.05})])
    for (x, y) in ((4, 4), (5, 5), (6, 5), (7, 6), (8, 7), (9, 7), (10, 8)):
        P.put(im, x - 1, y - 1, TAPE)
    for y in range(8, 14):
        P.put(im, 10, y, TAPE)
    im.save(ipath("package"))

    # Upgrades: Modulkarte mit farbigem Feld, Symbol und Goldkontakten
    def upgrade(name, color, symbol):
        card = M16(poly([(6, 4), (58, 4), (58, 50), (6, 50)]))
        field = M16(poly([(14, 10), (50, 10), (50, 44), (14, 44)]))
        im = P.item(ipath(name), [(card, (62, 68, 80), {}), (field, color, {"outline": 0.5, "grad": 0.25})])
        for x in range(3, 14, 2):
            P.put(im, x, 13, GOLD)
            P.put(im, x, 14, P.mul(GOLD, 0.6))
        sm = M16(symbol)
        P.shade(im, sm, (246, 246, 246), outline=None, hi=0.0, lo=0.85, noise=0,
                shadow=(1, 1, P.mul(color, 0.45)))
        im.save(ipath(name))

    upgrade("production_upgrade", (54, 168, 84), lambda d, s: (d.rectangle((28, 16, 36, 38), fill=255),
                                                              d.rectangle((21, 23, 43, 31), fill=255)))
    upgrade("automation_upgrade", (138, 78, 204),
            poly([(18, 22), (32, 22), (32, 15), (46, 27), (32, 39), (32, 32), (18, 32)]))
    upgrade("control_upgrade", (206, 50, 48), lambda d, s: (d.ellipse((19, 16, 45, 42), outline=255, width=6),
                                                           d.rectangle((29, 12, 35, 28), fill=0),
                                                           d.rectangle((30, 12, 34, 28), fill=255)))

    # Verbindungswerkzeug: Griff, Stahlschaft, blauer Kristall
    shaft = M16(lambda d, s: d.line((14, 50, 44, 20), fill=255, width=7))
    grip = M16(lambda d, s: d.line((6, 58, 18, 46), fill=255, width=10))
    crystal = M16(poly([(44, 6), (58, 12), (56, 24), (42, 26), (38, 14)]))
    im = P.item(ipath("link_tool"), [(shaft, STEEL, {}), (grip, (190, 60, 44), {}),
                                     (crystal, (60, 140, 236), {"hi": 0.5, "grad": 0.3})])
    P.put(im, 11, 3, (230, 245, 255))
    im.save(ipath("link_tool"))


# ====================================================================== Maschinenfronten (32x32)
def mixer():
    im = P.casing(seed=11)
    P.inset(im, 5, 5, 27, 24)
    liquid = P.rect(6, 14, 27, 24)
    P.shade(im, liquid, WATER, outline=None, hi=0.25, lo=0.85, grad=0.3)
    for t in range(30):  # Strudel
        a = t * 0.42
        r = 1 + t * 0.26
        x, y = int(16 + r * math.cos(a)), int(18 + r * 0.45 * math.sin(a))
        if (x, y) in liquid:
            P.put(im, x, y, P.light(WATER, 0.45))
    shaft = P.rect(15, 5, 17, 18)
    P.shade(im, shaft, STEEL, outline=0.3)
    blade = M32(poly([(36, 64), (64, 56), (92, 64), (64, 72)]))
    P.shade(im, blade, STEEL, outline=0.3, grad=0.3)
    P.hazard(im)
    bsave(im, "mixer_front")


def assembler():
    im = P.casing(seed=12)
    P.inset(im, 5, 5, 27, 24)
    P.shade(im, P.rect(6, 21, 27, 24), (60, 64, 72), outline=None)  # Arbeitstisch
    work = P.rect(15, 18, 22, 21)
    P.shade(im, work, BRONZE, outline=0.35)
    base = P.rect(7, 17, 11, 21)
    P.shade(im, base, (70, 74, 82), outline=0.4)
    arm1 = M32(lambda d, s: d.line((36, 70, 44, 32), fill=255, width=11))
    arm2 = M32(lambda d, s: d.line((44, 32, 80, 40), fill=255, width=9))
    P.shade(im, arm1 | arm2, BRASS, outline=0.35)
    P.shade(im, M32(ell((34, 24, 54, 42))), (60, 62, 68), outline=0.4)
    claw = P.rect(19, 11, 21, 16) | P.rect(17, 15, 23, 17)
    P.shade(im, claw, STEEL, outline=0.3)
    P.glow(im, 24.5, 8.5, LED_G, r=1.2)
    P.hazard(im)
    bsave(im, "assembler_front")


def packager():
    im = P.casing(seed=13)
    P.inset(im, 5, 5, 27, 24)
    top = M32(poly([(32, 36), (64, 24), (96, 36), (64, 48)]))
    left = M32(poly([(32, 36), (64, 48), (64, 86), (32, 74)]))
    right = M32(poly([(96, 36), (64, 48), (64, 86), (96, 74)]))
    P.shade(im, top | left | right, CARD, outline=0.35, grad=0.0)
    P.shade(im, top, P.light(CARD, 0.22), outline=None)
    P.shade(im, right, P.mul(CARD, 0.72), outline=None, hi=0.05)
    for y in range(12, 22):
        P.put(im, 16, y, TAPE)
    for i in range(8):
        P.put(im, 9 + i, 9 + i // 2, TAPE)
    P.hazard(im)
    bsave(im, "packager_front")


def deployer():
    im = P.casing(seed=14)
    P.inset(im, 5, 5, 27, 26)
    head = P.rect(9, 6, 23, 10)
    P.shade(im, head, BRASS, outline=0.35)
    rod = P.rect(14, 10, 18, 18)
    P.shade(im, rod, STEEL, outline=0.3)
    hand = M32(poly([(44, 70), (84, 70), (84, 82), (76, 82), (76, 98), (70, 98), (70, 82), (58, 82),
                     (58, 98), (52, 98), (52, 82), (44, 82)]))
    P.shade(im, hand, (90, 96, 108), outline=0.35)
    P.glow(im, 24.5, 8, (240, 180, 40), r=1.2)
    bsave(im, "deployer_front")


def condenser():
    im = P.casing(seed=15)
    P.inset(im, 5, 5, 27, 27)
    for i in range(5):
        pipe = P.rect(6, 7 + i * 4, 27, 9 + i * 4)
        P.shade(im, pipe, COPPER, outline=None, hi=0.35, lo=0.6, grad=0.0)
    for (x, y) in ((9, 10), (19, 14), (13, 18), (23, 22), (7, 22), (24, 10)):
        P.put(im, x, y, P.light(WATER, 0.3))
        P.put(im, x, y + 1, WATER)
    bsave(im, "condenser_front")


def flow_meter():
    im = P.casing(seed=16)
    rim = M32(ell((20, 12, 108, 100)))
    face = M32(ell((28, 20, 100, 92)))
    P.shade(im, rim, BRASS, outline=0.35)
    P.shade(im, face, (236, 230, 212), outline=None, hi=0.0, lo=0.85, grad=0.1)
    for k in range(7):
        a = math.pi * (0.8 + k * 1.4 / 6)
        P.put(im, int(16 + 7.2 * math.cos(a)), int(14 + 7.2 * math.sin(a)), (60, 60, 64))
    needle = M32(lambda d, s: d.line((64, 56, 88, 34), fill=255, width=5))
    P.shade(im, needle, (210, 40, 30), outline=None, hi=0.2, noise=0)
    P.put(im, 16, 14, (40, 40, 44))
    pipe = P.rect(3, 25, 29, 29)
    P.shade(im, pipe, WATER, outline=0.4, hi=0.4)
    bsave(im, "flow_meter_front")


SEG = {"0": "abcdef", "1": "bc", "2": "abged", "3": "abgcd", "4": "fgbc", "5": "afgcd", "6": "afgedc",
       "7": "abc", "8": "abcdefg", "9": "abcdfg"}


def seven(im, x, y, ch, on, off):
    segs = {"a": [(1, 0), (2, 0)], "b": [(3, 1), (3, 2)], "c": [(3, 4), (3, 5)], "d": [(1, 6), (2, 6)],
            "e": [(0, 4), (0, 5)], "f": [(0, 1), (0, 2)], "g": [(1, 3), (2, 3)]}
    for k, pts in segs.items():
        c = on if k in SEG[ch] else off
        for (dx, dy) in pts:
            P.put(im, x + dx, y + dy, c)


def item_counter():
    im = P.casing(seed=17)
    P.inset(im, 5, 6, 27, 17, (14, 30, 18))
    for i, ch in enumerate("0428"):
        seven(im, 7 + i * 5, 8, ch, LED_G, (26, 52, 32))
    arrow = M32(poly([(24, 84), (76, 84), (76, 76), (100, 92), (76, 108), (76, 100), (24, 100)]))
    P.shade(im, arrow, (236, 184, 40), outline=0.35)
    bsave(im, "item_counter_front")


def motion_sensor(on):
    im = P.casing(seed=18)
    ring = M32(ell((24, 24, 104, 104)))
    lens = M32(ell((36, 36, 92, 92)))
    P.shade(im, ring, (52, 56, 64), outline=0.4)
    P.shade(im, lens, LIT if on else (110, 34, 30), outline=None, hi=0.2, lo=0.6, grad=0.35)
    for k in range(6):  # Fresnel-Raster
        a = k * math.pi / 3
        P.put(im, int(16 + 4 * math.cos(a)), int(16 + 4 * math.sin(a)), P.mul(LIT if on else (110, 34, 30), 0.75))
    P.put(im, 13, 12, (255, 230, 220) if on else (190, 120, 110))
    P.put(im, 12, 13, (255, 200, 190) if on else (160, 90, 84))
    if on:
        P.glow(im, 16, 16, LIT, r=0.1)
    bsave(im, "motion_sensor_top" + ("_on" if on else ""))


def track_detector(on):
    im = P.casing(seed=19)
    board = P.rect(10, 4, 22, 28)
    P.shade(im, board, (30, 32, 38), outline=0.5)
    for (cy, col, lit) in ((10, LIT, on), (21, LED_G, not on)):
        hood = P.rect(11, cy - 4, 21, cy - 2)
        P.shade(im, hood, (60, 64, 72), outline=None)
        P.glow(im, 16, cy + 0.5, col if lit else P.mul(col, 0.3), r=3.0 if lit else 2.8)
    bsave(im, "track_detector_front" + ("_on" if on else ""))


def cart_loader(on):
    im = P.casing(seed=20)
    funnel = M32(poly([(28, 6), (100, 6), (80, 52), (48, 52)]))
    spout = P.rect(12, 13, 20, 22)
    P.shade(im, funnel, (60, 64, 74), outline=0.4, grad=0.2)
    P.inset(im, 11, 3, 21, 6)
    P.shade(im, spout, STEEL_D, outline=0.4)
    P.glow(im, 25.5, 25.5, LED_G if on else (34, 70, 44), r=1.6)
    P.hazard(im, 25, 28, 4, 22)
    bsave(im, "cart_loader_side" + ("_on" if on else ""))


def bearing_top():
    im = P.casing(seed=21)
    ring = M32(ell((8, 8, 120, 120)))
    inner = M32(ell((40, 40, 88, 88)))
    P.shade(im, ring - inner, BRASS, outline=0.35, grad=0.3)
    P.inset(im, 13, 13, 19, 19, (30, 32, 36))
    P.shade(im, P.rect(14, 14, 18, 18), STEEL_D, outline=None)
    for k in range(8):
        a = k * math.pi / 4
        x, y = int(16 + 10 * math.cos(a)), int(16 + 10 * math.sin(a))
        P.put(im, x, y, (60, 50, 30))
        P.put(im, x - 1, y - 1, P.light(BRASS, 0.5))
    bsave(im, "bearing_top")


def ring_gearshift(on):
    im = P.casing((84, 90, 100), seed=22)
    band = P.rect(1, 12, 31, 20)
    P.shade(im, band, LIT if on else (60, 64, 72), outline=0.4, grad=0.4)
    for x in range(3, 30, 4):
        P.put(im, x, 15, P.light(LIT, 0.5) if on else (80, 84, 92))
    bsave(im, "ring_gearshift" + ("_on" if on else ""))


def logic(mode, label, on):
    stone = (168, 168, 164)
    im = P.casing(stone, seed=23)
    P.inset(im, 6, 7, 26, 18, (24, 16, 16))
    d = ImageDraw.Draw(im)
    font = ImageFont.load_default()
    w = d.textlength(label, font=font)
    col = LIT if on else (90, 40, 36)
    d.text((int((32 - w) / 2) + 1, 7), label, fill=P.mul(col, 0.45), font=font)
    d.text((int((32 - w) / 2), 6), label, fill=col, font=font)
    arrow = M32(poly([(52, 84), (76, 84), (64, 104)]))
    P.shade(im, arrow, (70, 70, 72), outline=None)
    for (x, y) in ((2, 13), (28, 13)):  # Eingänge
        P.shade(im, P.rect(x, y, x + 2, y + 3), OFF, outline=0.5)
    P.glow(im, 16, 25.5 if False else 22.5, LIT if on else OFF, r=1.2)
    bsave(im, "logic_%s%s" % (mode, "_on" if on else ""))


def factory_blocks():
    mixer()
    assembler()
    packager()
    deployer()
    condenser()
    flow_meter()
    item_counter()
    bearing_top()
    for on in (False, True):
        motion_sensor(on)
        track_detector(on)
        cart_loader(on)
        ring_gearshift(on)
        for mode, label in (("and", "AND"), ("or", "OR"), ("xor", "XOR"), ("not", "NOT"), ("nand", "NAND"),
                            ("latch", "MEM")):
            logic(mode, label, on)


# ====================================================================== Logistik (0.13)
def logistics_blocks():
    im = P.casing(seed=31)
    P.inset(im, 4, 4, 28, 28, (16, 18, 22))
    for i in range(5, 28, 4):
        for j in range(4, 28):
            P.put(im, i, j, (88, 94, 106))
            P.put(im, j, i, (88, 94, 106))
            P.put(im, i + 1, j, (40, 44, 50))
    hub = M32(ell((50, 50, 78, 78)))
    P.shade(im, hub, BRASS, outline=0.35)
    bsave(im, "collector_top")

    im = P.casing(seed=32)
    for y in (8, 13, 18):
        P.inset(im, 6, y, 26, y + 2, (18, 20, 24))
    P.glow(im, 25.5, 24.5, LED_G, r=1.5)
    bsave(im, "collector_side")

    im = P.casing((140, 148, 160), seed=33)
    for y in range(4, 28, 6):
        for x in range(3, 29):
            P.put(im, x, y, P.light((140, 148, 160), 0.25))
            P.put(im, x, y + 1, P.mul((140, 148, 160), 0.78))
    bsave(im, "chute")

    for on in (False, True):
        im = P.casing((120, 122, 128), seed=34)
        rim = M32(ell((16, 16, 112, 112)))
        face = M32(ell((24, 24, 104, 104)))
        P.shade(im, rim, (60, 62, 68), outline=0.4)
        P.shade(im, face, (236, 230, 212), outline=None, hi=0.0, lo=0.85, grad=0.1)
        for k in range(12):
            a = k * math.pi / 6
            P.put(im, int(16 + 8.2 * math.cos(a)), int(16 + 8.2 * math.sin(a)), (70, 70, 74))
        hand = P.rect(15, 9, 17, 17) | P.rect(16, 15, 23, 17)
        P.shade(im, hand, (44, 44, 48), outline=None, noise=0)
        for (x, y) in ((4, 4), (27, 4), (4, 27), (27, 27)):
            P.glow(im, x + 0.5, y + 0.5, LIT if on else OFF, r=1.1)
        bsave(im, "redstone_timer_top" + ("_on" if on else ""))

    for on in (False, True):
        im = P.casing(seed=35)
        P.inset(im, 8, 4, 24, 24)
        for i in range(5):
            c = (LED_G if i < 2 else (236, 184, 40) if i < 4 else LIT)
            seg = P.rect(10, 20 - i * 4, 22, 22 - i * 4)
            P.shade(im, seg, c if (on or i < 2) else P.mul(c, 0.25), outline=None, hi=0.3, noise=2)
        P.glow(im, 16, 27.5, LIT if on else OFF, r=1.4)
        bsave(im, "level_switch_front" + ("_on" if on else ""))


if __name__ == "__main__":
    items()
    factory_blocks()
    logistics_blocks()
    print("Texturen neu erzeugt.")
