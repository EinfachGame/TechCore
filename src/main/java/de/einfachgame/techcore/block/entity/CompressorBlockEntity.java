package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.CompressorRecipes;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

public class CompressorBlockEntity extends RecipeMachineBlockEntity {

    public CompressorBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.COMPRESSOR_ENTITY, pos, state, TechCoreConfig.COMPRESSOR_CAPACITY,
                TechCoreConfig.COMPRESSOR_PROCESS_TICKS, TechCoreConfig.COMPRESSOR_ENERGY_PER_TICK,
                CompressorRecipes::find);
    }

    @Override
    protected MenuType<RecipeMachineScreenHandler> getMenuType() {
        return ModExtras.COMPRESSOR_MENU;
    }
}
