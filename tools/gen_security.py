#!/usr/bin/env python3
"""Texturen, Modelle, Rezepte und Texte: Zahlencode-Kisten, Code-Türen, Atombombe (TechCore 0.18).

Aufruf vom Projektordner aus:  python3 -I tools/gen_security.py   (danach tools/gen_guide.py)
"""
import json
import math
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402
import pix as P  # noqa: E402
from PIL import Image  # noqa: E402

S = G.S
el = S.el
A, D = G.A, G.D
wj, rj = G.wj, G.rj
TEX, ITEX = G.TEX, G.ITEX
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

TEAL = (25, 195, 195)
STEEL = (120, 128, 140)
YELLOW = (236, 184, 40)

DOORS = {"code_door": ((130, 138, 150), "plain"), "industrial_code_door": ((70, 76, 86), "hazard"),
         "reinforced_code_door": ((92, 96, 104), "rivets"), "factory_code_door": ((200, 160, 40), "factory")}


def bsave(im, name):
    im.save(TEX + name + ".png")


def keypad(im, x0, y0):
    """Kleines Ziffernfeld mit türkisem Display."""
    P.inset(im, x0, y0, x0 + 10, y0 + 13, (16, 20, 26))
    for i in range(8):
        P.put(im, x0 + 1 + i, y0 + 1, TEAL)
        P.put(im, x0 + 1 + i, y0 + 2, P.mul(TEAL, 0.6))
    for r in range(3):
        for c in range(3):
            P.put(im, x0 + 2 + c * 3, y0 + 5 + r * 3, (190, 196, 206))
            P.put(im, x0 + 3 + c * 3, y0 + 5 + r * 3, (120, 126, 136))
    P.glow(im, x0 + 8.5, y0 + 1.5, (60, 255, 120), r=0.6)


