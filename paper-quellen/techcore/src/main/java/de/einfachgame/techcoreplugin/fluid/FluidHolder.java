package de.einfachgame.techcoreplugin.fluid;

import org.bukkit.block.BlockFace;

public interface FluidHolder {
   int fill(FluidType var1, int var2, BlockFace var3, boolean var4);

   int drain(FluidType var1, int var2, boolean var3);

   Tank[] tanks();

   default boolean isStorage() {
      return false;
   }
}
