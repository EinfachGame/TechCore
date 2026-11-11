#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Rezepte und Texte für Produktion, Steuerung, Flüssigkeit, Züge (TechCore 0.14).

Aufruf vom Projektordner aus:  python3 -I tools/gen_factory.py   (danach tools/gen_guide.py)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402
from PIL import Image, ImageDraw, ImageFont  # noqa: E402

S = G.S
el = S.el
A, D, MOD = G.A, G.D, G.MOD
wj, rj = G.wj, G.rj
fill, save = G.fill, G.save
STEEL, DARK, DARKER, BRASS, YELLOW, GREEN, RED, BLUE = (G.STEEL, G.DARK, G.DARKER, G.BRASS, G.YELLOW, G.GREEN,
                                                         G.RED, G.BLUE)
LIT = (255, 60, 40)
OFF = (110, 30, 25)
STEELC = (120, 128, 140)
BRONZE = (205, 127, 50)


# ====================================================================== Gegenstände
def items():
    def dust(color):
        def draw(d):
            d.polygon([(8, 52), (20, 30), (32, 20), (44, 30), (56, 52)], fill=color + (255,))
            dark = tuple(max(0, c - 40) for c in color)
            for (x, y) in ((20, 44), (30, 36), (40, 46), (34, 28), (26, 50), (46, 40)):
                d.rectangle((x, y, x + 3, y + 3), fill=dark + (255,))
        return draw

    def ingot(color):
        def draw(d):
            hi = tuple(min(255, c + 50) for c in color)
            lo = tuple(max(0, c - 50) for c in color)
            d.polygon([(6, 40), (18, 26), (58, 26), (46, 40)], fill=hi + (255,))
            d.polygon([(6, 40), (46, 40), (46, 50), (6, 50)], fill=color + (255,))
            d.polygon([(46, 40), (58, 26), (58, 36), (46, 50)], fill=lo + (255,))
        return draw

    G.item16("steel_blend", dust((110, 112, 118)))
    G.item16("bronze_blend", dust(BRONZE))
    G.item16("steel_ingot", ingot(STEELC))
    G.item16("bronze_ingot", ingot(BRONZE))

    def sheet(d):
        d.polygon([(4, 44), (24, 20), (60, 20), (40, 44)], fill=(170, 176, 186, 255))
        d.polygon([(4, 44), (40, 44), (40, 48), (4, 48)], fill=(100, 106, 116, 255))
        d.line((14, 38, 44, 26), fill=(205, 210, 218, 255), width=2)
    G.item16("steel_sheet", sheet)

    def gear(color):
        def draw(d):
            import math
            pts = []
            for i in range(16):
                a = i * math.pi / 8
                r = 28 if i % 2 == 0 else 21
                pts.append((32 + r * math.cos(a), 32 + r * math.sin(a)))
            d.polygon(pts, fill=color + (255,))
            d.ellipse((24, 24, 40, 40), fill=(40, 40, 44, 255))
        return draw
    G.item16("bronze_gear", gear(BRONZE))

    def part(d):
        d.rectangle((8, 30, 56, 54), fill=(150, 156, 166, 255))
        d.rectangle((8, 30, 56, 34), fill=(190, 196, 204, 255))
        gear(BRONZE)(d)
        d.rectangle((12, 46, 16, 50), fill=(60, 60, 64, 255))
        d.rectangle((48, 46, 52, 50), fill=(60, 60, 64, 255))
    G.item16("machine_part", part)

    def board(d):
        d.rectangle((6, 12, 58, 52), fill=(30, 122, 60, 255))
        d.rectangle((24, 22, 40, 38), fill=(40, 44, 52, 255))
        d.rectangle((44, 18, 54, 24), fill=(30, 30, 34, 255))
        d.rectangle((10, 42, 20, 48), fill=(239, 83, 80, 255))
        for y in (16, 30, 46):
            d.line((8, y, 22, y), fill=(201, 130, 43, 255), width=2)
    G.item16("control_board", board)

    def box(d):
        d.polygon([(8, 22), (32, 12), (56, 22), (32, 32)], fill=(214, 170, 110, 255))
        d.polygon([(8, 22), (32, 32), (32, 58), (8, 48)], fill=(184, 140, 84, 255))
        d.polygon([(56, 22), (32, 32), (32, 58), (56, 48)], fill=(160, 118, 66, 255))
        d.line((20, 17, 44, 27), fill=(120, 80, 40, 255), width=3)
        d.line((44, 27, 44, 53), fill=(120, 80, 40, 255), width=3)
    G.item16("package", box)

    def upgrade(color, symbol):
        def draw(d):
            d.rectangle([8, 8, 55, 55], fill=(52, 58, 68), outline=(20, 22, 26), width=4)
            d.rectangle([16, 16, 47, 47], fill=color)
            for x in range(12, 56, 8):
                d.rectangle([x, 56, x + 3, 63], fill=(212, 175, 55))
            symbol(d)
        return draw
    white = (245, 245, 245)
    G.item16("production_upgrade", upgrade((60, 170, 90), lambda d: (
        d.rectangle([29, 20, 35, 44], fill=white), d.rectangle([20, 29, 44, 35], fill=white))))
    G.item16("automation_upgrade", upgrade((140, 80, 200), lambda d: (
        d.polygon([(20, 24), (36, 24), (36, 18), (46, 32), (36, 46), (36, 40), (20, 40)], fill=white))))
    G.item16("control_upgrade", upgrade((210, 50, 50), lambda d: (
        d.ellipse([22, 22, 42, 42], outline=white, width=4), d.rectangle([30, 16, 34, 30], fill=white))))


