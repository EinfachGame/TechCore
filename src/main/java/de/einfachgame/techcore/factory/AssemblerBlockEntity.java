package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.registry.ModFactory;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Montagemaschine: baut aus mehreren Teilen ein fertiges Produkt (Maschinenteile, Steuerplatinen, Bauteile ...). */
public class AssemblerBlockEntity extends MultiRecipeMachineBlockEntity {

    public AssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModFactory.ASSEMBLER_ENTITY, pos, state);
    }

    @Override
    protected List<FactoryRecipes.Recipe> recipes() {
        return FactoryRecipes.ASSEMBLER;
    }
}
