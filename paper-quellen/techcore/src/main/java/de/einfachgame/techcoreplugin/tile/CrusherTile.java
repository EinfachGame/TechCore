package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

public class CrusherTile extends ProcessTile {
   private static final Map<Material, Material> RECIPES = new EnumMap(Material.class);

   public CrusherTile(BlockDef def, Block block) {
      super(def, block);
   }

   protected ItemStack result(ItemStack input) {
      if (Items.id(input) != null) {
         return null;
      } else {
         Material out = (Material)RECIPES.get(input.getType());
         return out == null ? null : new ItemStack(out);
      }
   }

   protected int perTick() {
      return 4;
   }

   protected int duration() {
      return 100;
   }

   public int capacity() {
      return 400;
   }

   static {
      for(Material m : new Material[]{Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE, Material.RAW_IRON}) {
         RECIPES.put(m, Material.IRON_INGOT);
      }

      for(Material m : new Material[]{Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE, Material.RAW_COPPER}) {
         RECIPES.put(m, Material.COPPER_INGOT);
      }

      for(Material m : new Material[]{Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE, Material.RAW_GOLD}) {
         RECIPES.put(m, Material.GOLD_INGOT);
      }

   }
}
