package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Einsetzer: benutzt Gegenstände aus seinem Inventar auf dem Block vor sich. Blöcke und Samen werden gesetzt
 * (wenn dort Platz ist und sie halten), Knochenmehl lässt Pflanzen wachsen. Braucht 20 Strom pro Aktion.
 * Zusammen mit Förderband/Arm entstehen so Pflanz- und Bau-Automaten.
 */
public class DeployerBlockEntity extends IndustrialMachineBlockEntity {

    public DeployerBlockEntity(BlockPos pos, BlockState state) {
        super(ModFactory.DEPLOYER_ENTITY, pos, state, 2000, 10);
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos target = pos.relative(front);
        BlockState there = world.getBlockState(target);
        boolean any = false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) {
                continue;
            }
            any = true;
            if (s.is(Items.BONE_MEAL)) {
                if (!hasEnergy(20)) {
                    return MachineStatus.NO_POWER;
                }
                if (BoneMealItem.growCrop(s, world, target)) {
                    useEnergy(20);
                    world.levelEvent(1505, target, 15); // Knochenmehl-Teilchen
                    setChanged();
                    return MachineStatus.WORKING;
                }
                continue;
            }
            if (s.getItem() instanceof BlockItem bi && there.canBeReplaced()) {
                BlockState place = bi.getBlock().defaultBlockState();
                if (!place.canSurvive(world, target)) {
                    continue;
                }
                if (!useEnergy(20)) {
                    return MachineStatus.NO_POWER;
                }
                world.setBlock(target, place, 3);
                world.playSound(null, target, place.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1f, 1f);
                s.shrink(1);
                setChanged();
                return MachineStatus.WORKING;
            }
        }
        return any ? MachineStatus.BLOCKED : MachineStatus.NO_INPUT;
    }
}
