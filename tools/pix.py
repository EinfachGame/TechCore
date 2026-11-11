"""Pixel-Art-Helfer für TechCore-Texturen (ab 0.14.1).

Formen werden 4x groß als Maske gezeichnet, auf Zielgröße verkleinert und dann
pixelgenau schattiert: Licht oben links, Schatten unten rechts, dunkle Kontur.
So sehen Items und Maschinenfronten aus wie Vanilla-Texturen statt wie flache Icons.
"""
import random

from PIL import Image, ImageDraw

SCALE = 4


def clamp(v):
    return max(0, min(255, int(v)))


def mul(c, f):
    return tuple(clamp(x * f) for x in c[:3])


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


def light(c, t=0.3):
    return mix(c, (255, 255, 255), t)


def mask(size, draw):
    """draw(d, s) zeichnet weiß auf eine size*4-Fläche; s = Faktor 4 zum Umrechnen."""
    big = Image.new("L", (size * SCALE, size * SCALE), 0)
    draw(ImageDraw.Draw(big), SCALE)
    small = big.resize((size, size), Image.BOX)
    px = small.load()
    return {(x, y) for y in range(size) for x in range(size) if px[x, y] >= 110}


def rect(x0, y0, x1, y1):
    """Pixel-Rechteck als Maske (Ende exklusiv)."""
    return {(x, y) for y in range(y0, y1) for x in range(x0, x1)}


def put(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), tuple(c[:3]) + (255,) if im.mode == "RGBA" else tuple(c[:3]))


def shade(im, m, base, seed=1, outline=0.32, hi=0.32, lo=0.62, noise=7, grad=0.14, shadow=None):
    """Füllt Maske m schattiert; outline=None lässt die Kontur weg. shadow=(dx,dy,farbe) wirft Schlagschatten."""
    rnd = random.Random(seed)
    if not m:
        return
    ys = [p[1] for p in m]
    top, bot = min(ys), max(ys)
    h = max(1, bot - top)
    if shadow:
        dx, dy, sc = shadow
        for (x, y) in m:
            q = (x + dx, y + dy)
            if q not in m:
                put(im, q[0], q[1], sc)
    if outline is not None:
        oc = mul(base, outline)
        for (x, y) in m:
            for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if q not in m:
                    put(im, q[0], q[1], oc)
    for (x, y) in m:
        f = 1 + grad * (0.5 - (y - top) / h)
        c = mul(base, f)
        n = rnd.randint(-noise, noise)
        c = tuple(clamp(v + n) for v in c)
        if (x, y - 1) not in m or (x - 1, y) not in m:
            c = light(c, hi)
        elif (x, y + 1) not in m or (x + 1, y) not in m:
            c = mul(c, lo)
        put(im, x, y, c)


def item(path, layers, size=16):
    """layers: Liste (maske, farbe, optionen). Speichert ein 16x16-RGBA-Item."""
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for lay in layers:
        m, c = lay[0], lay[1]
        opts = lay[2] if len(lay) > 2 else {}
        shade(im, m, c, **opts)
    im.save(path)
    return im


# ---------------------------------------------------------------- Maschinenfronten (32x32)
CASE = (74, 80, 90)
CASE_DARK = (40, 44, 51)
SCREEN = (22, 25, 30)


def casing(base=CASE, seed=5):
    """Dunkles Maschinengehäuse mit Rahmen, Fase und Nieten."""
    rnd = random.Random(seed)
    im = Image.new("RGB", (32, 32), base)
    for y in range(32):
        for x in range(32):
            n = rnd.randint(-5, 5) + (2 if (x + y * 3) % 7 == 0 else 0)
            im.putpixel((x, y), tuple(clamp(v + n) for v in base))
    for i in range(32):  # Außenkante
        for p in ((i, 0), (i, 31), (0, i), (31, i)):
            im.putpixel(p, mul(base, 0.45))
    for i in range(1, 31):  # Fase
        im.putpixel((i, 1), light(base, 0.28))
        im.putpixel((1, i), light(base, 0.22))
        im.putpixel((i, 30), mul(base, 0.7))
        im.putpixel((30, i), mul(base, 0.7))
    for (x, y) in ((3, 3), (28, 3), (3, 28), (28, 28)):
        rivet(im, x, y, base)
    return im


def rivet(im, x, y, base=CASE):
    im.putpixel((x, y), light(base, 0.55))
    im.putpixel((x + 1, y), mul(base, 1.1))
    im.putpixel((x, y + 1), mul(base, 1.0))
    im.putpixel((x + 1, y + 1), mul(base, 0.5))


def inset(im, x0, y0, x1, y1, c=SCREEN):
    """Vertieftes Fenster: dunkle Kante oben/links, helle Kante unten/rechts."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            im.putpixel((x, y), c)
    for x in range(x0 - 1, x1 + 1):
        put(im, x, y0 - 1, (14, 15, 18))
        put(im, x, y1, light(CASE, 0.25))
    for y in range(y0 - 1, y1 + 1):
        put(im, x0 - 1, y, (14, 15, 18))
        put(im, x1, y, light(CASE, 0.18))
    for x in range(x0, x1):  # Innenschatten
        put(im, x, y0, mul(c, 0.55))
    for y in range(y0, y1):
        put(im, x0, y, mul(c, 0.55))


def hazard(im, y0=26, y1=29, x0=4, x1=28):
    for y in range(y0, y1):
        for x in range(x0, x1):
            put(im, x, y, (236, 184, 40) if ((x + y) // 2) % 2 == 0 else (30, 30, 32))
    for x in range(x0, x1):
        put(im, x, y0 - 1, (20, 20, 22))
        put(im, x, y1, light(CASE, 0.2))


def glow(im, cx, cy, c, r=2.5):
    """Weicher Leuchtpunkt (LED)."""
    for y in range(int(cy - r - 2), int(cy + r + 3)):
        for x in range(int(cx - r - 2), int(cx + r + 3)):
            if not (0 <= x < 32 and 0 <= y < 32):
                continue
            d = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
            if d <= r:
                put(im, x, y, light(c, 0.45) if d < r * 0.45 else c)
            elif d <= r + 1.6:
                old = im.getpixel((x, y))[:3]
                put(im, x, y, mix(old, c, 0.35 * (1 - (d - r) / 1.6)))
