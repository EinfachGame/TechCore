package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class GeneratorTile extends Tile {
   public static final int CAPACITY = 1000;
   public static final int PER_TICK = 5;
   public static final int BURN_TICKS = 400;
   public static final int FUEL_SLOT = 13;
   private static final NamespacedKey K_BURN = new NamespacedKey("techcore", "brennzeit");
   private int burn;

   public GeneratorTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Tile.Role role() {
      return Tile.Role.PRODUCER;
   }

   public int capacity() {
      return 1000;
   }

   public void tick(long time) {
      if (this.energy < 1000) {
         if (this.burn <= 0) {
            ItemStack fuel = this.slot(13);
            if (fuel == null || !fuel.getType().isFuel()) {
               return;
            }

            boolean bucket = fuel.getType() == Material.LAVA_BUCKET;
            this.takeOne(13);
            if (bucket) {
               this.put(13, new ItemStack(Material.BUCKET));
            }

            this.burn = 400;
         }

         --this.burn;
         this.addEnergy(5);
         if (time % 20L == 0L) {
            this.world.spawnParticle(Particle.SMOKE, (double)this.x + (double)0.5F, (double)this.y + 1.05, (double)this.z + (double)0.5F, 2, 0.15, 0.02, 0.15, 0.01);
         }

      }
   }

   public int leistung() {
      return this.burn > 0 && this.energy < 1000 ? 5 : 0;
   }

   public List<Component> status() {
      String st = this.burn > 0 ? "läuft (" + this.burn / 20 + " s Brennstoff)" : (this.energy >= 1000 ? "voll" : "kein Brennstoff");
      return List.of(Component.text("Energie: " + this.energy + " / 1000"), Component.text("Status: " + st), Component.text("Erzeugt 5 Strom je Tick"));
   }

   public int[] openSlots() {
      return new int[]{13};
   }

   public boolean accepts(int slot, ItemStack stack) {
      return slot == 13 && stack.getType().isFuel();
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      c.set(K_BURN, PersistentDataType.INTEGER, this.burn);
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.burn = (Integer)c.getOrDefault(K_BURN, PersistentDataType.INTEGER, 0);
   }
}
