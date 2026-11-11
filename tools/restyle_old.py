#!/usr/bin/env python3
"""Überträgt den neuen Materialstil (Korn, Kratzer, blaugrauer Farbton aus m_dark/m_steel) auf ältere Texturen.

Nur fast graue Pixel werden ersetzt: Helligkeit, Kanten und Schatten der alten Textur bleiben erhalten, bunte
Symbole (Pfeile, Lampen, Warnfarben) bleiben unverändert. Läuft nur auf Dateien, die noch nicht umgestellt sind.
Aufruf vom Projektordner:  python3 -I tools/restyle_old.py
"""
import colorsys
import os
import sys

from PIL import Image

TEX = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "src/main/resources/assets/techcore/textures/block/")

NAMES = ["belt_inlet_top", "belt_outlet_top", "cable", "cart_front", "cart_side", "cart_top",
         "control_conveyor_top_1", "control_conveyor_top_2", "control_conveyor_top_3", "conveyor_side", "conveyor_top",
         "crane_arm", "curve_rail_top", "drive_rail_top_1", "drive_rail_top_2", "drive_rail_top_3", "end_stop_bumper",
         "end_stop_top", "filter_switch_top", "gear_large_spin", "gear_large_still", "gear_small_spin",
         "gear_small_still", "gearbox", "hook", "item_shaft_down", "item_shaft_up", "load_platform_side",
         "load_platform_top", "rail_side", "rail_top", "ring_clutch", "ring_reverser", "ring_speedometer",
         "shaft_spin", "shaft_still", "splitter_top", "station_top", "stop_rail_top", "strong_cable",
         "switch_left_top", "switch_right_top", "trolley", "anchor_side", "anchor_top"]


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def restyle(name, dark, steel):
    path = TEX + name + ".png"
    im = Image.open(path).convert("RGBA")
    px = im.load()
    dp, sp = dark.load(), steel.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a < 10:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s > 0.22:
                continue
            l = lum((r, g, b))
            mat = sp[x % 32, y % 32] if l > 120 else dp[x % 32, y % 32]
            ml = max(1.0, lum(mat))
            f = l / ml
            out = tuple(max(0, min(255, int(mat[i] * f))) for i in range(3))
            # weiche Mischung, damit Kanten und Linien klar bleiben
            out = tuple(int(out[i] * 0.7 + (r, g, b)[i] * 0.3) for i in range(3))
            px[x, y] = out + (a,)
    im.save(path)


BELTS = ["belt_inlet_top", "belt_outlet_top", "control_conveyor_top_1", "control_conveyor_top_2",
         "control_conveyor_top_3", "conveyor_top", "filter_switch_top", "splitter_top"]
RAILS = ["curve_rail_top", "drive_rail_top_1", "drive_rail_top_2", "drive_rail_top_3", "end_stop_top", "rail_top",
         "station_top", "stop_rail_top", "switch_left_top", "switch_right_top"]


def overlay(name, kind):
    """Förderbänder: Gummiband mit Querrillen. Schienen: Schotterbett mit Steinchen."""
    path = TEX + name + ".png"
    im = Image.open(path).convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s > 0.22 or lum((r, g, b)) > 105 or x < 2 or x > 29 or y < 1 or y > 30:
                continue
            if kind == "belt":
                k = y % 4
                f = (0.55, 1.25, 0.95, 0.85)[k]
                c = (int(40 * f), int(42 * f), int(48 * f))
            else:
                n = ((x * 73856093) ^ (y * 19349663)) % 100
                base = (78, 74, 70) if n < 40 else (98, 94, 88) if n < 70 else (58, 56, 54) if n < 90 else (124, 118, 110)
                c = base
            px[x, y] = c + (a,)
    im.save(path)


def main():
    dark = Image.open(TEX + "m_dark.png").convert("RGB")
    steel = Image.open(TEX + "m_steel.png").convert("RGB")
    if "--nur-muster" not in sys.argv:
        for n in NAMES:
            restyle(n, dark, steel)
    for n in BELTS:
        overlay(n, "belt")
    for n in RAILS:
        overlay(n, "rail")
    print("umgestellt:", len(NAMES), "Bänder:", len(BELTS), "Schienen:", len(RAILS))


if __name__ == "__main__":
    main()
