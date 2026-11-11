package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.registry.ModFactory;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Mischer: mischt mehrere Zutaten (Stahlmischung, Bronze, Betonpulver, Schleim ...). */
public class MixerBlockEntity extends MultiRecipeMachineBlockEntity {

    public MixerBlockEntity(BlockPos pos, BlockState state) {
        super(ModFactory.MIXER_ENTITY, pos, state);
    }

    @Override
    protected List<FactoryRecipes.Recipe> recipes() {
        return FactoryRecipes.MIXER;
    }
}
