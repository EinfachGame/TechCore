#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Rezepte und Texte für Elektronik (Bauteile, Werkbank, Webserver, Handy-Modelle).

Aufruf vom Projektordner aus:  python3 -I tools/gen_electronics.py
Danach tools/gen_guide.py laufen lassen (Handbuch).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402
from PIL import Image  # noqa: E402

S = G.S
el, cyl_y = S.el, S.cyl_y
A, D = G.A, G.D
wj, rj = G.wj, G.rj
fill, save = G.fill, G.save
STEEL, DARK, DARKER, BRASS, YELLOW, GREEN, RED, BLUE = (G.STEEL, G.DARK, G.DARKER, G.BRASS, G.YELLOW, G.GREEN,
                                                         G.RED, G.BLUE)
PCB = (30, 122, 60)
GOLD = (212, 175, 55)
COPPER = (201, 130, 43)


# ====================================================================== Item-Texturen (64 -> 16)
def items():
    def pcb(d):
        d.rounded_rectangle((4, 10, 60, 54), radius=4, fill=PCB + (255,))
        d.rounded_rectangle((4, 10, 60, 54), radius=4, outline=(18, 80, 38, 255), width=3)
        for y in (20, 32, 44):
            d.line((12, y, 52, y), fill=COPPER + (255,), width=3)
        for x in (18, 34, 48):
            d.line((x, 16, x, 48), fill=COPPER + (255,), width=3)
        for (x, y) in ((18, 20), (34, 32), (48, 44), (18, 44), (48, 20)):
            d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=GOLD + (255,))
    G.item16("pcb", pcb)

    def cpu(d):
        for i in range(5):
            o = 14 + i * 8
            d.rectangle((o, 4, o + 3, 12), fill=(200, 205, 212, 255))
            d.rectangle((o, 52, o + 3, 60), fill=(200, 205, 212, 255))
            d.rectangle((4, o, 12, o + 3), fill=(200, 205, 212, 255))
            d.rectangle((52, o, 60, o + 3), fill=(200, 205, 212, 255))
        d.rectangle((10, 10, 54, 54), fill=(40, 44, 52, 255))
        d.rectangle((20, 20, 44, 44), fill=(185, 192, 202, 255))
        d.rectangle((24, 24, 40, 40), fill=(150, 158, 170, 255))
    G.item16("cpu", cpu)

    def mem(d):
        d.rectangle((4, 18, 60, 46), fill=(30, 30, 34, 255))
        for i in range(6):
            x = 8 + i * 9
            d.rectangle((x, 22, x + 6, 36), fill=(55, 58, 66, 255))
        for i in range(12):
            x = 6 + i * 4 + 1
            d.rectangle((x, 46, x + 2, 54), fill=GOLD + (255,))
    G.item16("memory_chip", mem)

    def bat(d):
        d.rounded_rectangle((14, 8, 50, 58), radius=6, fill=(62, 123, 214, 255))
        d.rectangle((26, 3, 38, 9), fill=(190, 196, 204, 255))
        d.rectangle((18, 24, 46, 40), fill=(230, 236, 244, 255))
        d.rectangle((22, 30, 34, 34), fill=(46, 204, 113, 255))
        d.rectangle((30, 26, 34, 38), fill=(46, 204, 113, 255))
    G.item16("battery_cell", bat)

    def ant(d):
        d.rectangle((22, 50, 42, 60), fill=(60, 64, 72, 255))
        for i in range(6):
            y = 12 + i * 7
            d.rectangle((18, y, 46, y + 3), fill=GOLD + (255,))
        d.rectangle((30, 4, 34, 52), fill=(160, 120, 30, 255))
        d.ellipse((26, 0, 38, 10), fill=RED + (255,))
    G.item16("antenna_module", ant)

    def disp(d):
        d.rounded_rectangle((4, 8, 60, 56), radius=4, fill=(26, 28, 32, 255))
        d.rectangle((9, 13, 55, 51), fill=(20, 60, 120, 255))
        d.polygon([(9, 13), (30, 13), (9, 34)], fill=(60, 120, 200, 255))
        d.line((40, 18, 52, 30), fill=(140, 190, 240, 255), width=2)
    G.item16("display_panel", disp)

    def spk(d):
        d.ellipse((8, 8, 56, 56), fill=(50, 52, 60, 255))
        d.ellipse((16, 16, 48, 48), fill=(80, 84, 94, 255))
        d.ellipse((26, 26, 38, 38), fill=(30, 30, 34, 255))
        for a in range(4):
            d.arc((2 - a, 2 - a, 62 + a, 62 + a), 300, 60, fill=(200, 200, 210, 120), width=1)
    G.item16("speaker", spk)

    def led(d):
        d.rectangle((26, 40, 29, 62), fill=(190, 196, 204, 255))
        d.rectangle((35, 40, 38, 58), fill=(190, 196, 204, 255))
        d.ellipse((18, 6, 46, 34), fill=(239, 83, 80, 255))
        d.rectangle((18, 20, 46, 42), fill=(239, 83, 80, 255))
        d.rectangle((16, 40, 48, 44), fill=(200, 60, 60, 255))
        d.ellipse((24, 10, 32, 18), fill=(255, 205, 210, 255))
    G.item16("led", led)

    def case(d):
        d.rounded_rectangle((14, 2, 50, 62), radius=8, fill=(150, 156, 166, 255))
        d.rounded_rectangle((17, 5, 47, 59), radius=6, fill=(118, 124, 134, 255))
        d.rounded_rectangle((20, 8, 34, 22), radius=3, fill=(60, 64, 72, 255))
        d.ellipse((23, 11, 29, 17), fill=(20, 22, 26, 255))
    G.item16("phone_case", case)

    # Smartphone und Tablet in drei Ebenen: Rand (Rahmenfarbe), Körper (Gehäusefarbe), Bildschirm (fest)
    def layer(name, size, rim, body, screen_box):
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        from PIL import ImageDraw
        d = ImageDraw.Draw(im)
        if rim:
            d.rounded_rectangle(size, radius=8, fill=(235, 235, 235, 255))
            d.rounded_rectangle((size[0] + 2, size[1] + 2, size[2] - 2, size[3] - 2), radius=7, fill=(0, 0, 0, 0))
        if body:
            d.rounded_rectangle((size[0] + 2, size[1] + 2, size[2] - 2, size[3] - 2), radius=7,
                                fill=(250, 250, 250, 255))
            d.rounded_rectangle((size[0] + 3, size[1] + 3, size[2] - 3, size[1] + 6), radius=3,
                                fill=(255, 255, 255, 255))
        if screen_box:
            x0, y0, x1, y1 = screen_box
            d.rectangle(screen_box, fill=(18, 60, 130, 255))
            d.rectangle((x0, y0, x1, y0 + 3), fill=(8, 20, 40, 255))
            cols = 3 if (x1 - x0) < 30 else 5
            colors = [(240, 190, 40), (90, 200, 90), (230, 80, 70), (160, 90, 210), (60, 200, 220),
                      (240, 140, 40), (120, 220, 120), (250, 250, 250), (30, 136, 229), (20, 160, 111)]
            cw = (x1 - x0 - 4) // cols
            k = 0
            for r in range(3):
                for c in range(cols):
                    xx = x0 + 3 + c * cw
                    yy = y0 + 7 + r * (cw + 1)
                    if yy + cw - 3 > y1 - 4:
                        continue
                    d.rectangle((xx, yy, xx + cw - 3, yy + cw - 3), fill=colors[k % len(colors)] + (255,))
                    k += 1
        out = im.resize((16, 16), Image.NEAREST)
        save(out, name, item=True)

    phone = (16, 2, 48, 62)
    layer("smartphone_rim", phone, True, False, None)
    layer("smartphone_body", phone, False, True, None)
    layer("smartphone_screen", phone, False, False, (20, 9, 44, 52))
    tablet = (2, 12, 62, 52)
    layer("tablet_rim", tablet, True, False, None)
    layer("tablet_body", tablet, False, True, None)
    layer("tablet_screen", tablet, False, False, (8, 17, 56, 47))


