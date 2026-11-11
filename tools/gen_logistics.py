#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Rezepte und Texte für Logistik und Steuerung (TechCore 0.13).

Aufruf vom Projektordner aus:  python3 -I tools/gen_logistics.py   (danach tools/gen_guide.py)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402

S = G.S
el = S.el
A, D = G.A, G.D
wj, rj = G.wj, G.rj
fill, save = G.fill, G.save
STEEL, DARK, DARKER, BRASS, YELLOW, GREEN, RED, BLUE = (G.STEEL, G.DARK, G.DARKER, G.BRASS, G.YELLOW, G.GREEN,
                                                         G.RED, G.BLUE)
LIT = (255, 60, 40)
OFF = (110, 30, 25)


def textures():
    # Item-Sammler: Gitter-Trichter oben, Seiten mit Lüftungsschlitzen
    im = G.panel(STEEL, seed=71)
    G.circle(im, 16, 16, 13, DARKER)
    G.circle(im, 16, 16, 11, (70, 76, 86))
    for i in range(6, 27, 4):
        fill(im, i, 6, i + 1, 27, DARKER)
        fill(im, 6, i, 27, i + 1, DARKER)
    G.circle(im, 16, 16, 3, BRASS)
    save(im, "collector_top")
    im = G.panel(STEEL, seed=72)
    fill(im, 4, 10, 28, 12, DARKER)
    fill(im, 4, 15, 28, 17, DARKER)
    fill(im, 4, 20, 28, 22, DARKER)
    fill(im, 24, 4, 28, 7, GREEN)
    save(im, "collector_side")
    # Rutsche (Blech mit Nieten)
    im = G.panel((150, 156, 166), seed=73)
    for y in (3, 28):
        for x in (3, 15, 28):
            fill(im, x, y, x + 1, y + 1, DARKER)
    save(im, "chute")
    # Taktgeber: Zifferblatt mit Zeiger
    for on in (False, True):
        im = G.rgb((120, 120, 124))
        S.grain(im, 6, 74, streak=4)
        G.frame(im, (70, 70, 74))
        G.circle(im, 16, 16, 11, (232, 228, 214))
        for (x, y) in ((16, 6), (26, 16), (16, 26), (6, 16)):
            fill(im, x - 1, y - 1, x + 1, y + 1, (60, 60, 60))
        fill(im, 15, 9, 17, 17, (40, 40, 40))
        fill(im, 16, 15, 23, 17, (40, 40, 40))
        for (x, y) in ((3, 3), (27, 3), (3, 27), (27, 27)):
            fill(im, x, y, x + 3, y + 3, LIT if on else OFF)
        save(im, "redstone_timer_top" + ("_on" if on else ""))
    # Füllstandsschalter: Front mit Balkenanzeige und Lampe
    for on in (False, True):
        im = G.panel(DARK, seed=75)
        fill(im, 6, 5, 26, 24, DARKER)
        for i in range(5):
            c = (GREEN if i < 2 else YELLOW if i < 4 else RED) if on or i < 2 else (50, 54, 60)
            fill(im, 8, 21 - i * 3, 24, 23 - i * 3, c)
        G.circle(im, 16, 28, 2, LIT if on else OFF)
        save(im, "level_switch_front" + ("_on" if on else ""))

    def tool(d):
        d.line((10, 54, 40, 24), fill=(150, 156, 166, 255), width=7)
        d.line((10, 54, 40, 24), fill=(200, 205, 212, 255), width=3)
        d.ellipse((36, 8, 58, 30), fill=(40, 120, 220, 255))
        d.ellipse((42, 14, 52, 24), fill=(160, 210, 255, 255))
        d.rectangle((6, 50, 16, 60), fill=(200, 60, 40, 255))
    G.item16("link_tool", tool)


def models():
    base = {"steel": "m_steel", "dark": "m_dark", "brass": "m_brass", "chute": "chute", "top": "collector_top",
            "side": "collector_side", "red": "m_red"}
    e = [el((1, 0, 1), (15, 10, 15), "side", {"up": "top"}, full=("up",)),
         el((3, 10, 3), (13, 12, 13), "dark", {"up": "top"}),
         el((0, 0, 0), (16, 2, 16), "dark")]
    S.model("item_collector", base, e, "collector_side")
    e = [el((2, 0, 2), (14, 16, 4), "chute"), el((2, 0, 12), (14, 16, 14), "chute"),
         el((2, 0, 4), (4, 16, 12), "chute"), el((12, 0, 4), (14, 16, 12), "chute"),
         el((1, 14, 1), (15, 16, 3), "dark"), el((1, 14, 13), (15, 16, 15), "dark"),
         el((1, 14, 3), (3, 16, 13), "dark"), el((13, 14, 3), (15, 16, 13), "dark")]
    S.model("chute", base, e, "chute")
    for on in ("", "_on"):
        b = dict(base, face="redstone_timer_top" + on)
        e = [el((0, 0, 0), (16, 4, 16), "dark", {"up": "face"}, full=("up",))]
        S.model("redstone_timer" + on, b, e, "redstone_timer_top")
        G.cube("level_switch" + on, {"particle": "m_dark", "north": "level_switch_front" + on, "south": "m_dark",
                                     "east": "m_dark", "west": "m_dark", "up": "m_dark", "down": "m_dark"})


