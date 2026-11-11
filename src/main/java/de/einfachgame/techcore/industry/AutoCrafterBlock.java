package de.einfachgame.techcore.industry;

import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.registry.ModIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Auto-Werkbank: links die Rezept-Vorlage, Mitte Zutaten, rechts Ergebnisse. Redstone hält sie an. */
public class AutoCrafterBlock extends IndustrialMachineBlock implements EnergyConnectable {


    public AutoCrafterBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutoCrafterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModIndustry.AUTO_CRAFTER_ENTITY, IndustrialMachineBlockEntity::tick);
    }
}
