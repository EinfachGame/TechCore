package de.einfachgame.techcore.winter;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.registry.ModWinter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Die Schneekanone. Alle 4 Ticks legt sie eine Schneeschicht auf eine zufällige Stelle in einem Kegel vor sich
 * (bis 16 Blöcke weit, höchstens 4 Schichten hoch). Verbrauch: 6 Energie je Tick beim Arbeiten und 10 mB Wasser je
 * Schicht. Wasser kommt über Rohre/Pumpen oder direkt aus einem Wasserblock neben der Kanone.
 */
public class SnowCannonBlockEntity extends BlockEntity implements EnergyConsumer, FluidHolder {

    public static final int RANGE = 16;
    public static final int MAX_LAYERS = 4;
    private static final int ENERGY_PER_TICK = 6;
    private static final int WATER_PER_LAYER = 10;

    private final EnergyBuffer energy = new EnergyBuffer(8_000);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final FluidTank water = new FluidTank(4_000, FluidType.WATER);
    private boolean enabled = true;
    private boolean working;
    private int made;

    public SnowCannonBlockEntity(BlockPos pos, BlockState state) {
        super(ModWinter.SNOW_CANNON_ENTITY, pos, state);
    }

    public void toggle(Player player) {
        enabled = !enabled;
        setChanged();
        player.sendOverlayMessage(Component.translatable("message.techcore.snow_cannon.state",
                Component.translatable(enabled ? "message.techcore.on" : "message.techcore.off"),
                water.amount(), energy.getAmount(), made).withStyle(ChatFormatting.AQUA));
    }

    public static void tick(Level world, BlockPos pos, BlockState state, SnowCannonBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        // Wasser direkt aus einem Wasserblock daneben
        if (be.water.free() >= 100 && world.getGameTime() % 10 == 0) {
            for (Direction d : Direction.values()) {
                if (world.getFluidState(pos.relative(d)).is(FluidTags.WATER)
                        && world.getFluidState(pos.relative(d)).isSource()) {
                    be.water.insert(FluidType.WATER, 100, false);
                    break;
                }
            }
        }
        boolean canWork = be.enabled && !world.hasNeighborSignal(pos) && be.energy.getAmount() >= ENERGY_PER_TICK
                && be.water.amount() >= WATER_PER_LAYER;
        int used = 0;
        if (canWork) {
            be.energy.extract(ENERGY_PER_TICK);
            used = ENERGY_PER_TICK;
            if (world.getGameTime() % 4 == 0) {
                be.shoot(server, pos, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
            }
        }
        be.usedMeter.record(used);
        if (canWork != be.working) {
            be.working = canWork;
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, canWork), Block.UPDATE_CLIENTS);
        }
    }

    private void shoot(ServerLevel world, BlockPos pos, Direction facing) {
        RandomSource r = world.getRandom();
        double angle = Math.toRadians(facing.toYRot()) + (r.nextDouble() - 0.5) * Math.toRadians(70);
        double dist = 3 + r.nextDouble() * (RANGE - 3);
        // Minecraft-Richtung: Blickwinkel -> (-sin, cos)
        int x = (int) Math.floor(pos.getX() + 0.5 - Math.sin(angle) * dist);
        int z = (int) Math.floor(pos.getZ() + 0.5 + Math.cos(angle) * dist);
        // Strahl aus Schneeflocken
        for (int i = 1; i <= 6; i++) {
            double t = i / 6.0;
            double px = pos.getX() + 0.5 + (x + 0.5 - pos.getX() - 0.5) * t;
            double pz = pos.getZ() + 0.5 + (z + 0.5 - pos.getZ() - 0.5) * t;
            double py = pos.getY() + 1.0 + Math.sin(Math.PI * t) * 3.0;
            world.sendParticles(ParticleTypes.SNOWFLAKE, px, py, pz, 3, 0.3, 0.3, 0.3, 0.02);
        }
        if (world.getGameTime() % 20 == 0) {
            world.playSound(null, pos, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.5f, 0.6f);
        }
        if (!world.isLoaded(new BlockPos(x, pos.getY(), z))) {
            return;
        }
        int top = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (BlockPos target : new BlockPos[]{new BlockPos(x, top - 1, z), new BlockPos(x, top, z)}) {
            BlockState s = world.getBlockState(target);
            if (s.is(Blocks.SNOW)) {
                int layers = s.getValue(SnowLayerBlock.LAYERS);
                if (layers < MAX_LAYERS) {
                    world.setBlockAndUpdate(target, s.setValue(SnowLayerBlock.LAYERS, layers + 1));
                    used();
                }
                return;
            }
        }
        BlockPos above = new BlockPos(x, top, z);
        if (world.getBlockState(above).isAir() && Blocks.SNOW.defaultBlockState().canSurvive(world, above)) {
            world.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
            used();
        }
    }

    private void used() {
        water.extract(FluidType.WATER, WATER_PER_LAYER, false);
        made++;
        setChanged();
    }

    // ---------- Flüssigkeit ----------

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int done = water.insert(type, amount, simulate);
        if (done > 0 && !simulate) {
            setChanged();
        }
        return done;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        return 0;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{water};
    }

    // ---------- Energie ----------

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return usedMeter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return enabled && energy.getAmount() < ENERGY_PER_TICK;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        water.write(view, "Wasser");
        view.putInt("An", enabled ? 1 : 0);
        view.putInt("Gemacht", made);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        water.read(view, "Wasser");
        enabled = view.getIntOr("An", 1) == 1;
        made = view.getIntOr("Gemacht", 0);
    }
}
