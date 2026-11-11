#!/usr/bin/env python3
"""TechCore 0.3.3: eigene 3D-Formen für Maschinen + neue, detaillierte Texturen dafür.

Schreibt:
  models/block/<name>.json      (Elemente statt Würfel)
  textures/block/m_*.png        (Materialien, nahtlos, 32x32)
  textures/block/<name>_*.png   (Motive für einzelne Flächen)
Die UVs werden hier ausgerechnet (gleiche Regeln wie Minecraft), damit Vorschau und Spiel übereinstimmen.
"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = "/home/claude/techcore/src/main/resources/assets/techcore/"
TEX = ROOT + "textures/block/"
MOD = ROOT + "models/block/"
N = 32          # Texturgröße
K = 4           # Überabtastung für Motive


# ------------------------------------------------------------------ Hilfen
def hsh(x, y, s=0):
    v = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    v = ((v ^ (v >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((v ^ (v >> 16)) & 0xFFFF) / 65535.0


def cl(v):
    return max(0, min(255, int(round(v))))


def mul(c, f):
    return tuple(cl(x * f) for x in c[:3])


def mix(a, b, t):
    return tuple(cl(a[i] * (1 - t) + b[i] * t) for i in range(3))


def new(c=(0, 0, 0)):
    return Image.new("RGB", (N, N), c)


def grain(img, amount=10, seed=1, streak=0.0, vertical=False):
    """Korn + optional gebürstete Streifen."""
    px = img.load()
    for y in range(N):
        for x in range(N):
            n = (hsh(x, y, seed) - 0.5) * amount
            if streak:
                k = x if vertical else y
                n += (hsh(k, 7, seed + 3) - 0.5) * streak
            c = px[x, y]
            px[x, y] = tuple(cl(v + n) for v in c)
    return img


def save(img, name):
    img.save(TEX + name + ".png")
    return name


def big(c=(0, 0, 0)):
    im = Image.new("RGB", (N * K, N * K), c)
    return im, ImageDraw.Draw(im)


def down(im):
    return im.resize((N, N), Image.LANCZOS)


def R(d, x0, y0, x1, y1, fill):
    d.rectangle([x0 * K, y0 * K, x1 * K - 1, y1 * K - 1], fill=fill)


def C(d, cx, cy, r, fill, outline=None, w=0):
    d.ellipse([(cx - r) * K, (cy - r) * K, (cx + r) * K, (cy + r) * K], fill=fill,
              outline=outline, width=int(w * K))


def L(d, x0, y0, x1, y1, w, fill):
    d.line([x0 * K, y0 * K, x1 * K, y1 * K], fill=fill, width=max(1, int(w * K)))


def bevel(img, x0, y0, x1, y1, hi=1.25, lo=0.65):
    """Kante: oben/links hell, unten/rechts dunkel (Pixelkoordinaten 32er Raster)."""
    px = img.load()
    for x in range(x0, x1):
        px[x, y0] = mul(px[x, y0], hi)
        px[x, y1 - 1] = mul(px[x, y1 - 1], lo)
    for y in range(y0, y1):
        px[x0, y] = mul(px[x0, y], hi)
        px[x1 - 1, y] = mul(px[x1 - 1, y], lo)


def rivet(img, x, y):
    px = img.load()
    px[x, y] = (226, 230, 236)
    px[x + 1, y + 1] = (60, 64, 72)
    px[x + 1, y] = (150, 156, 164)
    px[x, y + 1] = (120, 126, 134)


# ------------------------------------------------------------------ Materialien (nahtlos)
def m_steel():
    im = new((150, 157, 168))
    grain(im, 8, 11, streak=14)
    px = im.load()
    for x in range(N):            # Blechstoß alle 16 px
        for y in (0, 16):
            px[x, y] = mul(px[x, y], 0.72)
            px[x, (y + 1) % N] = mul(px[x, (y + 1) % N], 1.15)
    return save(im, "m_steel")


def m_dark():
    im = new((58, 64, 74))
    grain(im, 9, 21, streak=6)
    px = im.load()
    for i in range(14):                          # Kratzer
        x, y = int(hsh(i, 1, 5) * N), int(hsh(i, 2, 5) * N)
        ln = 2 + int(hsh(i, 3, 5) * 4)
        for k in range(ln):
            xx, yy = (x + k) % N, (y + k // 2) % N
            px[xx, yy] = mul(px[xx, yy], 1.35)
    return save(im, "m_dark")


def m_paint(name, col, seed):
    im = new(col)
    grain(im, 10, seed, streak=4)
    px = im.load()
    for i in range(10):                          # abgeplatzte Farbe
        x, y = int(hsh(i, 1, seed) * N), int(hsh(i, 2, seed) * N)
        px[x, y] = (110, 116, 124)
        if hsh(i, 3, seed) > 0.5:
            px[(x + 1) % N, y] = (90, 96, 104)
    return save(im, name)


def m_hazard():
    im = new()
    px = im.load()
    for y in range(N):
        for x in range(N):
            band = ((x + y) // 4) % 2
            c = (236, 186, 30) if band == 0 else (30, 30, 34)
            px[x, y] = c
    grain(im, 12, 31)
    return save(im, "m_hazard")


def m_copper():
    im = new()
    px = im.load()
    for y in range(N):                           # Wicklung: Drahtlagen
        t = (y % 2)
        base = (196, 120, 58) if t == 0 else (150, 86, 40)
        for x in range(N):
            px[x, y] = base
    grain(im, 14, 41)
    for y in range(0, N, 2):
        for x in range(N):
            if hsh(x // 3, y, 9) > 0.7:
                px[x, y] = mul(px[x, y], 1.2)
    return save(im, "m_copper")


def m_brass():
    im = new((190, 158, 82))
    grain(im, 10, 51, streak=18, vertical=True)
    return save(im, "m_brass")


def m_wood():
    im = new()
    px = im.load()
    for x in range(N):
        plank = x // 8
        base = [(126, 88, 52), (112, 78, 46), (134, 96, 58), (118, 84, 48)][plank]
        for y in range(N):
            g = math.sin((y + plank * 7) * 0.7 + hsh(x, 0, plank) * 3) * 6
            px[x, y] = tuple(cl(v + g) for v in base)
        if x % 8 == 0:
            for y in range(N):
                px[x, y] = mul(px[x, y], 0.6)
    grain(im, 8, 61)
    for p in range(4):                           # Nägel
        rivet(im, p * 8 + 3, 3)
        rivet(im, p * 8 + 3, 27)
    return save(im, "m_wood")


def m_stone():
    im = new((128, 124, 118))
    px = im.load()
    for y in range(N):
        for x in range(N):
            n = hsh(x, y, 71)
            c = px[x, y]
            if n > 0.92:
                c = (176, 172, 164)
            elif n < 0.08:
                c = (84, 80, 76)
            px[x, y] = c
    grain(im, 16, 72)
    return save(im, "m_stone")


def m_rubber():
    im = new((34, 34, 38))
    grain(im, 6, 81)
    return save(im, "m_rubber")


def m_grill():
    im = new((44, 48, 56))
    px = im.load()
    for y in range(N):
        for x in range(N):
            if y % 4 in (1, 2):
                px[x, y] = (14, 16, 20) if y % 4 == 1 else (24, 26, 30)
            elif y % 4 == 3:
                px[x, y] = (96, 102, 112)
    grain(im, 6, 91)
    return save(im, "m_grill")


def m_fins(vertical):
    im = new((70, 76, 88))
    px = im.load()
    for y in range(N):
        for x in range(N):
            k = (x if vertical else y) % 4
            px[x, y] = [(118, 126, 140), (88, 94, 106), (52, 56, 66), (30, 34, 40)][k]
    grain(im, 6, 101 + vertical)
    return save(im, "m_fins_v" if vertical else "m_fins_h")


def m_pipe():
    im = new((120, 126, 136))
    px = im.load()
    for y in range(N):
        for x in range(N):
            if y % 16 in (0, 1):
                px[x, y] = (70, 74, 82) if y % 16 == 0 else (176, 182, 192)
    grain(im, 8, 111, streak=10, vertical=True)
    return save(im, "m_pipe")


# ------------------------------------------------------------------ Motive
def glow_rect(d, x0, y0, x1, y1, inner, outer):
    R(d, x0 - 0.5, y0 - 0.5, x1 + 0.5, y1 + 0.5, outer)
    R(d, x0, y0, x1, y1, inner)


def f_solar():
    im, d = big((18, 26, 44))
    R(d, 0, 0, 32, 32, (150, 156, 168))          # Alu-Rahmen
    R(d, 1, 1, 31, 31, (16, 22, 40))
    for cy in range(4):
        for cx in range(4):
            x0, y0 = 1.5 + cx * 7.4, 1.5 + cy * 7.4
            R(d, x0, y0, x0 + 6.8, y0 + 6.8, (34, 64, 140))
            R(d, x0 + 0.4, y0 + 0.4, x0 + 3.2, y0 + 3.2, (52, 92, 178))
            L(d, x0 + 3.4, y0, x0 + 3.4, y0 + 6.8, 0.25, (150, 170, 210))
            L(d, x0, y0 + 3.4, x0 + 6.8, y0 + 3.4, 0.25, (110, 130, 180))
    L(d, 2, 30, 30, 2, 1.2, (120, 160, 230))     # Spiegelung
    im = down(im)
    bevel(im, 0, 0, 32, 32)
    return save(grain(im, 5, 201), "solar_cells")


def f_solar_under():
    im = new((84, 90, 100))
    grain(im, 6, 202, streak=8)
    px = im.load()
    for x in range(N):
        for y in (8, 24):
            px[x, y] = (40, 44, 52)
    return save(im, "solar_under")


def f_generator():
    """Körperseiten x1..15, y2..12 → Pixel u2..30, v8..28."""
    im, d = big((70, 76, 86))
    R(d, 2, 8, 30, 28, (84, 92, 104))
    R(d, 4, 10, 18, 26, (30, 22, 18))              # Feuerraum
    R(d, 5, 11, 17, 25, (60, 24, 10))
    for i in range(5):
        x = 6 + i * 2.3
        R(d, x, 11, x + 1, 25, (40, 40, 44))       # Gitter
    R(d, 5, 20, 17, 25, (255, 120, 20))
    R(d, 6, 22, 16, 25, (255, 200, 60))
    C(d, 24, 14, 3.4, (230, 232, 236), (40, 40, 44), 0.8)   # Manometer
    L(d, 24, 14, 26, 12.4, 0.6, (200, 30, 30))
    R(d, 21, 20, 27, 26, (40, 44, 52))             # Lüftung
    for i in range(3):
        R(d, 21.5, 20.8 + i * 1.8, 26.5, 21.6 + i * 1.8, (12, 14, 18))
    im = down(im)
    bevel(im, 2, 8, 30, 28)
    bevel(im, 4, 10, 18, 26, 0.6, 1.3)
    for x, y in ((3, 9), (28, 9), (3, 26), (28, 26)):
        rivet(im, x, y)
    return save(grain(im, 6, 211), "generator_body")


def f_battery():
    """Gehäuse x2..14, y1..13 → u4..28, v6..30."""
    im, d = big((30, 36, 44))
    R(d, 4, 6, 28, 30, (44, 52, 62))
    R(d, 4, 9, 28, 11, (236, 186, 30))            # Banderole
    R(d, 8, 13, 24, 28, (16, 20, 24))             # Ladeanzeige
    cols = [(60, 230, 110), (60, 230, 110), (60, 230, 110), (150, 240, 80), (40, 60, 44)]
    for i, c in enumerate(cols[::-1]):
        R(d, 9, 14 + i * 2.8, 23, 16.2 + i * 2.8, c)
    im = down(im)
    bevel(im, 4, 6, 28, 30)
    bevel(im, 8, 13, 24, 28, 0.6, 1.3)
    return save(grain(im, 5, 221), "battery_body")


def f_terminal():
    """Säule x3..13, y3..14 → u6..26, v4..26."""
    im, d = big((40, 46, 54))
    R(d, 6, 4, 26, 26, (52, 58, 68))
    R(d, 8, 6, 24, 20, (10, 30, 34))
    R(d, 8.5, 6.5, 23.5, 19.5, (14, 52, 58))
    for i, w in enumerate((12, 8, 10, 6)):
        R(d, 10, 8 + i * 2.8, 10 + w, 9.4 + i * 2.8, (90, 240, 230))
    R(d, 9, 22, 11, 24, (230, 60, 60))
    R(d, 15, 22, 17, 24, (240, 200, 40))
    R(d, 21, 22, 23, 24, (60, 230, 110))
    im = down(im)
    bevel(im, 6, 4, 26, 26)
    bevel(im, 8, 6, 24, 20, 0.6, 1.3)
    return save(grain(im, 4, 231), "terminal_body")


def f_control_side():
    """Unterteil x0..16, y0..10 → v12..32."""
    im, d = big((48, 54, 64))
    R(d, 0, 12, 32, 32, (58, 64, 76))
    R(d, 0, 12, 32, 14, (236, 186, 30))
    cols = [(230, 60, 60), (240, 200, 40), (60, 230, 110), (80, 160, 255)]
    for i, c in enumerate(cols):
        C(d, 6 + i * 6.7, 19, 1.9, (24, 26, 30))
        C(d, 6 + i * 6.7, 19, 1.3, c)
    for i in range(6):
        R(d, 4 + i * 4.3, 24, 6.4 + i * 4.3, 29, (30, 34, 40))
        R(d, 4.4 + i * 4.3, 24.4 + (i % 3) * 1.4, 6 + i * 4.3, 26 + (i % 3) * 1.4, (190, 196, 206))
    im = down(im)
    bevel(im, 0, 12, 32, 32)
    return save(grain(im, 5, 241), "control_side")


def f_control_top():
    """Oberseite der Bildschirm-Stufe x4..12 → u8..24 (oben), Rand drumherum."""
    im, d = big((58, 64, 76))
    R(d, 8, 8, 24, 24, (10, 26, 30))
    R(d, 9, 9, 23, 23, (16, 60, 66))
    L(d, 10, 20, 13, 15, 0.8, (90, 240, 230))
    L(d, 13, 15, 16, 18, 0.8, (90, 240, 230))
    L(d, 16, 18, 19, 11, 0.8, (90, 240, 230))
    L(d, 19, 11, 22, 13, 0.8, (90, 240, 230))
    im = down(im)
    bevel(im, 8, 8, 24, 24, 0.6, 1.3)
    return save(grain(im, 4, 242), "control_top")


def f_lamp():
    im, d = big((40, 210, 90))
    C(d, 16, 16, 12, (120, 255, 160))
    C(d, 13, 12, 4, (220, 255, 230))
    return save(down(im), "lamp_green")


def f_furnace():
    """Seiten x1..15, y0..13 → u2..30, v6..32."""
    im, d = big((150, 157, 168))
    R(d, 2, 6, 30, 32, (160, 166, 178))
    R(d, 7, 12, 25, 26, (34, 36, 40))
    R(d, 8, 13, 24, 25, (90, 20, 8))
    for i in range(4):                             # Heizwendel
        y = 15 + i * 2.6
        L(d, 9, y, 23, y, 1.1, (255, 140 + i * 20, 40))
    R(d, 7, 27.5, 25, 29.5, (40, 44, 52))
    for i in range(6):
        R(d, 8 + i * 2.9, 28, 9.4 + i * 2.9, 29, (14, 16, 20))
    R(d, 2, 6, 30, 8, (236, 186, 30))
    im = down(im)
    bevel(im, 2, 6, 30, 32)
    bevel(im, 7, 12, 25, 26, 0.55, 1.3)
    return save(grain(im, 6, 251, streak=8), "furnace_body")


def f_crusher_teeth():
    im, d = big((40, 42, 46))
    for r in range(2):                             # zwei Walzen
        y0 = 6 + r * 10
        R(d, 4, y0, 28, y0 + 9, (96, 100, 108))
        for i in range(8):
            x = 4.5 + i * 3
            d.polygon([((x) * K, (y0 + 9) * K), ((x + 1.5) * K, y0 * K), ((x + 3) * K, (y0 + 9) * K)],
                      fill=(170, 176, 186) if (i + r) % 2 else (130, 136, 146))
        R(d, 4, y0 + 4, 28, y0 + 5, (60, 62, 68))
    im = down(im)
    return save(grain(im, 8, 261), "crusher_teeth")


def f_crusher_body(name, accent, seed):
    """Körper x1..15, y0..10 → u2..30, v12..32."""
    im, d = big((58, 64, 74))
    R(d, 2, 12, 30, 32, (66, 72, 84))
    R(d, 2, 12, 30, 14.5, accent)
    R(d, 6, 17, 26, 28, (30, 32, 38))              # Sichtfenster
    for i in range(5):
        x = 7 + i * 4
        d.polygon([(x * K, 28 * K), ((x + 2) * K, 19 * K), ((x + 4) * K, 28 * K)], fill=(150, 156, 166))
    R(d, 6, 17, 26, 19, (20, 22, 26))
    im = down(im)
    bevel(im, 2, 12, 30, 32)
    bevel(im, 6, 17, 26, 28, 0.55, 1.3)
    for x, y in ((3, 15), (28, 15), (3, 30), (28, 30)):
        rivet(im, x, y)
    return save(grain(im, 6, seed), name)


def f_port():
    """Wellen-Anschluss (Flansch mit Loch und Schrauben), volle Fläche."""
    im, d = big((176, 140, 70))
    C(d, 16, 16, 15.5, (190, 156, 82), (110, 84, 40), 1.2)
    C(d, 16, 16, 8, (60, 46, 26))
    C(d, 16, 16, 6, (24, 20, 16))
    R(d, 13, 13, 19, 19, (150, 156, 166))
    R(d, 14, 14, 18, 18, (110, 116, 126))
    for a in range(6):
        ang = a * math.pi / 3
        C(d, 16 + math.cos(ang) * 11.5, 16 + math.sin(ang) * 11.5, 1.6, (90, 70, 36))
        C(d, 16 + math.cos(ang) * 11.5 - 0.4, 16 + math.sin(ang) * 11.5 - 0.4, 0.8, (230, 210, 150))
    return save(grain(down(im), 6, 271), "mech_port")


def f_gauge():
    im, d = big((40, 44, 52))
    C(d, 16, 16, 15, (230, 232, 236), (30, 32, 38), 2)
    for a in range(9):
        ang = math.radians(135 + a * 33.75)
        L(d, 16 + math.cos(ang) * 10, 16 + math.sin(ang) * 10, 16 + math.cos(ang) * 13,
          16 + math.sin(ang) * 13, 1, (40, 40, 44))
    L(d, 16, 16, 24, 9, 1.4, (210, 30, 30))
    C(d, 16, 16, 2, (40, 40, 44))
    return save(down(im), "gauge")


def f_motor_cap():
    im, d = big((58, 64, 74))
    C(d, 16, 16, 12.5, (70, 76, 88), (30, 34, 40), 1.2)
    C(d, 16, 16, 10, (18, 20, 24))
    for a in range(7):
        ang = a * 2 * math.pi / 7
        d.polygon([(16 * K, 16 * K),
                   ((16 + math.cos(ang) * 9.5) * K, (16 + math.sin(ang) * 9.5) * K),
                   ((16 + math.cos(ang + 0.5) * 9.5) * K, (16 + math.sin(ang + 0.5) * 9.5) * K)],
                  fill=(120, 128, 140))
    C(d, 16, 16, 3, (190, 196, 206))
    for i in range(5):                             # Schutzgitter
        L(d, 7, 8 + i * 4, 25, 8 + i * 4, 0.5, (40, 44, 52))
    return save(grain(down(im), 5, 281), "motor_cap")


def f_motor_label():
    """Klemmenkasten: Oberseite + Seiten, volle Fläche."""
    im, d = big((40, 90, 170))
    R(d, 0, 0, 32, 32, (36, 82, 160))
    R(d, 3, 3, 29, 29, (46, 102, 190))
    d.polygon([(18 * K, 4 * K), (9 * K, 18 * K), (15 * K, 18 * K), (13 * K, 28 * K),
               (23 * K, 13 * K), (17 * K, 13 * K)], fill=(255, 214, 40))
    im = down(im)
    bevel(im, 0, 0, 32, 32)
    for x, y in ((1, 1), (29, 1), (1, 29), (29, 29)):
        rivet(im, x, y)
    return save(grain(im, 4, 291), "motor_label")


def f_shaft_end():
    im, d = big((110, 116, 126))
    C(d, 16, 16, 15, (170, 176, 186), (80, 86, 96), 1.5)
    R(d, 14, 2, 18, 9, (70, 74, 82))               # Passfeder-Nut
    C(d, 16, 16, 3, (90, 96, 106))
    return save(grain(down(im), 5, 301), "shaft_end")


def f_saw_blade():
    """Sägeblatt seitlich: Blatt z2..14, y5..16 → u4..28, v0..22."""
    im, d = big((200, 206, 216))
    cx, cy, r = 16, 12, 12
    pts = []
    for i in range(48):
        ang = i * 2 * math.pi / 48
        rr = r if i % 2 == 0 else r - 2
        pts.append(((cx + math.cos(ang) * rr) * K, (cy + math.sin(ang) * rr) * K))
    d.polygon(pts, fill=(200, 206, 216))
    C(d, cx, cy, r - 3, (170, 176, 188))
    C(d, cx, cy, 4, (70, 74, 82))
    C(d, cx, cy, 2, (220, 60, 40))
    for a in range(4):
        ang = a * math.pi / 2 + 0.4
        L(d, cx + math.cos(ang) * 5, cy + math.sin(ang) * 5, cx + math.cos(ang) * 8,
          cy + math.sin(ang) * 8, 0.8, (120, 126, 138))
    return save(grain(down(im), 4, 311), "saw_blade")


def f_saw_edge():
    im = new((210, 216, 226))
    px = im.load()
    for y in range(N):
        for x in range(N):
            if (x + y) % 3 == 0:
                px[x, y] = (140, 146, 156)
    return save(im, "saw_edge")


def f_mill_top():
    im, d = big((128, 124, 118))
    C(d, 16, 16, 15.5, (140, 136, 128), (90, 86, 80), 1)
    for a in range(8):                              # Mahlrillen
        ang = a * math.pi / 4
        L(d, 16 + math.cos(ang) * 4, 16 + math.sin(ang) * 4, 16 + math.cos(ang + 0.5) * 14,
          16 + math.sin(ang + 0.5) * 14, 1, (96, 92, 86))
    C(d, 16, 16, 4, (60, 50, 40))
    im = down(im)
    return save(grain(im, 14, 321), "mill_top")


def f_press_plate():
    im, d = big((120, 126, 136))
    R(d, 0, 0, 32, 32, (110, 116, 126))
    for i in range(0, 32, 4):
        L(d, i, 0, i, 32, 0.4, (90, 96, 106))
        L(d, 0, i, 32, i, 0.4, (90, 96, 106))
    im = down(im)
    bevel(im, 0, 0, 32, 32)
    return save(grain(im, 6, 331), "press_plate")


def f_sorter_body():
    """Körper x1..15, y0..12 → u2..30, v8..32."""
    im, d = big((150, 157, 168))
    R(d, 2, 8, 30, 32, (160, 166, 178))
    for i, c in enumerate([(230, 60, 60), (60, 200, 90), (60, 120, 230)]):
        x = 7 + i * 7
        R(d, x, 12, x + 4, 28, (36, 40, 48))
        R(d, x + 0.8, 13, x + 3.2, 27, c)
        R(d, x + 0.8, 13, x + 1.6, 27, mix(c, (255, 255, 255), 0.4))
    im = down(im)
    bevel(im, 2, 8, 30, 32)
    return save(grain(im, 6, 341, streak=8), "sorter_body")


def f_compressor_tank():
    im = new((196, 52, 44))
    grain(im, 8, 351, streak=8)
    px = im.load()
    for x in range(N):
        for y in range(N):
            if x % 16 in (0, 1):
                px[x, y] = (120, 126, 136) if x % 16 == 0 else (80, 84, 92)
    return save(im, "compressor_tank")


def f_hopper_in():
    im = new((30, 32, 38))
    grain(im, 6, 361)
    return save(im, "m_shadow")


# ------------------------------------------------------------------ Modelle
FACES = ("down", "up", "north", "south", "west", "east")


def auto_uv(face, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {
        "down": [x1, 16 - z2, x2, 16 - z1],
        "up": [x1, z1, x2, z2],
        "north": [16 - x2, 16 - y2, 16 - x1, 16 - y1],
        "south": [x1, 16 - y2, x2, 16 - y1],
        "west": [z1, 16 - y2, z2, 16 - y1],
        "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
    }[face]


def el(f, t, tex, faces=None, full=(), rot=None, skip=(), name=None):
    """tex: Standard-Textur; faces: {Seite: Textur}; full: Seiten mit ganzer Textur (uv 0..16)."""
    faces = faces or {}
    out = {"from": list(f), "to": list(t), "faces": {}}
    if name:
        out["name"] = name
    if rot:
        out["rotation"] = rot
    for fc in FACES:
        if fc in skip:
            continue
        tx = faces.get(fc, tex)
        uv = [0, 0, 16, 16] if fc in full else auto_uv(fc, f, t)
        uv = [max(0, min(16, round(v, 3))) for v in uv]
        e = {"uv": uv, "texture": "#" + tx}
        cull = {"down": f[1] == 0, "up": t[1] == 16, "north": f[2] == 0, "south": t[2] == 16,
                "west": f[0] == 0, "east": t[0] == 16}[fc]
        if cull and not rot:
            e["cullface"] = fc
        out["faces"][fc] = e
    return out


def cyl_x(x1, x2, cy, cz, r, tex, ends=None):
    """Achteckiger Zylinder entlang x (zwei gekreuzte Kästen, der zweite minimal kürzer gegen Flackern)."""
    a = r * 0.42
    return [el((x1, cy - r, cz - a), (x2, cy + r, cz + a), tex, ends or {}),
            el((x1 + 0.02, cy - a, cz - r), (x2 - 0.02, cy + a, cz + r), tex, ends or {})]


def cyl_z(z1, z2, cx, cy, r, tex, ends=None, sides=None):
    a = r * 0.42
    f = dict(sides or {})
    f.update(ends or {})
    return [el((cx - r, cy - a, z1), (cx + r, cy + a, z2), tex, f),
            el((cx - a, cy - r, z1 + 0.02), (cx + a, cy + r, z2 - 0.02), tex, f)]


def cyl_y(y1, y2, cx, cz, r, tex, ends=None):
    a = r * 0.42
    return [el((cx - r, y1, cz - a), (cx + r, y2, cz + a), tex, ends or {}),
            el((cx - a, y1 + 0.02, cz - r), (cx + a, y2 - 0.02, cz + r), tex, ends or {})]


def ports(y=8, size=4, sides=("north", "south", "west", "east"), inset=0, depth=1):
    out = []
    h = size / 2
    for s in sides:
        if s == "north":
            f, t = (8 - h, y - h, inset), (8 + h, y + h, inset + depth)
        elif s == "south":
            f, t = (8 - h, y - h, 16 - inset - depth), (8 + h, y + h, 16 - inset)
        elif s == "west":
            f, t = (inset, y - h, 8 - h), (inset + depth, y + h, 8 + h)
        else:
            f, t = (16 - inset - depth, y - h, 8 - h), (16 - inset, y + h, 8 + h)
        out.append(el(f, t, "steel", {s: "port"}, full=(s,)))
    return out


def model(name, textures, elements, particle):
    tx = {k: "techcore:block/" + v for k, v in textures.items()}
    tx["particle"] = "techcore:block/" + particle
    data = {"parent": "minecraft:block/block", "textures": tx, "elements": elements}
    with open(MOD + name + ".json", "w") as fh:
        json.dump(data, fh, indent=1)
    return data


def all_models():
    M = {}
    base = {"steel": "m_steel", "dark": "m_dark", "hazard": "m_hazard", "copper": "m_copper",
            "brass": "m_brass", "wood": "m_wood", "stone": "m_stone", "rubber": "m_rubber",
            "grill": "m_grill", "pipe": "m_pipe", "port": "mech_port", "shadow": "m_shadow"}

    # ---- Elektromotor (Ausgang vorne = Norden)
    t = dict(base, finv="m_fins_v", finh="m_fins_h", cap="motor_cap", label="motor_label", shaft="shaft_end")
    e = [el((1, 0, 2), (15, 2, 14), "hazard"),
         el((2, 2, 3), (4, 4, 13), "dark"), el((12, 2, 3), (14, 4, 13), "dark")]
    e += cyl_z(3, 15, 8, 8, 6, "dark", ends={"south": "cap"},
               sides={"east": "finv", "west": "finv", "up": "finh", "down": "finh"})
    e += [el((3, 3, 1.5), (13, 13, 3), "brass"),
          el((6, 6, 0), (10, 10, 1.5), "steel", {"north": "shaft"}, full=("north",)),
          el((5, 14, 6), (11, 16, 11), "label", full=("up", "north", "south", "east", "west"))]
    M["motor"] = model("motor", t, e, "motor_front")

    # ---- Handkurbel (Anschluss vorne)
    t = dict(base, shaft="shaft_end")
    e = [el((1, 0, 1), (15, 2, 15), "wood"),
         el((3, 2, 4), (13, 4, 14), "dark"),
         el((4, 4, 3), (12, 12, 13), "dark", {"north": "port", "south": "port"}, full=("north", "south")),
         el((6, 6, 0), (10, 10, 3), "steel", {"north": "shaft"}, full=("north",)),
         el((6.5, 6.5, 13), (9.5, 9.5, 14), "steel"),
         el((7, 7, 14), (9, 15, 15), "steel"),
         el((6.5, 13, 15), (9.5, 16, 16), "wood")]
    M["hand_crank"] = model("hand_crank", t, e, "hand_crank_front")

    # ---- Generator
    t = dict(base, body="generator_body", gauge="gauge")
    e = [el((0, 0, 0), (16, 2, 16), "hazard"),
         el((1, 2, 2), (15, 12, 14), "dark", {s: "body" for s in ("north", "south")}),
         el((2, 2, 1), (14, 11, 2), "grill"), el((2, 2, 14), (14, 11, 15), "grill"),
         el((1, 12, 2), (15, 13, 14), "steel")]
    e[1]["faces"]["east"]["texture"] = "#body"
    e[1]["faces"]["west"]["texture"] = "#body"
    e[1]["faces"]["east"]["uv"] = [2, 4, 14, 14]
    e[1]["faces"]["west"]["uv"] = [2, 4, 14, 14]
    e += cyl_y(13, 16, 11.5, 10.5, 2, "pipe", {"up": "shadow"})
    e += [el((10.5, 15, 9.5), (12.5, 16, 11.5), "dark"),
          el((3, 13, 4), (7, 14, 8), "brass"),
          el((4, 14, 5), (6, 15, 7), "rubber")]
    M["generator"] = model("generator", t, e, "generator")

    # ---- Akku
    t = dict(base, body="battery_body")
    e = [el((1, 0, 1), (15, 1, 15), "dark"),
         el((2, 1, 2), (14, 13, 14), "dark", {s: "body" for s in ("north", "south", "east", "west")}),
         el((1.5, 3, 1.5), (14.5, 4, 14.5), "steel"), el((1.5, 10, 1.5), (14.5, 11, 14.5), "steel"),
         el((3, 13, 3), (13, 14, 13), "rubber"),
         el((4, 14, 6), (6, 16, 8), "steel", {"up": "red"}),
         el((10, 14, 6), (12, 16, 8), "steel", {"up": "rubber"}),
         el((4, 14, 9.5), (12, 15, 10.5), "copper")]
    t["red"] = "m_red"
    M["battery"] = model("battery", t, e, "battery")

    # ---- Solargenerator (Platte geneigt)
    t = dict(base, cells="solar_cells", under="solar_under")
    e = [el((1, 0, 1), (15, 4, 15), "dark", {s: "grill" for s in ("north", "south", "east", "west")}),
         el((0, 0, 0), (16, 1, 16), "hazard"),
         el((6, 4, 6), (10, 8, 10), "steel"),
         el((0, 9, 1), (16, 10.5, 15), "under", {"up": "cells"}, full=("up",),
            rot={"angle": 22.5, "axis": "x", "origin": [8, 9.5, 8]})]
    M["solar_generator"] = model("solar_generator", t, e, "solar_generator")

    # ---- Kontrollterminal (Säule mit 4 Bildschirmen)
    t = dict(base, body="terminal_body", lamp="lamp_green")
    e = [el((1, 0, 1), (15, 3, 15), "dark"),
         el((3, 3, 3), (13, 14, 13), "dark", {s: "body" for s in ("north", "south", "east", "west")}),
         el((2, 14, 2), (14, 15, 14), "steel"),
         el((5, 15, 5), (11, 16, 11), "grill"),
         el((7.5, 15, 7.5), (8.5, 16, 8.5), "lamp")]
    M["terminal"] = model("terminal", t, e, "terminal")

    # ---- Kontrollpult (gestuft, Bildschirm oben, Lampe)
    t = dict(base, side="control_side", top="control_top", lamp="lamp_green")
    e = [el((0, 0, 0), (16, 10, 16), "dark", {s: "side" for s in ("north", "south", "east", "west")}),
         el((1, 10, 1), (15, 12, 15), "steel"),
         el((3, 12, 3), (13, 14, 13), "dark", {"up": "top"}),
         el((7, 14, 7), (9, 16, 9), "lamp")]
    e[2]["faces"]["up"]["uv"] = [3, 3, 13, 13]
    M["control_panel"] = model("control_panel", t, e, "control_panel")

    # ---- Elektroofen
    t = dict(base, body="furnace_body")
    e = [el((1, 0, 1), (15, 13, 15), "steel", {s: "body" for s in ("north", "south", "east", "west")}),
         el((0, 0, 0), (16, 1, 16), "dark"),
         el((0.5, 12, 0.5), (15.5, 13.5, 15.5), "dark")]
    e += cyl_y(13.5, 16, 11.5, 11.5, 2.2, "pipe", {"up": "shadow"})
    e += [el((2, 13.5, 2), (8, 14.5, 8), "grill")]
    M["electric_furnace"] = model("electric_furnace", t, e, "electric_furnace")

    # ---- Zerkleinerer (Strom) und Mechanischer Zerkleinerer: Trichter oben
    def crusher(name, body, accent_tex, particle, with_ports):
        t = dict(base, body=body, teeth="crusher_teeth", accent=accent_tex)
        e = [el((1, 0, 1), (15, 10, 15), "dark", {s: "body" for s in ("north", "south", "east", "west")}),
             el((0, 0, 0), (16, 1, 16), "accent"),
             el((2, 10, 2), (14, 11, 14), "dark", {"up": "teeth"}, full=("up",)),
             el((0, 10, 0), (16, 16, 2), "steel", {"south": "shadow"}),
             el((0, 10, 14), (16, 16, 16), "steel", {"north": "shadow"}),
             el((0, 10, 2), (2, 16, 14), "steel", {"east": "shadow"}),
             el((14, 10, 2), (16, 16, 14), "steel", {"west": "shadow"}),
             ]
        if with_ports:
            e += ports(5, 4)
        return model(name, t, e, particle)

    M["crusher"] = crusher("crusher", "crusher_body_e", "m_hazard", "crusher", False)
    M["mechanical_crusher"] = crusher("mechanical_crusher", "crusher_body_m", "m_brass", "mechanical_crusher", True)

    # ---- Mechanische Presse
    t = dict(base, plate="press_plate")
    e = [el((0, 0, 0), (16, 4, 16), "dark"),
         el((2, 4, 2), (14, 5, 14), "steel", {"up": "plate"}, full=("up",))]
    for x, z in ((0, 0), (13, 0), (0, 13), (13, 13)):
        e.append(el((x, 4, z), (x + 3, 13, z + 3), "hazard"))
    e += [el((0, 13, 0), (16, 16, 16), "dark", {"down": "steel"}),
          el((4, 8, 4), (12, 13, 12), "steel", {"down": "plate"}, full=("down",)),
          el((6, 5, 6), (10, 6, 10), "brass")]
    e += ports(2, 3)
    M["mechanical_press"] = model("mechanical_press", t, e, "mechanical_press")

    # ---- Mechanische Säge
    t = dict(base, blade="saw_blade", edge="saw_edge")
    e = [el((0, 0, 0), (16, 9, 16), "wood"),
         el((0, 9, 0), (16, 10, 16), "steel"),
         el((1, 10, 1), (15, 10.5, 15), "dark"),
]
    for y0, y1, z0, z1 in ((10.5, 12, 2.5, 13.5), (12, 14, 3, 13), (14, 15, 4, 12), (15, 16, 5.5, 10.5)):
        e.append(el((7.5, y0, z0), (8.5, y1, z1), "edge", {"east": "blade", "west": "blade"}))
    e += [el((7, 11, 7), (9, 12, 9), "brass")]
    e += ports(5, 4)
    M["mechanical_saw"] = model("mechanical_saw", t, e, "mechanical_saw")

    # ---- Mechanische Mühle (Mahlsteine)
    t = dict(base, mill="mill_top")
    e = [el((0, 0, 0), (16, 6, 16), "wood")]
    e += cyl_y(6, 10, 8, 8, 7.5, "stone", {"up": "mill"})
    e += cyl_y(10, 13, 8, 8, 6, "stone", {"up": "mill"})
    e += [el((6.5, 13, 6.5), (9.5, 16, 9.5), "wood"),
          el((4, 15, 7.5), (12, 16, 8.5), "dark")]
    e += ports(3, 4)
    M["mechanical_mill"] = model("mechanical_mill", t, e, "mechanical_mill")

    # ---- Getriebe (Rahmen + Anschlüsse an allen Seiten)
    t = dict(base, gb="gearbox")
    e = [el((1, 1, 1), (15, 15, 15), "dark", {s: "gb" for s in FACES})]
    for x in (0, 14):
        for z in (0, 14):
            e.append(el((x, 0, z), (x + 2, 16, z + 2), "hazard"))
    e += ports(8, 6, inset=0, depth=1)
    e += [el((5, 0, 5), (11, 1, 11), "steel", {"down": "port"}, full=("down",)),
          el((5, 15, 5), (11, 16, 11), "steel", {"up": "port"}, full=("up",))]
    M["gearbox"] = model("gearbox", t, e, "gearbox")

    # ---- Kompressor (zwei Tanks + Pumpe + Manometer)
    t = dict(base, tank="compressor_tank", gauge="gauge")
    e = [el((0, 0, 0), (16, 2, 16), "hazard")]
    e += cyl_x(1, 15, 6, 4.5, 3.5, "tank")
    e += cyl_x(1, 15, 6, 11.5, 3.5, "tank")
    e += [el((4, 9, 4), (12, 14, 12), "dark", {s: "grill" for s in ("east", "west")}),
          el((5, 14, 5), (11, 15, 11), "steel")]
    e += [el((6, 15, 6), (10, 16, 10), "steel", {"up": "gauge"}, full=("up",))]
    M["compressor"] = model("compressor", t, e, "compressor")

    # ---- Sortiermaschine (Trichter oben, drei Farbkanäle)
    t = dict(base, body="sorter_body")
    e = [el((1, 0, 1), (15, 12, 15), "steel", {s: "body" for s in ("north", "south", "east", "west")}),
         el((0, 0, 0), (16, 1, 16), "dark"),
         el((2, 12, 2), (14, 13, 14), "shadow"),
         el((0, 12, 0), (16, 16, 2), "dark", {"south": "shadow"}),
         el((0, 12, 14), (16, 16, 16), "dark", {"north": "shadow"}),
         el((0, 12, 2), (2, 16, 14), "dark", {"east": "shadow"}),
         el((14, 12, 2), (16, 16, 14), "dark", {"west": "shadow"})]
    M["sorter"] = model("sorter", t, e, "sorter")
    return M


# ------------------------------------------------------------------ 0.4.0: weitere Blöcke
def f_drill_bit():
    im = new((170, 176, 188))
    px = im.load()
    for y in range(N):
        for x in range(N):
            if (x + y * 2) % 8 < 3:
                px[x, y] = (96, 102, 114)
            elif (x + y * 2) % 8 == 3:
                px[x, y] = (226, 232, 240)
    return save(grain(im, 6, 501), "m_drill")


def f_girder():
    im = new((92, 100, 114))
    grain(im, 8, 511, streak=10)
    px = im.load()
    for x in range(N):
        for y in range(N):
            if x % 8 == 0 or y % 8 == 0:
                px[x, y] = mul(px[x, y], 0.75)
    for x in range(3, N, 8):
        for y in range(3, N, 8):
            rivet(im, x, y)
    return save(im, "m_girder")


def f_arrow(name, col):
    """Großer Pfeil nach oben (Richtung Norden auf der Oberseite), volle Fläche."""
    im, d = big((52, 58, 68))
    R(d, 0, 0, 32, 32, (58, 64, 76))
    d.polygon([(16 * K, 3 * K), (27 * K, 15 * K), (20 * K, 15 * K), (20 * K, 29 * K), (12 * K, 29 * K),
               (12 * K, 15 * K), (5 * K, 15 * K)], fill=mul(col, 0.6))
    d.polygon([(16 * K, 5 * K), (25 * K, 14.5 * K), (19 * K, 14.5 * K), (19 * K, 28 * K), (13 * K, 28 * K),
               (13 * K, 14.5 * K), (7 * K, 14.5 * K)], fill=col)
    im = down(im)
    bevel(im, 0, 0, 32, 32)
    return save(grain(im, 5, 521), name)


def f_crate():
    im = new()
    px = im.load()
    for y in range(N):
        for x in range(N):
            plank = y // 8
            base = [(150, 108, 62), (136, 96, 54), (156, 114, 66), (140, 100, 58)][plank]
            px[x, y] = base
            if y % 8 == 0:
                px[x, y] = (84, 58, 32)
    grain(im, 10, 531, streak=10, vertical=False)
    for i in range(N):                          # Diagonalstrebe
        for w in range(3):
            x = min(N - 1, i + w)
            px[x, N - 1 - i] = (112, 78, 44) if w != 1 else (170, 126, 76)
    bevel(im, 0, 0, 32, 32, 1.2, 0.55)
    return save(im, "m_crate")


def more_models():
    M = {}
    base = {"steel": "m_steel", "dark": "m_dark", "hazard": "m_hazard", "copper": "m_copper",
            "brass": "m_brass", "wood": "m_wood", "stone": "m_stone", "rubber": "m_rubber",
            "grill": "m_grill", "pipe": "m_pipe", "port": "mech_port", "shadow": "m_shadow",
            "yellow": "m_yellow", "blue": "m_blue", "girder": "m_girder"}

    # ---- Mechanischer Arm (vorne = Norden = legt ab, hinten = nimmt)
    t = dict(base)
    e = [el((1, 0, 1), (15, 3, 15), "dark"),
         el((4, 0.5, -0.01), (12, 2.5, 1), "yellow"),
         el((4, 0.5, 15), (12, 2.5, 16.01), "blue")]
    e += cyl_y(3, 5, 8, 8, 5, "brass")
    e += [el((6.5, 5, 6.5), (9.5, 12, 9.5), "steel"),
          el((7, 10, 2), (9, 12, 8), "hazard"),
          el((5.5, 8, 1), (10.5, 10, 4), "dark"),
          el((5.5, 5, 1.5), (6.5, 8, 3.5), "steel"),
          el((9.5, 5, 1.5), (10.5, 8, 3.5), "steel")]
    e += ports(1.5, 3, sides=("west", "east"))
    M["mechanical_arm"] = model("mechanical_arm", t, e, "mechanical_arm_side")

    # ---- Bohrmaschine (Bohrer vorne = Norden); zweites Modell mit drehendem Bohrkopf (bewegte Textur)
    for dname, dtex in (("mechanical_drill", "m_drill"), ("mechanical_drill_running", "m_drill_spin")):
        M[dname] = drill_model(dname, dict(base, drill=dtex, finv="m_fins_v", finh="m_fins_h"))

    # ---- Winde (Seil kommt vorne heraus)
    def winch(name, motor):
        t = dict(base, rope="rope", finv="m_fins_v", finh="m_fins_h", label="motor_label")
        top = 12 if motor else 14
        cy = 6.5 if motor else 8
        r = 4 if motor else 5
        e = [el((0, 0, 1), (16, 2, 15), "dark"),
             el((0, 2, 1), (2, top, 15), "steel"), el((14, 2, 1), (16, top, 15), "steel")]
        e += cyl_x(2, 14, cy, 8, r, "rope")
        e += cyl_x(2, 3, cy, 8, r + 1.5, "dark")
        e += cyl_x(13, 14, cy, 8, r + 1.5, "dark")
        e += [el((6, cy - 1.5, 0), (10, cy + 1.5, 2), "steel", {"north": "port"}, full=("north",))]
        e += ports(cy, 4, sides=("west", "east"))
        if motor:
            e += cyl_x(3, 13, 14, 8, 2, "dark", ends={})
            e += [el((5, 12, 6), (11, 13, 10), "dark"),
                  el((6, 15.5, 6.5), (10, 16, 9.5), "label", full=("up",))]
        return model(name, t, e, name + "_side")

    M["winch"] = winch("winch", False)
    M["motor_winch"] = winch("motor_winch", True)

    # ---- Bauwerksanker (Pfeil vorne), Rahmen-Kanten
    t = dict(base, front="anchor_arrow", side="anchor_side", top="anchor_top")
    e = [el((1, 1, 1), (15, 15, 15), "dark", {"north": "front", "south": "side", "east": "side", "west": "side",
                                             "up": "top", "down": "top"}, full=("north",))]
    e += frame_edges("hazard")
    M["anchor"] = model("anchor", t, e, "anchor_front")

    # ---- Konstruktionsrahmen: offenes Gitter aus Trägern
    t = dict(base)
    e = frame_edges("girder")
    e += [el((7, 0.01, 0.2), (9, 15.99, 1.2), "girder"), el((7, 0.01, 14.8), (9, 15.99, 15.8), "girder"),
          el((0.2, 0.01, 7), (1.2, 15.99, 9), "girder"), el((14.8, 0.01, 7), (15.8, 15.99, 9), "girder")]
    M["frame"] = model("frame", t, e, "frame")

    # ---- Frachtrahmen: Gitter mit Kiste darin
    t = dict(base, crate="m_crate")
    e = frame_edges("girder")
    e += [el((2.5, 0.5, 2.5), (13.5, 12.5, 13.5), "crate", full=("north", "south", "east", "west")),
          el((2, 12.5, 2), (14, 13.5, 14), "dark")]
    M["cargo_frame"] = model("cargo_frame", t, e, "cargo_frame")

    # ---- Hubanschlag: Pfosten mit Warnstreifen und Lampe
    t = dict(base, stripe="lift_stop", lamp="m_red")
    e = [el((2, 0, 2), (14, 2, 14), "dark"),
         el((5, 2, 5), (11, 13, 11), "stripe"),
         el((4, 13, 4), (12, 14, 12), "dark"),
         el((5, 14, 5), (11, 16, 11), "lamp")]
    M["lift_stop"] = model("lift_stop", t, e, "lift_stop")

    # ---- Bohrvortrieb: Gehäuse hinten, zwei Hydraulikzylinder, Schubplatte vorne (Fahrtrichtung = Norden)
    t = dict(base, arrow="anchor_arrow", pipe="m_pipe")
    e = [el((1, 1, 8), (15, 15, 16), "dark", {"up": "arrow"}, full=("up",)),
         el((0, 0, 8), (16, 1, 16), "hazard"),
         el((1, 1, 1), (15, 15, 3), "hazard", {"north": "girder"})]
    for cx in (4.5, 11.5):
        e += cyl_z(3, 8, cx, 8, 2.2, "steel")
        e += cyl_z(6.5, 8, cx, 8, 2.8, "brass")
    e += ports(8, 4, sides=("south",))
    M["drill_advancer"] = model("drill_advancer", t, e, "mechanical_drill_side")

    # ---- Item-Rohr (Mitte + Arm nach Norden, wie beim Kabel)
    t = {"glass": "pipe_glass", "pipe": "m_copper", "brass": "m_brass"}
    M["pipe_core"] = model("pipe_core", t, [el((5, 5, 5), (11, 11, 11), "glass")], "m_copper")
    M["pipe_side"] = model("pipe_side", t, [el((5.5, 5.5, 1), (10.5, 10.5, 5), "glass"),
                                            el((5, 5, 0), (11, 11, 1), "brass")], "m_copper")

    # ---- Entladeblock: Rost oben (dort liegt die Schiene), Pfeile nach unten an den Seiten
    t = dict(base, side="unloader_side", top="m_grill")
    M["unloader"] = model("unloader", t, [el((0, 0, 0), (16, 16, 16), "dark",
                                             {s2: "side" for s2 in ("north", "south", "east", "west")} | {"up": "top"},
                                             full=("north", "south", "east", "west"))],
                          "unloader_side")

    # ---- Telefon (Vorderseite = Norden, Tasten zum Spieler)
    t = dict(base, keys="phone_keys", rubber="m_rubber")
    e = [el((3, 0, 3), (13, 3, 13), "dark"),
         el((4, 3, 4), (12, 3.5, 12), "dark", {"up": "keys"}, full=("up",)),
         el((3.5, 3.5, 10), (12.5, 5, 12.5), "rubber"),
         el((3, 3, 9.5), (5.5, 6, 13), "rubber"),
         el((10.5, 3, 9.5), (13, 6, 13), "rubber"),
         el((12.5, 1, 7), (14, 2, 8), "copper")]
    M["phone"] = model("phone", t, e, "m_dark")

    # ---- PC: Monitor, Gehäuse, Tastatur (Bildschirm nach Norden)
    t = dict(base, screen="pc_screen", case="pc_case", keys="pc_keys")
    e = [el((1, 0, 9), (15, 1, 15), "dark"),                         # Fuß
         el((6, 1, 11), (10, 5, 13), "dark"),                         # Ständer
         el((1, 5, 10), (15, 14, 12), "dark", {"north": "screen"}, full=("north",)),
         el((2, 0, 3), (14, 1, 8), "dark", {"up": "keys"}, full=("up",)),
         el((12, 0, 13), (15, 8, 16), "case", {"north": "case"}, full=("north",))]
    M["computer"] = model("computer", t, e, "pc_case")

    # ---- Funkmast: Gittermast, Antennen, rote Lampe (ragt etwas über den Block hinaus)
    t = dict(base, red="m_red")
    e = [el((3, 0, 3), (13, 2, 13), "dark")]
    for x, z in ((4, 4), (11, 4), (4, 11), (11, 11)):
        e.append(el((x, 2, z), (x + 1, 20, z + 1), "girder"))
    for y in (6, 11, 16):
        e += [el((4, y, 4), (12, y + 1, 5), "girder"), el((4, y, 11), (12, y + 1, 12), "girder"),
              el((4, y, 5), (5, y + 1, 11), "girder"), el((11, y, 5), (12, y + 1, 11), "girder")]
    e += [el((7.5, 20, 7.5), (8.5, 28, 8.5), "steel"),
          el((2, 17, 7), (4, 21, 9), "steel"), el((12, 17, 7), (14, 21, 9), "steel"),
          el((7, 28, 7), (9, 30, 9), "red")]
    M["radio_tower"] = model("radio_tower", t, e, "m_girder")

    # ---- Ladesäule: Säule mit Bildschirm, Stecker und Kabel
    t = dict(base, panel="charger_panel", rubber="m_rubber")
    e = [el((4, 0, 4), (12, 1, 12), "dark"),
         el((5, 1, 6), (11, 16, 11), "steel", {"north": "panel"}, full=("north",)),
         el((4.5, 15, 5.5), (11.5, 16.5, 11.5), "dark"),
         el((11, 7, 7), (12.5, 10, 9), "rubber"),
         el((12, 3, 7.5), (13, 9, 8.5), "rubber")]
    M["charger"] = model("charger", t, e, "m_steel")

    # ---- Elektroauto (Teile für den Renderer, siehe CarRenderer)
    M.update(car_models())

    # ---- Zahnräder: echte Zähne, Achse geht durch (auch als Welle nutzbar), Versatz für den Eingriff
    for size in ("small", "large"):
        for spin in (False, True):
            for alt in (False, True):
                name = "gear_%s_%s%s" % (size, "spin" if spin else "still", "_alt" if alt else "")
                M[name] = gear_model(name, size, spin, alt)

    # ---- Kabelanschluss: kleiner Sockel + Porzellan-Isolator mit Rillen + Kupferkappe (zeigt nach oben)
    t = dict(base, ceramic="m_ceramic")
    e = [el((6, 0, 6), (10, 1, 10), "dark")]
    e += cyl_y(1, 2, 8, 8, 1.7, "ceramic")
    e += cyl_y(2, 2.7, 8, 8, 1.2, "ceramic")
    e += cyl_y(2.7, 3.7, 8, 8, 1.7, "ceramic")
    e += cyl_y(3.7, 4.4, 8, 8, 1.2, "ceramic")
    e += cyl_y(4.4, 5.4, 8, 8, 1.5, "ceramic")
    e += cyl_y(5.4, 6.4, 8, 8, 0.9, "copper")
    M["cable_connector"] = model("cable_connector", t, e, "m_ceramic")
    return M


def drill_model(name, t):
    e = [el((1, 0, 4), (15, 2, 16), "hazard"),
         el((2, 2, 5), (14, 14, 16), "dark", {"east": "finv", "west": "finv", "up": "finh"}),
         el((3, 3, 4), (13, 13, 5), "steel"),
         el((4, 4, 3), (12, 12, 4), "drill"),
         el((5, 5, 2), (11, 11, 3), "drill"),
         el((6, 6, 1), (10, 10, 2), "drill"),
         el((7, 7, 0), (9, 9, 1), "drill")]
    e += ports(8, 4, sides=("south",))   # Antriebswelle nur von hinten
    return model(name, t, e, "mechanical_drill_side")


def f_drill_spin():
    """Bewegter Bohrkopf: 8 Bilder, die Spirale wandert weiter."""
    frames = 8
    im = Image.new("RGB", (N, N * frames))
    px = im.load()
    for f in range(frames):
        for y in range(N):
            for x in range(N):
                k = (x + y * 2 + f) % 8
                c = (96, 102, 114) if k < 3 else (226, 232, 240) if k == 3 else (170, 176, 188)
                n = (hsh(x, y, 601) - 0.5) * 6
                px[x, y + f * N] = tuple(cl(v + n) for v in c)
    im.save(TEX + "m_drill_spin.png")
    with open(TEX + "m_drill_spin.png.mcmeta", "w") as fh:
        json.dump({"animation": {"frametime": 1}}, fh)


def f_ceramic():
    im = new((226, 224, 214))
    grain(im, 6, 701)
    px = im.load()
    for y in range(N):
        for x in range(N):
            if (x + y) % 11 == 0:
                px[x, y] = (246, 246, 240)   # Glanz
    return save(im, "m_ceramic")


def f_drum_item():
    """Item-Bild der Kabeltrommel: Holzspule mit aufgewickeltem Kabel (16x16)."""
    k = 8
    img = Image.new("RGBA", (16 * k, 16 * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([1 * k, 1 * k, 15 * k, 15 * k], fill=(122, 86, 50, 255))            # Holzscheibe
    d.ellipse([2 * k, 2 * k, 14 * k, 14 * k], fill=(150, 108, 64, 255))
    for i, r in enumerate((5.6, 4.8, 4.0, 3.2)):                                    # Kabelwicklung
        c = (40, 34, 30, 255) if i % 2 == 0 else (64, 54, 46, 255)
        d.ellipse([(8 - r) * k, (8 - r) * k, (8 + r) * k, (8 + r) * k], fill=c)
    d.ellipse([5.8 * k, 5.8 * k, 10.2 * k, 10.2 * k], fill=(196, 120, 58, 255))      # Kupferkern
    d.ellipse([7 * k, 7 * k, 9 * k, 9 * k], fill=(90, 62, 36, 255))                  # Achse
    d.line([(11 * k, 11 * k), (15.5 * k, 15.5 * k)], fill=(40, 34, 30, 255), width=int(1.3 * k))   # loses Ende
    d.rectangle([14.3 * k, 14.3 * k, 15.8 * k, 15.8 * k], fill=(196, 120, 58, 255))
    img = img.resize((16, 16), Image.LANCZOS)
    px = img.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            px[x, y] = (r, g, b, 255 if a > 110 else 0)
    os.makedirs(ROOT + "textures/item", exist_ok=True)
    img.save(ROOT + "textures/item/cable_drum.png")


def gear_model(name, size, spin, alt):
    """Zahnrad mit Achse Y. small: 8 Zähne, Spitzen bei Radius 8 (berührt Nachbarn genau);
    large: 16 Zähne, Spitzen bei Radius 11 (ragt etwas über den Block hinaus, wie bei großen Zahnrädern üblich).
    alt: Zähne um einen halben Zahn versetzt, Drehung andersherum."""
    small = size == "small"
    face = "gear_%s_%s" % (size, ("spin_rev" if alt else "spin") if spin else "still")
    t = {"axle": "shaft_spin" if spin else "shaft_still", "face": face, "tooth": "m_brass", "dark": "m_dark"}
    tip = 8 if small else 11
    body = 5.5 if small else 8.5
    e = [el((6.5, 0, 6.5), (9.5, 16, 9.5), "axle")]
    a = body * 0.42
    e.append(el((8 - body, 5.5, 8 - a), (8 + body, 10.5, 8 + a), "tooth", {"up": "face", "down": "face"}))
    e.append(el((8 - a, 5.52, 8 - body), (8 + a, 10.48, 8 + body), "tooth", {"up": "face", "down": "face"}))
    if small:
        angles = [(-22.5, "x"), (-22.5, "z"), (22.5, "x"), (22.5, "z")] if alt else \
                 [(0, "x"), (0, "z"), (45, "x"), (45, "z")]
    else:
        angles = [(0, "x"), (22.5, "x"), (45, "x"), (-22.5, "x"), (-45, "x"), (0, "z"), (22.5, "z"), (-22.5, "z")]
        # Ein halber Zahn wären 11,25 Grad; Minecraft erlaubt nur 22,5er-Schritte. Großes Rad: kein Versatz.
    w = 1.25
    for i, (ang, ax) in enumerate(angles):
        y0, y1 = 6 + 0.01 * i, 10 - 0.01 * i
        if ax == "x":
            f, to = (8 - tip, y0, 8 - w), (8 + tip, y1, 8 + w)
        else:
            f, to = (8 - w, y0, 8 - tip), (8 + w, y1, 8 + tip)
        rot = {"angle": ang, "axis": "y", "origin": [8, 8, 8]} if ang else None
        e.append(el(f, to, "tooth", rot=rot))
    e.append(el((6, 10.5, 6), (10, 11, 10), "dark"))
    e.append(el((6, 5, 6), (10, 5.5, 10), "dark"))
    return model(name, t, e, "gear_%s_still" % size)


def reverse_animation(src, dst):
    """Gleiche Animation, Bilder in umgekehrter Reihenfolge (dreht andersherum)."""
    im = Image.open(TEX + src + ".png").convert("RGBA")
    n = im.height // im.width
    out = Image.new("RGBA", im.size)
    for f in range(n):
        frame = im.crop((0, f * im.width, im.width, (f + 1) * im.width))
        out.paste(frame, (0, (n - 1 - f) * im.width))
    out.save(TEX + dst + ".png")
    meta = TEX + src + ".png.mcmeta"
    if os.path.exists(meta):
        with open(meta) as fh, open(TEX + dst + ".png.mcmeta", "w") as out_meta:
            out_meta.write(fh.read())


def f_pipe_glass():
    im, d = big((40, 60, 70))
    R(d, 0, 0, 32, 32, (196, 120, 58))                  # Kupferrand
    R(d, 3, 3, 29, 29, (34, 70, 82))                    # dunkles Glas
    L(d, 5, 26, 26, 5, 1.2, (110, 170, 190))            # Glanz
    L(d, 9, 27, 27, 9, 0.6, (80, 130, 150))
    im = down(im)
    bevel(im, 0, 0, 32, 32)
    return save(grain(im, 5, 801), "pipe_glass")


def f_unloader_side():
    im, d = big((52, 58, 68))
    R(d, 0, 0, 32, 32, (58, 64, 76))
    d.polygon([(16 * K, 29 * K), (27 * K, 17 * K), (20 * K, 17 * K), (20 * K, 4 * K), (12 * K, 4 * K),
               (12 * K, 17 * K), (5 * K, 17 * K)], fill=(240, 150, 30))
    R(d, 6, 26, 26, 28, (236, 186, 30))
    im = down(im)
    bevel(im, 0, 0, 32, 32)
    return save(grain(im, 5, 811), "unloader_side")


def f_phone_keys():
    im, d = big((40, 44, 52))
    R(d, 6, 3, 26, 9, (20, 60, 70))                     # kleines Display
    R(d, 7, 4, 18, 6, (90, 240, 230))
    for r in range(4):
        for c in range(3):
            x, y = 8 + c * 6, 12 + r * 4.6
            R(d, x, y, x + 4.2, y + 3.4, (210, 214, 222) if (r, c) != (3, 1) else (60, 200, 90))
    im = down(im)
    return save(grain(im, 4, 821), "phone_keys")


def car_models():
    """Vorderwagen und Heck je 2 Blöcke breit (x 0..32) und 2,25 Blöcke lang (z -4..32), dazu ein Rad.
    Vorne ist +z. Beim Vorderwagen ist z=-4 die Mitte des Autos, beim Heck ist z=-4 das hintere Ende."""
    M = {}
    t = {"paint": "car_paint", "glass": "car_glass", "light": "car_light", "tail": "car_tail",
         "dark": "m_dark", "rubber": "m_rubber", "chrome": "m_steel"}
    # Vorderwagen
    e = [el((1, 2, -4), (31, 9, 28), "paint"),                          # Unterteil
         el((1.5, 9, -4), (30.5, 11, 24), "paint"),                     # Gürtellinie
         el((2, 11, 6), (30, 12, 27), "paint"),                         # Motorhaube flach
         el((2, 9, 24), (30, 11.5, 30), "paint"),                       # Haubenspitze
         el((2, 2.5, 28), (30, 9.5, 32), "paint"),                      # Front
         el((3, 8.5, 31.6), (10, 10, 32.2), "light"), el((22, 8.5, 31.6), (29, 10, 32.2), "light"),
         el((10, 3, 31.8), (22, 6, 32.3), "dark"),                      # Lufteinlass
         el((3, 11, -4), (29, 15, 6), "glass"),                         # Frontscheibe unten
         el((4, 15, -4), (28, 18, 1), "glass"),                         # Frontscheibe oben
         el((4.5, 18, -4), (27.5, 19.5, -1), "glass"),                  # Glasdach
         el((-0.5, 12, 3), (1.5, 13.5, 6), "paint"), el((30.5, 12, 3), (32.5, 13.5, 6), "paint"),  # Spiegel
         el((0.6, 1.5, 17), (1.2, 10.5, 28), "dark"), el((30.8, 1.5, 17), (31.4, 10.5, 28), "dark"),  # Radkasten
         el((0.8, 9.5, -4), (31.2, 10, 28), "chrome")]                  # Zierleiste
    for item in e:                       # Minecraft erlaubt nur Koordinaten bis 32: um 1 Pixel verschieben
        item["from"] = [item["from"][0] - 1, item["from"][1], item["from"][2] - 1]
        item["to"] = [item["to"][0] - 1, item["to"][1], item["to"][2] - 1]
        for fc, data in item["faces"].items():
            data["uv"] = [max(0, min(16, v)) for v in auto_uv(fc, item["from"], item["to"])] \
                if data["uv"] != [0, 0, 16, 16] else data["uv"]
    M["car_front"] = model("car_front", t, e, "car_paint")
    # Heck
    e = [el((1, 2, 0), (31, 9, 32), "paint"),
         el((1.5, 9, 2), (30.5, 11, 32), "paint"),
         el((2, 11, 0), (30, 13, 9), "paint"),                          # Kofferraum
         el((2, 2.5, -4), (30, 9.5, 0), "paint"),                       # Heckschürze
         el((2, 9, -4), (30, 11, 2), "paint"),
         el((2.5, 9.6, -4.3), (29.5, 10.6, -3.6), "tail"),             # Rücklicht-Leiste
         el((3, 13, 9), (29, 15, 32), "glass"),                         # Heckscheibe unten
         el((4, 15, 14), (28, 18, 32), "glass"),                        # Heckscheibe oben
         el((4.5, 18, 20), (27.5, 19.5, 32), "glass"),                  # Glasdach
         el((0.6, 1.5, 0), (1.2, 10.5, 11), "dark"), el((30.8, 1.5, 0), (31.4, 10.5, 11), "dark"),
         el((0.8, 9.5, 0), (31.2, 10, 32), "chrome")]
    M["car_rear"] = model("car_rear", t, e, "car_paint")
    # Rad (Achse = x, Mitte 8/8/8, Radius 6)
    t2 = {"tire": "m_rubber", "rim": "car_rim"}
    e = cyl_x(5, 11, 8, 8, 6, "tire", ends={"west": "rim", "east": "rim"})
    M["car_wheel"] = model("car_wheel", t2, e, "m_rubber")
    return M


def f_car_textures():
    im = new((196, 26, 34))                              # Mehrschicht-Rot
    px = im.load()
    for y in range(N):
        for x in range(N):
            f = 1.0 + 0.18 * (1 - y / N) + (hsh(x, y, 901) - 0.5) * 0.05
            px[x, y] = mul((196, 26, 34), f)
    save(im, "car_paint")
    im, d = big((14, 18, 26))
    L(d, 2, 30, 30, 2, 2, (60, 80, 110))
    L(d, 8, 30, 30, 8, 0.8, (40, 56, 80))
    save(grain(down(im), 3, 902), "car_glass")
    save(grain(new((246, 248, 255)), 4, 903), "car_light")
    save(grain(new((230, 20, 30)), 6, 904), "car_tail")
    im, d = big((40, 40, 44))
    C(d, 16, 16, 15.5, (30, 30, 34))
    C(d, 16, 16, 11, (190, 196, 206))
    for a in range(5):
        ang = a * 2 * math.pi / 5
        L(d, 16, 16, 16 + math.cos(ang) * 10, 16 + math.sin(ang) * 10, 2.2, (120, 126, 136))
    C(d, 16, 16, 3, (60, 64, 72))
    save(down(im), "car_rim")


def f_pc_textures():
    im, d = big((20, 26, 36))
    R(d, 0, 0, 32, 32, (34, 38, 46))
    R(d, 2, 2, 30, 26, (16, 40, 70))
    R(d, 2, 2, 30, 5, (40, 90, 160))                      # Titelleiste
    for i, c in enumerate([(240, 190, 32), (90, 240, 230), (60, 200, 90), (230, 80, 80)]):
        R(d, 4, 7 + i * 4.5, 7, 10 + i * 4.5, c)          # App-Symbole
    R(d, 10, 8, 28, 24, (30, 60, 100))
    R(d, 12, 22, 16, 23, (90, 240, 230))
    save(grain(down(im), 3, 911), "pc_screen")
    im, d = big((52, 58, 68))
    for i in range(6):
        R(d, 6, 4 + i * 3, 26, 5 + i * 3, (30, 34, 40))
    C(d, 16, 26, 2, (60, 230, 110))
    save(grain(down(im), 4, 912), "pc_case")
    im, d = big((40, 44, 52))
    for r in range(4):
        for c in range(10):
            R(d, 2 + c * 2.9, 4 + r * 6, 4.4 + c * 2.9, 8.5 + r * 6, (200, 204, 212))
    save(grain(down(im), 3, 913), "pc_keys")
    im, d = big((150, 157, 168))
    R(d, 4, 3, 28, 14, (12, 30, 34))
    R(d, 6, 5, 20, 8, (60, 230, 110))
    R(d, 6, 10, 14, 12, (90, 240, 230))
    C(d, 16, 22, 4, (60, 230, 110))
    d.polygon([(17 * K, 18 * K), (13 * K, 23 * K), (16 * K, 23 * K), (15 * K, 27 * K), (19 * K, 21 * K),
               (16 * K, 21 * K)], fill=(255, 220, 40))
    save(grain(down(im), 4, 914), "charger_panel")


def frame_edges(tex):
    """12 Kanten eines Würfels, 2 Pixel dick."""
    e = []
    for x in (0, 14):
        for z in (0, 14):
            e.append(el((x, 0, z), (x + 2, 16, z + 2), tex))
    for y in (0, 14):
        for z in (0, 14):
            e.append(el((2, y, z), (14, y + 2, z + 2), tex))
        for x in (0, 14):
            e.append(el((x, y, 2), (x + 2, y + 2, 14), tex))
    return e


def slope_models():
    """Rampen für Förderband und Schiene (gekippte Platte wie bei Vanilla-Schienen, darunter Stufen)."""
    M = {}
    for name, angle, steps in (("conveyor_up", 45, ((0, 4, 12), (4, 8, 8), (8, 12, 4))),
                               ("conveyor_down", -45, ((12, 16, 12), (8, 12, 8), (4, 8, 4)))):
        t = {"top": "conveyor_top", "side": "conveyor_side", "dark": "m_dark"}
        e = [el((0, 0, 0), (16, 1, 16), "dark")]
        for z0, z1, h in steps:
            e.append(el((0.5, 1, z0), (15.5, h, z1), "dark"))
        ramp = el((0, 8, 0), (16, 9.5, 16), "side", {"up": "top"},
                  rot={"angle": angle, "axis": "x", "origin": [8, 9, 8], "rescale": True})
        ramp["faces"]["up"]["uv"] = [0, 0, 16, 16]
        e.append(ramp)
        M[name] = model(name, t, e, "conveyor_side")
    t = {"top": "rail_top", "side": "rail_side"}
    ramp = el((0, 9, 0), (16, 10, 16), "side", {"up": "top"},
              rot={"angle": 45, "axis": "x", "origin": [8, 9, 8], "rescale": True})
    ramp["faces"]["up"]["uv"] = [0, 0, 16, 16]
    M["rail_slope"] = model("rail_slope", t, [ramp], "rail_side")
    return M


def main():
    for fn in (m_steel, m_dark, m_hazard, m_copper, m_brass, m_wood, m_stone, m_rubber, m_grill, m_pipe,
               f_solar, f_solar_under, f_generator, f_battery, f_terminal, f_control_side, f_control_top, f_lamp,
               f_furnace, f_crusher_teeth, f_port, f_gauge, f_motor_cap, f_motor_label, f_shaft_end,
               f_saw_blade, f_saw_edge, f_mill_top, f_press_plate, f_sorter_body, f_compressor_tank, f_hopper_in):
        fn()
    m_fins(True)
    m_fins(False)
    m_paint("m_red", (200, 50, 44), 401)
    f_crusher_body("crusher_body_e", (236, 186, 30), 371)
    f_crusher_body("crusher_body_m", (190, 156, 82), 372)
    m_paint("m_yellow", (236, 186, 30), 402)
    m_paint("m_blue", (52, 110, 220), 403)
    f_drill_bit()
    f_drill_spin()
    reverse_animation("gear_small_spin", "gear_small_spin_rev")
    f_pipe_glass()
    f_car_textures()
    f_pc_textures()
    f_unloader_side()
    f_phone_keys()
    reverse_animation("gear_large_spin", "gear_large_spin_rev")
    f_ceramic()
    f_drum_item()
    f_girder()
    f_crate()
    f_arrow("anchor_arrow", (240, 190, 32))
    ms = all_models()
    ms.update(more_models())
    ms.update(slope_models())
    return ms


if __name__ == "__main__":
    ms = main()
    print("Modelle:", len(ms))
