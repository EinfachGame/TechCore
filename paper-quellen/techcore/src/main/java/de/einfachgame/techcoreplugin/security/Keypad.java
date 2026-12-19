package de.einfachgame.techcoreplugin.security;

import de.einfachgame.techcoreplugin.gui.Gui;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

public final class Keypad implements InventoryHolder, Listener {
   private static final int[] DIGIT_SLOTS = new int[]{40, 12, 13, 14, 21, 22, 23, 30, 31, 32};
   private static final int CLEAR = 39;
   private static final int OK = 41;
   private static final int DISPLAY = 4;
   private static final int INFO = 49;
   private static final int SET_CODE = 10;
   private static final int LOCK_NOW = 19;
   private static final int AUTO = 28;
   private static final int REDSTONE = 37;
   private static final int OPEN_TRUSTED = 45;
   private static final int[] PLAYER_SLOTS = new int[]{16, 17, 25, 26, 34, 35, 43, 44};
   private final Lockable target;
   private final Tile tile;
   private final Player player;
   private final StringBuilder input = new StringBuilder();
   private boolean settingCode;
   private String message = "";
   private Inventory inv;
   private final List<UUID> shownPlayers = new ArrayList();

   public Keypad() {
      this.target = null;
      this.tile = null;
      this.player = null;
   }

   private Keypad(Lockable target, Tile tile, Player player) {
      this.target = target;
      this.tile = tile;
      this.player = player;
   }

   public static void use(Player p, Lockable target, Tile tile) {
      Lock lock = target.lock();
      long now = System.currentTimeMillis();
      if (lock.hasCode() && !target.alwaysAsk() && lock.isUnlockedFor(p, now)) {
         target.onUnlocked(p);
      } else {
         Keypad k = new Keypad(target, tile, p);
         if (!lock.hasCode()) {
            if (!lock.isOwner(p)) {
               p.sendActionBar(Component.text("Noch kein Code – nur " + lock.ownerName() + " kann ihn festlegen.", NamedTextColor.RED));
               return;
            }

            k.settingCode = true;
            k.message = "Lege einen Code fest (3–8 Ziffern)";
         }

         k.inv = Bukkit.createInventory(k, 54, Component.text(target.lockTitle()));
         k.draw();
         p.openInventory(k.inv);
      }
   }

   public Inventory getInventory() {
      return this.inv;
   }

   private void draw() {
      Lock lock = this.target.lock();
      ItemStack pane = Gui.button(Material.BLACK_STAINED_GLASS_PANE, " ");

      for(int i = 0; i < 54; ++i) {
         this.inv.setItem(i, pane);
      }

      String shown = "•".repeat(this.input.length());
      this.inv.setItem(4, Gui.button(Material.NAME_TAG, this.settingCode ? "Neuer Code: " + String.valueOf(this.input) : "Code: " + shown, this.message.isEmpty() ? new String[0] : new String[]{this.message}));

      for(int d = 0; d <= 9; ++d) {
         ItemStack b = Gui.button(Material.STONE_BUTTON, String.valueOf(d), "Ziffer " + d);
         b.setAmount(d == 0 ? 1 : d);
         this.inv.setItem(DIGIT_SLOTS[d], b);
      }

      this.inv.setItem(39, Gui.button(Material.RED_CONCRETE, "C", "Eingabe löschen"));
      this.inv.setItem(41, Gui.button(Material.LIME_CONCRETE, "OK", this.settingCode ? "Code speichern" : "Code prüfen"));
      List<String> info = new ArrayList();
      String var10001 = lock.ownerName().isEmpty() ? "–" : lock.ownerName();
      info.add("Besitzer: " + var10001);
      if (lock.failedTotal() > 0) {
         info.add("Fehlversuche: " + lock.failedTotal());
      }

      if (!this.target.extraInfo().isEmpty()) {
         info.add(this.target.extraInfo());
      }

      this.inv.setItem(49, Gui.button(Material.PAPER, this.target.lockTitle(), (String[])info.toArray(new String[0])));
      if (lock.hasCode() && lock.trusted(this.player) && !this.target.alwaysAsk()) {
         this.inv.setItem(45, Gui.button(Material.LIME_DYE, "Öffnen", "Du bist freigegeben"));
      }

      if (lock.isOwner(this.player)) {
         this.inv.setItem(10, Gui.button(Material.WRITABLE_BOOK, "Code ändern", "Danach neuen Code tippen + OK"));
         this.inv.setItem(19, Gui.button(Material.IRON_BARS, "Jetzt sperren", "Alle müssen den Code neu eingeben"));
         int a = lock.autoLockSeconds();
         this.inv.setItem(28, Gui.button(Material.CLOCK, "Auto-Sperre: " + (a == 0 ? "aus" : a + " s"), "Klicken zum Ändern"));
         if (this.target.usesRedstone()) {
            this.inv.setItem(37, Gui.button(Material.REDSTONE, "Redstone: " + (lock.redstone() ? "an" : "aus"), "Darf Redstone die Tür öffnen?"));
         }

         this.shownPlayers.clear();
         int i = 0;

         for(Player other : Bukkit.getOnlinePlayers()) {
            if (!other.equals(this.player) && i < PLAYER_SLOTS.length) {
               boolean on = lock.authorized().containsKey(other.getUniqueId());
               ItemStack head = Gui.button(Material.PLAYER_HEAD, (on ? "✔ " : "") + other.getName(), on ? "Freigegeben – klicken zum Entfernen" : "Klicken zum Freigeben");
               head.editMeta(SkullMeta.class, (m) -> m.setOwningPlayer(other));
               this.inv.setItem(PLAYER_SLOTS[i++], head);
               this.shownPlayers.add(other.getUniqueId());
            }
         }
      }

   }

