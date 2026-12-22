package de.einfachgame.kiezstory;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.World;
import org.bukkit.block.Block;

public class House {
   public int x;
   public int z;
   public boolean north;
   public boolean neubau;
   public boolean custom;
   /** KiezStory: Wohnhaus der KiezMap-Stadt (Hausanschluss in der Kammer im Versorgungsgang darunter). */
   public boolean mapHouse;
   public int ax;
   public int ay;
   public int az;
   public List<int[]> lamps = new ArrayList();
   public List<int[]> neon = new ArrayList();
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
      return w.getBlockAt(this.ax, this.ay, this.az);
   }

   public List<Block> lamps(World w) {
      List<Block> list = new ArrayList();
      if (this.lamps != null) {
         for(int[] p : this.lamps) {
            list.add(w.getBlockAt(p[0], p[1], p[2]));
         }
      }

      return list;
   }
}
