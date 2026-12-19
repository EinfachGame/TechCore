package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.gui.Gui;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public abstract class Tile implements InventoryHolder {
   protected static final NamespacedKey K_ENERGY = new NamespacedKey("techcore", "energie");
   protected static final NamespacedKey K_ITEMS = new NamespacedKey("techcore", "inhalt");
   protected final BlockDef def;
   protected final World world;
   protected final int x;
   protected final int y;
   protected final int z;
   protected int energy;
   protected Inventory inventory;
   public boolean remoteOff;

   protected Tile(BlockDef def, Block block) {
      this.def = def;
      this.world = block.getWorld();
      this.x = block.getX();
      this.y = block.getY();
      this.z = block.getZ();
   }

   public BlockDef def() {
      return this.def;
   }

   public Block block() {
      return this.world.getBlockAt(this.x, this.y, this.z);
   }

   public Location center() {
      return new Location(this.world, (double)this.x + (double)0.5F, (double)this.y + (double)0.5F, (double)this.z + (double)0.5F);
   }

   public long key() {
      return Block.getBlockKey(this.x, this.y, this.z);
   }

   public World world() {
      return this.world;
   }

   public abstract Role role();

   public abstract int capacity();

   public int energy() {
      return this.energy;
   }

   public int freeSpace() {
      return this.capacity() - this.energy;
   }

   public void addEnergy(int amount) {
      this.energy = Math.max(0, Math.min(this.capacity(), this.energy + amount));
   }

   public abstract void tick(long var1);

   public abstract List<Component> status();

   /** KiezCraft: Stromerzeugung gerade, in Strom je Tick (für die Statistik im Rechner). 0 bei allem, was nichts erzeugt. */
   public int leistung() {
      return 0;
   }

   public BlockFace facing() {
      return Blocks.facing(this.block());
   }

   protected void showActive(boolean on) {
      Blocks.setProp(this.block(), "powered", String.valueOf(on));
   }

   protected boolean redstoneStop() {
      return this.remoteOff || this.block().isBlockPowered() || this.block().isBlockIndirectlyPowered();
   }

   public void removed() {
   }

   public boolean managedGui() {
      return true;
   }

   public int guiSize() {
      return 27;
   }

   public void buttons(Inventory inv) {
   }

   public void click(int slot, Player player) {
   }

   public int[] openSlots() {
      return new int[0];
   }

   public boolean accepts(int slot, ItemStack stack) {
      return false;
   }

   public Inventory getInventory() {
      if (this.inventory == null) {
         this.inventory = Gui.create(this);
      }

      return this.inventory;
   }

   /** Schließt alle offenen Fenster dieser Maschine, z. B. bevor ihr Chunk entladen wird. */
   public void closeViewers() {
      if (this.inventory != null) {
         (new ArrayList<>(this.inventory.getViewers())).forEach((v) -> v.closeInventory());
      }

   }

   public void open(Player player) {
      Inventory inv = this.getInventory();
      Gui.refresh(this);
      player.openInventory(inv);
   }

   public List<ItemStack> contents() {
      List<ItemStack> out = new ArrayList();
      if (this.inventory != null) {
         for(int slot : this.openSlots()) {
            ItemStack s = this.inventory.getItem(slot);
            if (s != null && !s.getType().isAir()) {
               out.add(s);
            }
         }
      }

      return out;
   }

   public void save(PersistentDataContainer c) {
      c.set(K_ENERGY, PersistentDataType.INTEGER, this.energy);
      if (this.inventory != null && this.openSlots().length > 0) {
         ItemStack[] items = new ItemStack[this.openSlots().length];

         for(int i = 0; i < items.length; ++i) {
            ItemStack s = this.inventory.getItem(this.openSlots()[i]);
            items[i] = s == null ? ItemStack.empty() : s;
         }

         c.set(K_ITEMS, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(items));
      }

   }

   public void load(PersistentDataContainer c) {
      this.energy = Math.min(this.capacity(), (Integer)c.getOrDefault(K_ENERGY, PersistentDataType.INTEGER, 0));
      byte[] raw = (byte[])c.get(K_ITEMS, PersistentDataType.BYTE_ARRAY);
      if (raw != null && this.openSlots().length > 0) {
         ItemStack[] items = ItemStack.deserializeItemsFromBytes(raw);
         Inventory inv = this.getInventory();

         for(int i = 0; i < items.length && i < this.openSlots().length; ++i) {
            inv.setItem(this.openSlots()[i], items[i] != null && !items[i].isEmpty() ? items[i] : null);
         }
      }

   }

   protected ItemStack slot(int slot) {
      ItemStack s = this.getInventory().getItem(slot);
      return s != null && !s.getType().isAir() ? s : null;
   }

   protected boolean fits(int slot, ItemStack result) {
      ItemStack cur = this.slot(slot);
      return cur == null || cur.isSimilar(result) && cur.getAmount() + result.getAmount() <= cur.getMaxStackSize();
   }

   protected void put(int slot, ItemStack result) {
      ItemStack cur = this.slot(slot);
      if (cur == null) {
         this.getInventory().setItem(slot, result.clone());
      } else {
         cur.setAmount(cur.getAmount() + result.getAmount());
      }

   }

   protected void takeOne(int slot) {
      ItemStack cur = this.slot(slot);
      if (cur != null) {
         cur.setAmount(cur.getAmount() - 1);
      }

   }

   public static enum Role {
      PRODUCER,
      STORAGE,
      CONSUMER;
   }
}