def textures():
    # ---- Codekisten
    for name, base, hz in (("code_chest", STEEL, False), ("industrial_code_chest", (66, 72, 82), True)):
        im = P.casing(base, seed=101 + len(name))
        for y in (12,):
            for x in range(2, 30):
                P.put(im, x, y, (20, 22, 26))
                P.put(im, x, y + 1, P.light(base, 0.3))
        keypad(im, 11, 15)
        if hz:
            P.hazard(im, 3, 6, 4, 28)
        bsave(im, name + "_front")
        im = P.casing(base, seed=111 + len(name))
        for x in range(2, 30):
            P.put(im, x, 12, (20, 22, 26))
            P.put(im, x, 13, P.light(base, 0.3))
        if hz:
            P.hazard(im, 26, 29, 4, 28)
        bsave(im, name + "_side")
        im = P.casing(base, seed=121 + len(name))
        P.inset(im, 6, 6, 26, 26, P.mul(base, 0.8))
        bsave(im, name + "_top")
        im = Image.new("RGB", (32, 32), (24, 26, 30))
        for y in range(32):
            for x in range(32):
                if (x + y) % 7 == 0:
                    im.putpixel((x, y), (34, 36, 42))
        bsave(im, name + "_inside")

    # ---- Türen (oben/unten) und Items
    for name, (base, style) in DOORS.items():
        for half in ("top", "bottom"):
            im = P.casing(base, seed=sum(map(ord, name + half)))
            if half == "top":
                P.inset(im, 6, 6, 26, 24, (150, 200, 220))
                for i in range(6):
                    P.put(im, 9 + i, 20 - i, (235, 248, 255))
                for x in range(6, 26):
                    P.put(im, x, 15, P.mul(base, 0.5))
            else:
                keypad(im, 21, 4)
                for y in (22, 26):
                    for x in range(4, 28):
                        P.put(im, x, y, P.mul(base, 0.6))
                        P.put(im, x, y + 1, P.light(base, 0.2))
                handle = P.rect(4, 6, 7, 16)
                P.shade(im, handle, (60, 62, 70), outline=0.5)
            if style == "hazard":
                P.hazard(im, 26 if half == "bottom" else 2, 29 if half == "bottom" else 5, 2, 30)
            if style == "rivets":
                for yy in range(3, 30, 5):
                    for xx in (3, 28):
                        P.rivet(im, xx, yy, base)
            if style == "factory":
                for x in range(1, 31):
                    for y in (1, 2, 29, 30):
                        P.put(im, x, y, (30, 30, 32) if (x // 3) % 2 else YELLOW)
            bsave(im, name + "_" + half)
        door_ = P.mask(16, lambda d, s: d.rectangle((16, 2, 48, 62), fill=255))
        win = P.mask(16, lambda d, s: d.rectangle((22, 8, 42, 26), fill=255))
        pad = P.mask(16, lambda d, s: d.rectangle((36, 34, 44, 44), fill=255))
        P.item(ITEX + name + ".png", [(door_, base, {}), (win, (150, 200, 220), {"outline": None}),
                                       (pad, TEAL, {"outline": 0.4})])

    # ---- Atombombe: Hülle mit Strahlenzeichen
    for face in ("side", "top"):
        im = P.casing((70, 92, 70) if face == "side" else (60, 64, 70), seed=131 if face == "side" else 132)
        if face == "side":
            disk = P.mask(32, lambda d, s: d.ellipse((24, 24, 104, 104), fill=255))
            P.shade(im, disk, YELLOW, outline=0.4)
            for k in range(3):
                a0 = math.radians(k * 120 - 90 - 30)
                a1 = math.radians(k * 120 - 90 + 30)
                blade = P.mask(32, lambda d, s, a0=a0, a1=a1: d.polygon(
                    [(64 + 10 * math.cos(a0), 64 + 10 * math.sin(a0)), (64 + 36 * math.cos(a0), 64 + 36 * math.sin(a0)),
                     (64 + 36 * math.cos(a1), 64 + 36 * math.sin(a1)), (64 + 10 * math.cos(a1), 64 + 10 * math.sin(a1))],
                    fill=255))
                P.shade(im, blade, (26, 26, 28), outline=None, hi=0.05, noise=1)
            hub = P.mask(32, lambda d, s: d.ellipse((56, 56, 72, 72), fill=255))
            P.shade(im, hub, (26, 26, 28), outline=None, noise=1)
            P.hazard(im, 26, 29)
        else:
            keypad(im, 11, 9)
            P.glow(im, 6, 6, (255, 50, 40), r=1.5)
            P.glow(im, 26, 6, (255, 50, 40), r=1.5)
        bsave(im, "nuke_" + face)


def models():
    for name in ("code_chest", "industrial_code_chest"):
        t = {"front": name + "_front", "side": name + "_side", "top": name + "_top", "inside": name + "_inside",
             "dark": "m_dark"}
        body = [el((1, 0, 1), (15, 10, 15), "side", {"north": "front", "up": "inside"}, full=("north", "up"))]
        lid = el((1, 10, 1), (15, 14, 15), "side", {"north": "front", "up": "top", "down": "inside"},
                 full=("north", "up"))
        S.model(name, t, body + [lid], name + "_side")
        open_lid = dict(lid)
        open_lid = json.loads(json.dumps(lid))
        open_lid["rotation"] = {"angle": 45, "axis": "x", "origin": [8, 10, 15]}
        S.model(name + "_open", t, body + [open_lid], name + "_side")
    G.cube("nuke", {"particle": "nuke_side", "north": "nuke_side", "south": "nuke_side", "east": "nuke_side",
                    "west": "nuke_side", "up": "nuke_top", "down": "nuke_top"})
    # Türen: Vorlage aus den Vanilla-Eisentür-Modellen
    jar = os.path.join("/tmp/claude-0/-home-claude/9dcd9634-3ff1-5b1e-a753-878a2ec63103/scratchpad/lib263",
                       "minecraft-clientonly-deobf-26.3.jar")
    with zipfile.ZipFile(jar) as z:
        state = z.read("assets/minecraft/blockstates/iron_door.json").decode()
        parts = {}
        for n in z.namelist():
            if n.startswith("assets/minecraft/models/block/iron_door_") and n.endswith(".json"):
                parts[n.split("/")[-1][:-5]] = json.loads(z.read(n))
    for name in DOORS:
        for part, model in parts.items():
            m = json.loads(json.dumps(model))
            m["textures"] = {"top": "techcore:block/%s_top" % name, "bottom": "techcore:block/%s_bottom" % name}
            wj(G.MOD + part.replace("iron_door", name) + ".json", m)
        wj(A + "blockstates/" + name + ".json",
           json.loads(state.replace("minecraft:block/iron_door", "techcore:block/" + name)))
        wj(A + "models/item/" + name + ".json", {"parent": "minecraft:item/generated",
                                                 "textures": {"layer0": "techcore:item/" + name}})
        wj(A + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "techcore:item/" + name}})


def blockstates():
    for name in ("code_chest", "industrial_code_chest"):
        v = {}
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for o in ("false", "true"):
                m = {"model": "techcore:block/" + name + ("_open" if o == "true" else "")}
                if y:
                    m["y"] = y
                v["facing=%s,open=%s" % (f, o)] = m
        G.bs(name, {"variants": v})
        wj(A + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + name}})
    G.bs("nuke", {"variants": {"": {"model": "techcore:block/nuke"}}})
    wj(A + "items/nuke.json", {"model": {"type": "minecraft:model", "model": "techcore:block/nuke"}})


