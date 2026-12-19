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
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.persistence.PersistentDataContainer;

public class OilPumpTile extends Tile implements FluidHolder {
   private final boolean derrick;
   private final Tank tank;
   private int lastRate;
   private String state;
   private final boolean self;

   public OilPumpTile(BlockDef def, Block block) {
      super(def, block);
      this.tank = new Tank(8000, FluidType.OIL);
      this.state = "bereit";
      this.derrick = def.id().equals("oil_derrick");
      this.self = def.id().equals("self_oil_pump");
   }

   private int perTick() {
      return this.derrick ? 60 : 20;
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return 20000;
   }

   public void tick(long time) {
      boolean active = false;
      if (time % 10L == 0L) {
         int cx = this.x >> 4;
         int cz = this.z >> 4;
         int left = OilDeposits.remaining(this.world, cx, cz);
         int cost = this.perTick() * 10;
         if (this.redstoneStop()) {
            this.state = "Redstone: angehalten";
         } else if (left <= 0) {
            this.state = OilDeposits.capacity(this.world, cx, cz) == 0 ? "kein Öl in diesem Chunk" : "Vorkommen leer";
         } else if (this.tank.free() <= 0) {
            this.state = "Tank voll – Rohr anschließen";
         } else if (!this.self && this.energy < cost) {
            this.state = "kein Strom";
         } else {
            double rich = 0.4 + 0.6 * Math.min((double)1.0F, (double)left / (double)250000.0F);
            int want = Math.min(this.tank.free(), (int)Math.round((double)(this.derrick ? 400 : 150) * rich));
            int got = OilDeposits.take(this.world, cx, cz, want);
            if (this.self) {
               got -= Math.max(1, got / 10);
            } else {
               this.energy -= cost;
            }

            this.tank.fill(FluidType.OIL, got, false);
            this.lastRate = got * 2;
            this.state = "fördert";
            active = true;
            this.world.spawnParticle(Particle.SMOKE, (double)this.x + (double)0.5F, (double)this.y + 1.1, (double)this.z + (double)0.5F, 1, 0.1, 0.05, 0.1, 0.01);
         }

         if (!active) {
            this.lastRate = 0;
         }

         this.showActive(active);
      }

      for(BlockFace f : Blocks.FACES) {
         FluidNet.push(this, f, this.tank, 400);
      }

   }

   public List<Component> status() {
      int cx = this.x >> 4;
      int cz = this.z >> 4;
      TextComponent var10000 = Component.text(this.self ? "Eigenantrieb: verbrennt 10 % des Öls" : "Energie: " + this.energy + " / " + this.capacity() + " (" + this.perTick() + " je Tick)");
      TextComponent var10001 = Component.text("Status: " + this.state);
      int var10002 = OilDeposits.remaining(this.world, cx, cz) / 1000;
      TextComponent var3 = Component.text("Vorkommen: " + var10002 + " von " + OilDeposits.capacity(this.world, cx, cz) / 1000 + " Eimern");
      int var10003 = this.lastRate;
      return List.of(var10000, var10001, var3, Component.text("Förderung: " + var10003 + " mB/s · Tank " + this.tank.amount() + " mB"));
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
      this.tank.save(c, "oel");
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.tank.load(c, "oel");
   }
}
