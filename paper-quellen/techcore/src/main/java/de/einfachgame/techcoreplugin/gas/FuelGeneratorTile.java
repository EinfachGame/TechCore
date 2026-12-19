package de.einfachgame.techcoreplugin.gas;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class FuelGeneratorTile extends Tile implements FluidHolder {
   private static final NamespacedKey K_FG = new NamespacedKey("techcore", "generator_brenn");
   private final boolean gas;
   private final Tank tank = new Tank(8000);
   private int heat;
   private int madeWindow;
   private int madeLast;
   private int burnedWindow;
   private int burnedLast;
   private long burnedTotal;

   public FuelGeneratorTile(BlockDef def, Block block) {
      super(def, block);
      this.gas = def.id().equals("gas_generator");
   }

   private int max() {
      return this.gas ? 60 : 40;
   }

   static int value(boolean gas, FluidType t) {
      if (t == null) {
         return 0;
      } else if (gas) {
         byte var2;
         switch (t) {
            case NATURAL_GAS -> var2 = 6;
            case FUEL_GAS -> var2 = 12;
            case LPG -> var2 = 24;
            default -> var2 = 0;
         }

         return var2;
      } else {
         byte var10000;
         switch (t) {
            case OIL -> var10000 = 8;
            case GASOLINE -> var10000 = 14;
            case DIESEL -> var10000 = 16;
            default -> var10000 = 0;
         }

         return var10000;
      }
   }

   public Tile.Role role() {
      return Tile.Role.PRODUCER;
   }

   public int capacity() {
      return 40000;
   }

   public void tick(long time) {
      int made = 0;
      if (!this.redstoneStop() && this.freeSpace() >= this.max()) {
         for(int per = value(this.gas, this.tank.type()); this.heat < this.max() && per > 0 && this.tank.amount() > 0; ++this.burnedTotal) {
            this.tank.drain(this.tank.type(), 1, false);
            this.heat += per;
            ++this.burnedWindow;
         }

         made = Math.min(this.max(), Math.min(this.heat, this.freeSpace()));
         this.energy += made;
         this.heat -= made;
      }

      this.madeWindow += made;
      if (time % 20L == 0L) {
         this.madeLast = this.madeWindow;
         this.madeWindow = 0;
         this.showActive(this.madeLast > 0);
      }

      if (time % 1200L == 0L) {
         this.burnedLast = this.burnedWindow;
         this.burnedWindow = 0;
      }

      if (made > 0 && time % 40L == 0L) {
         this.world.spawnParticle(this.gas ? Particle.SMALL_FLAME : Particle.LARGE_SMOKE, (double)this.x + (double)0.5F, (double)this.y + 1.05, (double)this.z + (double)0.5F, 2, 0.15, 0.02, 0.15, 0.005);
      }

   }

   public int leistung() {
      return this.madeLast / 20;
   }

   public List<Component> status() {
      int var10000 = this.madeLast / 20;
      TextComponent var1 = Component.text("Leistung: " + var10000 + " von " + this.max() + " Strom je Tick");
      String var10001 = this.tank.describe();
      TextComponent var2 = Component.text("Brennstoff: " + var10001);
      int var10002 = this.burnedLast;
      TextComponent var3 = Component.text("Verbrauch: " + var10002 + " mB/min · insgesamt " + this.burnedTotal / 1000L + " Eimer");
      int var10003 = this.energy;
      return List.of(var1, var2, var3, Component.text("Speicher: " + var10003 + " / " + this.capacity()), Component.text(this.gas ? "Erdgas 6 · Brenngas 12 · Flüssiggas 24 Strom/mB" : "Rohöl 8 · Benzin 14 · Diesel 16 Strom/mB"));
   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return value(this.gas, type) > 0 ? this.tank.fill(type, amount, simulate) : 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      return 0;
   }

   public Tank[] tanks() {
      return new Tank[]{this.tank};
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.tank.save(c, "brennstoff");
      c.set(K_FG, PersistentDataType.LONG_ARRAY, new long[]{(long)this.heat, this.burnedTotal});
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.tank.load(c, "brennstoff");
      long[] v = (long[])c.get(K_FG, PersistentDataType.LONG_ARRAY);
      if (v != null && v.length >= 2) {
         this.heat = (int)v[0];
         this.burnedTotal = v[1];
      }

   }
}
