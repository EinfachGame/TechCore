package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.FurnaceRecipes;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

public class ElectricFurnaceBlockEntity extends RecipeMachineBlockEntity {

    public ElectricFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.ELECTRIC_FURNACE_ENTITY, pos, state, TechCoreConfig.FURNACE_CAPACITY,
                TechCoreConfig.FURNACE_PROCESS_TICKS, TechCoreConfig.FURNACE_ENERGY_PER_TICK,
                FurnaceRecipes::find);
    }

    @Override
    protected MenuType<RecipeMachineScreenHandler> getMenuType() {
        return ModExtras.FURNACE_MENU;
    }
}
