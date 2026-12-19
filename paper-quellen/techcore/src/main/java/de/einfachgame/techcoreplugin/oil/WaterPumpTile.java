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
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.persistence.PersistentDataContainer;

public class WaterPumpTile extends Tile implements FluidHolder {
   private final Tank tank;
   private boolean water;

   public WaterPumpTile(BlockDef def, Block block) {
      super(def, block);
      this.tank = new Tank(4000, FluidType.WATER);
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return 1000;
   }

   public void tick(long time) {
      if (time % 10L == 0L) {
         this.water = false;

         for(BlockFace f : Blocks.FACES) {
            Block n = this.block().getRelative(f);
            if (n.getType() == Material.WATER) {
               BlockData var9 = n.getBlockData();
               if (var9 instanceof Levelled) {
                  Levelled l = (Levelled)var9;
                  if (l.getLevel() == 0) {
                     this.water = true;
                     break;
                  }
               }
            }
         }

         if (this.water && this.energy >= 10 && this.tank.free() >= 100) {
            this.energy -= 10;
            this.tank.fill(FluidType.WATER, 100, false);
         }
      }

      for(BlockFace f : Blocks.FACES) {
         FluidNet.push(this, f, this.tank, 200);
      }

   }

   public List<Component> status() {
      int var10000 = this.energy;
      TextComponent var1 = Component.text("Energie: " + var10000 + " / " + this.capacity());
      int var10001 = this.tank.amount();
      return List.of(var1, Component.text("Wasser: " + var10001 + " / " + this.tank.capacity() + " mB"), Component.text(this.water ? "Wasserquelle gefunden" : "Keine Wasserquelle daneben!"));
   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      return this.tank.drain(type, amount, simulate);
   }

   public Tank[] tanks() {
      return new Tank[]{this.tank};
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.tank.save(c, "wasser");
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.tank.load(c, "wasser");
   }
}
