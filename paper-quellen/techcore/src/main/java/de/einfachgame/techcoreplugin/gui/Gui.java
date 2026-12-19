package de.einfachgame.techcoreplugin.gui;

import de.einfachgame.techcoreplugin.tile.ProcessTile;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class Gui implements Listener {
   public static final int SIZE = 27;
   public static final int INFO = 4;
   public static final int ARROW = 13;

   public static Inventory create(Tile tile) {
      Inventory inv = Bukkit.createInventory(tile, tile.guiSize(), Component.text(tile.def().name()));
      if (!tile.managedGui()) {
         return inv;
      } else {
         ItemStack pane = named(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());

         for(int i = 0; i < tile.guiSize(); ++i) {
            if (!isOpen(tile, i)) {
               inv.setItem(i, pane);
            }
         }

         return inv;
      }
   }

   public static void refresh(Tile tile) {
      if (tile.managedGui()) {
         Inventory inv = tile.getInventory();
         List<Component> lines = tile.status();
         inv.setItem(4, named(Material.REDSTONE, lines.isEmpty() ? "" : plain((Component)lines.get(0)), lines.size() > 1 ? lines.subList(1, lines.size()) : List.of()));
         if (tile instanceof ProcessTile) {
            ProcessTile p = (ProcessTile)tile;
            inv.setItem(13, named(Material.ARROW, "Fortschritt: " + p.progressPercent() + " %", List.of()));
         }

         tile.buttons(inv);
      }
   }

   public static ItemStack button(Material m, String name, String... lore) {
      List<Component> l = new ArrayList();

      for(String s : lore) {
         l.add(Component.text(s));
      }

      return named(m, name, l);
   }

   static boolean isOpen(Tile tile, int slot) {
      for(int s : tile.openSlots()) {
         if (s == slot) {
            return true;
         }
      }

      return false;
   }

   private static String plain(Component c) {
      return PlainTextComponentSerializer.plainText().serialize(c);
   }

   private static ItemStack named(Material m, String name, List<Component> lore) {
      ItemStack s = new ItemStack(m);
      s.editMeta((meta) -> {
         meta.itemName(Component.text(name, NamedTextColor.AQUA));
         List<Component> l = new ArrayList();

         for(Component c : lore) {
            l.add(c.color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
         }

         meta.lore(l);
      });
      return s;
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onClick(InventoryClickEvent e) {
      InventoryHolder var3 = e.getView().getTopInventory().getHolder(false);
      if (var3 instanceof Tile tile) {
         if (tile.managedGui()) {
            int size = tile.guiSize();
            int raw = e.getRawSlot();
            InventoryAction a = e.getAction();
            if (a == InventoryAction.COLLECT_TO_CURSOR) {
               e.setCancelled(true);
               return;
            }

            if (raw < size) {
               if (!isOpen(tile, raw)) {
                  e.setCancelled(true);
                  if (raw >= 0) {
                     HumanEntity var16 = e.getWhoClicked();
                     if (var16 instanceof Player) {
                        Player p = (Player)var16;
                        tile.click(raw, p);
                        refresh(tile);
                     }
                  }

                  return;
               }

               // Nur bekannte Aktionen zulassen: Herausnehmen immer, Hineinlegen nur, was der Platz annimmt.
               // Alles andere (Bündel, unbekannte Aktionen) wird abgelehnt, sonst landen fremde Items in
               // Ausgabeplätzen und werden dort von der Maschine vermehrt.
               ItemStack incoming;
               switch (a) {
                  case PICKUP_ALL:
                  case PICKUP_SOME:
                  case PICKUP_HALF:
                  case PICKUP_ONE:
                  case DROP_ALL_SLOT:
                  case DROP_ONE_SLOT:
                  case MOVE_TO_OTHER_INVENTORY:
                  case PICKUP_ALL_INTO_BUNDLE:
                  case PICKUP_SOME_INTO_BUNDLE:
                  case CLONE_STACK:
                  case NOTHING:
                     return;
                  case PLACE_ALL:
                  case PLACE_ONE:
                  case PLACE_SOME:
                  case SWAP_WITH_CURSOR:
                     incoming = e.getCursor();
                     break;
                  case HOTBAR_SWAP:
                     incoming = e.getHotbarButton() >= 0 ? e.getWhoClicked().getInventory().getItem(e.getHotbarButton()) : e.getWhoClicked().getInventory().getItemInOffHand();
                     break;
                  default:
                     e.setCancelled(true);
                     return;
               }

               if (incoming != null && !incoming.getType().isAir() && !tile.accepts(raw, incoming)) {
                  e.setCancelled(true);
               }

               return;
            }

            if (a == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
               e.setCancelled(true);
               ItemStack item = e.getCurrentItem();
               if (item == null) {
                  return;
               }

               for(int s : tile.openSlots()) {
                  if (tile.accepts(s, item)) {
                     ItemStack cur = e.getView().getTopInventory().getItem(s);
                     if (cur != null && !cur.getType().isAir()) {
                        if (cur.isSimilar(item)) {
                           int move = Math.min(item.getAmount(), cur.getMaxStackSize() - cur.getAmount());
                           cur.setAmount(cur.getAmount() + move);
                           item.setAmount(item.getAmount() - move);
                        }
                     } else {
                        e.getView().getTopInventory().setItem(s, item.clone());
                        item.setAmount(0);
                     }

                     return;
                  }
               }
            }

            return;
         }
      }

   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void onDrag(InventoryDragEvent e) {
      InventoryHolder var3 = e.getView().getTopInventory().getHolder(false);
      if (var3 instanceof Tile tile) {
         if (tile.managedGui()) {
            for(int raw : e.getRawSlots()) {
               if (raw < tile.guiSize() && (!isOpen(tile, raw) || !tile.accepts(raw, e.getOldCursor()))) {
                  e.setCancelled(true);
                  return;
               }
            }

            return;
         }
      }

   }
}
