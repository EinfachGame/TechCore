#!/usr/bin/env python3
"""Erzeugt die Ressourcen des Industrie-Updates (0.9.0): Texturen, Modelle, Blockstates, Item-Modelle,
Beutetabellen, Rezepte, Abbau-Tag und Texte.

Aufruf vom Projektordner aus:  python3 -I tools/gen_industry.py
Wiederholbar: Sprachdateien und Tag werden erst gelesen, dann ergänzt.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import shapes as S  # noqa: E402  (Hilfen und Materialien des Modell-Generators)
from PIL import Image, ImageDraw  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = ROOT + "/src/main/resources/"
A = RES + "assets/techcore/"
D = RES + "data/techcore/"
MC = RES + "data/minecraft/"
TEX = A + "textures/block/"
ITEX = A + "textures/item/"
N = 32


def wj(path, obj, indent=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=indent)
        f.write("\n")


def rj(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


# ====================================================================== Texturen
cl, mul, mix, hsh = S.cl, S.mul, S.mix, S.hsh

STEEL = (150, 157, 168)
DARK = (58, 64, 74)
DARKER = (36, 40, 47)
COPPER = (190, 116, 62)
BRASS = (196, 162, 76)
YELLOW = (238, 186, 36)
BLACK = (28, 28, 30)
GREEN = (80, 200, 90)
RED = (220, 60, 50)
BLUE = (60, 130, 220)


def rgb(c=STEEL):
    return Image.new("RGB", (N, N), c)


def rgba(c=(0, 0, 0, 0)):
    return Image.new("RGBA", (N, N), c)


def fill(im, x0, y0, x1, y1, c):
    px = im.load()
    for y in range(max(0, y0), min(N, y1)):
        for x in range(max(0, x0), min(N, x1)):
            px[x, y] = c if im.mode == "RGB" else (tuple(c) + (255,) if len(c) == 3 else c)


def frame(im, c, w=1):
    fill(im, 0, 0, N, w, c)
    fill(im, 0, N - w, N, N, c)
    fill(im, 0, 0, w, N, c)
    fill(im, N - w, 0, N, N, c)


def panel(base=STEEL, seed=3, border=DARKER):
    im = rgb(base)
    S.grain(im, 9, seed, streak=8)
    frame(im, border)
    S.bevel(im, 1, 1, N - 1, N - 1)
    for (x, y) in ((2, 2), (28, 2), (2, 28), (28, 28)):
        S.rivet(im, x, y)
    return im


def save(im, name, item=False):
    os.makedirs(ITEX if item else TEX, exist_ok=True)
    im.save((ITEX if item else TEX) + name + ".png")


def circle(im, cx, cy, r, c, inner=0.0):
    px = im.load()
    for y in range(N):
        for x in range(N):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if inner <= d <= r:
                px[x, y] = c if im.mode == "RGB" else c + (255,)


def t_fluid_pipe():
    im = rgb(COPPER)
    S.grain(im, 10, 41, streak=10, vertical=True)
    px = im.load()
    for x in range(N):
        for y in range(N):
            # Rundung: Ränder dunkler, Mitte heller
            f = 0.75 + 0.45 * math.sin(math.pi * (y + 0.5) / N)
            px[x, y] = mul(px[x, y], f)
    for x in (0, 1, 30, 31):
        for y in range(N):
            px[x, y] = mul(px[x, y], 0.7)
    for x in (14, 15, 16, 17):  # Schelle
        for y in range(N):
            px[x, y] = mul(BRASS, 0.8 + 0.4 * math.sin(math.pi * (y + 0.5) / N))
    save(im, "fluid_pipe")


def t_tank_glass():
    im = rgba()
    px = im.load()
    for y in range(N):
        for x in range(N):
            if x < 2 or y < 2 or x >= N - 2 or y >= N - 2:
                px[x, y] = (70, 78, 90, 255)
            elif (x - y) % 13 in (0, 1) and 6 < x < 26:
                px[x, y] = (230, 240, 250, 255)
    save(im, "tank_glass")


def t_fluid(name, base, swirl, seed):
    im = rgb(base)
    px = im.load()
    for y in range(N):
        for x in range(N):
            w = math.sin((x + y * 0.6) * 0.45) + math.sin((x * 0.7 - y) * 0.33)
            px[x, y] = mix(base, swirl, max(0.0, min(1.0, 0.5 + w * 0.25)))
    S.grain(im, 8, seed)
    save(im, name)


def t_machine_side():
    im = panel(STEEL, 51)
    fill(im, 4, 13, 28, 19, DARK)
    for x in range(5, 27, 3):
        fill(im, x, 14, x + 2, 18, DARKER)
    save(im, "machine_side")


def t_machine_top():
    im = panel(DARK, 52, BLACK)
    for i in range(0, N, 4):
        fill(im, 3, i + 1, 29, i + 2, mul(DARK, 0.7))
    save(im, "machine_top")


def t_front(name, accent, motif):
    im = panel(STEEL, 60 + len(name))
    fill(im, 4, 4, 28, 28, DARKER)
    fill(im, 5, 5, 27, 27, mul(accent, 0.45))
    d_im = Image.new("RGB", (N * 4, N * 4), mul(accent, 0.45))
    d = ImageDraw.Draw(d_im)
    motif(d, accent)
    small = d_im.resize((22, 22), Image.LANCZOS)
    im.paste(small, (5, 5))
    for x in range(4, 28, 2):  # Warnstreifen unten
        fill(im, x, 26, x + 1, 28, YELLOW if (x // 2) % 2 == 0 else BLACK)
    save(im, name)


def m_harvester(d, a):
    # Sense / Haspel: Kreis mit Zinken
    d.ellipse([16, 16, 72, 72], outline=a, width=6)
    for k in range(8):
        ang = k * math.pi / 4
        d.line([44, 44, 44 + 34 * math.cos(ang), 44 + 34 * math.sin(ang)], fill=(220, 220, 210), width=4)
    d.ellipse([36, 36, 52, 52], fill=(60, 60, 60))


def m_planter(d, a):
    # Spross aus Erde
    d.rectangle([8, 60, 80, 84], fill=(110, 76, 44))
    d.line([44, 62, 44, 24], fill=(70, 170, 60), width=6)
    d.ellipse([16, 18, 46, 38], fill=(90, 200, 80))
    d.ellipse([42, 10, 74, 32], fill=(90, 200, 80))


def m_cutter(d, a):
    # Kreissäge
    d.ellipse([10, 10, 78, 78], fill=(200, 205, 212))
    for k in range(16):
        ang = k * math.pi / 8
        x, y = 44 + 36 * math.cos(ang), 44 + 36 * math.sin(ang)
        d.polygon([(x, y), (44 + 30 * math.cos(ang + 0.25), 44 + 30 * math.sin(ang + 0.25)),
                   (44 + 30 * math.cos(ang - 0.15), 44 + 30 * math.sin(ang - 0.15))], fill=(120, 124, 130))
    d.ellipse([34, 34, 54, 54], fill=a)


def m_pump(d, a):
    d.ellipse([12, 12, 76, 76], fill=(40, 44, 52))
    for k in range(6):
        ang = k * math.pi / 3
        d.line([44, 44, 44 + 28 * math.cos(ang), 44 + 28 * math.sin(ang)], fill=a, width=8)
    d.ellipse([36, 36, 52, 52], fill=(200, 200, 200))


def m_sender(d, a):
    for r in (12, 24, 36):
        d.arc([44 - r, 60 - r, 44 + r, 60 + r], 200, 340, fill=a, width=5)
    d.ellipse([38, 54, 50, 66], fill=(240, 240, 240))


def m_receiver(d, a):
    d.polygon([(20, 20), (68, 20), (44, 60)], outline=a, width=5)
    d.line([44, 60, 44, 80], fill=a, width=5)
    for r in (8, 16):
        d.arc([44 - r, 30 - r, 44 + r, 30 + r], 20, 160, fill=(240, 240, 240), width=4)


def t_boiler_fire(name, lit):
    im = panel(DARK, 71, BLACK)
    fill(im, 6, 10, 26, 26, BLACK)
    fill(im, 7, 11, 25, 25, (24, 18, 16))
    px = im.load()
    if lit:
        for y in range(11, 25):
            for x in range(7, 25):
                h = (y - 11) / 14.0
                n = hsh(x, y, 9)
                if n < 0.25 + h * 0.75:
                    px[x, y] = mix((255, 220, 90), (230, 70, 20), 1 - h + n * 0.2)
    for x in range(7, 25, 3):  # Gitter
        fill(im, x, 11, x + 1, 25, (90, 90, 95))
    fill(im, 6, 4, 26, 7, BRASS)
    save(im, name)


def t_heater():
    im = panel(DARK, 81, BLACK)
    fill(im, 4, 4, 28, 28, (30, 24, 22))
    for y in range(6, 27, 4):
        for x in range(5, 27):
            im.load()[x, y] = mix((255, 120, 40), (180, 40, 20), hsh(x, y, 3))
            im.load()[x, y + 1] = (90, 30, 20)
    save(im, "heater_side")


def t_turbine():
    im = panel(DARK, 91, BLACK)
    for y in range(5, 28, 3):
        fill(im, 4, y, 28, y + 1, mul(STEEL, 0.9))
        fill(im, 4, y + 1, 28, y + 2, DARKER)
    save(im, "turbine_side")
    im = panel(STEEL, 92)
    circle(im, 16, 16, 13, DARKER)
    px = im.load()
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            r = math.hypot(dx, dy)
            if 3 < r < 12.5:
                ang = math.atan2(dy, dx) + r * 0.12
                if int((ang + math.pi) / (2 * math.pi) * 10) % 2 == 0:
                    px[x, y] = mul(STEEL, 0.8 + r / 40)
    circle(im, 16, 16, 3, BRASS)
    save(im, "turbine_top")


def t_crafter():
    im = panel(STEEL, 101)
    fill(im, 4, 4, 28, 28, (120, 86, 52))
    for i in range(3):
        for j in range(3):
            x, y = 5 + i * 8, 5 + j * 8
            fill(im, x, y, x + 6, y + 6, (60, 44, 28))
            fill(im, x + 1, y + 1, x + 5, y + 5, (150, 112, 70))
    save(im, "auto_crafter_top")
    im = panel(STEEL, 102)
    fill(im, 5, 6, 27, 26, DARKER)
    fill(im, 7, 8, 13, 24, (150, 112, 70))      # Vorlage
    fill(im, 15, 8, 21, 24, mul(BLUE, 0.7))     # Zutaten
    fill(im, 23, 8, 25, 24, GREEN)              # Ergebnis
    save(im, "auto_crafter_side")


def t_sprinkler():
    im = rgb(BRASS)
    S.grain(im, 10, 111)
    circle(im, 16, 16, 12, mul(BRASS, 0.7))
    for k in range(8):
        ang = k * math.pi / 4
        x, y = 16 + 8 * math.cos(ang), 16 + 8 * math.sin(ang)
        circle(im, x, y, 1.6, (30, 40, 60))
    circle(im, 16, 16, 3, (30, 40, 60))
    save(im, "sprinkler_head")


def t_antenna():
    for name, c in (("antenna_off", (120, 30, 30)), ("antenna_on", (255, 70, 60))):
        im = rgb(c)
        circle(im, 16, 16, 9, mix(c, (255, 255, 255), 0.4))
        save(im, name)


def t_deco():
    # Stahlplatte: großes Blech mit Nieten am Rand
    im = rgb(STEEL)
    S.grain(im, 8, 121, streak=12)
    frame(im, mul(STEEL, 0.7))
    S.bevel(im, 0, 0, N, N, 1.2, 0.7)
    for i in range(3, N - 2, 7):
        for (x, y) in ((i, 2), (i, 28), (2, i), (28, i)):
            S.rivet(im, x, y)
    save(im, "steel_plate")

    # Gitter (durchsichtig)
    im = rgba()
    px = im.load()
    for y in range(N):
        for x in range(N):
            if x < 2 or y < 2 or x >= N - 2 or y >= N - 2:
                px[x, y] = mul(DARK, 1.1) + (255,)
            elif x % 6 in (0, 1) or y % 6 in (0, 1):
                px[x, y] = mul(STEEL, 0.75 + 0.3 * hsh(x, y, 5)) + (255,)
    save(im, "steel_grate")

    # Maschinengehäuse
    im = panel(DARK, 131, BLACK)
    fill(im, 6, 6, 26, 26, mul(DARK, 0.8))
    S.bevel(im, 6, 6, 26, 26, 0.7, 1.3)
    for x in range(8, 25, 4):
        fill(im, x, 8, x + 2, 24, mul(DARK, 0.6))
    save(im, "machine_casing")

    # Warnstreifen
    im = rgb(YELLOW)
    px = im.load()
    for y in range(N):
        for x in range(N):
            px[x, y] = YELLOW if ((x + y) // 8) % 2 == 0 else BLACK
    S.grain(im, 12, 141)
    frame(im, DARKER)
    save(im, "hazard_stripes")

    # Industrielampe
    im = rgb(DARK)
    fill(im, 3, 3, 29, 29, (255, 236, 170))
    px = im.load()
    for y in range(3, 29):
        for x in range(3, 29):
            r = math.hypot(x - 15.5, y - 15.5) / 18
            px[x, y] = mix((255, 250, 220), (250, 200, 90), r)
    for i in range(3, 29, 6):
        fill(im, i, 3, i + 1, 29, (70, 72, 78))
        fill(im, 3, i, 29, i + 1, (70, 72, 78))
    frame(im, DARKER, 3)
    save(im, "industrial_lamp")

    # Industriefenster (durchsichtig, mit Rahmen und Sprossen)
    im = rgba()
    px = im.load()
    for y in range(N):
        for x in range(N):
            if x < 2 or y < 2 or x >= N - 2 or y >= N - 2 or x in (15, 16) or y in (15, 16):
                px[x, y] = mul(DARK, 1.0 + 0.2 * hsh(x, y, 7)) + (255,)
            elif (x + y) % 11 == 0 and x < 14 and y < 14:
                px[x, y] = (220, 235, 245, 160)
            else:
                px[x, y] = (180, 210, 230, 50)
    save(im, "industrial_glass")

    # Metallboden (Riffelblech)
    im = rgb(mul(STEEL, 0.9))
    S.grain(im, 6, 151)
    px = im.load()
    for y in range(0, N, 4):
        for x in range(0, N, 4):
            o = 2 if (y // 4) % 2 else 0
            xx = (x + o) % N
            if (x // 4 + y // 4) % 2 == 0:
                px[xx, y + 1] = mul(STEEL, 1.3)
                px[(xx + 1) % N, y + 2] = mul(STEEL, 0.6)
            else:
                px[xx, y + 2] = mul(STEEL, 1.3)
                px[(xx + 1) % N, y + 1] = mul(STEEL, 0.6)
    save(im, "metal_floor")

    # Technische Wand (Paneele mit Lüftungsschlitzen und Leuchtstreifen)
    im = panel((96, 104, 116), 161)
    fill(im, 3, 3, 29, 15, mul((96, 104, 116), 0.85))
    S.bevel(im, 3, 3, 29, 15)
    fill(im, 3, 17, 29, 29, mul((96, 104, 116), 0.85))
    S.bevel(im, 3, 17, 29, 29)
    fill(im, 6, 15, 26, 17, (90, 200, 230))
    for x in range(6, 26, 3):
        fill(im, x, 20, x + 2, 26, DARKER)
    save(im, "tech_wall")

    # Kabelkanal
    im = rgb(DARK)
    S.grain(im, 8, 171, streak=10, vertical=True)
    fill(im, 0, 0, 3, N, mul(DARK, 0.6))
    fill(im, N - 3, 0, N, N, mul(DARK, 0.6))
    for i, c in enumerate(((200, 60, 50), (60, 120, 220), (230, 190, 40), (60, 170, 80))):
        fill(im, 6 + i * 6, 0, 10 + i * 6, N, mul(c, 0.85))
        fill(im, 6 + i * 6, 0, 7 + i * 6, N, mul(c, 1.15))
    for y in (0, 16):
        fill(im, 0, y, N, y + 2, mul(STEEL, 0.8))
    save(im, "cable_duct_side")
    im = panel(DARK, 172, BLACK)
    for i, c in enumerate(((200, 60, 50), (60, 120, 220), (230, 190, 40), (60, 170, 80))):
        circle(im, 10 + (i % 2) * 12, 10 + (i // 2) * 12, 4.5, c)
        circle(im, 10 + (i % 2) * 12, 10 + (i // 2) * 12, 1.8, (184, 115, 51))
    save(im, "cable_duct_end")

    # Ventil-Handrad
    im = rgb((200, 40, 40))
    S.grain(im, 10, 181)
    save(im, "valve_wheel")

    # Industrieventilator
    im = panel(DARK, 191, BLACK)
    circle(im, 16, 16, 14, DARKER)
    px = im.load()
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if 3 < r < 13 and int(((ang + r * 0.08) + math.pi) / (2 * math.pi) * 5 * 2) % 2 == 0:
                px[x, y] = mul(STEEL, 0.75 + r / 30)
    for r in (13.5, 9):
        for k in range(120):
            a = k / 120 * 2 * math.pi
            x, y = int(16 + r * math.cos(a)), int(16 + r * math.sin(a))
            if 0 <= x < N and 0 <= y < N:
                px[x, y] = mul(STEEL, 1.1)
    circle(im, 16, 16, 3, YELLOW)
    save(im, "industrial_fan")

    # Industrietür (unten: Warnstreifen, oben: Sichtfenster)
    im = rgba()
    base = panel((86, 94, 106), 201)
    im.paste(base, (0, 0))
    px = im.load()
    for y in range(22, 30):
        for x in range(3, 29):
            px[x, y] = (YELLOW if ((x + y) // 4) % 2 == 0 else BLACK) + (255,)
    fill(im, 22, 6, 26, 14, DARKER)  # Griff
    fill(im, 23, 7, 25, 13, (200, 200, 205))
    save(im, "industrial_door_bottom")
    im = rgba()
    base = panel((86, 94, 106), 202)
    im.paste(base, (0, 0))
    px = im.load()
    for y in range(6, 22):
        for x in range(7, 25):
            px[x, y] = (170, 210, 235, 90)
    for x in range(6, 26):
        px[x, 5] = DARKER + (255,)
        px[x, 22] = DARKER + (255,)
    for y in range(5, 23):
        px[6, y] = DARKER + (255,)
        px[25, y] = DARKER + (255,)
    save(im, "industrial_door_top")


def item16(name, draw):
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    draw(d)
    im = im.resize((16, 16), Image.NEAREST)
    save(im, name, item=True)


def t_items():
    def upgrade(color, symbol):
        def draw(d):
            d.rectangle([8, 8, 55, 55], fill=(52, 58, 68), outline=(20, 22, 26), width=4)
            d.rectangle([16, 16, 47, 47], fill=color)
            for x in range(12, 56, 8):
                d.rectangle([x, 56, x + 3, 63], fill=(212, 175, 55))
            symbol(d)
        return draw

    white = (245, 245, 245)
    item16("speed_upgrade", upgrade((230, 70, 50), lambda d: (d.polygon([(28, 18), (40, 18), (32, 30), (42, 30),
                                                                              (24, 46), (30, 33), (22, 33)],
                                                                             fill=white))))
    item16("efficiency_upgrade", upgrade((60, 180, 80), lambda d: (d.ellipse([22, 22, 42, 42], outline=white,
                                                                              width=4),
                                                                    d.line([32, 18, 32, 46], fill=white, width=4))))
    item16("capacity_upgrade", upgrade((60, 120, 220), lambda d: (d.rectangle([22, 20, 42, 44], outline=white,
                                                                              width=4),
                                                                   d.rectangle([26, 30, 38, 40], fill=white))))
    item16("range_upgrade", upgrade((150, 80, 200), lambda d: (d.arc([18, 18, 46, 46], 0, 360, fill=white, width=4),
                                                               d.ellipse([28, 28, 36, 36], fill=white))))

    def scanner(d):
        d.rounded_rectangle([12, 4, 52, 60], 6, fill=(240, 180, 40), outline=(30, 30, 30), width=4)
        d.rectangle([18, 10, 46, 34], fill=(20, 40, 30))
        d.line([20, 28, 26, 20, 32, 26, 38, 14, 44, 22], fill=(80, 255, 120), width=3)
        d.ellipse([20, 40, 30, 50], fill=(220, 60, 50))
        d.ellipse([34, 40, 44, 50], fill=(60, 120, 220))
    item16("scanner", scanner)

    def remote(d):
        d.line([40, 4, 40, 16], fill=(40, 40, 40), width=4)
        d.ellipse([36, 0, 44, 8], fill=(220, 50, 50))
        d.rounded_rectangle([16, 14, 48, 60], 6, fill=(60, 64, 74), outline=(20, 20, 24), width=4)
        d.ellipse([24, 22, 40, 38], fill=(220, 60, 50))
        d.rectangle([22, 44, 28, 50], fill=(200, 200, 200))
        d.rectangle([36, 44, 42, 50], fill=(200, 200, 200))
    item16("remote_control", remote)

    def door(d):
        d.rectangle([14, 2, 50, 62], fill=(86, 94, 106), outline=(30, 34, 40), width=4)
        d.rectangle([22, 10, 42, 26], fill=(170, 210, 235))
        for x in range(18, 48, 8):
            d.rectangle([x, 48, x + 3, 58], fill=(238, 186, 36))
        d.rectangle([40, 32, 44, 40], fill=(200, 200, 205))
    item16("industrial_door", door)


def t_construct():
    t_front("builder_front", (240, 170, 40), m_builder)
    im = panel(STEEL, 211)
    fill(im, 3, 3, 29, 29, DARK)
    circle(im, 16, 16, 9, mul(STEEL, 1.1))
    circle(im, 16, 16, 4, DARKER)
    save(im, "piston_back")
    im = rgb(BRASS)
    S.grain(im, 12, 212)
    frame(im, mul(BRASS, 0.6), 2)
    for (x, y) in ((4, 4), (26, 4), (4, 26), (26, 26)):
        S.rivet(im, x, y)
    save(im, "piston_head")

    def bp(d):
        d.rectangle([4, 10, 60, 54], fill=(40, 90, 170), outline=(20, 40, 90), width=3)
        for x in range(12, 60, 10):
            d.line([x, 12, x, 52], fill=(90, 140, 220), width=1)
        for y in range(18, 54, 10):
            d.line([6, y, 58, y], fill=(90, 140, 220), width=1)
        d.rectangle([16, 22, 44, 44], outline=(240, 245, 255), width=3)
        d.line([16, 22, 30, 14, 58, 14, 44, 22], fill=(240, 245, 255), width=3)
    item16("blueprint", bp)


def m_builder(d, a):
    # Roboterarm, der einen Block setzt
    d.rectangle([50, 52, 76, 78], fill=(150, 110, 70), outline=(90, 60, 30), width=3)
    d.line([16, 76, 26, 40, 56, 30, 62, 50], fill=a, width=8)
    d.ellipse([20, 34, 32, 46], fill=(60, 60, 60))
    d.ellipse([50, 24, 62, 36], fill=(60, 60, 60))


def textures():
    t_construct()
    t_fluid_pipe()
    t_tank_glass()
    t_fluid("fluid_water", (40, 90, 200), (90, 150, 240), 1)
    t_fluid("fluid_lava", (220, 90, 20), (255, 190, 60), 2)
    t_fluid("fluid_steam", (200, 205, 210), (245, 248, 250), 3)
    t_machine_side()
    t_machine_top()
    t_front("harvester_front", (230, 180, 40), m_harvester)
    t_front("planter_front", (90, 170, 70), m_planter)
    t_front("tree_cutter_front", (150, 100, 60), m_cutter)
    t_front("pump_front", (60, 130, 220), m_pump)
    t_front("wireless_sender_front", (230, 90, 60), m_sender)
    t_front("wireless_receiver_front", (60, 160, 230), m_receiver)
    t_boiler_fire("boiler_fire", False)
    t_boiler_fire("boiler_fire_on", True)
    t_heater()
    t_turbine()
    t_crafter()
    t_sprinkler()
    t_antenna()
    t_deco()
    t_items()


# ====================================================================== Modelle
el, cyl_x, cyl_y, cyl_z = S.el, S.cyl_x, S.cyl_y, S.cyl_z
BASE = {"steel": "m_steel", "dark": "m_dark", "hazard": "m_hazard", "copper": "m_copper", "brass": "m_brass",
        "pipe": "fluid_pipe", "port": "mech_port", "grill": "m_grill"}
MOD = A + "models/block/"


def model(name, textures, elements, particle):
    return S.model(name, textures, elements, particle)


def cube(name, textures, parent="minecraft:block/cube"):
    tx = {k: (v if ":" in v else "techcore:block/" + v) for k, v in textures.items()}
    wj(MOD + name + ".json", {"parent": parent, "textures": tx})


def flanges(sides=("north", "south", "west", "east", "up", "down"), y=8):
    """Rohranschlüsse (Messingflansche) an den Seiten."""
    out = []
    for s in sides:
        if s == "north":
            f, t = (5, y - 3, 0), (11, y + 3, 1)
        elif s == "south":
            f, t = (5, y - 3, 15), (11, y + 3, 16)
        elif s == "west":
            f, t = (0, y - 3, 5), (1, y + 3, 11)
        elif s == "east":
            f, t = (15, y - 3, 5), (16, y + 3, 11)
        elif s == "up":
            f, t = (5, 15, 5), (11, 16, 11)
        else:
            f, t = (5, 0, 5), (11, 1, 11)
        out.append(el(f, t, "brass", {s: "pipe"}))
    return out


def models():
    # ---- Flüssigkeitsrohr (wie Kabel: Kern + Arm)
    t = dict(BASE)
    model("fluid_pipe_core", t, [el((5, 5, 5), (11, 11, 11), "pipe")], "fluid_pipe")
    model("fluid_pipe_side", t, [el((5.5, 5.5, 0), (10.5, 10.5, 5), "pipe"),
                                 el((4.5, 4.5, 0), (11.5, 11.5, 1), "brass")], "fluid_pipe")
    # Item-Modell: gerades Stück
    model("fluid_pipe_item", t, [el((5.5, 5.5, 0), (10.5, 10.5, 16), "pipe"),
                                 el((4.5, 4.5, 0), (11.5, 11.5, 1), "brass"),
                                 el((4.5, 4.5, 15), (11.5, 11.5, 16), "brass")], "fluid_pipe")

    # ---- Tank: Rahmen + Glas + Flüssigkeit (Füllstand 0-8, Sorte)
    for level in range(9):
        for fluid in (None, "water", "lava", "steam"):
            if level == 0 and fluid is not None:
                continue
            if level > 0 and fluid is None:
                continue
            t = dict(BASE, glass="tank_glass")
            e = []
            if level > 0:
                t["fluid"] = "fluid_" + fluid
                e.append(el((1.5, 1.5, 1.5), (14.5, 1.5 + level * 1.625, 14.5), "fluid"))
            e += [el((0, 0, 0), (16, 1.5, 16), "dark"), el((0, 14.5, 0), (16, 16, 16), "dark"),
                  el((0, 1.5, 0), (2, 14.5, 2), "steel"), el((14, 1.5, 0), (16, 14.5, 2), "steel"),
                  el((0, 1.5, 14), (2, 14.5, 16), "steel"), el((14, 1.5, 14), (16, 14.5, 16), "steel"),
                  el((0.5, 1.5, 0.5), (15.5, 14.5, 15.5), "glass", skip=("up", "down")),
                  el((5, 15.9, 5), (11, 16.4, 11), "brass")]
            name = "tank_empty" if level == 0 else "tank_%s_%d" % (fluid, level)
            model(name, t, e, "tank_glass")

    # ---- Pumpe
    t = dict(BASE, front="pump_front", side="machine_side", top="machine_top")
    e = [el((0, 0, 0), (16, 2, 16), "hazard"),
         el((2, 2, 2), (14, 12, 14), "side", {"north": "front", "up": "top"}, full=("north", "south", "east", "west", "up")),
         ] + cyl_y(12, 16, 8, 8, 4.5, "dark", ends={"up": "steel"}) + flanges(("north", "south", "west", "east"), y=7)
    model("pump", t, e, "pump_front")

    # ---- Dampfkessel (mit und ohne Feuer)
    for lit in (False, True):
        t = dict(BASE, fire="boiler_fire_on" if lit else "boiler_fire")
        e = [el((0, 0, 0), (16, 6, 16), "dark", {"north": "fire"}, full=("north",))]
        e += cyl_x(0, 16, 11, 8, 5, "copper")
        e += [el((0.5, 6, 1), (1.5, 16, 15), "brass"), el((14.5, 6, 1), (15.5, 16, 15), "brass"),
              el((10.5, 13, 10.5), (13.5, 16, 13.5), "dark"), el((7, 15, 3), (9, 16, 5), "brass")]
        model("boiler_on" if lit else "boiler", t, e, "boiler_fire")

    # ---- Elektro-Heizung
    cube("heater", {"particle": "heater_side", "north": "heater_side", "south": "heater_side",
                    "east": "heater_side", "west": "heater_side", "up": "machine_top", "down": "machine_top"})

    # ---- Dampfmaschine (Welle vorne = Norden, wie Elektromotor)
    t = dict(BASE, shaft="shaft_end")
    e = [el((1, 0, 1), (15, 2, 15), "dark")]
    e += cyl_z(3, 15, 8, 8, 5.5, "brass", ends={"south": "copper"})
    e += [el((3, 3, 1.5), (13, 13, 3), "steel"),
          el((6, 6, 0), (10, 10, 1.5), "steel", {"north": "shaft"}, full=("north",)),
          el((7, 13, 9), (9, 16, 11), "copper"), el((6.5, 15, 8.5), (9.5, 16, 11.5), "brass"),
          el((2, 2, 4), (4, 6, 14), "dark"), el((12, 2, 4), (14, 6, 14), "dark")]
    model("steam_engine", t, e, "m_brass")

    # ---- Dampfturbine
    t = dict(BASE, side="turbine_side", top="turbine_top")
    e = [el((0, 0, 0), (16, 2, 16), "hazard"),
         el((1, 2, 1), (15, 14, 15), "side", {"up": "top"}, full=("north", "south", "east", "west", "up")),
         el((0, 14, 0), (16, 15, 16), "steel")] + cyl_y(15, 16, 8, 8, 3, "brass")
    model("steam_turbine", t, e, "turbine_side")

    # ---- Manometer
    t = dict(BASE, gauge="gauge")
    e = [el((3, 0, 3), (13, 2, 13), "dark"), el((7, 2, 7), (9, 5, 9), "brass"),
         el((4, 5, 4), (12, 13, 12), "steel", {s: "gauge" for s in ("north", "south", "east", "west")},
            full=("north", "south", "east", "west"))]
    model("gauge", t, e, "gauge")

    # ---- Landwirtschaft und Werkbank (Würfel mit Vorderseite)
    for name in ("harvester", "planter", "tree_cutter"):
        cube(name, {"particle": "machine_side", "north": name + "_front", "south": "machine_side",
                    "east": "machine_side", "west": "machine_side", "up": "machine_top", "down": "machine_top"})
    cube("auto_crafter", {"particle": "auto_crafter_side", "north": "auto_crafter_side", "south": "auto_crafter_side",
                          "east": "auto_crafter_side", "west": "auto_crafter_side", "up": "auto_crafter_top",
                          "down": "machine_top"})

    # ---- Sprinkler
    t = dict(BASE, head="sprinkler_head")
    e = cyl_y(0, 7, 8, 8, 3, "pipe") + [el((7.5, 7, 7.5), (8.5, 9, 8.5), "brass"),
                                        el((3, 9, 3), (13, 11, 13), "brass", {"up": "head"}, full=("up",)),
                                        el((5, 0, 5), (11, 1, 11), "dark")]
    model("sprinkler", t, e, "sprinkler_head")

    # ---- Funk: Sender und Empfänger, jeweils aus und an
    for kind in ("sender", "receiver"):
        for on in (False, True):
            t = dict(BASE, front="wireless_%s_front" % kind, side="machine_side",
                     tip="antenna_on" if on else "antenna_off")
            e = [el((1, 0, 1), (15, 8, 15), "side", {"north": "front", "up": "steel"},
                    full=("north", "south", "east", "west")),
                 el((7.5, 8, 7.5), (8.5, 15, 8.5), "steel"),
                 el((7, 15, 7), (9, 17, 9), "tip"),
                 el((6, 8, 6), (10, 9, 10), "dark")]
            model("wireless_%s%s" % (kind, "_on" if on else ""), t, e, "machine_side")

    # ---- Deko
    for name in ("steel_plate", "steel_grate", "machine_casing", "hazard_stripes", "industrial_lamp",
                 "tech_wall", "industrial_fan"):
        cube(name, {"all": name}, parent="minecraft:block/cube_all")
    # halbdurchsichtiges Glas: ab Minecraft 26 im Modell als "force_translucent" markiert
    wj(MOD + "industrial_glass.json", {"parent": "minecraft:block/cube_all", "textures": {
        "all": {"force_translucent": True, "sprite": "techcore:block/industrial_glass"}}})
    cube("metal_floor", {"all": "metal_floor"}, parent="minecraft:block/cube_all")
    cube("cable_duct", {"end": "cable_duct_end", "side": "cable_duct_side"}, parent="minecraft:block/cube_column")
    cube("cable_duct_horizontal", {"end": "cable_duct_end", "side": "cable_duct_side"},
         parent="minecraft:block/cube_column_horizontal")
    t = dict(BASE, wheel="valve_wheel")
    e = cyl_x(0, 16, 8, 8, 4, "pipe") + [el((0, 3.5, 3.5), (1, 12.5, 12.5), "brass"),
                                          el((15, 3.5, 3.5), (16, 12.5, 12.5), "brass"),
                                          el((5, 8, 5), (11, 13, 11), "dark"),
                                          el((7, 13, 7), (9, 14, 9), "steel"),
                                          el((2, 14, 7), (14, 15.5, 9), "wheel"), el((7, 14, 2), (9, 15.5, 14), "wheel"),
                                          el((2, 14, 2), (14, 15.5, 3), "wheel"), el((2, 14, 13), (14, 15.5, 14), "wheel"),
                                          el((2, 14, 3), (3, 15.5, 13), "wheel"), el((13, 14, 3), (14, 15.5, 13), "wheel")]
    model("valve", t, e, "valve_wheel")

    # ---- Mechanischer Kolben (Kopf vorne = Norden) und Kolbenstange
    t = dict(BASE, head="piston_head", back="piston_back", side="machine_side")
    e = [el((0, 0, 4), (16, 16, 16), "side", {"south": "back"}, full=("north", "south", "east", "west", "up", "down")),
         el((0, 0, 0), (16, 16, 4), "head", {"north": "head"}, full=("north",))]
    model("mechanical_piston", t, e, "piston_head")
    t = dict(BASE, head="piston_head")
    model("piston_pole", t, cyl_z(0, 16, 8, 8, 2.5, "steel"), "m_steel")
    model("piston_pole_head", t, cyl_z(4, 16, 8, 8, 2.5, "steel") + [
        el((0, 0, 0), (16, 16, 4), "head", {"north": "head"}, full=("north",))], "piston_head")
    cube("builder", {"particle": "machine_side", "north": "builder_front", "south": "machine_side",
                     "east": "machine_side", "west": "machine_side", "up": "machine_top", "down": "machine_top"})

    # ---- Industrietür (Vanilla-Türmodelle mit eigenen Texturen)
    for part in ("bottom_left", "bottom_left_open", "bottom_right", "bottom_right_open",
                 "top_left", "top_left_open", "top_right", "top_right_open"):
        wj(MOD + "industrial_door_" + part + ".json", {
            "parent": "minecraft:block/door_" + part,
            "textures": {"bottom": "techcore:block/industrial_door_bottom",
                         "top": {"force_translucent": True, "sprite": "techcore:block/industrial_door_top"}}})


# ====================================================================== Blockstates und Items
BS = A + "blockstates/"


def bs(name, data):
    wj(BS + name + ".json", data)


def horizontal(model_for):
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v.update(model_for(f, y))
    return {"variants": v}


def blockstates():
    # Rohr: Multipart wie Kabel
    parts = [{"apply": {"model": "techcore:block/fluid_pipe_core"}}]
    for d, rot in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                   ("up", {"x": 270}), ("down", {"x": 90})):
        parts.append({"when": {d: "true"}, "apply": dict({"model": "techcore:block/fluid_pipe_side"}, **rot)})
    bs("fluid_pipe", {"multipart": parts})

    v = {}
    for level in range(9):
        for i, fluid in enumerate(("none", "water", "lava", "steam")):
            m = "tank_empty" if level == 0 or fluid == "none" else "tank_%s_%d" % (fluid, level)
            v["fluid=%d,level=%d" % (i, level)] = {"model": "techcore:block/" + m}
    bs("tank", {"variants": v})

    for name in ("pump", "harvester", "planter", "tree_cutter", "auto_crafter"):
        bs(name, horizontal(lambda f, y, n=name: {"facing=" + f: dict({"model": "techcore:block/" + n},
                                                                       **({"y": y} if y else {}))}))
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for lit in ("false", "true"):
            v["facing=%s,lit=%s" % (f, lit)] = dict({"model": "techcore:block/" + ("boiler_on" if lit == "true" else "boiler")},
                                                    **({"y": y} if y else {}))
    bs("boiler", {"variants": v})
    bs("sprinkler", {"variants": {"facing=north": {"model": "techcore:block/sprinkler"},
                                  "facing=east": {"model": "techcore:block/sprinkler"},
                                  "facing=south": {"model": "techcore:block/sprinkler"},
                                  "facing=west": {"model": "techcore:block/sprinkler"}}})
    v = {}
    for f, rot in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                   ("up", {"x": 270}), ("down", {"x": 90})):
        v["facing=" + f] = dict({"model": "techcore:block/steam_engine"}, **rot)
    bs("steam_engine", {"variants": v})
    for name in ("heater", "steam_turbine", "gauge", "steel_plate", "steel_grate", "machine_casing",
                 "hazard_stripes", "industrial_lamp", "industrial_glass", "metal_floor", "tech_wall",
                 "industrial_fan", "valve"):
        bs(name, {"variants": {"": {"model": "techcore:block/" + name}}})
    for kind in ("sender", "receiver"):
        bs("wireless_" + kind, {"variants": {
            "powered=false": {"model": "techcore:block/wireless_" + kind},
            "powered=true": {"model": "techcore:block/wireless_%s_on" % kind}}})
    for name in ("mechanical_piston",):
        v = {}
        for f, rot in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                       ("up", {"x": 270}), ("down", {"x": 90})):
            v["facing=" + f] = dict({"model": "techcore:block/" + name}, **rot)
        bs(name, {"variants": v})
    v = {}
    for f, rot in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                   ("up", {"x": 270}), ("down", {"x": 90})):
        for head in ("false", "true"):
            v["facing=%s,head=%s" % (f, head)] = dict(
                {"model": "techcore:block/" + ("piston_pole_head" if head == "true" else "piston_pole")}, **rot)
    bs("piston_pole", {"variants": v})
    bs("builder", horizontal(lambda f, y: {"facing=" + f: dict({"model": "techcore:block/builder"},
                                                                **({"y": y} if y else {}))}))
    bs("cable_duct", {"variants": {
        "axis=y": {"model": "techcore:block/cable_duct"},
        "axis=z": {"model": "techcore:block/cable_duct_horizontal", "x": 90},
        "axis=x": {"model": "techcore:block/cable_duct_horizontal", "x": 90, "y": 90}}})

    # Tür wie Vanilla: Grunddrehung je Richtung, offen links +90, offen rechts +270
    v = {}
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    for f, b in base.items():
        for half, hp in (("lower", "bottom"), ("upper", "top")):
            for hinge in ("left", "right"):
                for open_ in ("false", "true"):
                    m = "industrial_door_%s_%s%s" % (hp, hinge, "_open" if open_ == "true" else "")
                    y = (b + (0 if open_ == "false" else (90 if hinge == "left" else 270))) % 360
                    for powered in ("false", "true"):
                        key = "facing=%s,half=%s,hinge=%s,open=%s,powered=%s" % (f, half, hinge, open_, powered)
                        v[key] = dict({"model": "techcore:block/" + m}, **({"y": y} if y else {}))
    bs("industrial_door", {"variants": v})


BLOCKS = ["fluid_pipe", "tank", "pump", "boiler", "heater", "steam_engine", "steam_turbine", "gauge",
          "harvester", "planter", "tree_cutter", "sprinkler", "auto_crafter", "wireless_sender", "wireless_receiver",
          "steel_plate", "steel_grate", "machine_casing", "hazard_stripes", "industrial_lamp", "industrial_glass",
          "metal_floor", "tech_wall", "cable_duct", "valve", "industrial_fan", "industrial_door",
          "mechanical_piston", "builder"]
ITEMS = ["speed_upgrade", "efficiency_upgrade", "capacity_upgrade", "range_upgrade", "scanner", "remote_control",
         "blueprint"]


def item_models():
    special = {"fluid_pipe": "techcore:block/fluid_pipe_item", "tank": "techcore:block/tank_water_5",
               "boiler": "techcore:block/boiler", "wireless_sender": "techcore:block/wireless_sender",
               "wireless_receiver": "techcore:block/wireless_receiver"}
    for b in BLOCKS:
        if b == "industrial_door":
            continue
        wj(A + "items/" + b + ".json", {"model": {"type": "minecraft:model",
                                                   "model": special.get(b, "techcore:block/" + b)}})
    for i in ITEMS + ["industrial_door"]:
        wj(A + "models/item/" + i + ".json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": "techcore:item/" + i}})
        wj(A + "items/" + i + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + i}})


# ====================================================================== Daten
def loot():
    for b in BLOCKS:
        # Format ab Minecraft 26: "condition" ist ein einzelnes Objekt mit "type"
        pool = {"rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "condition": {"type": "minecraft:survives_explosion"}}
        if b == "industrial_door":
            pool["entries"][0]["condition"] = {"type": "minecraft:match_block",
                                               "blocks": "techcore:industrial_door",
                                               "state": {"half": "lower"}}
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    path = MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    for b in BLOCKS:
        if "techcore:" + b not in tag["values"]:
            tag["values"].append("techcore:" + b)
    wj(path, tag, indent=2)


def shaped(name, pattern, key, count=1):
    wj(D + "recipe/" + name + ".json", {"type": "minecraft:crafting_shaped", "category": "misc",
                                         "pattern": pattern, "key": key,
                                         "result": {"id": "techcore:" + name, "count": count}})


def recipes():
    I = "minecraft:iron_ingot"
    C = "minecraft:copper_ingot"
    R = "minecraft:redstone"
    F = "techcore:frame"
    G = "techcore:gear_small"
    shaped("fluid_pipe", ["CKC"], {"C": C, "K": "minecraft:dried_kelp"}, 8)
    shaped("tank", ["IGI", "G G", "IGI"], {"I": I, "G": "minecraft:glass"})
    shaped("pump", ["IPI", "CMC", "IBI"], {"I": I, "P": "techcore:fluid_pipe", "C": C, "M": "techcore:motor",
                                          "B": "minecraft:bucket"})
    shaped("boiler", ["CCC", "CBC", "IFI"], {"C": C, "B": "minecraft:bucket", "I": I, "F": "minecraft:furnace"})
    shaped("heater", ["IRI", "RCR", "IRI"], {"I": I, "R": R, "C": "techcore:cable"})
    shaped("steam_engine", ["IPI", "GFG", "ICI"], {"I": I, "P": "minecraft:piston", "G": G, "F": F, "C": C})
    shaped("steam_turbine", ["IPI", "GFG", "ICI"], {"I": I, "P": "techcore:fluid_pipe", "G": G, "F": F,
                                                   "C": "techcore:generator"})
    shaped("gauge", [" G ", "CRC"], {"G": "minecraft:glass_pane", "C": C, "R": R})
    shaped("harvester", ["HIH", "RFR", "ICI"], {"H": "minecraft:iron_hoe", "I": I, "R": R, "F": F,
                                               "C": "techcore:cable"})
    shaped("planter", ["SIS", "RFR", "ICI"], {"S": "minecraft:wheat_seeds", "I": I, "R": R, "F": F,
                                             "C": "techcore:cable"})
    shaped("tree_cutter", ["AIA", "RFR", "ICI"], {"A": "minecraft:iron_axe", "I": I, "R": R, "F": F,
                                                 "C": "techcore:cable"})
    shaped("sprinkler", [" C ", "CPC", " P "], {"C": C, "P": "techcore:fluid_pipe"})
    shaped("auto_crafter", ["IWI", "RFR", "ICI"], {"I": I, "W": "minecraft:crafting_table", "R": R, "F": F,
                                                  "C": "techcore:cable"})
    shaped("wireless_sender", [" T ", "IRI", "III"], {"T": "minecraft:redstone_torch", "I": I, "R": R})
    shaped("wireless_receiver", [" T ", "ICI", "III"], {"T": "minecraft:redstone_torch", "I": I,
                                                       "C": "minecraft:comparator"})
    shaped("remote_control", [" T", "IR", "II"], {"T": "minecraft:redstone_torch", "I": I, "R": R})
    shaped("scanner", ["IGI", "RCR", "III"], {"I": I, "G": "minecraft:glass_pane", "R": R,
                                             "C": "minecraft:compass"})
    shaped("speed_upgrade", ["RSR", "GPG", "RSR"], {"R": R, "S": "minecraft:sugar", "G": "minecraft:gold_ingot",
                                                   "P": "minecraft:paper"})
    shaped("efficiency_upgrade", ["RLR", "GPG", "RLR"], {"R": R, "L": "minecraft:lapis_lazuli",
                                                        "G": "minecraft:gold_ingot", "P": "minecraft:paper"})
    shaped("capacity_upgrade", ["RCR", "GPG", "RCR"], {"R": R, "C": "minecraft:chest", "G": "minecraft:gold_ingot",
                                                      "P": "minecraft:paper"})
    shaped("range_upgrade", ["RER", "GPG", "RER"], {"R": R, "E": "minecraft:ender_pearl",
                                                   "G": "minecraft:gold_ingot", "P": "minecraft:paper"})
    shaped("mechanical_piston", ["III", "GPG", "ISI"], {"I": I, "G": G, "P": "minecraft:piston", "S": "techcore:shaft"})
    shaped("blueprint", ["LPL", "PIP", "LPL"], {"L": "minecraft:lapis_lazuli", "P": "minecraft:paper", "I": "minecraft:ink_sac"})
    shaped("builder", ["IDI", "RFR", "ICI"], {"I": I, "D": "minecraft:dispenser", "R": R, "F": F, "C": "techcore:cable"})
    # Deko
    shaped("steel_plate", ["II", "II"], {"I": I}, 4)
    shaped("steel_grate", ["B B", " B ", "B B"], {"B": "minecraft:iron_bars"}, 4)
    shaped("machine_casing", ["III", "I I", "III"], {"I": I}, 4)
    shaped("hazard_stripes", ["IY", "BI"], {"I": I, "Y": "minecraft:yellow_dye", "B": "minecraft:black_dye"}, 4)
    shaped("industrial_lamp", ["IGI", "GTG", "IGI"], {"I": I, "G": "minecraft:glass", "T": "minecraft:glowstone"}, 4)
    shaped("industrial_glass", ["IGI", "G G", "IGI"], {"I": "minecraft:iron_nugget", "G": "minecraft:glass"}, 4)
    shaped("metal_floor", ["III", "N N"], {"I": I, "N": "minecraft:iron_nugget"}, 6)
    shaped("tech_wall", ["IGI", "IRI"], {"I": I, "G": "minecraft:glass_pane", "R": R}, 6)
    shaped("cable_duct", ["I I", "ICI", "I I"], {"I": I, "C": "techcore:cable"}, 4)
    shaped("valve", [" R ", "PPP"], {"R": "minecraft:red_dye", "P": "techcore:fluid_pipe"}, 2)
    shaped("industrial_fan", ["IBI", "BGB", "IBI"], {"I": I, "B": "minecraft:iron_bars", "G": G}, 2)
    shaped("industrial_door", ["II", "IG", "II"], {"I": I, "G": "minecraft:glass_pane"}, 3)


# ====================================================================== Texte
DE = {
    "block.techcore.fluid_pipe": "TechCore-Flüssigkeitsrohr",
    "block.techcore.tank": "TechCore-Tank",
    "block.techcore.pump": "TechCore-Pumpe",
    "block.techcore.boiler": "TechCore-Dampfkessel",
    "block.techcore.heater": "TechCore-Elektroheizung",
    "block.techcore.steam_engine": "TechCore-Dampfmaschine",
    "block.techcore.steam_turbine": "TechCore-Dampfturbine",
    "block.techcore.gauge": "TechCore-Manometer",
    "block.techcore.harvester": "TechCore-Erntemaschine",
    "block.techcore.planter": "TechCore-Pflanzmaschine",
    "block.techcore.tree_cutter": "TechCore-Holzfäller",
    "block.techcore.sprinkler": "TechCore-Sprinkler",
    "block.techcore.auto_crafter": "TechCore-Auto-Werkbank",
    "block.techcore.wireless_sender": "TechCore-Funksender",
    "block.techcore.wireless_receiver": "TechCore-Funkempfänger",
    "block.techcore.steel_plate": "Stahlplatte",
    "block.techcore.steel_grate": "Stahlgitter",
    "block.techcore.machine_casing": "Maschinengehäuse",
    "block.techcore.hazard_stripes": "Warnstreifen",
    "block.techcore.industrial_lamp": "Industrielampe",
    "block.techcore.industrial_glass": "Industriefenster",
    "block.techcore.metal_floor": "Riffelblech-Boden",
    "block.techcore.tech_wall": "Technikwand",
    "block.techcore.cable_duct": "Kabelkanal",
    "block.techcore.valve": "Ventil",
    "block.techcore.industrial_fan": "Industrieventilator",
    "block.techcore.industrial_door": "Industrietür",
    "item.techcore.speed_upgrade": "Tempo-Upgrade",
    "item.techcore.efficiency_upgrade": "Effizienz-Upgrade",
    "item.techcore.capacity_upgrade": "Kapazitäts-Upgrade",
    "item.techcore.range_upgrade": "Reichweiten-Upgrade",
    "item.techcore.scanner": "Fabrik-Scanner",
    "item.techcore.remote_control": "Funk-Fernbedienung",

    "tooltip.techcore.fluid_pipe": "Leitet Wasser, Lava und Dampf. Verbindet sich mit Tanks, Pumpen, Kesseln und Turbinen. Pro Rohrstrang nur eine Sorte.",
    "tooltip.techcore.tank": "Speichert 16 Eimer einer Flüssigkeit. Man sieht den Füllstand. Mit Eimern füllen und leeren.",
    "tooltip.techcore.pump": "Auf Wasser oder Lava setzen. Pumpt in Rohre, Tanks und Maschinen daneben. 10 Strom je Schritt.",
    "tooltip.techcore.boiler": "Macht aus Wasser Dampf. Wärme aus Brennstoff, Lava oder Elektroheizung. Ab 100 °C kocht es.",
    "tooltip.techcore.heater": "Neben einen Dampfkessel setzen: heizt ihn mit Strom (16 pro Tick).",
    "tooltip.techcore.steam_engine": "Macht aus Dampf Drehung: Leistung 48, 64 U/min. Welle an der Vorderseite.",
    "tooltip.techcore.steam_turbine": "Macht aus Dampf Strom: bis 10 Strom pro Tick.",
    "tooltip.techcore.gauge": "Neben Kessel, Tank oder Rohr setzen. Rechtsklick zeigt Temperatur, Druck und Füllstände.",
    "tooltip.techcore.harvester": "Erntet reife Pflanzen im Umkreis von 4 Blöcken und pflanzt neu. 15 Strom je Ernte.",
    "tooltip.techcore.planter": "Pflanzt Samen und Setzlinge aus dem Inventar im Umkreis von 4 Blöcken. Mit Hacke macht sie auch Ackerboden.",
    "tooltip.techcore.tree_cutter": "Fällt den ganzen Baum vor sich und pflanzt einen Setzling neu. 4 Strom je Block.",
    "tooltip.techcore.sprinkler": "Bewässert den Acker im Umkreis von 4 Blöcken. Pflanzen wachsen schneller. Braucht Wasser.",
    "tooltip.techcore.auto_crafter": "Craftet automatisch. Links: Rezept-Vorlage, Mitte: Zutaten, rechts: Ergebnisse.",
    "tooltip.techcore.wireless_sender": "Redstone-Signal rein: Kanal an (256 Blöcke Reichweite). Rechtsklick wechselt den Kanal.",
    "tooltip.techcore.wireless_receiver": "Gibt Redstone aus, wenn sein Kanal an ist. Rechtsklick wechselt den Kanal.",
    "tooltip.techcore.remote_control": "Schleichen + Rechtsklick auf Sender/Empfänger: Kanal übernehmen. Rechtsklick: Kanal an/aus.",
    "tooltip.techcore.scanner": "Rechtsklick auf Block: Netz und Fehler. Rechtsklick in die Luft: Fehlerliste im Umkreis von 32 Blöcken.",
    "tooltip.techcore.speed_upgrade": "Maschine arbeitet schneller (bis 4 Stück). Rechtsklick auf die Maschine.",
    "tooltip.techcore.efficiency_upgrade": "15 % weniger Verbrauch je Stück (bis 4). Rechtsklick auf die Maschine.",
    "tooltip.techcore.capacity_upgrade": "Doppelter Speicher für Strom und Flüssigkeit je Stück (bis 4).",
    "tooltip.techcore.range_upgrade": "+2 Blöcke Reichweite je Stück (bis 4). Für Erntemaschine, Pflanzmaschine, Sprinkler, Holzfäller.",
    "tooltip.techcore.steel_plate": "Deko: genietete Stahlplatte.",
    "tooltip.techcore.steel_grate": "Deko: Gitter zum Durchschauen.",
    "tooltip.techcore.machine_casing": "Deko: Maschinengehäuse.",
    "tooltip.techcore.hazard_stripes": "Deko: Warnstreifen.",
    "tooltip.techcore.industrial_lamp": "Deko: helle Industrielampe.",
    "tooltip.techcore.industrial_glass": "Deko: Fenster mit Stahlrahmen.",
    "tooltip.techcore.metal_floor": "Deko: Riffelblech-Boden.",
    "tooltip.techcore.tech_wall": "Deko: Technikwand mit Leuchtstreifen.",
    "tooltip.techcore.cable_duct": "Deko: Kabelkanal (lässt sich liegend setzen).",
    "tooltip.techcore.valve": "Deko: Rohrventil mit Handrad.",
    "tooltip.techcore.industrial_fan": "Deko: Industrieventilator.",
    "tooltip.techcore.industrial_door": "Stahltür mit Fenster. Öffnet mit der Hand oder mit Redstone.",

    "block.techcore.mechanical_piston": "TechCore-Mechanischer Kolben",
    "block.techcore.piston_pole": "Kolbenstange",
    "block.techcore.builder": "TechCore-Bauroboter",
    "item.techcore.blueprint": "Blaupause",
    "tooltip.techcore.mechanical_piston": "Antrieb von hinten. Redstone: fährt aus (bis 16) und schiebt Blöcke mit Inhalt. Ohne Redstone: fährt ein und zieht sie zurück.",
    "tooltip.techcore.blueprint": "Rechtsklick auf zwei Ecken speichert ein Bauwerk (bis 16x16x16). Rechtsklick in die Luft: Materialliste.",
    "tooltip.techcore.builder": "Blaupause und Material hinein: baut das Bauwerk vor sich Block für Block. 5 Strom je Block.",
    "scanner.techcore.piston": "ausgefahren %1$s von %2$s, Drehzahl %3$s U/min (mind. %4$s)",
    "scanner.techcore.builder": "gesetzt %1$s von %2$s Blöcken, %3$s Stellen belegt, Fortschritt %4$s %%",
    "scanner.techcore.builder_missing": "Es fehlt: %1$s",
    "message.techcore.blueprint.corner1": "Erste Ecke: %1$s %2$s %3$s. Jetzt die zweite Ecke anklicken.",
    "message.techcore.blueprint.too_big": "Zu groß: %1$sx%2$sx%3$s (höchstens %4$s je Richtung). Nochmal von vorn.",
    "message.techcore.blueprint.saved": "Blaupause gespeichert: %1$sx%2$sx%3$s, %4$s Blöcke.",
    "message.techcore.blueprint.cleared": "Blaupause geleert.",
    "message.techcore.blueprint.empty": "Leere Blaupause: Rechtsklick auf zwei Ecken eines Bauwerks.",
    "message.techcore.blueprint.materials": "Bauwerk %1$sx%2$sx%3$s (%4$s Blöcke), Material:",
    "fluid.techcore.none": "nichts",
    "fluid.techcore.water": "Wasser",
    "fluid.techcore.lava": "Lava",
    "fluid.techcore.steam": "Dampf",
    "fluid.techcore.empty": "leer (Platz für %1$s mB)",
    "fluid.techcore.amount": "%1$s: %2$s / %3$s mB",

    "status.techcore.idle": "bereit",
    "status.techcore.working": "arbeitet",
    "status.techcore.no_power": "kein Strom",
    "status.techcore.no_drive": "kein Antrieb",
    "status.techcore.no_input": "kein Material",
    "status.techcore.output_full": "Lager voll",
    "status.techcore.no_water": "kein Wasser",
    "status.techcore.no_fuel": "keine Wärmequelle",
    "status.techcore.no_steam": "kein Dampf",
    "status.techcore.no_recipe": "kein gültiges Rezept",
    "status.techcore.no_target": "nichts zu tun",
    "status.techcore.no_source": "keine Quelle darunter",
    "status.techcore.heating": "heizt auf",
    "status.techcore.blocked": "blockiert",
    "status.techcore.off": "aus (Redstone)",

    "scanner.techcore.status": "Zustand: ",
    "scanner.techcore.energy": "Strom: %1$s / %2$s, Verbrauch %3$s pro Sekunde",
    "scanner.techcore.energy_store": "Speicher: %1$s / %2$s",
    "scanner.techcore.upgrades": "Upgrades: Tempo %1$s, Effizienz %2$s, Kapazität %3$s, Reichweite %4$s",
    "scanner.techcore.boiler": "%1$s °C, %2$s bar, Dampf %3$s mB/s, Wärme %4$s",
    "scanner.techcore.boiler_efficiency": "Wirkungsgrad: %1$s mB Dampf je Wärmeeinheit",
    "scanner.techcore.engine": "Last %1$s von %2$s, %3$s U/min, Dampf %4$s mB/s",
    "scanner.techcore.turbine": "Dampf %1$s mB/s, Strom %2$s pro Sekunde, Wirkungsgrad %3$s %%",
    "scanner.techcore.area": "Feld %1$sx%1$s, bisher %2$s Ernten",
    "scanner.techcore.planted": "Feld %1$sx%1$s, bisher %2$s gepflanzt",
    "scanner.techcore.felled": "Bisher %1$s Stämme gefällt, %2$s Blöcke in Arbeit",
    "scanner.techcore.sprinkler": "Feld %1$sx%1$s",
    "scanner.techcore.crafter": "Stellt her: %1$s (bisher %2$s Stück)",
    "scanner.techcore.channel": "Kanal %1$s",
    "scanner.techcore.inventory": "Inventar: %1$s von %2$s Plätzen belegt",
    "scanner.techcore.power_net": "Stromnetz:",
    "scanner.techcore.power_line": "%1$s Erzeuger, %2$s Verbraucher, erzeugt %3$s/s, verbraucht %4$s/s, gespeichert %5$s",
    "scanner.techcore.power_load": "Auslastung: %1$s %%",
    "scanner.techcore.cable_limit": "Schwächstes Kabel: %1$s pro Sekunde",
    "scanner.techcore.bottleneck_cable": "Engpass: Das schwächste Kabel ist fast voll ausgelastet (Starkstromkabel nehmen).",
    "scanner.techcore.bottleneck_power": "Engpass: Es wird mehr Strom gebraucht als erzeugt.",
    "scanner.techcore.starved": "%1$s Maschinen haben zu wenig Strom:",
    "scanner.techcore.mech_net": "Antriebsnetz:",
    "scanner.techcore.mech_line": "%1$s Teile, %2$s Antriebe, %3$s Maschinen, Last %4$s von %5$s",
    "scanner.techcore.bottleneck_mech": "Engpass: Die Antriebe sind zu schwach für die Last.",
    "scanner.techcore.area_head": "Fabrik-Übersicht (32 Blöcke): %1$s Maschinen, %2$s mit Problem",
    "scanner.techcore.all_ok": "Alles in Ordnung.",

    "message.techcore.upgrade.added": "%1$s eingebaut (%2$s/%3$s)",
    "message.techcore.upgrade.full": "Von dieser Art sind schon 4 eingebaut.",
    "message.techcore.upgrade.not_here": "Diese Maschine kann mit diesem Upgrade nichts anfangen.",
    "message.techcore.tank.info": "Tank: %1$s",
    "message.techcore.tank.no_room": "Kein Platz (oder andere Flüssigkeit drin).",
    "message.techcore.tank.not_enough": "Zu wenig drin für einen Eimer.",
    "message.techcore.gauge.boiler": "%1$s: %2$s °C, %3$s bar",
    "message.techcore.gauge.nothing": "Kein Flüssigkeitsblock neben dem Manometer.",
    "message.techcore.wireless.channel": "%1$s: Kanal %2$s",
    "message.techcore.remote.set": "Fernbedienung auf Kanal %1$s gestellt.",
    "message.techcore.remote.on": "Kanal %1$s: AN",
    "message.techcore.remote.off": "Kanal %1$s: AUS",
}

EN = {
    "block.techcore.fluid_pipe": "TechCore Fluid Pipe",
    "block.techcore.tank": "TechCore Tank",
    "block.techcore.pump": "TechCore Pump",
    "block.techcore.boiler": "TechCore Boiler",
    "block.techcore.heater": "TechCore Electric Heater",
    "block.techcore.steam_engine": "TechCore Steam Engine",
    "block.techcore.steam_turbine": "TechCore Steam Turbine",
    "block.techcore.gauge": "TechCore Gauge",
    "block.techcore.harvester": "TechCore Harvester",
    "block.techcore.planter": "TechCore Planter",
    "block.techcore.tree_cutter": "TechCore Tree Cutter",
    "block.techcore.sprinkler": "TechCore Sprinkler",
    "block.techcore.auto_crafter": "TechCore Auto Crafter",
    "block.techcore.wireless_sender": "TechCore Wireless Sender",
    "block.techcore.wireless_receiver": "TechCore Wireless Receiver",
    "block.techcore.steel_plate": "Steel Plate",
    "block.techcore.steel_grate": "Steel Grate",
    "block.techcore.machine_casing": "Machine Casing",
    "block.techcore.hazard_stripes": "Hazard Stripes",
    "block.techcore.industrial_lamp": "Industrial Lamp",
    "block.techcore.industrial_glass": "Industrial Window",
    "block.techcore.metal_floor": "Checker Plate Floor",
    "block.techcore.tech_wall": "Tech Wall",
    "block.techcore.cable_duct": "Cable Duct",
    "block.techcore.valve": "Valve",
    "block.techcore.industrial_fan": "Industrial Fan",
    "block.techcore.industrial_door": "Industrial Door",
    "item.techcore.speed_upgrade": "Speed Upgrade",
    "item.techcore.efficiency_upgrade": "Efficiency Upgrade",
    "item.techcore.capacity_upgrade": "Capacity Upgrade",
    "item.techcore.range_upgrade": "Range Upgrade",
    "item.techcore.scanner": "Factory Scanner",
    "item.techcore.remote_control": "Wireless Remote",
    "block.techcore.mechanical_piston": "TechCore Mechanical Piston",
    "block.techcore.piston_pole": "Piston Pole",
    "block.techcore.builder": "TechCore Builder",
    "item.techcore.blueprint": "Blueprint",
    "fluid.techcore.none": "nothing",
    "fluid.techcore.water": "Water",
    "fluid.techcore.lava": "Lava",
    "fluid.techcore.steam": "Steam",
    "fluid.techcore.empty": "empty (room for %1$s mB)",
    "fluid.techcore.amount": "%1$s: %2$s / %3$s mB",
    "status.techcore.idle": "ready",
    "status.techcore.working": "working",
    "status.techcore.no_power": "no power",
    "status.techcore.no_drive": "no drive",
    "status.techcore.no_input": "no material",
    "status.techcore.output_full": "storage full",
    "status.techcore.no_water": "no water",
    "status.techcore.no_fuel": "no heat source",
    "status.techcore.no_steam": "no steam",
    "status.techcore.no_recipe": "no valid recipe",
    "status.techcore.no_target": "nothing to do",
    "status.techcore.no_source": "no source below",
    "status.techcore.heating": "heating up",
    "status.techcore.blocked": "blocked",
    "status.techcore.off": "off (redstone)",
}


def lang():
    for code, extra in (("de_de", DE), ("en_us", EN)):
        path = A + "lang/" + code + ".json"
        data = rj(path)
        for k, v in DE.items():          # Deutsch als Rückfall für alles, was es (noch) nicht auf Englisch gibt
            if code == "de_de" or k not in data:
                data[k] = v
        for k, v in extra.items():
            data[k] = v
        wj(path, data, indent=2)


if __name__ == "__main__":
    textures()
    models()
    blockstates()
    item_models()
    loot()
    recipes()
    lang()
    print("fertig:", len(BLOCKS), "Blöcke,", len(ITEMS), "Items")