def blockstates():
    G.bs("item_collector", {"variants": {"": {"model": "techcore:block/item_collector"}}})
    G.bs("chute", {"variants": {"": {"model": "techcore:block/chute"}}})
    G.bs("redstone_timer", {"variants": {"powered=false": {"model": "techcore:block/redstone_timer"},
                                         "powered=true": {"model": "techcore:block/redstone_timer_on"}}})
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for p in ("false", "true"):
            m = {"model": "techcore:block/level_switch" + ("_on" if p == "true" else "")}
            if y:
                m["y"] = y
            v["facing=%s,powered=%s" % (f, p)] = m
    G.bs("level_switch", {"variants": v})
    for b in ("item_collector", "chute", "redstone_timer", "level_switch"):
        wj(A + "items/" + b + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + b}})
    wj(A + "models/item/link_tool.json", {"parent": "minecraft:item/handheld",
                                          "textures": {"layer0": "techcore:item/link_tool"}})
    wj(A + "items/link_tool.json", {"model": {"type": "minecraft:model", "model": "techcore:item/link_tool"}})


BLOCKS = ["item_collector", "chute", "redstone_timer", "level_switch"]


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
    G.shaped("link_tool", ["  R", " I ", "I  "], {"R": R, "I": I})
    G.shaped("item_collector", ["IHI", "NRN"], {"I": I, "H": "minecraft:hopper", "R": R,
                                               "N": "minecraft:gold_nugget"})
    G.shaped("chute", ["I I", "I I", "I I"], {"I": I}, 4)
    G.shaped("redstone_timer", [" R ", "RCR", "SSS"], {"R": R, "C": "minecraft:clock", "S": "minecraft:stone"})
    G.shaped("level_switch", ["IRI", "ICI", "III"], {"I": I, "R": R, "C": "minecraft:comparator"})


DE = {
    "block.techcore.item_collector": "TechCore-Item-Sammler",
    "block.techcore.chute": "TechCore-Rutsche",
    "block.techcore.redstone_timer": "TechCore-Redstone-Taktgeber",
    "block.techcore.level_switch": "TechCore-Füllstandsschalter",
    "item.techcore.link_tool": "TechCore-Verbindungswerkzeug",
    "tooltip.techcore.item_collector": "Saugt herumliegende Gegenstände im Umkreis von 5 Blöcken ein und gibt sie nach unten weiter. Redstone schaltet ihn aus.",
    "tooltip.techcore.chute": "Senkrechter, schneller Itemweg nach unten. Nimmt aus dem Behälter darüber und fängt hineinfallende Gegenstände.",
    "tooltip.techcore.redstone_timer": "Gibt regelmäßig einen Redstone-Impuls. Rechtsklick +0,5 s, Schleichen + Rechtsklick -0,5 s.",
    "tooltip.techcore.level_switch": "Misst den Behälter vor sich: ab der eingestellten Füllung volles Redstone-Signal. Rechtsklick +5 %, Schleichen -5 %, mit Hebel: umkehren.",
    "tooltip.techcore.link_tool": "Für den Mechanischen Arm: Arm anklicken = auswählen. Schleichen + Klick auf Kisten/Maschinen = Ziel, nochmal = Quelle, nochmal = lösen.",
    "gui.techcore.arm.status.redstone": "angehalten (Redstone)",
    "gui.techcore.arm.mode.round_robin": "reihum",
    "gui.techcore.arm.mode.priority": "nach Priorität",
    "gui.techcore.arm.filter.all": "alles",
    "message.techcore.arm.info_linked": "Arm: %1$s · %2$s Quelle(n) → %3$s Ziel(e) · %4$s · Filter: %5$s · Drehzahl %6$s · Reichweite %7$s",
    "message.techcore.arm.upgrade": "%1$s eingebaut (Reichweite jetzt %2$s)",
    "message.techcore.arm.upgrade_full": "Davon passen keine mehr hinein (höchstens 4; Effizienz braucht der Arm nicht).",
    "message.techcore.arm.filter_added": "Filter: %1$s hinzugefügt",
    "message.techcore.arm.filter_removed": "Filter: %1$s entfernt",
    "message.techcore.arm.filter_full": "Filter voll (9 Gegenstände)",
    "message.techcore.arm.link.self": "Der Arm kann nicht mit sich selbst verbunden werden.",
    "message.techcore.arm.link.too_far": "Zu weit weg. Reichweite-Upgrades helfen.",
    "message.techcore.arm.link.full": "Höchstens 8 Quellen und 8 Ziele.",
    "message.techcore.arm.link.source_added": "Als Quelle verknüpft (%1$s Quellen, %2$s Ziele)",
    "message.techcore.arm.link.source_removed": "Verknüpfung gelöst (%1$s Quellen, %2$s Ziele)",
    "message.techcore.arm.link.target_added": "Als Ziel verknüpft (%1$s Quellen, %2$s Ziele)",
    "message.techcore.arm.link.target_removed": "Ziel gelöst (%1$s Quellen, %2$s Ziele)",
    "message.techcore.link.mode": "Verteilung: %1$s",
    "message.techcore.link.selected": "Arm ausgewählt: %1$s Quellen, %2$s Ziele, Reichweite %3$s. Jetzt mit Schleichen Kisten anklicken.",
    "message.techcore.link.no_arm": "Erst einen Mechanischen Arm anklicken.",
    "message.techcore.link.no_inventory": "Das ist kein Behälter.",
    "message.techcore.link.cleared": "Alle Verknüpfungen und der Filter wurden gelöscht.",
    "message.techcore.timer.set": "Takt: alle %1$s Sekunden",
    "message.techcore.level_switch.set": "Schaltet bei %1$s %% (jetzt: %2$s)",
    "message.techcore.level_switch.inverted": "Umgekehrt: Signal, solange es darunter ist",
    "message.techcore.level_switch.normal": "Normal: Signal, sobald es erreicht ist",
}