BLOCKS = ["code_chest", "industrial_code_chest", "nuke"] + list(DOORS)


def data():
    for b in BLOCKS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}
        if b in DOORS:
            pool["conditions"].append({"condition": "minecraft:block_state_property", "block": "techcore:" + b,
                                       "properties": {"half": "lower"}})
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    for b in BLOCKS:
        if "techcore:" + b not in tag["values"]:
            tag["values"].append("techcore:" + b)
    wj(path, tag, indent=2)
    sh = G.shaped
    sh("code_chest", ["III", "ICI", "IBI"], {"I": "minecraft:iron_ingot", "C": "minecraft:chest",
                                            "B": "techcore:control_board"})
    sh("industrial_code_chest", ["SSS", "CBC", "SSS"], {"S": "techcore:steel_ingot", "C": "techcore:code_chest",
                                                       "B": "techcore:control_board"})
    sh("code_door", ["II", "IB", "II"], {"I": "minecraft:iron_ingot", "B": "techcore:control_board"})
    sh("industrial_code_door", ["SS", "SB", "SS"], {"S": "techcore:steel_ingot", "B": "techcore:control_board"})
    sh("reinforced_code_door", ["SO", "DB", "SO"], {"S": "techcore:steel_sheet", "O": "minecraft:obsidian",
                                                   "D": "techcore:industrial_code_door", "B": "techcore:control_board"})
    sh("factory_code_door", ["SY", "SB", "SY"], {"S": "techcore:steel_ingot", "Y": "minecraft:yellow_dye",
                                                "B": "techcore:control_board"}, 2)
    sh("nuke", ["TST", "SCS", "TBT"], {"T": "minecraft:tnt", "S": "techcore:steel_sheet",
                                      "C": "techcore:reactor_crystal", "B": "techcore:control_board"})


