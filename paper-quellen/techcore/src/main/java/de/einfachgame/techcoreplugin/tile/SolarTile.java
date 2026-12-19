package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

public class SolarTile extends Tile {
   public static final int CAPACITY = 500;
   private boolean sun;

   public SolarTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Tile.Role role() {
      return Tile.Role.PRODUCER;
   }

   public int capacity() {
      return 500;
   }

   public void tick(long time) {
      if (time % 20L == 0L) {
         long day = this.world.getTime();
         this.sun = day < 12300L && !this.world.hasStorm() && this.block().getRelative(BlockFace.UP).getLightFromSky() >= 15;
      }

      if (this.sun) {
         this.addEnergy(1);
      }

   }

   public int leistung() {
      return this.sun && this.energy < 500 ? 1 : 0;
   }

   public List<Component> status() {
      int var10000 = this.energy;
      return List.of(Component.text("Energie: " + var10000 + " / 500"), Component.text("Status: " + (this.sun ? "Sonne – erzeugt 1 Strom je Tick" : "keine Sonne")));
   }
}
