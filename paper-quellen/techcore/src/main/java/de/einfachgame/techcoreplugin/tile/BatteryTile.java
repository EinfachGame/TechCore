package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Block;

public class BatteryTile extends Tile {
   public static final int CAPACITY = 10000;

   public BatteryTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Tile.Role role() {
      return Tile.Role.STORAGE;
   }

   public int capacity() {
      return 10000;
   }

   public void tick(long time) {
   }

   public List<Component> status() {
      int pct = this.energy * 100 / 10000;
      return List.of(Component.text("Energie: " + this.energy + " / 10000 (" + pct + " %)"));
   }
}
