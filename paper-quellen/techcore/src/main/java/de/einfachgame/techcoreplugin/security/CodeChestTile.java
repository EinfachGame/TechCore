package de.einfachgame.techcoreplugin.security;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class CodeChestTile extends Tile implements Lockable {
   private final Lock lock = new Lock();
   private final int size;
   private Inventory storage;

   public CodeChestTile(BlockDef def, Block block) {
      super(def, block);
      this.size = def.id().startsWith("industrial") ? 54 : 27;
   }

   public Lock lock() {
      return this.lock;
   }

   public String lockTitle() {
      return this.def.name();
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
      if (time % 10L == 0L && this.storage != null) {
         boolean open = !this.storage.getViewers().isEmpty();
         Block b = this.block();
         BlockDef.State s = Blocks.stateOf(b);
         boolean shownOpen = s != null && s.key().contains("open=true");
         if (open != shownOpen) {
            Blocks.setProp(b, "open", String.valueOf(open));
            this.world.playSound(this.center(), open ? Sound.BLOCK_CHEST_OPEN : Sound.BLOCK_CHEST_CLOSE, SoundCategory.BLOCKS, 0.6F, 1.0F);
         }
      }

   }

   public List<Component> status() {
      return List.of();
   }

   private Inventory storage() {
      if (this.storage == null) {
         this.storage = Bukkit.createInventory(this, this.size, Component.text(this.def.name()));
      }

      return this.storage;
   }

   public Inventory getInventory() {
      return this.storage();
   }

   public void closeViewers() {
      // Die Truhe hat ein eigenes Lager-Inventar; bleibt es nach dem Entladen offen, lassen sich
      // Gegenstände aus der alten Kopie nehmen, während der neu geladene Chunk sie auch noch hat.
      super.closeViewers();
      if (this.storage != null) {
         (new ArrayList<>(this.storage.getViewers())).forEach((v) -> v.closeInventory());
      }

   }

   public void open(Player player) {
      Keypad.use(player, this, this);
   }

   public void onUnlocked(Player player) {
      player.openInventory(this.storage());
   }

   public List<ItemStack> contents() {
      List<ItemStack> out = new ArrayList();

      for(ItemStack s : this.storage().getContents()) {
         if (s != null && !s.getType().isAir()) {
            out.add(s);
         }
      }

      return out;
   }

   public void save(PersistentDataContainer c) {
      this.lock.save(c);
      c.set(K_ITEMS, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes((ItemStack[])Arrays.stream(this.storage().getContents()).map((s) -> s == null ? ItemStack.empty() : s).toArray((x$0) -> new ItemStack[x$0])));
   }

   public void load(PersistentDataContainer c) {
      this.lock.load(c);
      byte[] raw = (byte[])c.get(K_ITEMS, PersistentDataType.BYTE_ARRAY);
      if (raw != null) {
         ItemStack[] items = ItemStack.deserializeItemsFromBytes(raw);

         for(int i = 0; i < items.length && i < this.size; ++i) {
            this.storage().setItem(i, items[i] != null && !items[i].isEmpty() ? items[i] : null);
         }
      }

   }
}
