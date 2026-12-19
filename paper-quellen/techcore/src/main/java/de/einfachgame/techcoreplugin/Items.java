package de.einfachgame.techcoreplugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class Items {
   public static final NamespacedKey ID = new NamespacedKey("techcore", "id");
   /** Gegenstände mit eigenem Füllstand: nicht stapelbar, sonst teilt sich ein Stapel einen Füllstand. */
   private static final Set<String> SINGLE = Set.of("canister");

   private Items() {
   }

   public static ItemStack create(String id, int amount) {
      Content.ItemInfo info = (Content.ItemInfo)Content.ITEMS.get(id);
      if (info == null) {
         return null;
      } else {
         ItemStack stack = new ItemStack(Material.PAPER, Math.max(1, amount));
         stack.editMeta((meta) -> {
            meta.itemName(Component.text(info.name()));
            meta.setItemModel(new NamespacedKey("techcore", id));
            if (!info.lore().isEmpty()) {
               meta.lore(wrap(info.lore()));
            }

            meta.getPersistentDataContainer().set(ID, PersistentDataType.STRING, id);
            if (SINGLE.contains(id)) {
               meta.setMaxStackSize(1);
            }
         });
         return stack;
      }
   }

   public static String id(ItemStack stack) {
      if (stack != null && stack.getType() == Material.PAPER && stack.hasItemMeta()) {
         ItemMeta meta = stack.getItemMeta();
         return (String)meta.getPersistentDataContainer().get(ID, PersistentDataType.STRING);
      } else {
         return null;
      }
   }

   private static List<Component> wrap(String text) {
      List<Component> lines = new ArrayList();
      StringBuilder line = new StringBuilder();

      for(String word : text.split(" ")) {
         if (line.length() + word.length() > 38 && !line.isEmpty()) {
            lines.add(gray(line.toString()));
            line.setLength(0);
         }

         if (!line.isEmpty()) {
            line.append(' ');
         }

         line.append(word);
      }

      if (!line.isEmpty()) {
         lines.add(gray(line.toString()));
      }

      return lines;
   }

   private static Component gray(String s) {
      return Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
   }
}