# ====================================================================== Blöcke
def front(name, draw, base=None):
    im = G.panel(base or STEEL, seed=sum(map(ord, name)) % 97)
    draw(im)
    save(im, name)


def textures():
    def mixer(im):
        G.circle(im, 16, 16, 12, DARKER)
        G.circle(im, 16, 16, 10, (150, 156, 166))
        px = im.load()
        for t in range(40):
            import math
            a = t * 0.35
            r = 1 + t * 0.22
            x, y = int(16 + r * math.cos(a)), int(16 + r * math.sin(a))
            if 0 <= x < 32 and 0 <= y < 32:
                px[x, y] = (70, 120, 200)
    front("mixer_front", mixer)

    def assembler(im):
        fill(im, 4, 24, 28, 28, DARKER)
        fill(im, 8, 18, 12, 24, BRASS)
        fill(im, 8, 10, 22, 13, BRASS)
        fill(im, 20, 10, 23, 18, BRASS)
        fill(im, 17, 17, 26, 19, DARKER)
        G.circle(im, 10, 11, 2, DARKER)
    front("assembler_front", assembler)

    def packager(im):
        fill(im, 6, 10, 26, 26, (184, 140, 84))
        fill(im, 6, 10, 26, 13, (214, 170, 110))
        fill(im, 15, 10, 17, 26, (120, 80, 40))
        fill(im, 4, 27, 28, 29, DARKER)
    front("packager_front", packager)

    def deployer(im):
        G.circle(im, 16, 16, 10, DARKER)
        fill(im, 12, 6, 20, 26, (150, 156, 166))
        fill(im, 9, 4, 23, 8, BRASS)
        fill(im, 13, 24, 19, 28, (60, 60, 64))
    front("deployer_front", deployer)

    def condenser(im):
        for i in range(5):
            fill(im, 5, 6 + i * 4, 27, 8 + i * 4, (80, 150, 220))
        fill(im, 5, 6, 7, 26, (60, 110, 180))
        fill(im, 25, 6, 27, 26, (60, 110, 180))
    front("condenser_front", condenser)

    def flow(im):
        G.circle(im, 16, 14, 10, DARKER)
        G.circle(im, 16, 14, 8, (232, 228, 214))
        fill(im, 15, 7, 17, 15, RED)
        fill(im, 6, 26, 26, 29, BLUE)
    front("flow_meter_front", flow)

    def counter(im):
        fill(im, 5, 8, 27, 20, (20, 40, 25))
        for i in range(4):
            fill(im, 7 + i * 5, 10, 10 + i * 5, 18, (90, 220, 110))
        fill(im, 10, 23, 22, 26, YELLOW)
        fill(im, 19, 21, 22, 28, YELLOW)
    front("item_counter_front", counter)

    for on in (False, True):
        im = G.panel(DARK, seed=81)
        G.circle(im, 16, 16, 9, (30, 30, 34))
        G.circle(im, 16, 16, 6, LIT if on else (60, 20, 20))
        G.circle(im, 14, 14, 2, (255, 200, 200) if on else (90, 40, 40))
        save(im, "motion_sensor_top" + ("_on" if on else ""))
        im = G.panel(DARK, seed=82)
        fill(im, 12, 3, 20, 29, DARKER)
        G.circle(im, 16, 9, 3, (60, 20, 20) if not on else LIT)
        G.circle(im, 16, 22, 3, (40, 220, 80) if not on else (20, 60, 30))
        save(im, "track_detector_front" + ("_on" if on else ""))
        im = G.panel(STEEL, seed=83)
        fill(im, 8, 0, 24, 14, DARKER)
        fill(im, 10, 14, 22, 22, (150, 156, 166))
        G.circle(im, 26, 26, 2, (40, 220, 80) if on else (30, 70, 40))
        save(im, "cart_loader_side" + ("_on" if on else ""))
    im = G.panel(STEEL, seed=84)
    G.circle(im, 16, 16, 14, DARKER)
    G.circle(im, 16, 16, 12, BRASS)
    G.circle(im, 16, 16, 4, DARKER)
    for (x, y) in ((16, 5), (27, 16), (16, 27), (5, 16)):
        fill(im, x - 1, y - 1, x + 1, y + 1, DARKER)
    save(im, "bearing_top")
    # Schaltgetriebe-Ring
    for on in (False, True):
        im = G.rgb((90, 96, 106))
        G.frame(im, DARKER)
        fill(im, 0, 12, 32, 20, LIT if on else (50, 54, 60))
        save(im, "ring_gearshift" + ("_on" if on else ""))
    # Logikmodul: Oberseite mit Funktionsname
    font = ImageFont.load_default()
    for mode, label in (("and", "AND"), ("or", "OR"), ("xor", "XOR"), ("not", "NOT"), ("nand", "NAND"),
                        ("latch", "MEM")):
        for on in (False, True):
            im = G.rgb((175, 175, 170))
            G.frame(im, (110, 110, 105))
            d = ImageDraw.Draw(im)
            d.polygon([(13, 26), (19, 26), (16, 30)], fill=(60, 60, 60))
            w = d.textlength(label, font=font)
            d.text(((32 - w) / 2, 9), label, fill=LIT if on else (60, 60, 60), font=font)
            for (x, y) in ((2, 14), (28, 14), (14, 2)):
                fill(im, x, y, x + 2, y + 3, OFF)
            save(im, "logic_%s%s" % (mode, "_on" if on else ""))