# ====================================================================== Block-Texturen (32x32)
def textures():
    # Werkbank-Matte: grüne Schneidematte mit Raster
    im = G.rgb((34, 110, 70))
    S.grain(im, 5, 51, streak=3)
    for i in range(0, 32, 4):
        fill(im, i, 0, i + 1, 32, (44, 135, 88))
        fill(im, 0, i, 32, i + 1, (44, 135, 88))
    G.frame(im, (20, 70, 44))
    save(im, "bench_mat")
    # Webserver-Front: vier Einschübe mit Lämpchen und Laufwerken
    im = G.rgb((28, 30, 36))
    G.frame(im, (60, 64, 72))
    for u in range(4):
        y = 2 + u * 7
        fill(im, 2, y, 30, y + 6, (44, 48, 56))
        fill(im, 2, y, 30, y + 1, (70, 76, 86))
        for k in range(5):
            fill(im, 4 + k * 3, y + 2, 6 + k * 3, y + 5, (20, 22, 26))
        fill(im, 22, y + 2, 24, y + 4, (46, 204, 113) if u != 2 else (241, 196, 15))
        fill(im, 26, y + 2, 28, y + 4, (52, 152, 219))
    save(im, "web_server_front")
    im = G.panel(DARK, seed=61)
    for y in range(5, 28, 3):
        fill(im, 6, y, 26, y + 1, DARKER)
    save(im, "web_server_side")


