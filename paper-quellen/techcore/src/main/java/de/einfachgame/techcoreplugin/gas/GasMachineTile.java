package de.einfachgame.techcoreplugin.gas;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidNet;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.gui.Gui;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class GasMachineTile extends Tile implements FluidHolder {
   private static final NamespacedKey K_STATE = new NamespacedKey("techcore", "gasmaschine");
   public static final int SCAN_COST = 2000;
   private final Kind kind;
   private final Tank in = new Tank(16000);
   private final Tank out = new Tank(8000);
   private final Tank out2 = new Tank(8000);
   private int progress;
   private int feedstock;
   private int lastRate;
   private int rotate;
   private String state = "bereit";

   public GasMachineTile(BlockDef def, Block block) {
      super(def, block);
      Kind var10001;
      switch (def.id()) {
         case "gas_rig" -> var10001 = GasMachineTile.Kind.RIG;
         case "gas_detector" -> var10001 = GasMachineTile.Kind.DETECTOR;
         case "gas_compressor" -> var10001 = GasMachineTile.Kind.COMPRESSOR;
         case "self_gas_compressor" -> var10001 = GasMachineTile.Kind.SELF_COMPRESSOR;
         case "gas_refinery" -> var10001 = GasMachineTile.Kind.REFINERY;
         case "gas_distributor" -> var10001 = GasMachineTile.Kind.GAS_DIST;
         case "fuel_distributor" -> var10001 = GasMachineTile.Kind.FUEL_DIST;
         default -> var10001 = GasMachineTile.Kind.WELL;
      }

      this.kind = var10001;
   }

   private boolean electric() {
      return this.kind == GasMachineTile.Kind.WELL || this.kind == GasMachineTile.Kind.RIG || this.kind == GasMachineTile.Kind.DETECTOR || this.kind == GasMachineTile.Kind.COMPRESSOR || this.kind == GasMachineTile.Kind.REFINERY;
   }

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public int capacity() {
      return this.electric() ? 20000 : 0;
   }

   public void tick(long time) {
      boolean stop = this.redstoneStop();
      boolean run = false;
      switch (this.kind.ordinal()) {
         case 0:
         case 1: {
            if (time % 10L == 0L) {
               boolean big = this.kind == GasMachineTile.Kind.RIG;
               int cost = (big ? 50 : 20) * 10;
               int cx = this.x >> 4;
               int cz = this.z >> 4;
               int cap = GasDeposits.capacity(this.world, cx, cz);
               if (stop) {
                  this.state = "Redstone: angehalten";
               } else if (cap == 0) {
                  this.state = "kein Gas in diesem Chunk";
               } else if (GasDeposits.remaining(this.world, cx, cz) <= 0) {
                  this.state = "Lagerstätte leer";
               } else if (this.out.free() <= 0) {
                  this.state = "Tank voll – Gasrohr anschließen";
               } else if (this.energy < cost) {
                  this.state = "kein Strom";
               } else {
                  double rich = 0.3 + 0.7 * (double)cap / (double)300000.0F;
                  int got = GasDeposits.take(this.world, cx, cz, Math.min(this.out.free(), (int)Math.round((double)(big ? 300 : 100) * rich)));
                  this.out.fill(FluidType.NATURAL_GAS, got, false);
                  this.energy -= cost;
                  this.lastRate = got * 2;
                  this.state = "fördert";
                  run = true;
               }

               if (!run) {
                  this.lastRate = 0;
               }

               this.showActive(run);
            }

            for(BlockFace f : Blocks.FACES) {
               FluidNet.push(this, f, this.out, 400);
            }
            break;
         }
         case 2: {
            if (time % 20L == 0L) {
               this.showActive(this.energy >= 2000);
            }
            break;
         }
         case 3:
         case 4: {
            boolean self = this.kind == GasMachineTile.Kind.SELF_COMPRESSOR;
            boolean can = !stop && this.in.amount() >= 500 && this.in.type() == FluidType.FUEL_GAS && this.out.free() >= 250;
            if (can && self && this.in.amount() >= 503) {
               this.in.drain(FluidType.FUEL_GAS, 3, false);
               run = true;
            } else if (can && !self && this.energy >= 25) {
               this.energy -= 25;
               run = true;
            }

            this.state = run ? "verdichtet" : (stop ? "Redstone: angehalten" : (this.in.amount() < 500 ? "wartet auf Brenngas" : (this.out.free() < 250 ? "Ausgang voll" : (self ? "zu wenig Brenngas" : "kein Strom"))));
            if (run && ++this.progress >= 40) {
               this.progress = 0;
               this.in.drain(FluidType.FUEL_GAS, 500, false);
               this.out.fill(FluidType.LPG, 250, false);
            }

            if (time % 10L == 0L) {
               this.showActive(run);
            }

            for(BlockFace f : Blocks.FACES) {
               FluidNet.push(this, f, this.out, 200);
            }
            break;
         }
         case 5: {
            boolean can = !stop && (this.progress > 0 || this.in.amount() >= 1000 && this.in.type() == FluidType.NATURAL_GAS) && (this.out.free() >= 450 || this.out2.free() >= 450);
            if (can && this.energy >= 30) {
               if (this.progress == 0) {
                  this.in.drain(FluidType.NATURAL_GAS, 1000, false);
               }

               this.energy -= 30;
               run = true;
               if (++this.progress >= 80) {
                  this.progress = 0;
                  this.out.fill(FluidType.INDUSTRIAL_GAS, 450, false);
                  this.out2.fill(FluidType.FUEL_GAS, 450, false);
                  this.feedstock = Math.min(64, this.feedstock + 1);
               }
            }

            this.state = run ? "raffiniert" : (stop ? "Redstone: angehalten" : (this.in.amount() < 1000 && this.progress == 0 ? "wartet auf Erdgas" : (!can ? "Ausgänge voll" : "kein Strom")));
            if (this.feedstock > 0 && time % 20L == 0L) {
               this.feedstock -= this.insertBelow(this.feedstock);
            }

            if (time % 10L == 0L) {
               this.showActive(run);
               if (run && time % 40L == 0L) {
                  this.world.spawnParticle(Particle.CLOUD, (double)this.x + (double)0.5F, (double)this.y + 1.1, (double)this.z + (double)0.5F, 2, 0.15, 0.05, 0.15, 0.01);
               }
            }

            FluidNet.push(this, BlockFace.UP, this.out, 200);

            for(BlockFace f : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
               FluidNet.push(this, f, this.out2, 100);
            }
            break;
         }
         case 6:
         case 7: {
            if (this.in.amount() > 0) {
               for(int i = 0; i < 6 && this.in.amount() > 0; ++i) {
                  FluidNet.push(this, Blocks.FACES[(this.rotate + i) % 6], this.in, 100);
               }

               this.rotate = (this.rotate + 1) % 6;
               run = true;
            }

            this.state = run ? "verteilt" : "leer";
            if (time % 10L == 0L) {
               this.showActive(run);
            }
         }
      }

   }

   private int insertBelow(int count) {
      BlockState var3 = this.block().getRelative(BlockFace.DOWN).getState();
      if (var3 instanceof Container c) {
         ItemStack var6 = Items.create("chemical_feedstock", count);
         HashMap<Integer, ItemStack> rest = c.getInventory().addItem(new ItemStack[]{var6});
         int left = rest.values().stream().mapToInt(ItemStack::getAmount).sum();
         return count - left;
      } else {
         return 0;
      }
   }

   public void buttons(Inventory inv) {
      if (this.kind == GasMachineTile.Kind.DETECTOR) {
         inv.setItem(13, Gui.button(Material.SPYGLASS, "Messen (2000 Strom)", "Gas im Chunk und größte Lagerstätte", "in 6 Chunks Umkreis"));
      } else if (this.kind == GasMachineTile.Kind.REFINERY) {
         inv.setItem(22, Gui.button(Material.PRISMARINE_CRYSTALS, "Chemische Rohstoffe: " + this.feedstock, "Klicken: herausnehmen", "(oder Kiste/Trichter unter die Raffinerie)"));
      }

   }

   public void click(int slot, Player player) {
      if (this.kind == GasMachineTile.Kind.DETECTOR && slot == 13) {
         this.scan(player);
      } else if (this.kind == GasMachineTile.Kind.REFINERY && slot == 22 && this.feedstock > 0) {
         ItemStack s = Items.create("chemical_feedstock", this.feedstock);
         player.getInventory().addItem(new ItemStack[]{s}).values().forEach((r) -> this.world.dropItem(player.getLocation(), r));
         this.feedstock = 0;
      }

   }

   private void scan(Player p) {
      if (this.energy < 2000) {
         p.sendActionBar(Component.text("Zu wenig Strom (eine Messung braucht 2000).", NamedTextColor.RED));
      } else {
         this.energy -= 2000;
         int cx = this.x >> 4;
         int cz = this.z >> 4;
         int best = 0;
         int bx = cx;
         int bz = cz;
         int count = 0;

         for(int dx = -6; dx <= 6; ++dx) {
            for(int dz = -6; dz <= 6; ++dz) {
               int v = GasDeposits.remaining(this.world, cx + dx, cz + dz);
               if (v > 0) {
                  ++count;
               }

               if (v > best) {
                  best = v;
                  bx = cx + dx;
                  bz = cz + dz;
               }
            }
         }

         this.world.playSound(this.center(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0F, 1.2F);
         p.sendMessage(Component.text("Erdgas in diesem Chunk: " + GasDeposits.remaining(this.world, cx, cz) / 1000 + " Eimer", NamedTextColor.AQUA));
         if (best > 0) {
            int tx = bx * 16 + 8;
            int tz = bz * 16 + 8;
            p.sendMessage(Component.text("Größte Lagerstätte: " + best / 1000 + " Eimer, " + Math.round(Math.hypot((double)(tx - this.x), (double)(tz - this.z))) + " Blöcke entfernt (bei X " + tx + ", Z " + tz + ")", NamedTextColor.AQUA));
         }

         p.sendMessage(Component.text(count + " von 169 Chunks in der Nähe haben Gas.", NamedTextColor.GRAY));
      }
   }

   public List<Component> status() {
      List<Component> l = new ArrayList();
      l.add(Component.text("Status: " + this.state));
      if (this.electric()) {
         int var10001 = this.energy;
         l.add(Component.text("Energie: " + var10001 + " / " + this.capacity()));
      }

      switch (this.kind.ordinal()) {
         case 0:
         case 1:
            int var4 = GasDeposits.remaining(this.world, this.x >> 4, this.z >> 4) / 1000;
            l.add(Component.text("Lagerstätte: " + var4 + " von " + GasDeposits.capacity(this.world, this.x >> 4, this.z >> 4) / 1000 + " Eimern"));
            var4 = this.lastRate;
            l.add(Component.text("Förderung: " + var4 + " mB/s · Tank " + this.out.describe()));
         case 2:
         default:
            break;
         case 3:
         case 4:
            l.add(Component.text("Brenngas: " + this.in.describe()));
            String var3 = this.out.describe();
            l.add(Component.text("Flüssiggas: " + var3 + " · " + this.progress * 100 / 40 + " %"));
            break;
         case 5:
            l.add(Component.text("Erdgas: " + this.in.describe()));
            l.add(Component.text("Industriegas (oben): " + this.out.describe()));
            l.add(Component.text("Brenngas (Seiten): " + this.out2.describe()));
            int var2 = this.progress * 100 / 80;
            l.add(Component.text("Fortschritt " + var2 + " % · Rohstoffe " + this.feedstock));
            break;
         case 6:
         case 7:
            l.add(Component.text("Inhalt: " + this.in.describe()));
      }

      return l;
   }

   private boolean acceptsType(FluidType t) {
      boolean var10000;
      switch (this.kind.ordinal()) {
         case 3:
         case 4:
            var10000 = t == FluidType.FUEL_GAS;
            break;
         case 5:
            var10000 = t == FluidType.NATURAL_GAS;
            break;
         case 6:
            var10000 = t.isGas();
            break;
         case 7:
            var10000 = t == FluidType.OIL || t == FluidType.GASOLINE || t == FluidType.DIESEL || t == FluidType.FUEL_GAS || t == FluidType.LPG || t == FluidType.NATURAL_GAS;
            break;
         default:
            var10000 = false;
      }

      return var10000;
   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return this.acceptsType(type) ? this.in.fill(type, amount, simulate) : 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      for(Tank t : new Tank[]{this.out, this.out2}) {
         if (t.amount() > 0 && (type == null || t.type() == type)) {
            return t.drain(t.type(), amount, simulate);
         }
      }

      return 0;
   }

   public Tank[] tanks() {
      return new Tank[]{this.out, this.out2, this.in};
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.in.save(c, "gas_ein");
      this.out.save(c, "gas_aus");
      this.out2.save(c, "gas_aus2");
      c.set(K_STATE, PersistentDataType.INTEGER_ARRAY, new int[]{this.progress, this.feedstock});
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.in.load(c, "gas_ein");
      this.out.load(c, "gas_aus");
      this.out2.load(c, "gas_aus2");
      int[] s = (int[])c.get(K_STATE, PersistentDataType.INTEGER_ARRAY);
      if (s != null && s.length >= 2) {
         this.progress = s[0];
         this.feedstock = s[1];
      }

   }

   private static enum Kind {
      WELL,
      RIG,
      DETECTOR,
      COMPRESSOR,
      SELF_COMPRESSOR,
      REFINERY,
      GAS_DIST,
      FUEL_DIST;
   }
}
