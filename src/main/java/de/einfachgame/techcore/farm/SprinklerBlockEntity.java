package de.einfachgame.techcore.farm;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModIndustry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Sprinkler: bewässert jede Sekunde den Ackerboden im Umkreis (Radius 4, eine Ebene tiefer) und lässt Pflanzen dort
 * schneller wachsen (zusätzliche Wachstumsschritte). Wasser kommt über Rohre oder direkt aus einer Wasserquelle
 * daneben. Verbrauch: 20 mB je Sekunde. Kein Strom nötig.
 */
public class SprinklerBlockEntity extends IndustrialMachineBlockEntity implements FluidHolder {

    private static final int BASE_TANK = 2000;
    private final FluidTank water = new FluidTank(BASE_TANK, FluidType.WATER);

    public SprinklerBlockEntity(BlockPos pos, BlockState state) {
        super(ModIndustry.SPRINKLER_ENTITY, pos, state, 0, 20);
    }

    @Override
    protected boolean usesRange() {
        return true;
    }

    @Override
    protected void everyTick(ServerLevel world, BlockPos pos, BlockState state) {
        if (water.free() >= 50 && world.getGameTime() % 10 == 0) {
            for (Direction d : Direction.values()) {
                FluidState f = world.getFluidState(pos.relative(d));
                if (f.isSource() && f.is(FluidTags.WATER)) {
                    water.insert(FluidType.WATER, 50, false);
                    setChanged();
                    break;
                }
            }
        }
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        int need = upgrades.cost(20);
        if (water.amount() < need) {
            return MachineStatus.NO_WATER;
        }
        water.extract(FluidType.WATER, need, false);
        setChanged();
        int r = upgrades.range(4);
        // Ackerboden nass machen
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -2; dy <= 0; dy++) {
                    BlockPos p = pos.offset(dx, dy, dz);
                    BlockState s = world.getBlockState(p);
                    if (s.is(Blocks.FARMLAND) && s.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                        world.setBlock(p, s.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), 2);
                    }
                }
            }
        }
        // Wachstum: einige zusätzliche Wachstumsschritte im Feld (mehr mit Tempo-Upgrade, da öfter)
        int side = r * 2 + 1;
        int tries = Math.max(4, side * side / 6);
        for (int i = 0; i < tries; i++) {
            BlockPos p = pos.offset(world.getRandom().nextInt(side) - r, world.getRandom().nextInt(2) - 1, world.getRandom().nextInt(side) - r);
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof VegetationBlock && s.isRandomlyTicking()) {
                s.randomTick(world, p, world.getRandom());
            }
        }
        world.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 1.5, 0.2, 1.5, 0.1);
        return MachineStatus.WORKING;
    }

    @Override
    public void onUpgradesChanged() {
        super.onUpgradesChanged();
        water.setCapacity(upgrades.capacity(BASE_TANK));
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int n = water.insert(type, amount, simulate);
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        return 0;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{water};
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(water.describe());
        lines.add(Component.translatable("scanner.techcore.sprinkler", upgrades.range(4) * 2 + 1));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        water.write(view, "Wasser");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        water.setCapacity(upgrades.capacity(BASE_TANK));
        water.read(view, "Wasser");
    }
}