# ====================================================================== Modelle
def models():
    base = {"steel": "m_steel", "dark": "m_dark", "copper": "m_copper", "brass": "m_brass", "wood": "m_wood",
            "mat": "bench_mat", "red": "m_red", "yellow": "m_yellow", "blue": "m_blue", "rubber": "m_rubber"}
    # Elektronik-Werkbank: Tisch mit Matte, Lötstation, Lupenlampe, Platine mit Bauteilen
    e = []
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)):
        e.append(el((x, 0, z), (x + 2, 11, z + 2), "dark"))
    e.append(el((2, 4, 2), (14, 5, 14), "dark"))
    e.append(el((0, 11, 0), (16, 13, 16), "wood", {"up": "mat"}, full=("up",)))
    # Lötstation
    e.append(el((10, 13, 2), (15, 15.5, 6), "dark", {"north": "yellow"}))
    e.append(el((11, 15.5, 3), (12, 18, 4), "steel"))
    # Lupenlampe
    e.append(el((2, 13, 11), (4, 14, 13), "dark"))
    e.append(el((2.5, 14, 11.5), (3.5, 21, 12.5), "steel"))
    e.append(el((3, 20, 7), (4, 21, 12), "steel"))
    e.append(el((1.5, 18.5, 5.5), (5.5, 20, 9.5), "dark", {"down": "blue"}))
    # Platine mit Bauteilen in der Mitte
    e.append(el((5, 13, 6), (10, 13.4, 13), "dark", {"up": "red"}))
    e.append(el((5.3, 13.4, 6.3), (9.7, 13.6, 12.7), "copper"))
    e.append(el((6, 13.6, 7), (8, 14.4, 9), "dark"))
    e.append(el((6, 13.6, 10), (9, 14.8, 12), "blue"))
    S.model("electronics_bench", base, e, "bench_mat")
    # Webserver: Schrank mit Front
    G.cube("web_server", {"particle": "web_server_side", "north": "web_server_front", "south": "web_server_side",
                          "east": "web_server_side", "west": "web_server_side", "up": "m_dark", "down": "m_dark"})


def blockstates():
    for name in ("electronics_bench", "web_server"):
        G.bs(name, G.horizontal(lambda f, y, n=name: {"facing=" + f: dict({"model": "techcore:block/" + n},
                                                                           **({"y": y} if y else {}))}))
        wj(A + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + name}})
    for i in PARTS:
        wj(A + "models/item/" + i + ".json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": "techcore:item/" + i}})
        wj(A + "items/" + i + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + i}})
    # Smartphone/Tablet: drei Ebenen, Rand und Körper werden mit den Farben aus dem Bauplan eingefärbt
    for kind in ("smartphone", "tablet"):
        wj(A + "models/item/" + kind + ".json", {"parent": "minecraft:item/handheld", "textures": {
            "layer0": "techcore:item/" + kind + "_rim", "layer1": "techcore:item/" + kind + "_body",
            "layer2": "techcore:item/" + kind + "_screen"}})

    def tinted(model):
        return {"type": "minecraft:model", "model": model, "tints": [
            {"type": "minecraft:custom_model_data", "index": 1, "default": 0x3A3F47},
            {"type": "minecraft:custom_model_data", "index": 0, "default": 0x1C1F24},
            {"type": "minecraft:constant", "value": -1}]}
    wj(A + "items/smartphone.json", {"model": {
        "type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
        "cases": [{"when": "tablet", "model": tinted("techcore:item/tablet")}],
        "fallback": tinted("techcore:item/smartphone")}})