def models():
    for n in ("mixer", "assembler", "packager", "deployer", "condenser", "flow_meter", "item_counter"):
        G.cube(n, {"particle": "machine_side", "north": n + "_front", "south": "machine_side", "east": "machine_side",
                   "west": "machine_side", "up": "machine_top", "down": "machine_top"})
    for on in ("", "_on"):
        base = {"dark": "m_dark", "top": "motion_sensor_top" + on}
        S.model("motion_sensor" + on, base, [el((2, 0, 2), (14, 5, 14), "dark", {"up": "top"}, full=("up",)),
                                             el((5, 5, 5), (11, 7, 11), "top")], "m_dark")
        G.cube("track_detector" + on, {"particle": "m_dark", "north": "track_detector_front" + on, "south": "m_dark",
                                       "east": "m_dark", "west": "m_dark", "up": "m_dark", "down": "m_dark"})
        G.cube("cart_loader" + on, {"particle": "machine_side", "north": "cart_loader_side" + on,
                                    "south": "cart_loader_side" + on, "east": "cart_loader_side" + on,
                                    "west": "cart_loader_side" + on, "up": "machine_top", "down": "machine_top"})
        for mode in ("and", "or", "xor", "not", "nand", "latch"):
            b = {"dark": "m_dark", "face": "logic_%s%s" % (mode, on)}
            S.model("logic_%s%s" % (mode, on), b, [el((0, 0, 0), (16, 3, 16), "dark", {"up": "face"}, full=("up",))],
                    "m_dark")
        # Schaltgetriebe (wie Kupplung)
        for spin in ("still", "spin"):
            src = json.load(open(MOD + "clutch_%s.json" % spin))
            src["textures"]["extra"] = "techcore:block/ring_gearshift" + on
            wj(MOD + "gearshift_%s%s.json" % (spin, on), src)
    G.cube("bearing", {"particle": "machine_side", "north": "machine_side", "south": "machine_side",
                       "east": "machine_side", "west": "machine_side", "up": "bearing_top", "down": "machine_top"})


