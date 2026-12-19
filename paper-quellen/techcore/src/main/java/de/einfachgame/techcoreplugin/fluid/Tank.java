package de.einfachgame.techcoreplugin.fluid;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class Tank {
   private final int capacity;
   private final FluidType fixed;
   private FluidType type;
   private int amount;
   private boolean keepType;

   public Tank(int capacity, FluidType fixed) {
      this.capacity = capacity;
      this.fixed = fixed;
      this.type = fixed;
   }

   public Tank(int capacity) {
      this(capacity, (FluidType)null);
   }

   public Tank keepType() {
      this.keepType = true;
      return this;
   }

   public FluidType type() {
      return this.amount <= 0 && !this.keepType ? this.fixed : this.type;
   }

   public int amount() {
      return this.amount;
   }

   public int capacity() {
      return this.capacity;
   }

   public int free() {
      return this.capacity - this.amount;
   }

   public boolean accepts(FluidType t) {
      return this.fixed != null ? this.fixed == t : this.amount == 0 && (!this.keepType || this.type == null) || this.type == t;
   }

   public int fill(FluidType t, int max, boolean simulate) {
      if (max > 0 && this.accepts(t)) {
         int n = Math.min(max, this.free());
         if (!simulate && n > 0) {
            this.type = t;
            this.amount += n;
         }

         return n;
      } else {
         return 0;
      }
   }

   public int drain(FluidType t, int max, boolean simulate) {
      if (max > 0 && this.amount != 0 && (t == null || t == this.type)) {
         int n = Math.min(max, this.amount);
         if (!simulate) {
            this.amount -= n;
         }

         return n;
      } else {
         return 0;
      }
   }

   public void clear() {
      this.amount = 0;
      this.type = this.fixed;
   }

   public String describe() {
      if (this.amount != 0) {
         return this.type.label + " " + this.amount + " / " + this.capacity + " mB";
      } else {
         return this.keepType && this.type != null ? "leer (für " + this.type.label + ")" : "leer";
      }
   }

   public void save(PersistentDataContainer c, String name) {
      c.set(new NamespacedKey("techcore", name + "_menge"), PersistentDataType.INTEGER, this.amount);
      if (this.type != null) {
         c.set(new NamespacedKey("techcore", name + "_art"), PersistentDataType.STRING, this.type.name());
      }

   }

   public void load(PersistentDataContainer c, String name) {
      this.amount = Math.min(this.capacity, (Integer)c.getOrDefault(new NamespacedKey("techcore", name + "_menge"), PersistentDataType.INTEGER, 0));
      String t = (String)c.get(new NamespacedKey("techcore", name + "_art"), PersistentDataType.STRING);
      this.type = t == null ? this.fixed : FluidType.valueOf(t);
      if (this.type == null) {
         this.amount = 0;
      } else if (this.amount == 0 && !this.keepType) {
         this.type = this.fixed;
      }

   }
}
