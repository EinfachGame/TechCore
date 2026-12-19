package de.einfachgame.techcoreplugin.oil;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidNet;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.gui.Gui;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class RefineryTile extends Tile implements FluidHolder {
   private static final int CYCLE = 100;
   private static final int PER_TICK = 40;
   private static final int[][] YIELD = new int[][]{{450, 300, 100}, {700, 0, 0}, {0, 650, 0}, {0, 0, 400}};
   private static final String[] MODE_NAMES = new String[]{"Alles", "Benzin", "Diesel", "Schmieröl"};
   public static final int PLASTIC_SLOT = 21;
   public static final int TAR_SLOT = 23;
   private static final int MODE_BUTTON = 10;
   private static final NamespacedKey K_MODE = new NamespacedKey("techcore", "ziel");
   private static final NamespacedKey K_PROGRESS = new NamespacedKey("techcore", "fortschritt");
   private static final NamespacedKey K_CYCLES = new NamespacedKey("techcore", "durchgaenge");
   private final Tank oil;
   private final Tank gasoline;
   private final Tank diesel;
   private final Tank lubricant;
   private int mode;
   private int progress;
   private int cycles;
   private String state;

   public RefineryTile(BlockDef def, Block block) {
      super(def, block);
      this.oil = new Tank(16000, FluidType.OIL);
      this.gasoline = new Tank(16000, FluidType.GASOLINE);
      this.diesel = new Tank(16000, FluidType.DIESEL);
      this.lubricant = new Tank(8000, FluidType.LUBRICANT);
      this.state = "bereit";
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return 40000;
   }

   public void tick(long time) {
      boolean run = false;
      if (this.redstoneStop()) {
         this.state = "Redstone: angehalten";
      } else if (this.oil.amount() < 1000 && this.progress == 0) {
         this.state = "kein Rohöl";
      } else if (!this.hasRoom()) {
         this.state = "Ausgang voll";
      } else if (this.energy < 40) {
         this.state = "kein Strom";
      } else {
         if (this.progress == 0) {
            this.oil.drain(FluidType.OIL, 1000, false);
         }

         this.energy -= 40;
         run = true;
         this.state = "läuft";
         if (++this.progress >= 100) {
            this.progress = 0;
            ++this.cycles;
            int[] y = YIELD[this.mode];
            this.gasoline.fill(FluidType.GASOLINE, y[0], false);
            this.diesel.fill(FluidType.DIESEL, y[1], false);
            this.lubricant.fill(FluidType.LUBRICANT, y[2], false);
            this.addItem(21, "plastic");
            if (this.cycles % 2 == 0) {
               this.addItem(23, "tar");
            }
         }

         if (time % 10L == 0L) {
            this.world.spawnParticle(Particle.SMOKE, (double)this.x + (double)0.5F, (double)this.y + 1.2, (double)this.z + (double)0.5F, 2, 0.15, 0.1, 0.15, 0.01);
         }
      }

      if (time % 10L == 0L) {
         this.showActive(run);
      }

      BlockFace front = this.facing();
      FluidNet.push(this, BlockFace.UP, this.gasoline, 200);
      FluidNet.push(this, clockwise(front), this.diesel, 200);
      FluidNet.push(this, clockwise(front).getOppositeFace(), this.lubricant, 200);
   }

   private boolean hasRoom() {
      int[] y = YIELD[this.mode];
      Tank[] t = new Tank[]{this.gasoline, this.diesel, this.lubricant};

      for(int i = 0; i < 3; ++i) {
         if (y[i] > 0 && t[i].free() >= y[i]) {
            return true;
         }
      }

      return false;
   }

   private void addItem(int slot, String id) {
      // Nur auf denselben Gegenstand stapeln; liegt etwas anderes im Platz, entsteht nichts.
      ItemStack item = Items.create(id, 1);
      if (this.fits(slot, item)) {
         this.put(slot, item);
      }

   }

   static BlockFace clockwise(BlockFace f) {
      BlockFace var10000;
      switch (f) {
         case NORTH -> var10000 = BlockFace.EAST;
         case EAST -> var10000 = BlockFace.SOUTH;
         case SOUTH -> var10000 = BlockFace.WEST;
         default -> var10000 = BlockFace.NORTH;
      }

      return var10000;
   }

   public List<Component> status() {
      int var10000 = this.energy;
      TextComponent var1 = Component.text("Energie: " + var10000 + " / " + this.capacity() + " (40 je Tick)");
      TextComponent var10001 = Component.text("Status: " + this.state);
      TextComponent var10002 = Component.text("Fortschritt: " + this.progress + " %");
      String var10003 = MODE_NAMES[this.mode];
      return List.of(var1, var10001, var10002, Component.text("Ziel: " + var10003));
   }

   public int[] openSlots() {
      return new int[]{21, 23};
   }

   public boolean accepts(int slot, ItemStack stack) {
      return false;
   }

   public void buttons(Inventory inv) {
      inv.setItem(10, Gui.button(Material.HOPPER, "Ziel: " + MODE_NAMES[this.mode], "Klicken zum Wechseln", "Alles · nur Benzin · nur Diesel · nur Schmieröl"));
      Material var10002 = Material.BLACK_DYE;
      String[] var10004 = new String[2];
      int var10007 = this.oil.amount();
      var10004[0] = var10007 + " / " + this.oil.capacity() + " mB";
      var10004[1] = "kommt über Rohre an jeder Seite";
      inv.setItem(12, Gui.button(var10002, "Rohöl", var10004));
      var10002 = Material.YELLOW_DYE;
      var10004 = new String[2];
      var10007 = this.gasoline.amount();
      var10004[0] = var10007 + " / " + this.gasoline.capacity() + " mB";
      var10004[1] = "geht OBEN raus";
      inv.setItem(13, Gui.button(var10002, "Benzin", var10004));
      var10002 = Material.ORANGE_DYE;
      var10004 = new String[2];
      var10007 = this.diesel.amount();
      var10004[0] = var10007 + " / " + this.diesel.capacity() + " mB";
      var10004[1] = "geht LINKS raus (von vorne)";
      inv.setItem(14, Gui.button(var10002, "Diesel", var10004));
      var10002 = Material.LIME_DYE;
      var10004 = new String[2];
      var10007 = this.lubricant.amount();
      var10004[0] = var10007 + " / " + this.lubricant.capacity() + " mB";
      var10004[1] = "geht RECHTS raus (von vorne)";
      inv.setItem(15, Gui.button(var10002, "Schmieröl", var10004));
   }

   public void click(int slot, Player player) {
      if (slot == 10) {
         this.mode = (this.mode + 1) % YIELD.length;
      }

   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return type == FluidType.OIL ? this.oil.fill(type, amount, simulate) : 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      for(Tank t : new Tank[]{this.gasoline, this.diesel, this.lubricant}) {
         if ((type == null || t.type() == type) && t.amount() > 0) {
            return t.drain(t.type(), amount, simulate);
         }
      }

      return 0;
   }

   public Tank[] tanks() {
      return new Tank[]{this.gasoline, this.diesel, this.lubricant, this.oil};
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.oil.save(c, "oel");
      this.gasoline.save(c, "benzin");
      this.diesel.save(c, "diesel");
      this.lubricant.save(c, "schmieroel");
      c.set(K_MODE, PersistentDataType.INTEGER, this.mode);
      c.set(K_PROGRESS, PersistentDataType.INTEGER, this.progress);
      c.set(K_CYCLES, PersistentDataType.INTEGER, this.cycles);
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.oil.load(c, "oel");
      this.gasoline.load(c, "benzin");
      this.diesel.load(c, "diesel");
      this.lubricant.load(c, "schmieroel");
      this.mode = Math.floorMod((Integer)c.getOrDefault(K_MODE, PersistentDataType.INTEGER, 0), YIELD.length);
      this.progress = (Integer)c.getOrDefault(K_PROGRESS, PersistentDataType.INTEGER, 0);
      this.cycles = (Integer)c.getOrDefault(K_CYCLES, PersistentDataType.INTEGER, 0);
   }
}
