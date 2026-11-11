package de.einfachgame.techcore.reactor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Einfache Reaktorteile. CASING/REINFORCED bilden die Hülle (Verstärkung hält Explosionen besser aus und verteilt
 * Wärme besser), CORE/ROD/TUBE/EXCHANGER gehören ins Innere, EMERGENCY ist der Not-Aus in der Hülle (Rechtsklick
 * oder Redstone), DEBRIS ist Reaktorschutt nach einem Störfall (heiß, muss entfernt werden).
 */
public class ReactorPartBlock extends Block {

    public enum Role { CASING, REINFORCED, CORE, ROD, TUBE, EXCHANGER, EMERGENCY, DEBRIS }

    public final Role role;

    public ReactorPartBlock(Role role, Properties settings) {
        super(settings);
        this.role = role;
    }

    public boolean isShell() {
        return role == Role.CASING || role == Role.REINFORCED || role == Role.EMERGENCY;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (role == Role.EMERGENCY) {
            if (world instanceof ServerLevel server) {
                ReactorControllerBlockEntity.scramNear(server, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        if (role == Role.EMERGENCY && world instanceof ServerLevel server && world.hasNeighborSignal(pos)) {
            ReactorControllerBlockEntity.scramNear(server, pos, null);
        }
    }

    /** Reaktorschutt ist heiß. */
    @Override
    public void stepOn(Level world, BlockPos pos, BlockState state, Entity entity) {
        if (role == Role.DEBRIS && world instanceof ServerLevel server && !entity.isSteppingCarefully()) {
            entity.hurtServer(server, world.damageSources().hotFloor(), 2.0f);
        }
        super.stepOn(world, pos, state, entity);
    }
}
