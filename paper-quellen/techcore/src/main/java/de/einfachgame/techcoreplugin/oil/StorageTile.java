package de.einfachgame.techcoreplugin.oil;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidNet;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;

public class StorageTile extends Tile implements FluidHolder {
   private final Tank tank;

   public StorageTile(BlockDef def, Block block) {
      super(def, block);
      int var10000;
      switch (def.id()) {
         case "oil_storage" -> var10000 = 128000;
         case "gas_station_tank" -> var10000 = 32000;
         case "gas_storage" -> var10000 = 64000;
         case "industrial_fuel_tank" -> var10000 = 256000;
         default -> var10000 = 4000;
      }

      int cap = var10000;
      this.tank = (new Tank(cap)).keepType();
   }

   public boolean isStorage() {
      return true;
   }

   public Tile.Role role() {
      return Tile.Role.STORAGE;
   }

   public int capacity() {
      return 0;
   }

   public boolean managedGui() {
      return false;
   }

   public void tick(long time) {
      if (time % 2L == 0L) {
         for(BlockFace f : Blocks.FACES) {
            FluidNet.push(this, f, this.tank, 400);
         }
      }

   }

   public List<Component> status() {
      String var10000 = this.def.name();
      return List.of(Component.text(var10000 + ": " + this.tank.describe()));
   }

   public void open(Player p) {
      p.sendActionBar(Component.text(this.def.name() + ": " + this.tank.describe(), NamedTextColor.AQUA));
   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return this.tank.fill(type, amount, simulate);
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      return this.tank.drain(type, amount, simulate);
   }

   public Tank[] tanks() {
      return new Tank[]{this.tank};
   }

   public void save(PersistentDataContainer c) {
      this.tank.save(c, "inhalt");
   }

   public void load(PersistentDataContainer c) {
      this.tank.load(c, "inhalt");
   }
}