def horiz(name, extra=None):
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        combos = extra or [("", "")]
        for key, suffix in combos:
            m = {"model": "techcore:block/" + name + suffix}
            if y:
                m["y"] = y
            v["facing=" + f + key] = m
    return {"variants": v}


def blockstates():
    for n in ("mixer", "assembler", "packager", "deployer", "condenser", "flow_meter", "item_counter"):
        G.bs(n, horiz(n))
    G.bs("track_detector", horiz("track_detector", [(",powered=false", ""), (",powered=true", "_on")]))
    G.bs("motion_sensor", {"variants": {"all=%s,powered=%s" % (a, p): {"model": "techcore:block/motion_sensor" + (
        "_on" if p == "true" else "")} for a in ("false", "true") for p in ("false", "true")}})
    G.bs("cart_loader", {"variants": {"powered=%s,unload=%s" % (p, u): {"model": "techcore:block/cart_loader" + (
        "_on" if p == "true" else "")} for u in ("false", "true") for p in ("false", "true")}})
    G.bs("bearing", {"variants": {"powered=%s,reverse=%s" % (p, r): {"model": "techcore:block/bearing"}
                                  for p in ("false", "true") for r in ("false", "true")}})
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for mode in ("and", "or", "xor", "not", "nand", "latch"):
            for p in ("false", "true"):
                m = {"model": "techcore:block/logic_%s%s" % (mode, "_on" if p == "true" else "")}
                if y:
                    m["y"] = y
                v["facing=%s,mode=%s,powered=%s" % (f, mode, p)] = m
    G.bs("logic_gate", {"variants": v})
    v = {}
    for axis, rot in (("x", {"x": 90, "y": 90}), ("y", {}), ("z", {"x": 90})):
        for spin in ("false", "true"):
            for p in ("false", "true"):
                v["axis=%s,powered=%s,spinning=%s" % (axis, p, spin)] = dict(
                    {"model": "techcore:block/gearshift_%s%s" % ("spin" if spin == "true" else "still",
                                                                  "_on" if p == "true" else "")}, **rot)
    G.bs("gearshift", {"variants": v})
    item_model = {"logic_gate": "logic_and", "gearshift": "gearshift_still"}
    for b in BLOCKS:
        wj(A + "items/" + b + ".json", {"model": {"type": "minecraft:model",
                                                   "model": "techcore:block/" + item_model.get(b, b)}})
    for i in ITEMS:
        wj(A + "models/item/" + i + ".json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": "techcore:item/" + i}})
        wj(A + "items/" + i + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + i}})


BLOCKS = ["mixer", "assembler", "packager", "deployer", "condenser", "flow_meter", "item_counter", "motion_sensor",
          "track_detector", "cart_loader", "bearing", "logic_gate", "gearshift"]
