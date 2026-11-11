package de.einfachgame.techcore.ropeway;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Nur für das Aussehen der Seilbahn-Kabinen: Die Teile sind Block-Modelle, die beim Zeichnen benutzt werden.
 * Kommt nicht in der Welt vor und hat keinen Gegenstand. Teile siehe Konstanten, COLOR = Lackfarbe 0-7.
 */
public class CabinPartBlock extends Block {

    public static final int GONDOLA_4 = 0;
    public static final int GONDOLA_8 = 1;
    public static final int PANORAMA = 2;
    public static final int CHAIR_2 = 3;
    public static final int CHAIR_4 = 4;
    public static final int CHAIR_6 = 5;
    public static final int HOOD = 6;
    public static final int T_BAR = 7;
    public static final int CARGO = 8;
    public static final int CARGO_FULL = 9;
    public static final int DOOR = 10;
    public static final int GRIP = 11;
    public static final int POLE = 12;

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 12);
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 7);

    public CabinPartBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(PART, 0).setValue(COLOR, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, COLOR);
    }
}
