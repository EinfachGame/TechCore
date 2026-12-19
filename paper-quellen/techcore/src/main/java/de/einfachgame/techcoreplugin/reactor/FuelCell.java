package de.einfachgame.techcoreplugin.reactor;

import de.einfachgame.techcoreplugin.Items;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class FuelCell {
   public static final int MAX = 100;
   private static final NamespacedKey K_WEAR = new NamespacedKey("techcore", "abbrand");

   private FuelCell() {
   }

   public static boolean is(ItemStack s) {
      return "reactor_fuel_cell".equals(Items.id(s));
   }

   public static int wear(ItemStack s) {
      return (Integer)s.getItemMeta().getPersistentDataContainer().getOrDefault(K_WEAR, PersistentDataType.INTEGER, 0);
   }

   public static void burn(ItemStack s) {
      int w = wear(s) + 1;
      if (w >= 100) {
         // Ein Stab ist verbraucht; liegen weitere im Stapel, fängt der nächste wieder bei 100 % an.
         s.setAmount(s.getAmount() - 1);
         if (s.getAmount() > 0) {
            s.editMeta((m) -> {
               m.getPersistentDataContainer().remove(K_WEAR);
               m.lore(List.of((TextComponent)Component.text("Rest: 100 %", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)));
            });
         }
      } else {
         s.editMeta((m) -> {
            m.getPersistentDataContainer().set(K_WEAR, PersistentDataType.INTEGER, w);
            m.lore(List.of((TextComponent)Component.text("Rest: " + (100 - w) + " %", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)));
         });
      }
   }
}
