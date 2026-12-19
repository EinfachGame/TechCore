package de.einfachgame.techcoreplugin.reactor;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidNet;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

public class PortTile extends Tile implements FluidHolder {
   private final boolean inlet;
   private long controllerKey = Long.MIN_VALUE;
   private int cx;
   private int cy;
   private int cz;

   public PortTile(BlockDef def, Block block) {
      super(def, block);
      this.inlet = def.id().equals("reactor_inlet");
   }

   void link(ControllerTile c) {
      this.controllerKey = c.key();
      Block b = c.block();
      this.cx = b.getX();
      this.cy = b.getY();
      this.cz = b.getZ();
   }

   private ControllerTile controller() {
      if (this.controllerKey == Long.MIN_VALUE) {
         return null;
      } else {
         Tile t = TileStore.get().at(this.world.getBlockAt(this.cx, this.cy, this.cz));
         ControllerTile var10000;
         if (t instanceof ControllerTile) {
            ControllerTile c = (ControllerTile)t;
            var10000 = c;
         } else {
            var10000 = null;
         }

         return var10000;
      }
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
      if (!this.inlet) {
         ControllerTile c = this.controller();
         if (c != null) {
            for(BlockFace f : Blocks.FACES) {
               FluidNet.push(this, f, c.steam, 400);
            }
         }

      }
   }

   public List<Component> status() {
      ControllerTile c = this.controller();
      return c == null ? List.of(Component.text("Nicht mit einem Reaktor verbunden (Aufbau prüfen).")) : List.of(Component.text(this.inlet ? "Kühlwasser im Reaktor: " + c.water.describe() : "Dampf im Reaktor: " + c.steam.describe()));
   }

   public void open(Player p) {
      p.sendActionBar(((Component)this.status().get(0)).color(NamedTextColor.AQUA));
   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      ControllerTile c = this.controller();
      return this.inlet && c != null && type == FluidType.WATER ? c.water.fill(type, amount, simulate) : 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      return 0;
   }

   public Tank[] tanks() {
      ControllerTile c = this.controller();
      return c == null ? new Tank[0] : new Tank[]{this.inlet ? c.water : c.steam};
   }
}