PARTS = ["pcb", "cpu", "memory_chip", "battery_cell", "antenna_module", "display_panel", "speaker", "led", "phone_case"]


def data():
    for b in ("electronics_bench", "web_server"):
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "condition": {"type": "minecraft:survives_explosion"}}
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    for b in ("electronics_bench", "web_server"):
        if "techcore:" + b not in tag["values"]:
            tag["values"].append("techcore:" + b)
    wj(path, tag, indent=2)
    I = "minecraft:iron_ingot"
    N = "minecraft:iron_nugget"
    R = "minecraft:redstone"
    C = "minecraft:copper_ingot"
    sh = G.shaped
    sh("pcb", ["RCR", "SSS"], {"R": R, "C": C, "S": "minecraft:smooth_stone_slab"}, 2)
    sh("cpu", ["NRN", "RGR", "NRN"], {"N": N, "R": R, "G": "minecraft:gold_ingot"}, 2)
    sh("memory_chip", ["RRR", "NCN"], {"R": R, "N": "minecraft:gold_nugget", "C": C}, 2)
    sh("battery_cell", [" C ", "IRI", "IRI"], {"C": C, "I": I, "R": R})
    sh("antenna_module", ["N", "C", "C"], {"N": N, "C": C}, 2)
    sh("display_panel", ["GGG", "GRG", "NNN"], {"G": "minecraft:glass_pane", "R": R, "N": N})
    sh("speaker", [" B ", "NBN"], {"B": "minecraft:note_block", "N": N}, 2)
    sh("led", ["G", "R", "N"], {"G": "minecraft:glass_pane", "R": R, "N": N}, 4)
    sh("phone_case", ["NIN", "N N", "NIN"], {"N": N, "I": I})
    sh("electronics_bench", ["GRG", "CTC", "III"], {"G": "minecraft:glass_pane", "R": R, "C": C,
                                                   "T": "minecraft:crafting_table", "I": I})
    sh("web_server", ["IMI", "MCM", "IRI"], {"I": I, "M": "techcore:memory_chip", "C": "techcore:cpu", "R": R})


DE = {
    "item.techcore.pcb": "Leiterplatte",
    "item.techcore.cpu": "Prozessor",
    "item.techcore.memory_chip": "Speicherchip",
    "item.techcore.battery_cell": "Akkuzelle",
    "item.techcore.antenna_module": "Antennenmodul",
    "item.techcore.display_panel": "Display",
    "item.techcore.speaker": "Lautsprecher",
    "item.techcore.led": "LED",
    "item.techcore.phone_case": "Gehäuse-Rohling",
    "block.techcore.electronics_bench": "TechCore-Elektronik-Werkbank",
    "block.techcore.web_server": "TechCore-Webserver",
    "tooltip.techcore.pcb": "Bauteil: die Platine, auf die alles gelötet wird. Jedes Gerät braucht eine.",
    "tooltip.techcore.cpu": "Bauteil: Pflicht. Jeder Prozessor erlaubt 2 offene Apps mehr.",
    "tooltip.techcore.memory_chip": "Bauteil: Pflicht. Jeder Chip gibt 6000 Zeichen mehr Speicher.",
    "tooltip.techcore.battery_cell": "Bauteil: Pflicht, versorgt das Gerät mit Strom.",
    "tooltip.techcore.antenna_module": "Bauteil: Pflicht. Jedes weitere Modul +100 Blöcke Reichweite (bis 3).",
    "tooltip.techcore.display_panel": "Bauteil: der Bildschirm (Handy 1, Tablet 2).",
    "tooltip.techcore.speaker": "Bauteil: Klick- und Nachrichtentöne.",
    "tooltip.techcore.led": "Bauteil: blinkt bei neuen Nachrichten (in seiner Farbe).",
    "tooltip.techcore.phone_case": "Bauteil: Gehäuse (Handy 1, Tablet 2). Die Farbe wählst du an der Werkbank.",
    "tooltip.techcore.electronics_bench": "Rechtsklick: eigene Handys und Tablets in 3D entwerfen, bemalen und bauen.",
    "tooltip.techcore.web_server": "Hält 3 deiner Webseiten im TechNet online. Braucht 20 Strom pro Sekunde.",
    "tip.techcore.device.phone": "Selbst gebautes Handy",
    "tip.techcore.device.tablet": "Selbst gebautes Tablet",
    "tip.techcore.device.specs": "%1$s Prozessor(en) · %2$s Apps · %3$sk Speicher · Netz %4$s m",
    "tip.techcore.device.extras": "Lautsprecher %1$s · LED %2$s",
    "message.techcore.bench.missing": "Es fehlt: %1$sx %2$s",
    "message.techcore.bench.built_phone": "Dein Handy ist fertig!",
    "message.techcore.bench.built_tablet": "Dein Tablet ist fertig!",
    "message.techcore.web.paid": "%1$s hat dir %2$s Groschen über %3$s bezahlt.",
    "message.techcore.web_server.on": "Webserver von %1$s läuft. Er hält %2$s Webseiten online.",
    "message.techcore.web_server.off": "Webserver von %1$s hat keinen Strom: seine Webseiten sind offline.",
    "tooltip.techcore.smartphone": "TechOS Mobile: Rechtsklick öffnet es (macht da weiter, wo du warst). Braucht einen Funkmast mit Strom in 400 Blöcken.",
}