ITEMS = ["steel_blend", "steel_ingot", "steel_sheet", "bronze_blend", "bronze_ingot", "bronze_gear", "machine_part",
         "control_board", "package", "production_upgrade", "automation_upgrade", "control_upgrade"]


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
    I = "minecraft:iron_ingot"
    R = "minecraft:redstone"
    C = "minecraft:copper_ingot"
    sh = G.shaped
    MC = "techcore:machine_casing"
    sh("mixer", ["ISI", "CMC", "IRI"], {"I": I, "S": "techcore:shaft", "C": C, "M": "minecraft:cauldron", "R": R})
    sh("assembler", ["IPI", "CTC", "IRI"], {"I": I, "P": "minecraft:piston", "C": C, "T": "minecraft:crafting_table",
                                           "R": R})
    sh("packager", ["IPI", "WCW", "IRI"], {"I": I, "P": "minecraft:piston", "W": "minecraft:oak_planks",
                                          "C": "minecraft:chest", "R": R})
    sh("deployer", ["IHI", "IPI", "IRI"], {"I": I, "H": "minecraft:hopper", "P": "minecraft:piston", "R": R})
    sh("condenser", ["ICI", "CBC", "ICI"], {"I": I, "C": C, "B": "minecraft:bucket"})
    sh("flow_meter", ["IGI", "CKC", "III"], {"I": I, "G": "minecraft:glass_pane", "C": "techcore:fluid_pipe",
                                            "K": "minecraft:clock"})
    sh("item_counter", ["IGI", "HRH", "III"], {"I": I, "G": "minecraft:glass_pane", "H": "minecraft:hopper",
                                              "R": "minecraft:comparator"})
    sh("motion_sensor", [" G ", "ROR", "III"], {"G": "minecraft:glass", "R": R, "O": "minecraft:observer", "I": I})
    sh("track_detector", ["IRI", "IOI", "IRI"], {"I": I, "R": R, "O": "minecraft:detector_rail"})
    sh("cart_loader", ["IHI", "RCR", "IHI"], {"I": I, "H": "minecraft:hopper", "R": R, "C": "minecraft:chest"})
    sh("bearing", ["SSS", "IGI", "IRI"], {"S": "minecraft:smooth_stone_slab", "I": I, "G": "techcore:gear_large",
                                         "R": R})
    sh("logic_gate", ["RTR", "SSS"], {"R": R, "T": "minecraft:redstone_torch", "S": "minecraft:stone"})
    sh("gearshift", ["R", "S", "V"], {"R": R, "S": "techcore:shaft", "V": "techcore:reverser"})
    sh("production_upgrade", ["RSR", "GPG", "RSR"], {"R": R, "S": "techcore:machine_part", "G": "minecraft:gold_ingot",
                                                    "P": "techcore:pcb"})
    sh("automation_upgrade", ["RHR", "GPG", "RHR"], {"R": R, "H": "minecraft:hopper", "G": "minecraft:gold_ingot",
                                                    "P": "techcore:control_board"})
    sh("control_upgrade", ["RTR", "GPG", "RTR"], {"R": R, "T": "minecraft:redstone_torch",
                                                 "G": "minecraft:gold_ingot", "P": "techcore:pcb"})
    # Schmelzen im normalen Ofen (Elektro-Ofen kann es auch)
    for blend, ingot in (("steel_blend", "steel_ingot"), ("bronze_blend", "bronze_ingot")):
        wj(D + "recipe/" + ingot + "_smelting.json", {"type": "minecraft:smelting", "category": "misc",
                                                      "ingredient": "techcore:" + blend,
                                                      "result": {"id": "techcore:" + ingot}, "experience": 0.3,
                                                      "cookingtime": 200})
    # Stahlblech auch per Hand (2 Barren -> 1 Blech), die Presse macht 1:1
    sh("steel_sheet", ["SS"], {"S": "techcore:steel_ingot"})