DE = {
    "block.techcore.code_chest": "Zahlencode-Kiste",
    "block.techcore.industrial_code_chest": "Industrie-Codekiste",
    "block.techcore.code_door": "Zahlencode-Tür",
    "block.techcore.industrial_code_door": "Industrie-Codetür",
    "block.techcore.reinforced_code_door": "Verstärkte Codetür",
    "block.techcore.factory_code_door": "Fabrik-Codetür",
    "block.techcore.nuke": "Atombombe",
    "tooltip.techcore.code_chest": "27 Plätze mit Zahlenschloss. Beim ersten Öffnen legst du den Code fest. Abbauen nur entsperrt; Trichter kommen nicht heran.",
    "tooltip.techcore.industrial_code_chest": "Wie die Zahlencode-Kiste, aber 54 Plätze.",
    "tooltip.techcore.code_door": "Tür mit Zahlenschloss. Schließt nach der Autosperre-Zeit von selbst. Redstone nur, wenn der Besitzer es erlaubt.",
    "tooltip.techcore.industrial_code_door": "Codetür, doppelt so explosionsfest.",
    "tooltip.techcore.reinforced_code_door": "Codetür, fast unzerstörbar durch Explosionen.",
    "tooltip.techcore.factory_code_door": "Große Fabriktür: Mehrere nebeneinander öffnen sich zusammen (bis 2 Flügel je Seite).",
    "tooltip.techcore.nuke": "Riesige Explosion (Radius 36) mit Krater, Feuer und Pilzwolke. Startcode festlegen, mit Code scharf schalten (15 s Countdown), mit Code wieder entschärfen. Nur wenn die Spielregel tntExplodes an ist.",
    "gui.techcore.keypad.enter": "Code eingeben",
    "gui.techcore.keypad.enter_new": "Neuen Code eingeben",
    "gui.techcore.keypad.ok": "Richtig!",
    "gui.techcore.keypad.wrong": "Falscher Code!",
    "gui.techcore.keypad.blocked": "Zu viele Fehlversuche – 30 Sekunden warten.",
    "gui.techcore.keypad.not_set": "Noch kein Code festgelegt.",
    "gui.techcore.keypad.code_set": "Neuer Code gespeichert.",
    "gui.techcore.keypad.code_invalid": "Der Code braucht %1$s bis %2$s Ziffern.",
    "gui.techcore.keypad.locked": "Gesperrt.",
    "gui.techcore.keypad.authorized": "%1$s ist freigegeben.",
    "gui.techcore.keypad.deauthorized": "Freigabe entfernt.",
    "gui.techcore.keypad.not_online": "Dieser Spieler ist nicht online.",
    "gui.techcore.keypad.open_trusted": "Öffnen (freigegeben)",
    "gui.techcore.keypad.new_code": "Code ändern",
    "gui.techcore.keypad.lock": "Wieder sperren",
    "gui.techcore.keypad.autolock": "Autosperre: %1$s",
    "gui.techcore.keypad.never": "aus",
    "gui.techcore.keypad.redstone_on": "Redstone: erlaubt",
    "gui.techcore.keypad.redstone_off": "Redstone: gesperrt",
    "gui.techcore.keypad.allow": "Freigeben",
    "gui.techcore.keypad.remove": "Entfernen",
    "gui.techcore.keypad.name_hint": "Spielername",
    "gui.techcore.keypad.owner": "Besitzer: %1$s",
    "gui.techcore.keypad.failed": "Fehlversuche: %1$s",
    "gui.techcore.keypad.allowed": "Freigegeben:",
    "gui.techcore.keypad.countdown": "☢ %1$s s",
    "message.techcore.nuke.armed": "☢ ATOMBOMBE SCHARF! Zündung in %1$s Sekunden!",
    "message.techcore.nuke.countdown": "☢ Atombombe: noch %1$s s",
    "message.techcore.nuke.disarmed": "Atombombe entschärft.",
    "message.techcore.nuke.gamerule": "Die Spielregel tntExplodes ist aus – die Bombe lässt sich nicht scharf schalten.",
}
EN = {
    "block.techcore.code_chest": "Code Chest",
    "block.techcore.industrial_code_chest": "Industrial Code Chest",
    "block.techcore.code_door": "Code Door",
    "block.techcore.industrial_code_door": "Industrial Code Door",
    "block.techcore.reinforced_code_door": "Reinforced Code Door",
    "block.techcore.factory_code_door": "Factory Code Door",
    "block.techcore.nuke": "Nuclear Bomb",
    "tooltip.techcore.code_chest": "27 slots with a combination lock. Set the code on first use. Can only be broken when unlocked; hoppers can't reach it.",
    "tooltip.techcore.industrial_code_chest": "Like the code chest, but 54 slots.",
    "tooltip.techcore.code_door": "Door with a combination lock. Closes by itself after the auto-lock time. Redstone only if the owner allows it.",
    "tooltip.techcore.industrial_code_door": "Code door, twice as blast resistant.",
    "tooltip.techcore.reinforced_code_door": "Code door, almost indestructible by explosions.",
    "tooltip.techcore.factory_code_door": "Large factory door: several side by side open together (up to 2 wings per side).",
    "tooltip.techcore.nuke": "Huge explosion (radius 36) with crater, fire and mushroom cloud. Set a launch code, arm with the code (15 s countdown), disarm with the code. Only if the tntExplodes game rule is on.",
    "gui.techcore.keypad.enter": "Enter code",
    "gui.techcore.keypad.enter_new": "Enter new code",
    "gui.techcore.keypad.ok": "Correct!",
    "gui.techcore.keypad.wrong": "Wrong code!",
    "gui.techcore.keypad.blocked": "Too many failed attempts – wait 30 seconds.",
    "gui.techcore.keypad.not_set": "No code set yet.",
    "gui.techcore.keypad.code_set": "New code saved.",
    "gui.techcore.keypad.code_invalid": "The code needs %1$s to %2$s digits.",
    "gui.techcore.keypad.locked": "Locked.",
    "gui.techcore.keypad.authorized": "%1$s is now allowed.",
    "gui.techcore.keypad.deauthorized": "Permission removed.",
    "gui.techcore.keypad.not_online": "This player is not online.",
    "gui.techcore.keypad.open_trusted": "Open (allowed)",
    "gui.techcore.keypad.new_code": "Change code",
    "gui.techcore.keypad.lock": "Lock again",
    "gui.techcore.keypad.autolock": "Auto-lock: %1$s",
    "gui.techcore.keypad.never": "off",
    "gui.techcore.keypad.redstone_on": "Redstone: allowed",
    "gui.techcore.keypad.redstone_off": "Redstone: blocked",
    "gui.techcore.keypad.allow": "Allow",
    "gui.techcore.keypad.remove": "Remove",
    "gui.techcore.keypad.name_hint": "Player name",
    "gui.techcore.keypad.owner": "Owner: %1$s",
    "gui.techcore.keypad.failed": "Failed attempts: %1$s",
    "gui.techcore.keypad.allowed": "Allowed:",
    "gui.techcore.keypad.countdown": "☢ %1$s s",
    "message.techcore.nuke.armed": "☢ NUCLEAR BOMB ARMED! Detonation in %1$s seconds!",
    "message.techcore.nuke.countdown": "☢ Nuclear bomb: %1$s s left",
    "message.techcore.nuke.disarmed": "Nuclear bomb disarmed.",
    "message.techcore.nuke.gamerule": "The tntExplodes game rule is off – the bomb cannot be armed.",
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
