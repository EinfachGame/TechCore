package de.einfachgame.techcoreplugin.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public abstract class Menu implements InventoryHolder {
   public static final TextColor TEAL = TextColor.color(1688515);
   public static final TextColor BLUE = TextColor.color(3111914);
   protected final Player player;
   private final Inventory inv;
   private final Map<Integer, Consumer<ClickType>> actions = new HashMap();

   protected Menu(Player player, String title) {
      this.player = player;
      this.inv = Bukkit.createInventory(this, 54, Component.text(title, TEAL));
   }

   public Inventory getInventory() {
      return this.inv;
   }

   protected abstract void draw();

   public void open() {
      this.redraw();
      this.player.openInventory(this.inv);
   }

   public void redraw() {
      this.actions.clear();
      ItemStack bg = item(Material.BLACK_STAINED_GLASS_PANE, " ");

      for(int i = 0; i < 54; ++i) {
         this.inv.setItem(i, bg);
      }

      ItemStack line = item(Material.CYAN_STAINED_GLASS_PANE, " ");

      for(int i = 45; i < 54; ++i) {
         this.inv.setItem(i, line);
      }

      this.draw();
   }

   protected void button(int slot, Material m, String name, Consumer<ClickType> action, String... lore) {
      this.inv.setItem(slot, item(m, name, lore));
      if (action != null) {
         this.actions.put(slot, action);
      }

   }

   protected void set(int slot, ItemStack stack, Consumer<ClickType> action) {
      this.inv.setItem(slot, stack);
      if (action != null) {
         this.actions.put(slot, action);
      }

   }

   public static ItemStack item(Material m, String name, String... lore) {
      ItemStack s = new ItemStack(m);
      s.editMeta((meta) -> {
         // KiezCraft: Namen kürzen (Spielertexte wie App- und Programmnamen erscheinen in öffentlichen Listen).
         String shown = name == null ? "" : name.replace('\n', ' ');
         meta.itemName(Component.text(shown.length() > 60 ? shown.substring(0, 59) + "…" : shown, TEAL));
         List<Component> l = new ArrayList();

         for(String line : lore) {
            for(String part : wrap(line == null ? "" : line, 40)) {
               l.add(Component.text(part, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            }
         }

         // Höchstens 30 Zeilen: lange Spielertexte (Kommentare, Listen) sprengen sonst das Menü.
         if (l.size() > 30) {
            l = new ArrayList(l.subList(0, 29));
            l.add(Component.text("…", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
         }

         meta.lore(l);
      });
      return s;
   }

   static List<String> wrap(String s, int max) {
      List<String> out = new ArrayList();
      StringBuilder line = new StringBuilder();

      for(String w : s.replace('\n', ' ').split(" ")) {
         // KiezCraft: Ein Wort ohne Leerzeichen wurde sonst zu einer einzigen riesigen Zeile.
         while(w.length() > max) {
            if (!line.isEmpty()) {
               out.add(line.toString());
               line = new StringBuilder();
            }

            out.add(w.substring(0, max));
            w = w.substring(max);
         }

         if (line.length() + w.length() + 1 > max && !line.isEmpty()) {
            out.add(line.toString());
            line = new StringBuilder();
         }

         if (!line.isEmpty()) {
            line.append(' ');
         }

         line.append(w);
      }

      if (!line.isEmpty() || out.isEmpty()) {
         out.add(line.toString());
      }

      return out;
   }

   public static final class Events implements Listener {
      @EventHandler
      public void onClick(InventoryClickEvent e) {
         InventoryHolder var3 = e.getView().getTopInventory().getHolder(false);
         if (var3 instanceof Menu m) {
            e.setCancelled(true);
            if (e.getRawSlot() >= 0 && e.getRawSlot() < 54 && e.getWhoClicked() instanceof Player) {
               Consumer<ClickType> a = (Consumer)m.actions.get(e.getRawSlot());
               if (a != null) {
                  try {
                     a.accept(e.getClick());
                  } catch (RuntimeException ex) {
                     m.player.sendMessage(Component.text("Fehler: " + ex.getMessage(), NamedTextColor.RED));
                  }

                  if (m.player.getOpenInventory().getTopInventory() == m.inv) {
                     m.redraw();
                  }
               }

            }
         }
      }

      @EventHandler
      public void onDrag(InventoryDragEvent e) {
         if (e.getView().getTopInventory().getHolder(false) instanceof Menu) {
            e.setCancelled(true);
         }

      }
   }
}
