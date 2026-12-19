package de.einfachgame.techcoreplugin.reactor;

import de.einfachgame.techcoreplugin.Content;
import de.einfachgame.techcoreplugin.block.BlockDef;
import java.util.Random;
import org.bukkit.Material;
import org.bukkit.World.Environment;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

public final class CrystalOrePopulator extends BlockPopulator {
   public void populate(WorldInfo info, Random random, int chunkX, int chunkZ, LimitedRegion region) {
      if (info.getEnvironment() == Environment.NORMAL && random.nextInt(4) == 0) {
         BlockDef ore = (BlockDef)Content.BLOCKS.get("reactor_crystal_ore");
         if (ore != null) {
            int minY = info.getMinHeight() + 1;
            int maxY = -40;
            if (maxY > minY) {
               int x = chunkX * 16 + random.nextInt(16);
               int z = chunkZ * 16 + random.nextInt(16);
               int y = minY + random.nextInt(maxY - minY);
               int size = 1 + random.nextInt(3);

               for(int i = 0; i < size; ++i) {
                  int bx = x + random.nextInt(3) - 1;
                  int by = y + random.nextInt(3) - 1;
                  int bz = z + random.nextInt(3) - 1;
                  if (region.isInRegion(bx, by, bz)) {
                     Material m = region.getType(bx, by, bz);
                     if ((m == Material.DEEPSLATE || m == Material.TUFF) && (!region.isInRegion(bx, by + 1, bz) || !region.getType(bx, by + 1, bz).isAir() || !(random.nextFloat() < 0.7F))) {
                        region.setBlockData(bx, by, bz, ore.defaultState().data());
                     }
                  }
               }

            }
         }
      }
   }
}