EN = {
    "item.techcore.pcb": "Circuit Board",
    "item.techcore.cpu": "Processor",
    "item.techcore.memory_chip": "Memory Chip",
    "item.techcore.battery_cell": "Battery Cell",
    "item.techcore.antenna_module": "Antenna Module",
    "item.techcore.display_panel": "Display",
    "item.techcore.speaker": "Speaker",
    "item.techcore.led": "LED",
    "item.techcore.phone_case": "Device Case",
    "block.techcore.electronics_bench": "TechCore Electronics Bench",
    "block.techcore.web_server": "TechCore Web Server",
    "tooltip.techcore.pcb": "Part: the board everything is soldered onto. Every device needs one.",
    "tooltip.techcore.cpu": "Part: required. Each processor allows 2 more open apps.",
    "tooltip.techcore.memory_chip": "Part: required. Each chip adds 6000 characters of storage.",
    "tooltip.techcore.battery_cell": "Part: required, powers the device.",
    "tooltip.techcore.antenna_module": "Part: required. Each extra module +100 blocks range (up to 3).",
    "tooltip.techcore.display_panel": "Part: the screen (phone 1, tablet 2).",
    "tooltip.techcore.speaker": "Part: click and message sounds.",
    "tooltip.techcore.led": "Part: blinks on new messages (in its color).",
    "tooltip.techcore.phone_case": "Part: case (phone 1, tablet 2). Pick the color at the bench.",
    "tooltip.techcore.electronics_bench": "Right-click: design, paint and build your own phones and tablets in 3D.",
    "tooltip.techcore.web_server": "Keeps 3 of your websites online in the TechNet. Needs 20 energy per second.",
    "tip.techcore.device.phone": "Custom-built phone",
    "tip.techcore.device.tablet": "Custom-built tablet",
    "tip.techcore.device.specs": "%1$s processor(s) · %2$s apps · %3$sk storage · range %4$s m",
    "tip.techcore.device.extras": "Speaker %1$s · LED %2$s",
    "message.techcore.bench.missing": "Missing: %1$sx %2$s",
    "message.techcore.bench.built_phone": "Your phone is ready!",
    "message.techcore.bench.built_tablet": "Your tablet is ready!",
    "message.techcore.web.paid": "%1$s paid you %2$s Groschen via %3$s.",
    "message.techcore.web_server.on": "Web server of %1$s is running. It keeps %2$s websites online.",
    "message.techcore.web_server.off": "Web server of %1$s has no power: its websites are offline.",
    "tooltip.techcore.smartphone": "TechOS Mobile: right-click to open (continues where you left off). Needs a powered radio tower within 400 blocks.",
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
    models()
    blockstates()
    data()
    lang()
    print("fertig")
