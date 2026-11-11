package de.einfachgame.techcore.train;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Nur für das Aussehen: Aufbauten der Loks und Wagen, die in der Lore gezeichnet werden.
 * 0 Dampflok, 1 Diesellok, 2 Elektrolok, 3 Rangierlok, 4 Personenwagen, 5 Kesselwagen.
 */
public class TrainPartBlock extends Block {

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);

    public TrainPartBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }
}
