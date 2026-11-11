package de.einfachgame.techcore.control;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bewegungsmelder (Sensor): gibt Redstone, solange ein Spieler (oder mit Umschalter: jedes Lebewesen) im Umkreis
 * von 5 Blöcken ist. Rechtsklick schaltet zwischen "nur Spieler" und "alle Lebewesen". Für automatische Türen,
 * Licht und Sicherheitsanlagen.
 */
public class MotionSensorBlock extends Block {

    public static final BooleanProperty ALL = BooleanProperty.create("all");
    public static final int RANGE = 5;

    public MotionSensorBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.POWERED, false)
                .setValue(ALL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.POWERED, ALL);
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        world.scheduleTick(pos, this, 10);
    }

    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        AABB box = new AABB(pos).inflate(RANGE);
        boolean all = state.getValue(ALL);
        boolean found = !world.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && (all || e instanceof Player)).isEmpty();
        if (found != state.getValue(BlockStateProperties.POWERED)) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, found), 3);
        }
        world.scheduleTick(pos, this, 10);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!world.isClientSide()) {
            BlockState ns = state.cycle(ALL);
            world.setBlock(pos, ns, 3);
            player.sendOverlayMessage(Component.translatable(ns.getValue(ALL) ? "message.techcore.sensor.all"
                    : "message.techcore.sensor.players"));
        }
        return InteractionResult.SUCCESS;
    }
}
