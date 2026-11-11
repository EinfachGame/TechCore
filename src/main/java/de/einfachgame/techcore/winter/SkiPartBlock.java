package de.einfachgame.techcore.winter;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Nur für das Aussehen: Ski (0) und Snowboard (1) unter den Füßen des Spielers. Kommt nicht in der Welt vor. */
public class SkiPartBlock extends Block {

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);

    public SkiPartBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }
}
