#!/usr/bin/env python3
"""Erzeugt Texturen, Modelle, Blockstates, Rezepte und Texte für Handy, Bank und Zähler (TechCore 0.11).

Aufruf vom Projektordner aus:  python3 -I tools/gen_economy.py
Danach tools/gen_guide.py laufen lassen (Handbuch).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_industry as G  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402

S = G.S
el, cyl_y = S.el, S.cyl_y
N = G.N
A, D, MOD = G.A, G.D, G.MOD
wj, rj = G.wj, G.rj
fill, save = G.fill, G.save
STEEL, DARK, DARKER, BRASS, YELLOW, GREEN, RED, BLUE = (G.STEEL, G.DARK, G.DARKER, G.BRASS, G.YELLOW, G.GREEN,
                                                         G.RED, G.BLUE)


# ====================================================================== Texturen
def screen(im, x0, y0, x1, y1, c=(30, 70, 110)):
    fill(im, x0 - 1, y0 - 1, x1 + 1, y1 + 1, DARKER)
    fill(im, x0, y0, x1, y1, c)
    fill(im, x0, y0, x1, y0 + 1, tuple(min(255, v + 40) for v in c))


def textures():
    # Bankautomat: Bildschirm mit Münze, Tastenfeld, Kartenschlitz, Geldausgabe
    im = G.panel(DARK, seed=21)
    screen(im, 5, 4, 27, 14)
    G.circle(im, 16, 9, 4, BRASS)
    G.circle(im, 16, 9, 2, YELLOW)
    for r in range(3):
        for c in range(3):
            fill(im, 6 + c * 4, 17 + r * 3, 9 + c * 4, 19 + r * 3, (200, 204, 210))
    fill(im, 6, 26, 9, 28, RED)
    fill(im, 10, 26, 13, 28, YELLOW)
    fill(im, 14, 26, 17, 28, GREEN)
    fill(im, 20, 18, 27, 20, DARKER)          # Kartenschlitz
    fill(im, 21, 18, 26, 19, (10, 10, 12))
    fill(im, 19, 24, 28, 28, DARKER)          # Geldfach
    fill(im, 20, 25, 27, 26, (10, 10, 12))
    save(im, "atm_front")
    im = G.panel(DARK, seed=22)
    fill(im, 3, 3, 29, 6, YELLOW)
    save(im, "atm_side")

    # Zähler: Anzeige mit Ziffern und Symbol (Blitz oder Tropfen)
    for name, color, symbol in (("power_meter", YELLOW, "bolt"), ("water_meter", BLUE, "drop")):
        im = G.panel(STEEL, seed=31 if symbol == "bolt" else 32)
        screen(im, 5, 5, 27, 13, (20, 40, 25))
        for i in range(6):                     # Ziffernrollen
            fill(im, 6 + i * 3 + (1 if i > 2 else 0), 7, 8 + i * 3 + (1 if i > 2 else 0), 11, (90, 220, 110))
        px = im.load()
        if symbol == "bolt":
            for (x, y) in ((17, 16), (16, 17), (15, 18), (14, 19), (13, 20), (14, 20), (15, 20), (16, 20),
                           (17, 20), (16, 21), (15, 22), (14, 23), (13, 24), (12, 25), (18, 16), (17, 17),
                           (16, 18), (15, 19), (15, 21), (14, 22), (13, 23)):
                px[x, y] = color
        else:
            G.circle(im, 16, 23, 4, color)
            for y in range(15, 20):
                w = (y - 15) // 2 + 1
                for x in range(16 - w, 16 + w):
                    px[x, y] = color
        fill(im, 23, 17, 27, 21, color)        # Kontrolllampe
        save(im, name + "_front")
        # Ausgang (Rückseite für den Kunden): Pfeil
        im = G.panel(STEEL, seed=33)
        G.circle(im, 16, 16, 9, DARKER)
        G.circle(im, 16, 16, 7, color)
        px = im.load()
        for i in range(5):
            for x in range(14 - i, 18 + i):
                px[x, 12 + i] = DARKER
        fill(im, 14, 17, 18, 22, DARKER)
        save(im, name + "_out")

    # Antennen-Paneel und Parabolschüssel
    im = G.rgb((226, 228, 232))
    S.grain(im, 6, 41, streak=4)
    G.frame(im, (150, 154, 160))
    for y in range(4, 30, 5):
        fill(im, 3, y, 29, y + 1, (196, 200, 206))
    save(im, "antenna_panel")
    im = G.rgb((216, 220, 226))
    G.circle(im, 16, 16, 15, (190, 194, 200))
    G.circle(im, 16, 16, 11, (226, 230, 236))
    G.circle(im, 16, 16, 3, DARK)
    save(im, "dish")

    # Smartphone (Item, 16x16)
    def phone(d):
        d.rounded_rectangle((16, 2, 48, 62), radius=6, fill=(24, 26, 30, 255))
        d.rectangle((19, 9, 45, 52), fill=(32, 110, 210, 255))
        d.rectangle((19, 9, 45, 12), fill=(10, 30, 60, 255))
        for r in range(3):
            for c in range(3):
                col = [(240, 190, 40), (90, 200, 90), (230, 80, 70), (160, 90, 210), (250, 250, 250),
                       (60, 200, 220), (240, 140, 40), (120, 220, 120), (200, 200, 210)][r * 3 + c]
                d.rectangle((21 + c * 8, 16 + r * 10, 26 + c * 8, 21 + r * 10), fill=col + (255,))
        d.rectangle((28, 55, 36, 58), fill=(110, 116, 126, 255))
    G.item16("smartphone", phone)


# ====================================================================== Modelle
def models():
    G.cube("atm", {"particle": "atm_side", "north": "atm_front", "south": "atm_side", "east": "atm_side",
                   "west": "atm_side", "up": "machine_top", "down": "machine_top"})
    for name in ("power_meter", "water_meter"):
        # Norden = Ausgang (Blickrichtung beim Setzen), Süden = Anzeige zum Spieler hin
        G.cube(name, {"particle": name + "_front", "north": name + "_out", "south": name + "_front",
                      "east": "machine_side", "west": "machine_side", "up": "machine_top", "down": "machine_top"})

    base = {"steel": "m_steel", "dark": "m_dark", "girder": "m_girder", "red": "m_red", "hazard": "m_hazard",
            "panel": "antenna_panel", "dish": "dish", "side": "machine_side", "front": "wireless_sender_front"}

    def legs(a, b, y0, y1):
        return [el((x, y0, z), (x + 1.5, y1, z + 1.5), "girder") for x, z in ((a, a), (b, a), (a, b), (b, b))]

    def ring(a, b, y):
        w = b + 1.5
        return [el((a, y, a), (w, y + 1, a + 1), "girder"), el((a, y, b + 0.5), (w, y + 1, w), "girder"),
                el((a, y, a + 1), (a + 1, y + 1, b + 0.5), "girder"), el((b + 0.5, y, a + 1), (w, y + 1, b + 0.5), "girder")]

    # Unten: Betonfuß, breite Beine, Technikschrank
    e = [el((0, 0, 0), (16, 2, 16), "hazard"), el((1, 2, 1), (15, 3, 15), "dark")]
    e += legs(1.5, 13, 3, 16)
    for y in (7, 12):
        e += ring(1.5, 13, y)
    e += [el((5, 3, 5), (11, 11, 11), "side", {"north": "front"}, full=("north",)),
          el((5.5, 11, 5.5), (10.5, 12, 10.5), "dark")]
    S.model("radio_tower", base, e, "m_girder")

    # Mitte: schmaler werdend, zwei Schüsseln
    e = legs(2.5, 12, 0, 16)
    for y in (3, 9, 15):
        e += ring(2.5, 12, y)
    e += [el((7.25, 0, 7.25), (8.75, 16, 8.75), "steel"),
          el((0, 6, 6), (1, 12, 12), "dish", full=("west", "east")), el((1, 8.5, 8.5), (2.5, 9.5, 9.5), "dark"),
          el((15, 4, 5), (16, 10, 11), "dish", full=("west", "east")), el((13.5, 6.5, 7.5), (15, 7.5, 8.5), "dark")]
    S.model("radio_tower_mid", base, e, "m_girder")

    # Oben: Plattform, Antennenpaneele, Spitze mit roter Lampe (ragt etwas über den Block hinaus)
    e = legs(2.5, 12, 0, 6)
    e += [el((2, 6, 2), (14, 7, 14), "dark")]
    e += cyl_y(7, 24, 8, 8, 1, "steel")
    e += [el((6.5, 9, 3), (9.5, 15, 4), "panel", full=("north", "south")),
          el((6.5, 9, 12), (9.5, 15, 13), "panel", full=("north", "south")),
          el((3, 9, 6.5), (4, 15, 9.5), "panel", full=("east", "west")),
          el((12, 9, 6.5), (13, 15, 9.5), "panel", full=("east", "west")),
          el((7.5, 7, 3.5), (8.5, 8, 12.5), "dark"), el((3.5, 7, 7.5), (12.5, 8, 8.5), "dark"),
          el((7, 24, 7), (9, 26, 9), "red")]
    S.model("radio_tower_top", base, e, "m_girder")


def blockstates():
    for name in ("atm", "power_meter", "water_meter"):
        G.bs(name, G.horizontal(lambda f, y, n=name: {"facing=" + f: dict({"model": "techcore:block/" + n},
                                                                           **({"y": y} if y else {}))}))
    G.bs("radio_tower_part", {"variants": {"part=1": {"model": "techcore:block/radio_tower_mid"},
                                           "part=2": {"model": "techcore:block/radio_tower_top"}}})
    for b in ("atm", "power_meter", "water_meter"):
        wj(A + "items/" + b + ".json", {"model": {"type": "minecraft:model", "model": "techcore:block/" + b}})
    # Smartphone-Modell: siehe gen_electronics.py (eingefärbt nach Bauplan)


BLOCKS = ["atm", "power_meter", "water_meter"]


def data():
    for b in BLOCKS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "techcore:" + b}],
                "condition": {"type": "minecraft:survives_explosion"}}
        wj(D + "loot_table/blocks/" + b + ".json", {"type": "minecraft:block", "pools": [pool],
                                                     "random_sequence": "techcore:blocks/" + b})
    path = G.MC + "tags/block/mineable/pickaxe.json"
    tag = rj(path)
    for b in BLOCKS + ["radio_tower_part"]:
        if "techcore:" + b not in tag["values"]:
            tag["values"].append("techcore:" + b)
    wj(path, tag, indent=2)

    I = "minecraft:iron_ingot"
    R = "minecraft:redstone"
    G.shaped("atm", ["IGI", "RER", "ICI"], {"I": I, "G": "minecraft:glass_pane", "R": R,
                                           "E": "minecraft:emerald", "C": "minecraft:chest"})
    G.shaped("power_meter", ["IGI", "CKC", "III"], {"I": I, "G": "minecraft:glass_pane", "C": "techcore:cable",
                                                   "K": "minecraft:clock"})
    G.shaped("water_meter", ["IGI", "PKP", "III"], {"I": I, "G": "minecraft:glass_pane", "P": "techcore:fluid_pipe",
                                                   "K": "minecraft:clock"})
    G.shaped("smartphone", ["IGI", "IRI", "ICI"], {"I": I, "G": "minecraft:glass_pane", "R": R,
                                                  "C": "minecraft:copper_ingot"})


# ====================================================================== Texte
DE = {
    "block.techcore.atm": "TechCore-Bankautomat",
    "block.techcore.power_meter": "TechCore-Stromzähler",
    "block.techcore.water_meter": "TechCore-Wasserzähler",
    "block.techcore.radio_tower_part": "TechCore-Funkmast",
    "item.techcore.smartphone": "TechCore-Smartphone",

    "tooltip.techcore.atm": "Rechtsklick mit Erzen, Barren oder Edelsteinen: zahlt sie als Groschen auf dein Konto ein. Leere Hand: Kontostand. Schleichen: Kurse.",
    "tooltip.techcore.power_meter": "Verkauft Strom an einen anderen Spieler. Hinten rein, vorne raus. Der Kunde bezahlt pro 100 Strom automatisch vom Konto.",
    "tooltip.techcore.water_meter": "Verkauft Wasser an einen anderen Spieler. Hinten rein, vorne raus. Der Kunde bezahlt pro 1000 mB automatisch vom Konto.",
    "tooltip.techcore.smartphone": "TechOS für die Hosentasche: Rechtsklick öffnet es. Braucht einen Funkmast mit Strom in 400 Blöcken.",
    "tooltip.techcore.radio_tower": "Funkmast (3 Blöcke hoch): Mit Strom (40 pro Sekunde) haben alle PCs und Handys in 400 Blöcken Netz.",
    "tooltip.techcore.computer": "PC mit TechOS 2.0: Desktop, Fenster, App Store. Braucht 100 Strom pro Sekunde und einen Funkmast mit Strom in höchstens 400 Blöcken.",
    "gui.techcore.pc.need_tower": "TechOS: Kein Netz. Ein Funkmast mit Strom muss höchstens 400 Blöcke entfernt sein.",

    "message.techcore.atm.deposit": "%1$s Groschen eingezahlt. Kontostand: %2$s Groschen",
    "message.techcore.atm.balance": "Kontostand: %1$s Groschen",
    "message.techcore.atm.rates": "Kurse (Groschen je Stück): %1$s",
    "message.techcore.bank.invalid": "Überweisung nicht möglich: Empfänger oder Betrag ungültig.",
    "message.techcore.bank.sent": "%1$s Groschen an %2$s überwiesen.",
    "message.techcore.bank.received": "Du hast %1$s Groschen von %2$s bekommen.",
    "message.techcore.bank.no_money": "Nicht genug Groschen auf dem Konto.",
    "message.techcore.market.hand_empty": "Nimm den Gegenstand, den du verkaufen willst, in die Haupthand (Handy in die Zweithand).",
    "message.techcore.market.bad_price": "Der Preis muss zwischen 1 und 1.000.000 Groschen liegen.",
    "message.techcore.market.too_many": "Du hast schon zu viele Angebote. Nimm erst eins zurück.",
    "message.techcore.market.listed": "Angebot eingestellt: %1$sx %2$s für %3$s Groschen.",
    "message.techcore.market.gone": "Dieses Angebot gibt es nicht mehr.",
    "message.techcore.market.cancelled": "Angebot zurückgenommen: %1$sx %2$s",
    "message.techcore.market.bought": "Gekauft: %1$sx %2$s",
    "message.techcore.market.sold": "TechBay: %1$sx %2$s wurde für %3$s Groschen verkauft!",
    "message.techcore.meter.price": "Preis: %1$s Groschen pro %2$s (Rechtsklick +1, Schleichen -1)",
    "message.techcore.meter.cancelled": "Vertrag gekündigt.",
    "message.techcore.meter.signed": "Vertrag mit %1$s abgeschlossen: %2$s Groschen pro %3$s. Kündigen: Schleichen + Rechtsklick oder in der Verträge-App.",
    "message.techcore.meter.info": "Anbieter %1$s, Kunde %2$s, %3$s Groschen pro %4$s",
    "scanner.techcore.meter": "Anbieter %1$s, Kunde %2$s, %3$s Groschen pro %4$s, geliefert %5$s, bezahlt %6$s Groschen",
    "status.techcore.no_money": "Kunde hat kein Geld",
    "status.techcore.no_contract": "kein Kunde",
    "unit.techcore.energy": "100 Strom",
    "unit.techcore.water": "1000 mB Wasser",
}

EN = {
    "block.techcore.atm": "TechCore ATM",
    "block.techcore.power_meter": "TechCore Power Meter",
    "block.techcore.water_meter": "TechCore Water Meter",
    "block.techcore.radio_tower_part": "TechCore Radio Tower",
    "item.techcore.smartphone": "TechCore Smartphone",
    "tooltip.techcore.atm": "Right-click with ores, ingots or gems: deposits them as Groschen. Empty hand: balance. Sneak: rates.",
    "tooltip.techcore.power_meter": "Sells power to another player. In at the back, out at the front. The customer pays per 100 energy automatically.",
    "tooltip.techcore.water_meter": "Sells water to another player. In at the back, out at the front. The customer pays per 1000 mB automatically.",
    "tooltip.techcore.smartphone": "TechOS in your pocket: right-click to open. Needs a powered radio tower within 400 blocks.",
    "tooltip.techcore.radio_tower": "Radio tower (3 blocks tall): with power (40 per second) all PCs and phones within 400 blocks have signal.",
    "tooltip.techcore.computer": "PC with TechOS 2.0: desktop, windows, app store. Needs 100 energy per second and a powered radio tower within 400 blocks.",
    "gui.techcore.pc.need_tower": "TechOS: no signal. A powered radio tower must be within 400 blocks.",
    "message.techcore.atm.deposit": "Deposited %1$s Groschen. Balance: %2$s Groschen",
    "message.techcore.atm.balance": "Balance: %1$s Groschen",
    "message.techcore.atm.rates": "Rates (Groschen each): %1$s",
    "message.techcore.bank.invalid": "Transfer not possible: invalid recipient or amount.",
    "message.techcore.bank.sent": "Sent %1$s Groschen to %2$s.",
    "message.techcore.bank.received": "You received %1$s Groschen from %2$s.",
    "message.techcore.bank.no_money": "Not enough Groschen.",
    "message.techcore.market.hand_empty": "Hold the item you want to sell in your main hand (phone in the offhand).",
    "message.techcore.market.bad_price": "The price must be between 1 and 1,000,000 Groschen.",
    "message.techcore.market.too_many": "You have too many listings. Take one back first.",
    "message.techcore.market.listed": "Listed: %1$sx %2$s for %3$s Groschen.",
    "message.techcore.market.gone": "This listing no longer exists.",
    "message.techcore.market.cancelled": "Listing taken back: %1$sx %2$s",
    "message.techcore.market.bought": "Bought: %1$sx %2$s",
    "message.techcore.market.sold": "TechBay: %1$sx %2$s sold for %3$s Groschen!",
    "message.techcore.meter.price": "Price: %1$s Groschen per %2$s (right-click +1, sneak -1)",
    "message.techcore.meter.cancelled": "Contract cancelled.",
    "message.techcore.meter.signed": "Contract with %1$s: %2$s Groschen per %3$s. Cancel: sneak + right-click or in the Contracts app.",
    "message.techcore.meter.info": "Provider %1$s, customer %2$s, %3$s Groschen per %4$s",
    "scanner.techcore.meter": "Provider %1$s, customer %2$s, %3$s Groschen per %4$s, delivered %5$s, paid %6$s Groschen",
    "status.techcore.no_money": "customer has no money",
    "status.techcore.no_contract": "no customer",
    "unit.techcore.energy": "100 energy",
    "unit.techcore.water": "1000 mB water",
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