DE = {
    "item.techcore.steel_blend": "Stahlmischung",
    "item.techcore.steel_ingot": "Stahlbarren",
    "item.techcore.steel_sheet": "Stahlblech",
    "item.techcore.bronze_blend": "Bronzemischung",
    "item.techcore.bronze_ingot": "Bronzebarren",
    "item.techcore.bronze_gear": "Bronzezahnrad",
    "item.techcore.machine_part": "Maschinenteil",
    "item.techcore.control_board": "Steuerplatine",
    "item.techcore.package": "Paket",
    "item.techcore.production_upgrade": "Produktions-Upgrade",
    "item.techcore.automation_upgrade": "Automatisierungs-Upgrade",
    "item.techcore.control_upgrade": "Steuerungs-Upgrade",
    "block.techcore.mixer": "TechCore-Mischer",
    "block.techcore.assembler": "TechCore-Montagemaschine",
    "block.techcore.packager": "TechCore-Verpackungsmaschine",
    "block.techcore.deployer": "TechCore-Einsetzer",
    "block.techcore.condenser": "TechCore-Kondensator",
    "block.techcore.flow_meter": "TechCore-Durchflussmesser",
    "block.techcore.item_counter": "TechCore-Produktionszähler",
    "block.techcore.motion_sensor": "TechCore-Bewegungsmelder",
    "block.techcore.track_detector": "TechCore-Gleisbelegtmelder",
    "block.techcore.cart_loader": "TechCore-Verladestation",
    "block.techcore.bearing": "TechCore-Drehlager",
    "block.techcore.logic_gate": "TechCore-Logikmodul",
    "block.techcore.gearshift": "TechCore-Schaltgetriebe",
    "tooltip.techcore.steel_blend": "Aus dem Mischer (Eisen + Kohle). Im Ofen wird daraus Stahl.",
    "tooltip.techcore.steel_ingot": "Stahl. Die Presse macht daraus Stahlblech.",
    "tooltip.techcore.steel_sheet": "Für die Montagemaschine (Maschinenteile, Schienen, Eimer ...).",
    "tooltip.techcore.bronze_blend": "Aus dem Mischer (Kupfer + Gold). Im Ofen wird daraus Bronze.",
    "tooltip.techcore.bronze_ingot": "Bronze für Zahnräder.",
    "tooltip.techcore.bronze_gear": "Aus der Montagemaschine. Für Maschinenteile.",
    "tooltip.techcore.machine_part": "Zwischenprodukt aus der Montagemaschine (Stahlblech + Kleinteile). Für Upgrades.",
    "tooltip.techcore.control_board": "Aus der Montagemaschine (Leiterplatte + Prozessor). Für Upgrades.",
    "tooltip.techcore.package": "Enthält bis zu 9 Stapel. Rechtsklick packt aus.",
    "tooltip.techcore.production_upgrade": "Mischer, Montagemaschine: je Stück 15 % Chance auf ein Ergebnis mehr.",
    "tooltip.techcore.automation_upgrade": "Fertige Ergebnisse werden selbst in Kisten daneben gelegt (auch Ernte von Erntemaschine und Holzfäller).",
    "tooltip.techcore.control_upgrade": "Dreht die Redstone-Regel um: Die Maschine läuft nur MIT Signal.",
    "tooltip.techcore.mixer": "Mischt mehrere Zutaten (Stahl, Bronze, Betonpulver, Schleim ...). Braucht Strom. Zutaten links, Ergebnisse in der untersten Reihe.",
    "tooltip.techcore.assembler": "Baut aus mehreren Teilen Produkte (Maschinenteile, Steuerplatinen, Bauteile, Schienen ...). Braucht Strom.",
    "tooltip.techcore.packager": "Packt die obere Reihe in ein Paket, sobald sie voll ist oder ein Stapel voll ist. Pakete oben werden ausgepackt.",
    "tooltip.techcore.deployer": "Setzt Blöcke und Samen vor sich und benutzt Knochenmehl. Braucht Strom.",
    "tooltip.techcore.condenser": "Kühlt Dampf zu Wasser (für einen geschlossenen Dampfkreislauf).",
    "tooltip.techcore.flow_meter": "Flüssigkeit läuft hindurch (hinein hinten/seitlich, hinaus vorne). Zeigt mB pro Sekunde. Komparator liest den Durchfluss.",
    "tooltip.techcore.item_counter": "Gegenstände laufen hindurch (Ausgang in Blickrichtung beim Setzen). Zählt Stück pro Minute; Redstone = Durchsatz.",
    "tooltip.techcore.motion_sensor": "Redstone, solange ein Spieler im Umkreis von 5 Blöcken ist. Rechtsklick: alle Lebewesen / nur Spieler.",
    "tooltip.techcore.track_detector": "Redstone, solange ein Wagen auf den nächsten 16 Blöcken in Pfeilrichtung ist. Als Streckensignal für mehrere Züge.",
    "tooltip.techcore.cart_loader": "Neben das Gleis, Kiste obendrauf. Belädt oder entlädt haltende Wagen (Rechtsklick wechselt). Redstone, wenn fertig.",
    "tooltip.techcore.bearing": "Dreht das Rahmen-Bauwerk auf ihm bei jedem Redstone-Impuls um 90°. Rechtsklick: Drehrichtung.",
    "tooltip.techcore.logic_gate": "Digitale Steuerung: Eingänge links/rechts/hinten, Ausgang vorne. Rechtsklick: UND, ODER, XODER, NICHT, NUND, Speicher.",
    "tooltip.techcore.gearshift": "Wie eine Welle; mit Redstone-Signal dreht es die Richtung um.",
    "message.techcore.logic.mode": "Funktion: %1$s",
    "gui.techcore.logic.and": "UND (links und rechts)",
    "gui.techcore.logic.or": "ODER (irgendein Eingang)",
    "gui.techcore.logic.xor": "XODER (genau einer von links/rechts)",
    "gui.techcore.logic.not": "NICHT (hinten aus = an)",
    "gui.techcore.logic.nand": "NUND (nicht beide)",
    "gui.techcore.logic.latch": "Speicher (links setzt, rechts löscht)",
    "message.techcore.sensor.all": "Erkennt alle Lebewesen",
    "message.techcore.sensor.players": "Erkennt nur Spieler",
    "message.techcore.loader.load": "Modus: Beladen (Kiste -> Wagen)",
    "message.techcore.loader.unload": "Modus: Entladen (Wagen -> Kiste)",
    "message.techcore.counter.info": "Durchsatz: %1$s Stück pro Minute · gesamt %2$s",
    "message.techcore.bearing.cw": "Drehrichtung: im Uhrzeigersinn",
    "message.techcore.bearing.ccw": "Drehrichtung: gegen den Uhrzeigersinn",
    "message.techcore.bearing.nothing": "Drehlager: Auf dem Lager muss ein Rahmen stehen.",
    "message.techcore.bearing.too_big": "Drehlager: Bauwerk zu groß (höchstens 64 Rahmen).",
    "message.techcore.bearing.blocked": "Drehlager: Etwas ist im Weg.",
    "scanner.techcore.upgrades2": "Upgrades: Produktion %1$s, Automatisierung %2$s, Steuerung %3$s",
    "scanner.techcore.factory.made": "Hergestellt: %1$s (zuletzt %2$s)",
    "scanner.techcore.factory.recipes": "Rezepte: %1$s",
    "scanner.techcore.flow": "Durchfluss: %1$s mB/s",
    "scanner.techcore.flow_total": "Gesamt: %1$s mB",
}

