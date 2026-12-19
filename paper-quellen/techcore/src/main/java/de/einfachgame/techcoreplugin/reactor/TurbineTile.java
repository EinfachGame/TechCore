package de.einfachgame.techcoreplugin.reactor;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidNet;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.persistence.PersistentDataContainer;

public class TurbineTile extends Tile implements FluidHolder {
   private final Tank steam;
   private final Tank condensate;
   private double partial;
   private int perSecond;
   private int acc;

   public TurbineTile(BlockDef def, Block block) {
      super(def, block);
      this.steam = new Tank(16000, FluidType.STEAM);
      this.condensate = new Tank(8000, FluidType.WATER);
   }

   public Tile.Role role() {
      return Tile.Role.PRODUCER;
   }

   public int capacity() {
      return 200000;
   }

   public void tick(long time) {
      int use = Math.min(400, this.steam.amount());
      use = Math.min(use, (int)((double)(this.capacity() - this.energy) / (double)2.5F));
      if (use > 0) {
         this.steam.drain(FluidType.STEAM, use, false);
         this.partial += (double)use * (double)2.5F;
         int made = (int)this.partial;
         this.partial -= (double)made;
         this.addEnergy(made);
         this.acc += made;
         this.condensate.fill(FluidType.WATER, use * 9 / 10 / 2, false);
         if (time % 30L == 0L) {
            this.world.playSound(this.center(), "techcore:reactor_turbine", SoundCategory.BLOCKS, 0.5F, 0.7F + (float)use / 400.0F * 0.6F);
         }
      }

      if (time % 20L == 0L) {
         this.perSecond = this.acc;
         this.acc = 0;
         this.showActive(this.perSecond > 0);
      }

      FluidNet.push(this, BlockFace.DOWN, this.condensate, 400);
   }

   public int leistung() {
      return this.perSecond / 20;
   }

   public List<Component> status() {
      int var10000 = this.energy;
      TextComponent var1 = Component.text("Energie: " + var10000 + " / " + this.capacity());
      TextComponent var10001 = Component.text("Erzeugt: " + this.perSecond + " Strom/s");
      int var10002 = this.steam.amount();
      return List.of(var1, var10001, Component.text("Dampf: " + var10002 + " mB · Kondenswasser " + this.condensate.amount() + " mB (unten)"));
   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return type == FluidType.STEAM ? this.steam.fill(type, amount, simulate) : 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      return this.condensate.drain(type, amount, simulate);
   }

   public Tank[] tanks() {
      return new Tank[]{this.steam, this.condensate};
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.steam.save(c, "dampf");
      this.condensate.save(c, "kondensat");
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.steam.load(c, "dampf");
      this.condensate.load(c, "kondensat");
   }
}
