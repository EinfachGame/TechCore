package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.industry.IndustrialMachineBlock;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block für die Fabrik-Maschinen (Mischer, Montagemaschine, Verpackungsmaschine, Einsetzer). Wie alle
 * Industriemaschinen: Rechtsklick = Inventar, Schleichen + Rechtsklick = Zustand, mit Upgrade = einbauen.
 * Strom kommt über Kabel.
 */
public class FactoryMachineBlock extends IndustrialMachineBlock implements EnergyConnectable {

    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    private final Supplier<BlockEntityType<? extends IndustrialMachineBlockEntity>> type;

    public FactoryMachineBlock(Properties settings, BiFunction<BlockPos, BlockState, BlockEntity> factory,
                               Supplier<BlockEntityType<? extends IndustrialMachineBlockEntity>> type) {
        super(settings);
        this.factory = factory;
        this.type = type;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> given) {
        if (world.isClientSide() || given != type.get()) {
            return null;
        }
        return (w, p, s, be) -> IndustrialMachineBlockEntity.tick(w, p, s, (IndustrialMachineBlockEntity) be);
    }
}
