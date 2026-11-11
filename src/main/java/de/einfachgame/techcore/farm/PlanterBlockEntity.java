package de.einfachgame.techcore.farm;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModIndustry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pflanzmaschine: setzt Samen, Setzlinge, Kartoffeln usw. aus ihrem Inventar auf freie passende Flächen im Umkreis
 * (Radius 4, auf ihrer Höhe). Hat sie eine Hacke im Inventar, macht sie Erde und Gras daneben zu Ackerboden
 * (die Hacke nutzt sich dabei ab). 8 Strom je Pflanze.
 */
public class PlanterBlockEntity extends IndustrialMachineBlockEntity {

    private final AreaCursor cursor = new AreaCursor();
    private boolean foundThisRound;
    private int planted;

    public PlanterBlockEntity(BlockPos pos, BlockState state) {
        super(ModIndustry.PLANTER_ENTITY, pos, state, 2000, 2);
    }

    @Override
    protected boolean usesRange() {
        return true;
    }

    static boolean isPlantable(ItemStack s) {
        return s.getItem() instanceof BlockItem bi && (bi.getBlock() instanceof VegetationBlock
                || bi.getBlock() == Blocks.SUGAR_CANE || bi.getBlock() == Blocks.CACTUS
                || bi.getBlock() == Blocks.BAMBOO_SAPLING || bi.getBlock() == Blocks.COCOA);
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        boolean anySeed = false;
        for (ItemStack s : items) {
            if (isPlantable(s)) {
                anySeed = true;
                break;
            }
        }
        if (!anySeed) {
            return MachineStatus.NO_INPUT;
        }
        int radius = upgrades.range(4);
        for (int i = 0; i < 6; i++) {
            BlockPos p = cursor.next(pos, radius, 0, 0);
            if (cursor.takeWrapped()) {
                boolean found = foundThisRound;
                foundThisRound = false;
                if (!found) {
                    return MachineStatus.NO_TARGET;
                }
            }
            if (p.equals(pos) || !world.hasChunkAt(p) || !world.getBlockState(p).isAir()) {
                continue;
            }
            // Ackerboden vorbereiten (mit Hacke)
            BlockState ground = world.getBlockState(p.below());
            if ((ground.is(Blocks.DIRT) || ground.is(Blocks.GRASS_BLOCK)) && tillWithHoe(world, p.below())) {
                foundThisRound = true;
                return MachineStatus.WORKING;
            }
            for (int slot = 0; slot < SLOTS; slot++) {
                ItemStack s = items.get(slot);
                if (!isPlantable(s)) {
                    continue;
                }
                Block block = ((BlockItem) s.getItem()).getBlock();
                BlockState plant = block.defaultBlockState();
                if (!plant.canSurvive(world, p)) {
                    continue;
                }
                if (!useEnergy(8)) {
                    return MachineStatus.NO_POWER;
                }
                world.setBlock(p, plant, Block.UPDATE_ALL);
                s.shrink(1);
                setChanged();
                planted++;
                foundThisRound = true;
                return MachineStatus.WORKING;
            }
        }
        return status == MachineStatus.NO_TARGET ? MachineStatus.NO_TARGET : MachineStatus.WORKING;
    }

    private boolean tillWithHoe(ServerLevel world, BlockPos ground) {
        if (!world.getBlockState(ground.above()).isAir()) {
            return false;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack s = items.get(slot);
            if (s.is(net.minecraft.tags.ItemTags.HOES)) {
                if (!useEnergy(8)) {
                    return false;
                }
                world.setBlock(ground, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
                s.hurtAndBreak(1, world, null, item -> { });
                setChanged();
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(Component.translatable("scanner.techcore.planted", upgrades.range(4) * 2 + 1, planted));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isPlantable(stack) || stack.is(net.minecraft.tags.ItemTags.HOES);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return false;
    }
}