   @EventHandler
   public void onClick(InventoryClickEvent e) {
      InventoryHolder var3 = e.getView().getTopInventory().getHolder(false);
      if (var3 instanceof Keypad k) {
         e.setCancelled(true);
         if (e.getRawSlot() >= 0 && e.getRawSlot() < 54) {
            HumanEntity var4 = e.getWhoClicked();
            if (var4 instanceof Player) {
               Player p = (Player)var4;
               k.click(e.getRawSlot(), p);
               return;
            }
         }

      }
   }

   @EventHandler
   public void onDrag(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder(false) instanceof Keypad) {
         e.setCancelled(true);
      }

   }

   private void click(int slot, Player p) {
      Lock lock = this.target.lock();
      long now = System.currentTimeMillis();
      if (this.tile == null || !(this.tile.block().getLocation().distanceSquared(p.getLocation()) > (double)64.0F) && TileStore.get().at(this.tile.block()) == this.tile) {
         for(int d = 0; d <= 9; ++d) {
            if (DIGIT_SLOTS[d] == slot) {
               if (this.input.length() < 8) {
                  this.input.append(d);
               }

               click(p, 1.4F);
               this.draw();
               return;
            }
         }

         boolean owner = lock.isOwner(p);
         label79:
         switch (slot) {
            case 10:
               if (owner) {
                  this.settingCode = true;
                  this.input.setLength(0);
                  this.message = "Neuen Code tippen (3–8 Ziffern), dann OK";
               }
               break;
            case 19:
               if (owner) {
                  lock.lockAll();
                  this.message = "Gesperrt";
               }
               break;
            case 28:
               if (owner) {
                  lock.cycleAutoLock();
               }
               break;
            case 37:
               if (owner && this.target.usesRedstone()) {
                  lock.toggleRedstone();
               }
               break;
            case 39:
               this.input.setLength(0);
               this.message = "";
               break;
            case 41:
               if (this.settingCode) {
                  if (lock.setCode(this.input.toString())) {
                     lock.claim(p);
                     lock.unlock(p, now);
                     this.settingCode = false;
                     this.message = "Code gespeichert";
                     p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.6F);
                  } else {
                     this.message = "Der Code braucht 3 bis 8 Ziffern";
                     p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0F, 0.6F);
                  }

                  this.input.setLength(0);
               } else {
                  Lock.Result r = lock.tryCode(p, this.input.toString(), now);
                  this.input.setLength(0);
                  switch (r) {
                     case OK:
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.6F);
                        p.closeInventory();
                        this.target.onUnlocked(p);
                        return;
                     case WRONG:
                        this.message = "Falscher Code";
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0F, 0.6F);
                        break label79;
                     case BLOCKED:
                        long var10001 = lock.blockedSeconds(now);
                        this.message = "Zu viele Fehlversuche – gesperrt für " + var10001 + " s";
                        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.6F, 0.6F);
                        break label79;
                     case NOT_SET:
                        this.message = "Noch kein Code";
                  }
               }
               break;
            case 45:
               if (lock.hasCode() && lock.trusted(p) && !this.target.alwaysAsk()) {
                  lock.unlock(p, now);
                  p.closeInventory();
                  this.target.onUnlocked(p);
                  return;
               }
               break;
            default:
               for(int i = 0; i < PLAYER_SLOTS.length && i < this.shownPlayers.size(); ++i) {
                  if (PLAYER_SLOTS[i] == slot && owner) {
                     Player other = Bukkit.getPlayer((UUID)this.shownPlayers.get(i));
                     if (other != null) {
                        lock.toggleAuthorized(other.getUniqueId(), other.getName());
                     }
                  }
               }
         }

         click(p, 1.0F);
         this.draw();
      } else {
         p.closeInventory();
      }
   }

   private static void click(Player p, float pitch) {
      p.playSound(p.getLocation(), Sound.BLOCK_STONE_BUTTON_CLICK_ON, 0.5F, pitch);
   }
}
