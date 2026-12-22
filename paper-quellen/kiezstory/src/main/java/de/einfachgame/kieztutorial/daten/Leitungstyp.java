package de.einfachgame.kieztutorial.daten;

import org.bukkit.Color;
import org.bukkit.Material;

import java.util.Set;

/** Eine Leitungsart aus der config.yml (z. B. Strom oder Wasser). */
public record Leitungstyp(String schluessel, String name, String symbol, Color farbe,
                          Material boxBlock, Set<Material> materialien, Set<String> techcore) {
}
