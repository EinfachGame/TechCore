package de.einfachgame.techcoreplugin.tile;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

public class FurnaceTile extends ProcessTile {
   private static List<FurnaceRecipe> recipes;

   public FurnaceTile(BlockDef def, Block block) {
      super(def, block);
   }

   private static List<FurnaceRecipe> recipes() {
      if (recipes == null) {
         recipes = new ArrayList();
         Iterator<Recipe> it = Bukkit.recipeIterator();

         while(it.hasNext()) {
            Object var2 = it.next();
            if (var2 instanceof FurnaceRecipe) {
               FurnaceRecipe r = (FurnaceRecipe)var2;
               recipes.add(r);
            }
         }
      }

      return recipes;
   }

   protected ItemStack result(ItemStack input) {
      if (Items.id(input) != null) {
         return null;
      } else {
         for(FurnaceRecipe r : recipes()) {
            if (r.getInputChoice().test(input)) {
               return r.getResult().clone();
            }
         }

         return null;
      }
   }

   protected int perTick() {
      return 3;
   }

   protected int duration() {
      return 80;
   }

   public int capacity() {
      return 300;
   }
}