EN = {
    "block.techcore.item_collector": "TechCore Item Collector",
    "block.techcore.chute": "TechCore Chute",
    "block.techcore.redstone_timer": "TechCore Redstone Timer",
    "block.techcore.level_switch": "TechCore Threshold Switch",
    "item.techcore.link_tool": "TechCore Linking Tool",
    "tooltip.techcore.item_collector": "Collects dropped items within 5 blocks and passes them down. Redstone turns it off.",
    "tooltip.techcore.chute": "Fast vertical item path downwards. Pulls from the container above and catches falling items.",
    "tooltip.techcore.redstone_timer": "Emits a redstone pulse regularly. Right-click +0.5 s, sneak + right-click -0.5 s.",
    "tooltip.techcore.level_switch": "Measures the container in front: full redstone signal from the set fill level. Right-click +5 %, sneak -5 %, with lever: invert.",
    "tooltip.techcore.link_tool": "For the Mechanical Arm: click the arm = select. Sneak + click chests/machines = target, again = source, again = unlink.",
    "gui.techcore.arm.status.redstone": "stopped (redstone)",
    "gui.techcore.arm.mode.round_robin": "round robin",
    "gui.techcore.arm.mode.priority": "by priority",
    "gui.techcore.arm.filter.all": "everything",
    "message.techcore.arm.info_linked": "Arm: %1$s · %2$s source(s) → %3$s target(s) · %4$s · filter: %5$s · speed %6$s · range %7$s",
    "message.techcore.arm.upgrade": "%1$s installed (range now %2$s)",
    "message.techcore.arm.upgrade_full": "No more of these fit (max 4; the arm needs no efficiency).",
    "message.techcore.arm.filter_added": "Filter: %1$s added",
    "message.techcore.arm.filter_removed": "Filter: %1$s removed",
    "message.techcore.arm.filter_full": "Filter full (9 items)",
    "message.techcore.arm.link.self": "The arm cannot link to itself.",
    "message.techcore.arm.link.too_far": "Too far away. Range upgrades help.",
    "message.techcore.arm.link.full": "At most 8 sources and 8 targets.",
    "message.techcore.arm.link.source_added": "Linked as source (%1$s sources, %2$s targets)",
    "message.techcore.arm.link.source_removed": "Unlinked (%1$s sources, %2$s targets)",
    "message.techcore.arm.link.target_added": "Linked as target (%1$s sources, %2$s targets)",
    "message.techcore.arm.link.target_removed": "Target unlinked (%1$s sources, %2$s targets)",
    "message.techcore.link.mode": "Distribution: %1$s",
    "message.techcore.link.selected": "Arm selected: %1$s sources, %2$s targets, range %3$s. Now sneak-click containers.",
    "message.techcore.link.no_arm": "Click a Mechanical Arm first.",
    "message.techcore.link.no_inventory": "That is not a container.",
    "message.techcore.link.cleared": "All links and the filter were cleared.",
    "message.techcore.timer.set": "Interval: every %1$s seconds",
    "message.techcore.level_switch.set": "Switches at %1$s %% (now: %2$s)",
    "message.techcore.level_switch.inverted": "Inverted: signal while below",
    "message.techcore.level_switch.normal": "Normal: signal once reached",
}


def lang():
    for code, extra in (("de_de", DE), ("en_us", EN)):
        path = A + "lang/" + code + ".json"
        d = rj(path)
        d.update(extra)
        wj(path, d, indent=2)


if __name__ == "__main__":
    textures()
    import gen_retex  # neue Texturen (0.14.1)
    gen_retex.items()
    gen_retex.logistics_blocks()
    models()
    blockstates()
    data()
    lang()
    print("fertig")
