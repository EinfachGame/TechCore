package de.einfachgame.techcoreplugin.reactor;

import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.Worlds;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.gui.Gui;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.List;
import java.util.Random;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ControllerTile extends Tile {
   public static final int WARN = 800;
   public static final int SCRAM_TEMP = 1000;
   public static final int MELTDOWN = 1200;
   private static final int HEAT_PER_CORE = 40;
   private static final int FUEL_HEAT_PER_POINT = 20000;
   private static final int[] FUEL_SLOTS = new int[]{11, 12, 13, 14};
   private static final int B_START = 19;
   private static final int B_SCRAM = 20;
   private static final int B_OUT = 21;
   private static final int B_RODS = 22;
   private static final int B_IN = 23;
   private static final int B_AUTO = 24;
   private static final int B_CHECK = 25;
   private static final String[] STATUS = new String[]{"Aus", "In Betrieb", "Aufbau fehlerhaft", "Kein Brennstoff", "Notabschaltung", "Zerstört – neu aufbauen"};
   final Tank water;
   final Tank steam;
   private ReactorStructure structure;
   private double temperature;
   private int rods;
   private boolean running;
   private boolean autoScram;
   private boolean damaged;
   private int heatGen;
   private int heatOut;
   private int fuelAcc;
   private int status;
   private int steamAcc;
   private int steamPerSec;

   public ControllerTile(BlockDef def, Block block) {
      super(def, block);
      this.water = new Tank(32000, FluidType.WATER);
      this.steam = new Tank(64000, FluidType.STEAM);
      this.temperature = (double)20.0F;
      this.rods = 100;
      this.autoScram = true;
   }

   public Tile.Role role() {
      return Tile.Role.STORAGE;
   }

   public int capacity() {
      return 0;
   }

   public int guiSize() {
      return 36;
   }

   public void recheck() {
      this.structure = ReactorStructure.check(this.block(), this.facing());
      if (this.structure.valid()) {
         for(Block p : this.structure.inlets) {
            Tile var4 = TileStore.get().at(p);
            if (var4 instanceof PortTile) {
               PortTile port = (PortTile)var4;
               port.link(this);
            }
         }

         for(Block p : this.structure.outlets) {
            Tile var8 = TileStore.get().at(p);
            if (var8 instanceof PortTile) {
               PortTile port = (PortTile)var8;
               port.link(this);
            }
         }

         this.damaged = false;
      }

   }

   public void scram() {
      this.rods = 100;
      this.running = false;
      this.status = 4;
   }

   public void tick(long time) {
      if (this.structure == null || (time + this.key()) % 40L == 0L) {
         this.recheck();
      }

      ReactorStructure s = this.structure;
      boolean valid = s != null && s.valid();
      this.heatGen = 0;
      if (this.damaged) {
         this.status = 5;
         this.running = false;
      } else if (!valid) {
         this.status = 2;
         this.running = false;
      } else if (this.running) {
         ItemStack fuel = this.firstFuel();
         if (fuel == null) {
            this.status = 3;
         } else {
            int controlled = Math.min(s.cores, s.rods);
            double active = (double)s.cores - (double)controlled * ((double)this.rods / (double)100.0F);
            this.heatGen = (int)Math.round((double)40.0F * active);
            this.fuelAcc += this.heatGen;

            while(this.fuelAcc >= 20000 && fuel.getAmount() > 0) {
               this.fuelAcc -= 20000;
               FuelCell.burn(fuel);
            }

            this.status = 1;
         }
      } else if (this.status != 4) {
         this.status = 0;
      }

      if (this.status != 1 && valid && !this.damaged) {
         int uncontrolled = Math.max(0, s.cores - s.rods);
         ItemStack fuel = uncontrolled > 0 ? this.firstFuel() : null;
         if (fuel != null) {
            // Ungeregelte Kerne heizen auch im ausgeschalteten Reaktor – dann verbrauchen sie auch
            // Brennstoff, sonst liefert ein einziger Brennstab endlos Dampf und Strom.
            this.heatGen = 40 * uncontrolled;
            this.fuelAcc += this.heatGen;

            while(this.fuelAcc >= 20000 && fuel.getAmount() > 0) {
               this.fuelAcc -= 20000;
               FuelCell.burn(fuel);
            }
         }
      }

      double cap = (double)(20 + (valid ? s.volume * 4 + s.reinforced * 2 : 0));
      double heat = this.temperature * cap + (double)this.heatGen;
      int coolCap = valid ? s.cores * 2 + s.tubes * 8 + s.exchangers * 16 : 0;
      double boil = Math.max((double)0.0F, Math.min((double)1.0F, (this.temperature - (double)90.0F) / (double)150.0F));
      int removable = (int)Math.floor((double)coolCap * boil);
      removable = Math.min(removable, this.water.amount() * 4);
      removable = Math.min(removable, this.steam.free() / 2);
      if (removable > 0) {
         this.water.drain(FluidType.WATER, (removable + 3) / 4, false);
         this.steam.fill(FluidType.STEAM, removable * 2, false);
         this.steamAcc += removable * 2;
      }

      this.heatOut = removable;
      heat -= (double)removable;
      heat -= Math.max((double)0.0F, this.temperature - (double)20.0F) * 0.02 * cap / (double)20.0F;
      this.temperature = Math.max((double)20.0F, heat / cap);
      if (time % 20L == 0L) {
         this.steamPerSec = this.steamAcc;
         this.steamAcc = 0;
      }

      if (this.temperature >= (double)800.0F && time % 40L == 0L) {
         this.world.playSound(this.center(), "techcore:reactor_alarm", SoundCategory.BLOCKS, 2.0F, 1.0F);

         for(Player p : this.world.getPlayers()) {
            if (p.getLocation().distanceSquared(this.center()) < (double)2304.0F) {
               p.sendActionBar(Component.text("⚠ Reaktor-Temperatur " + (int)this.temperature + " °C!", NamedTextColor.RED));
            }
         }
      }

      if (this.autoScram && this.temperature >= (double)1000.0F && this.running) {
         this.scram();
      }

      if (this.temperature >= (double)1200.0F && valid) {
         this.meltdown();
      }

      if (time % 10L == 0L) {
         this.showActive(this.status == 1);
      }

   }

   private ItemStack firstFuel() {
      for(int slot : FUEL_SLOTS) {
         ItemStack s = this.slot(slot);
         if (s != null && FuelCell.is(s)) {
            return s;
         }
      }

      return null;
   }

   private void meltdown() {
      ReactorStructure s = this.structure;
      this.damaged = true;
      this.running = false;
      this.status = 5;
      this.temperature = (double)300.0F;
      this.water.clear();
      this.steam.clear();
      Random rnd = new Random();
      BlockDef debris = (BlockDef)Content.BLOCKS.get("reactor_debris");

      Location origin = this.center();

      for(Block p : s.interior) {
         BlockDef d = Blocks.defOf(p);
         if (d != null && (d.id().equals("reactor_core") || rnd.nextFloat() < 0.6F) && Worlds.guard().canAffect(origin, p)) {
            p.setBlockData(debris.defaultState().data(), false);
         }
      }

      for(Block p : s.shell) {
         BlockDef d = Blocks.defOf(p);
         boolean strong = d != null && d.id().equals("reactor_reinforced");
         if (!p.equals(this.block()) && rnd.nextFloat() < (strong ? 0.08F : 0.3F) && Worlds.guard().canAffect(origin, p)) {
            Tile t = Blocks.forget(p);
            if (t != null) {
               t.removed();
            }

            p.setBlockData(debris.defaultState().data(), false);
         }
      }

      Block c = (Block)s.interior.get(s.interior.size() / 2);
      Location at = c.getLocation().add((double)0.5F, (double)0.5F, (double)0.5F);
      // Begrenzt: ein riesiger Reaktor würde sonst eine Explosion auslösen, die den Server minutenlang lahmlegt.
      this.world.createExplosion(at, Math.min(10.0F, 4.0F + (float)s.cores * 0.5F), true, true);
      this.world.spawnParticle(Particle.LARGE_SMOKE, at.clone().add((double)0.0F, (double)2.0F, (double)0.0F), 60, (double)2.0F, (double)2.0F, (double)2.0F, 0.05);

      for(Player p : this.world.getPlayers()) {
         if (p.getLocation().distanceSquared(at) < (double)9216.0F) {
            p.sendMessage(Component.text("☢ STÖRFALL IM REAKTOR! Die Anlage ist zerstört und muss neu aufgebaut werden.", NamedTextColor.DARK_RED, new TextDecoration[]{TextDecoration.BOLD}));
         }
      }

      this.recheck();
   }

   public List<Component> status() {
      TextComponent var10000 = Component.text("Temperatur: " + (int)this.temperature + " °C");
      String var10001 = STATUS[this.status];
      TextComponent var1 = Component.text("Status: " + var10001);
      TextComponent var10002 = Component.text("Steuerstäbe: " + this.rods + " % eingefahren");
      int var10003 = this.water.amount();
      return List.of(var10000, var1, var10002, Component.text("Wasser: " + var10003 + " mB · Dampf: " + this.steam.amount() + " mB (" + this.steamPerSec + " mB/s)"), Component.text("Wärme: " + this.heatGen + " erzeugt · " + this.heatOut + " abgeführt je Tick"), Component.text(this.structure == null ? "" : (this.structure.valid() ? "Aufbau OK: " + this.structure.cores + " Kerne, " + this.structure.rods + " Stäbe, " + this.structure.tubes + " Rohre, " + this.structure.exchangers + " Tauscher" : this.structure.errorText())));
   }

   public int[] openSlots() {
      return FUEL_SLOTS;
   }

   public boolean accepts(int slot, ItemStack stack) {
      return FuelCell.is(stack);
   }

   public void buttons(Inventory inv) {
      inv.setItem(19, Gui.button(this.running ? Material.RED_CONCRETE : Material.LIME_CONCRETE, this.running ? "Stopp" : "Start", "Start fährt die Stäbe auf 50 %"));
      inv.setItem(20, Gui.button(Material.TNT, "NOT-AUS", "Stäbe ganz rein, Reaktor aus"));
      inv.setItem(21, Gui.button(Material.ORANGE_CONCRETE, "Stäbe −10", "mehr Wärme, mehr Strom"));
      int var10003 = this.rods;
      inv.setItem(22, Gui.button(Material.LIGHTNING_ROD, "Steuerstäbe: " + var10003 + " %", "eingefahren"));
      inv.setItem(23, Gui.button(Material.LIGHT_BLUE_CONCRETE, "Stäbe +10", "weniger Wärme"));
      inv.setItem(24, Gui.button(Material.REDSTONE_TORCH, "Auto-Aus: " + (this.autoScram ? "an" : "aus"), "Schaltet bei 1000 °C ab"));
      inv.setItem(25, Gui.button(Material.SPYGLASS, "Aufbau prüfen", this.structure == null ? "" : this.structure.errorText()));
      Material temp = this.temperature >= (double)800.0F ? Material.RED_STAINED_GLASS_PANE : (this.temperature >= (double)300.0F ? Material.ORANGE_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE);
      inv.setItem(29, Gui.button(temp, "Temperatur: " + (int)this.temperature + " °C", "Alarm 800 · Auto-Aus 1000 · Störfall 1200"));
      inv.setItem(31, Gui.button(Material.WATER_BUCKET, "Wasser: " + this.water.amount() + " / " + this.water.capacity() + " mB"));
      inv.setItem(33, Gui.button(Material.WHITE_STAINED_GLASS_PANE, "Dampf: " + this.steam.amount() + " mB", this.steamPerSec + " mB/s"));
   }

   public void click(int slot, Player player) {
      switch (slot) {
         case 19:
            if (!this.running) {
               this.recheck();
            }

            this.running = !this.running && !this.damaged && this.structure != null && this.structure.valid();
            if (this.running) {
               this.rods = Math.min(this.rods, 50);
               this.status = 1;
            }
            break;
         case 20:
            this.scram();
            break;
         case 21:
            this.rods = Math.max(0, this.rods - 10);
         case 22:
         default:
            break;
         case 23:
            this.rods = Math.min(100, this.rods + 10);
            break;
         case 24:
            this.autoScram = !this.autoScram;
            break;
         case 25:
            this.recheck();
            if (player != null) {
               player.sendActionBar(Component.text(this.structure.errorText(), this.structure.valid() ? NamedTextColor.GREEN : NamedTextColor.RED));
            }
      }

   }

   public String report() {
      String var10000 = STATUS[this.status];
      return "Reaktor: " + var10000 + " · " + (int)this.temperature + " °C · Stäbe " + this.rods + " % · Dampf " + this.steamPerSec + " mB/s · Wasser " + this.water.amount() + " mB";
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.water.save(c, "wasser");
      this.steam.save(c, "dampf");
      c.set(key("temperatur"), PersistentDataType.DOUBLE, this.temperature);
      c.set(key("staebe"), PersistentDataType.INTEGER, this.rods);
      c.set(key("laeuft"), PersistentDataType.BOOLEAN, this.running);
      c.set(key("auto"), PersistentDataType.BOOLEAN, this.autoScram);
      c.set(key("zerstoert"), PersistentDataType.BOOLEAN, this.damaged);
      c.set(key("abbrand_rest"), PersistentDataType.INTEGER, this.fuelAcc);
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.water.load(c, "wasser");
      this.steam.load(c, "dampf");
      this.temperature = (Double)c.getOrDefault(key("temperatur"), PersistentDataType.DOUBLE, (double)20.0F);
      this.rods = (Integer)c.getOrDefault(key("staebe"), PersistentDataType.INTEGER, 100);
      this.running = (Boolean)c.getOrDefault(key("laeuft"), PersistentDataType.BOOLEAN, false);
      this.autoScram = (Boolean)c.getOrDefault(key("auto"), PersistentDataType.BOOLEAN, true);
      this.damaged = (Boolean)c.getOrDefault(key("zerstoert"), PersistentDataType.BOOLEAN, false);
      this.fuelAcc = (Integer)c.getOrDefault(key("abbrand_rest"), PersistentDataType.INTEGER, 0);
   }

   private static NamespacedKey key(String k) {
      return new NamespacedKey("techcore", k);
   }

   public static int scramNear(Location at) {
      int found = 0;

      for(Tile t : TileStore.get().all()) {
         if (t instanceof ControllerTile c) {
            if (t.world() == at.getWorld() && t.center().distanceSquared(at) <= (double)288.0F && Worlds.guard().canAffect(at, t.block())) {
               c.scram();
               ++found;
            }
         }
      }

      at.getWorld().playSound(at, "techcore:reactor_alarm", SoundCategory.BLOCKS, 1.0F, 0.8F);
      return found;
   }
}
