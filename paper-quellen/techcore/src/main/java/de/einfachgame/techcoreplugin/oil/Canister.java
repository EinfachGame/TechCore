package de.einfachgame.techcoreplugin.oil;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.fluid.Tank;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class Canister {
   public static final int CAPACITY = 10000;
   private static final NamespacedKey K_FLUID = new NamespacedKey("techcore", "fluessigkeit");
   private static final NamespacedKey K_AMOUNT = new NamespacedKey("techcore", "menge");

   private Canister() {
   }

   public static boolean is(ItemStack s) {
      return "canister".equals(Items.id(s));
   }

   public static FluidType fluid(ItemStack s) {
      String f = (String)s.getItemMeta().getPersistentDataContainer().get(K_FLUID, PersistentDataType.STRING);
      return f == null ? null : FluidType.valueOf(f);
   }

   public static int amount(ItemStack s) {
      return (Integer)s.getItemMeta().getPersistentDataContainer().getOrDefault(K_AMOUNT, PersistentDataType.INTEGER, 0);
   }

   public static void set(ItemStack s, FluidType type, int amount) {
      s.editMeta((m) -> {
         if (amount <= 0) {
            m.getPersistentDataContainer().remove(K_FLUID);
            m.getPersistentDataContainer().remove(K_AMOUNT);
         } else {
            m.getPersistentDataContainer().set(K_FLUID, PersistentDataType.STRING, type.name());
            m.getPersistentDataContainer().set(K_AMOUNT, PersistentDataType.INTEGER, amount);
         }

         m.lore(List.of((TextComponent)Component.text(amount <= 0 ? "leer" : type.label + ": " + amount + " / 10000 mB", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)));
      });
   }

   public static int pour(ItemStack s, FluidType type, int max) {
      if (fluid(s) != type) {
         return 0;
      } else {
         int n = Math.min(max, amount(s));
         set(s, type, amount(s) - n);
         return n;
      }
   }

   public static void use(Player p, ItemStack can, FluidHolder holder) {
      if (can.getAmount() != 1) {
         p.sendActionBar(Component.text("Nur einen Kanister in die Hand nehmen.", NamedTextColor.RED));
      } else {
         FluidType have = fluid(can);
         int amount = amount(can);
         int moved = 0;
         FluidType type = have;
         if (p.isSneaking()) {
            for(Tank t : holder.tanks()) {
               FluidType tt = t.type();
               if (tt != null && tt != FluidType.STEAM && t.amount() > 0 && (have == null || have == tt)) {
                  int got = holder.drain(tt, 10000 - amount, false);
                  if (got > 0) {
                     moved = got;
                     type = tt;
                     break;
                  }
               }
            }

            set(can, type, amount + moved);
         } else if (have != null && amount > 0) {
            moved = holder.fill(have, amount, BlockFace.UP, false);
            set(can, have, amount - moved);
         }

         int now = amount(can);
         p.sendActionBar(Component.text("Kanister: " + (now == 0 ? "leer" : fluid(can).label + " " + now + " / 10000 mB") + (moved > 0 ? "" : " (nichts bewegt)"), NamedTextColor.AQUA));
      }
   }
}
