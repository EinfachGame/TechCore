package de.einfachgame.techcore.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Nur für das Aussehen des Elektroautos: Die Teile (Vorderwagen, Heck, Rad) sind Block-Modelle, die das Auto beim
 * Zeichnen benutzt. Dieser Block kommt nicht in der Welt vor und hat keinen Gegenstand.
 * Teil 0 = Vorderwagen, 1 = Heck, 2 = Rad.
 */
public class CarPartBlock extends Block {

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);

    public CarPartBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(PART, 0));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }
}
