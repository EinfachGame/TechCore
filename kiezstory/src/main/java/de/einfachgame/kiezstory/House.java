package de.einfachgame.kiezstory;

import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein Gebäude mit Einwohnern: alter Wohnturm, gekaufter Neubau oder selbst gebautes Gebäude.
 * Gespeichert werden der Hausanschluss, die Lampen und die Neon-Leuchten,
 * die angehen, sobald das Gebäude Strom hat.
 */
public class House {

    public int x;            // westliche Ecke (bei eigenen Gebäuden: Anschluss)
    public int z;            // nördliche Ecke
    public boolean north;    // true = Eingang zeigt nach Norden
    public boolean neubau;   // gekaufter Wohnturm
    public boolean custom;   // selbst gebaut (eigener Hausanschluss)

    public int ax, ay, az;   // Hausanschluss
    public List<int[]> lamps = new ArrayList<>();  // Redstone-Lampen {x,y,z}
    public List<int[]> neon = new ArrayList<>();   // Neon {x,y,z,farbe}

    public transient boolean powered;

    public House() {
    }

    public House(int x, int z, boolean north, boolean neubau) {
        this.x = x;
        this.z = z;
        this.north = north;
        this.neubau = neubau;
    }

    public Block anschluss(World w) {
        return w.getBlockAt(ax, ay, az);
    }

    public List<Block> lamps(World w) {
        List<Block> list = new ArrayList<>();
        if (lamps != null) {
            for (int[] p : lamps) {
                list.add(w.getBlockAt(p[0], p[1], p[2]));
            }
        }
        return list;
    }
}
