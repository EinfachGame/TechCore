package de.einfachgame.techcoreplugin.oil;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.car.Car;
import de.einfachgame.techcoreplugin.car.CarManager;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import de.einfachgame.techcoreplugin.gui.Gui;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class GasPumpTile extends Tile implements FluidHolder {
   private static final int START = 11;
   private static final int CAN_BUTTON = 13;
   private static final int CAN_SLOT = 15;
   private static final NamespacedKey K_TOTAL = new NamespacedKey("techcore", "insgesamt");
   private final FluidType fuel;
   private final Tank stock;
   private boolean filling;
   private int session;
   private long total;
   private String note = "";

   public GasPumpTile(BlockDef def, Block block) {
      super(def, block);
      this.fuel = def.id().equals("diesel_pump") ? FluidType.DIESEL : FluidType.GASOLINE;
      this.stock = new Tank(4000, this.fuel);
   }

   public Tile.Role role() {
      return Tile.Role.STORAGE;
   }

   public int capacity() {
      return 0;
   }

   public void tick(long time) {
      if (this.stock.free() > 0 && time % 5L == 0L) {
         for(BlockFace f : Blocks.FACES) {
            if (f != BlockFace.UP) {
               Tile t = TileStore.get().at(this.block().getRelative(f));
               if (t instanceof FluidHolder) {
                  FluidHolder h = (FluidHolder)t;
                  if (h.isStorage() && t != this) {
                     int got = h.drain(this.fuel, Math.min(500, this.stock.free()), false);
                     this.stock.fill(this.fuel, got, false);
                  }
               }
            }
         }
      }

      if (this.filling) {
         Car car = this.fuel == FluidType.GASOLINE ? CarManager.get().nearest(this.center(), (double)4.5F) : null;
         if (car == null) {
            this.filling = false;
            this.note = this.fuel == FluidType.GASOLINE ? "Kein Sportwagen in der Nähe (4 Blöcke)" : "Diesel nur für Kanister";
         } else if (this.stock.amount() <= 0) {
            this.filling = false;
            this.note = "Vorrat leer – Benzintank anschließen";
         } else {
            int n = car.refuel(this.stock.drain(this.fuel, 50, true));
            this.stock.drain(this.fuel, n, false);
            this.session += n;
            this.total += (long)n;
            if (n == 0) {
               this.filling = false;
               this.note = "Fahrzeug voll (" + this.session + " mB getankt)";
            } else if (time % 10L == 0L) {
               this.world.spawnParticle(Particle.FALLING_HONEY, car.location().add((double)0.0F, (double)1.0F, (double)0.0F), 3, 0.2, 0.1, 0.2, (double)0.0F);
            }

            if (time % 30L == 0L) {
               this.world.playSound(this.center(), "techcore:gas_pump", SoundCategory.BLOCKS, 0.7F, 1.0F);
            }
         }
      }

      if (time % 10L == 0L) {
         this.showActive(this.filling);
      }

   }

   public List<Component> status() {
      int var10000 = this.stock.amount();
      return List.of(Component.text("Vorrat: " + var10000 + " / " + this.stock.capacity() + " mB " + this.fuel.label), Component.text(this.filling ? "Tankt … " + this.session + " mB" : (this.note.isEmpty() ? "Bereit" : this.note)), Component.text("Insgesamt: " + this.total / 1000L + " Eimer"));
   }

   public int[] openSlots() {
      return new int[]{15};
   }

   public boolean accepts(int slot, ItemStack stack) {
      return slot == 15 && Canister.is(stack) && stack.getAmount() == 1;
   }

   public void buttons(Inventory inv) {
      Car car = this.fuel == FluidType.GASOLINE ? CarManager.get().nearest(this.center(), (double)4.5F) : null;
      inv.setItem(11, Gui.button(this.filling ? Material.RED_CONCRETE : Material.LIME_CONCRETE, this.filling ? "Abbrechen" : "Tanken", car == null ? (this.fuel == FluidType.GASOLINE ? "Kein Sportwagen in der Nähe" : "Diesel: nur Kanister") : "Fahrzeug: " + car.fuel() + " / " + car.tank() + " mB"));
      inv.setItem(13, Gui.button(Material.BUCKET, "Kanister füllen", "Leeren Kanister rechts hineinlegen"));
   }

   public void click(int slot, Player player) {
      if (slot == 11) {
         this.filling = !this.filling;
         this.session = 0;
         this.note = "";
      } else if (slot == 13) {
         ItemStack can = this.slot(15);
         if (can == null) {
            this.note = "Kein Kanister im Platz";
            return;
         }

         if (can.getAmount() != 1) {
            this.note = "Nur einen Kanister hineinlegen";
            return;
         }

         FluidType have = Canister.fluid(can);
         if (have != null && have != this.fuel) {
            this.note = "Im Kanister ist schon " + have.label;
            return;
         }

         int n = this.stock.drain(this.fuel, 10000 - Canister.amount(can), false);
         Canister.set(can, this.fuel, Canister.amount(can) + n);
         this.total += (long)n;
         this.note = n > 0 ? "Kanister gefüllt (+" + n + " mB)" : "Vorrat leer";
      }

   }

   public int fill(FluidType type, int amount, BlockFace from, boolean simulate) {
      return type == this.fuel ? this.stock.fill(type, amount, simulate) : 0;
   }

   public int drain(FluidType type, int amount, boolean simulate) {
      return this.stock.drain(type, amount, simulate);
   }

   public Tank[] tanks() {
      return new Tank[]{this.stock};
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      this.stock.save(c, "vorrat");
      c.set(K_TOTAL, PersistentDataType.LONG, this.total);
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.stock.load(c, "vorrat");
      this.total = (Long)c.getOrDefault(K_TOTAL, PersistentDataType.LONG, 0L);
   }
}