EN = {
    "item.techcore.steel_blend": "Steel Blend", "item.techcore.steel_ingot": "Steel Ingot",
    "item.techcore.steel_sheet": "Steel Sheet", "item.techcore.bronze_blend": "Bronze Blend",
    "item.techcore.bronze_ingot": "Bronze Ingot", "item.techcore.bronze_gear": "Bronze Gear",
    "item.techcore.machine_part": "Machine Part", "item.techcore.control_board": "Control Board",
    "item.techcore.package": "Package", "item.techcore.production_upgrade": "Production Upgrade",
    "item.techcore.automation_upgrade": "Automation Upgrade", "item.techcore.control_upgrade": "Control Upgrade",
    "block.techcore.mixer": "TechCore Mixer", "block.techcore.assembler": "TechCore Assembler",
    "block.techcore.packager": "TechCore Packager", "block.techcore.deployer": "TechCore Deployer",
    "block.techcore.condenser": "TechCore Condenser", "block.techcore.flow_meter": "TechCore Flow Meter",
    "block.techcore.item_counter": "TechCore Production Counter", "block.techcore.motion_sensor": "TechCore Motion Sensor",
    "block.techcore.track_detector": "TechCore Track Detector", "block.techcore.cart_loader": "TechCore Cart Loader",
    "block.techcore.bearing": "TechCore Bearing", "block.techcore.logic_gate": "TechCore Logic Module",
    "block.techcore.gearshift": "TechCore Gearshift",
    "tooltip.techcore.steel_blend": "From the mixer (iron + coal). Smelt it into steel.",
    "tooltip.techcore.steel_ingot": "Steel. The press turns it into steel sheets.",
    "tooltip.techcore.steel_sheet": "For the assembler (machine parts, rails, buckets ...).",
    "tooltip.techcore.bronze_blend": "From the mixer (copper + gold). Smelt it into bronze.",
    "tooltip.techcore.bronze_ingot": "Bronze for gears.",
    "tooltip.techcore.bronze_gear": "From the assembler. For machine parts.",
    "tooltip.techcore.machine_part": "Intermediate from the assembler. For upgrades.",
    "tooltip.techcore.control_board": "From the assembler (circuit board + processor). For upgrades.",
    "tooltip.techcore.package": "Holds up to 9 stacks. Right-click to unpack.",
    "tooltip.techcore.production_upgrade": "Mixer, assembler: 15 % chance per upgrade for one extra result.",
    "tooltip.techcore.automation_upgrade": "Puts finished results into containers next to the machine (also harvester and tree cutter).",
    "tooltip.techcore.control_upgrade": "Inverts the redstone rule: the machine runs only WITH a signal.",
    "tooltip.techcore.mixer": "Mixes several ingredients (steel, bronze, concrete powder, slime ...). Needs power.",
    "tooltip.techcore.assembler": "Builds products from several parts (machine parts, control boards, components, rails ...). Needs power.",
    "tooltip.techcore.packager": "Packs the top row into a package once it is full or one stack is full. Packages in the top row are unpacked.",
    "tooltip.techcore.deployer": "Places blocks and seeds in front and uses bone meal. Needs power.",
    "tooltip.techcore.condenser": "Cools steam back into water (closed steam loop).",
    "tooltip.techcore.flow_meter": "Fluid passes through (in at the back/sides, out the front). Shows mB per second. Comparator reads the flow.",
    "tooltip.techcore.item_counter": "Items pass through (out in the direction you faced when placing). Counts items per minute; redstone = throughput.",
    "tooltip.techcore.motion_sensor": "Redstone while a player is within 5 blocks. Right-click: all creatures / players only.",
    "tooltip.techcore.track_detector": "Redstone while a cart is on the next 16 blocks in arrow direction. Block signal for several trains.",
    "tooltip.techcore.cart_loader": "Next to the track, chest on top. Loads or unloads stopped carts (right-click toggles). Redstone when done.",
    "tooltip.techcore.bearing": "Rotates the frame structure on top by 90° per redstone pulse. Right-click: direction.",
    "tooltip.techcore.logic_gate": "Digital control: inputs left/right/back, output front. Right-click: AND, OR, XOR, NOT, NAND, memory.",
    "tooltip.techcore.gearshift": "Like a shaft; a redstone signal reverses the direction.",
    "message.techcore.logic.mode": "Function: %1$s",
    "gui.techcore.logic.and": "AND (left and right)", "gui.techcore.logic.or": "OR (any input)",
    "gui.techcore.logic.xor": "XOR (exactly one of left/right)", "gui.techcore.logic.not": "NOT (back off = on)",
    "gui.techcore.logic.nand": "NAND (not both)", "gui.techcore.logic.latch": "Memory (left sets, right resets)",
    "message.techcore.sensor.all": "Detects all creatures", "message.techcore.sensor.players": "Detects players only",
    "message.techcore.loader.load": "Mode: load (chest -> cart)", "message.techcore.loader.unload": "Mode: unload (cart -> chest)",
    "message.techcore.counter.info": "Throughput: %1$s items per minute · total %2$s",
    "message.techcore.bearing.cw": "Direction: clockwise", "message.techcore.bearing.ccw": "Direction: counter-clockwise",
    "message.techcore.bearing.nothing": "Bearing: a frame must stand on top.",
    "message.techcore.bearing.too_big": "Bearing: structure too big (max 64 frames).",
    "message.techcore.bearing.blocked": "Bearing: something is in the way.",
    "scanner.techcore.upgrades2": "Upgrades: production %1$s, automation %2$s, control %3$s",
    "scanner.techcore.factory.made": "Made: %1$s (last %2$s)", "scanner.techcore.factory.recipes": "Recipes: %1$s",
    "scanner.techcore.flow": "Flow: %1$s mB/s", "scanner.techcore.flow_total": "Total: %1$s mB",
}


def lang():
    for code, extra in (("de_de", DE), ("en_us", EN)):
        path = A + "lang/" + code + ".json"
        d = rj(path)
        d.update(extra)
        wj(path, d, indent=2)


if __name__ == "__main__":
    items()
    textures()
    import gen_retex  # neue Texturen (0.14.1) überschreiben die alten
    gen_retex.items()
    gen_retex.factory_blocks()
    models()
    blockstates()
    data()
    lang()
    print("fertig")
