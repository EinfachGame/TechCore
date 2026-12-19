package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public abstract class ProcessTile extends Tile {
   public static final int INPUT = 11;
   public static final int OUTPUT = 15;
   private static final NamespacedKey K_PROGRESS = new NamespacedKey("techcore", "fortschritt");
   protected int progress;
   private String state = "bereit";

   protected ProcessTile(BlockDef def, Block block) {
      super(def, block);
   }

   protected abstract ItemStack result(ItemStack var1);

   protected abstract int perTick();

   protected abstract int duration();

   public Tile.Role role() {
      return Tile.Role.CONSUMER;
   }

   public void tick(long time) {
      ItemStack in = this.slot(11);
      ItemStack out = in == null ? null : this.result(in);
      if (out == null) {
         this.progress = 0;
         this.state = in == null ? "bereit" : "kann das nicht verarbeiten";
      } else if (!this.fits(15, out)) {
         this.state = "Ausgang voll";
      } else if (this.energy < this.perTick()) {
         this.state = "kein Strom";
      } else {
         this.energy -= this.perTick();
         this.state = "läuft";
         if (++this.progress >= this.duration()) {
            this.progress = 0;
            this.takeOne(11);
            this.put(15, out);
         }

      }
   }

   public List<Component> status() {
      int var10000 = this.energy;
      TextComponent var1 = Component.text("Energie: " + var10000 + " / " + this.capacity());
      TextComponent var10001 = Component.text("Status: " + this.state);
      int var10002 = this.progress * 100;
      return List.of(var1, var10001, Component.text("Fortschritt: " + var10002 / this.duration() + " %"), Component.text("Verbrauch: " + this.perTick() + " Strom je Tick"));
   }

   public int progressPercent() {
      return this.progress * 100 / this.duration();
   }

   public int[] openSlots() {
      return new int[]{11, 15};
   }

   public boolean accepts(int slot, ItemStack stack) {
      return slot == 11 && this.result(stack) != null;
   }

   public void save(PersistentDataContainer c) {
      super.save(c);
      c.set(K_PROGRESS, PersistentDataType.INTEGER, this.progress);
   }

   public void load(PersistentDataContainer c) {
      super.load(c);
      this.progress = (Integer)c.getOrDefault(K_PROGRESS, PersistentDataType.INTEGER, 0);
   }
}
