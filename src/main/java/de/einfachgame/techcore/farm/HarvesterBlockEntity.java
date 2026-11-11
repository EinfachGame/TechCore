package de.einfachgame.techcore.farm;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModIndustry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Erntemaschine: erntet reife Pflanzen im Umkreis (Radius 4, mit Reichweiten-Upgrade mehr) auf ihrer Höhe und eine
 * Ebene darüber/darunter. Getreide, Karotten, Kartoffeln, Rote Bete, Netherwarze und Kakao werden sofort neu
 * gepflanzt (ein Samen aus der Ernte wird dafür benutzt). Kürbisse, Melonen, Zuckerrohr, Kaktus und Bambus werden
 * abgeerntet, ohne die Pflanze zu zerstören. Die Ernte landet im Inventar. 15 Strom je Ernte.
 */
public class HarvesterBlockEntity extends IndustrialMachineBlockEntity {

    private final AreaCursor cursor = new AreaCursor();
    private boolean foundThisRound;
    private int harvested;

    public HarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(ModIndustry.HARVESTER_ENTITY, pos, state, 2000, 2);
    }

    @Override
    protected boolean usesRange() {
        return true;
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        if (!hasFreeSlot(0, SLOTS - 1)) {
            return MachineStatus.OUTPUT_FULL;
        }
        int radius = upgrades.range(4);
        // je Schritt bis zu 6 Felder prüfen, höchstens 1 Ernte
        for (int i = 0; i < 6; i++) {
            BlockPos p = cursor.next(pos, radius, 2, -1);
            if (cursor.takeWrapped()) {
                boolean found = foundThisRound;
                foundThisRound = false;
                if (!found) {
                    return MachineStatus.NO_TARGET;
                }
            }
            if (!world.hasChunkAt(p)) {
                continue;
            }
            BlockState s = world.getBlockState(p);
            if (!isHarvestable(world, p, s)) {
                continue;
            }
            if (!useEnergy(15)) {
                return MachineStatus.NO_POWER;
            }
            harvest(world, p, s);
            foundThisRound = true;
            harvested++;
            return MachineStatus.WORKING;
        }
        return status == MachineStatus.NO_TARGET ? MachineStatus.NO_TARGET : MachineStatus.WORKING;
    }

    static boolean isHarvestable(ServerLevel world, BlockPos p, BlockState s) {
        Block b = s.getBlock();
        if (b instanceof CropBlock crop) {
            return crop.isMaxAge(s);
        }
        if (b instanceof NetherWartBlock) {
            return s.getValue(NetherWartBlock.AGE) >= 3;
        }
        if (b instanceof CocoaBlock) {
            return s.getValue(CocoaBlock.AGE) >= 2;
        }
        if (b instanceof SweetBerryBushBlock) {
            return s.getValue(SweetBerryBushBlock.AGE) >= 2;
        }
        if (b == Blocks.PUMPKIN || b == Blocks.MELON) {
            return true;
        }
        if (b == Blocks.SUGAR_CANE || b == Blocks.CACTUS || b == Blocks.BAMBOO) {
            // nur die oberen Teile, der unterste bleibt stehen
            return world.getBlockState(p.below()).is(b);
        }
        return false;
    }

    private void harvest(ServerLevel world, BlockPos p, BlockState s) {
        Block b = s.getBlock();
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(s, world, p, null));
        BlockState replant = null;
        if (b instanceof CropBlock crop) {
            if (takeOne(drops, b.asItem())) {
                replant = crop.getStateForAge(0);
            }
        } else if (b instanceof NetherWartBlock) {
            if (takeOne(drops, b.asItem())) {
                replant = s.setValue(NetherWartBlock.AGE, 0);
            }
        } else if (b instanceof CocoaBlock) {
            if (takeOne(drops, b.asItem())) {
                replant = s.setValue(CocoaBlock.AGE, 0);
            }
        } else if (b instanceof SweetBerryBushBlock) {
            replant = s.setValue(SweetBerryBushBlock.AGE, 1);
        }
        if (replant != null) {
            world.setBlock(p, replant, Block.UPDATE_ALL);
        } else {
            world.destroyBlock(p, false);
        }
        storeOrDrop(world, worldPosition, drops);
    }

    /** Nimmt ein Stück dieses Gegenstands aus der Ernte (als Saatgut). */
    private static boolean takeOne(List<ItemStack> drops, Item item) {
        for (ItemStack d : drops) {
            if (d.is(item) && !d.isEmpty()) {
                d.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(Component.translatable("scanner.techcore.area", upgrades.range(4) * 2 + 1, harvested));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction dir) {
        return false; // Ausgabe-Maschine: Rohre/Trichter nehmen nur heraus
    }

    /** Automatisierungs-Upgrade: die Ernte wird selbst in Kisten daneben gelegt. */
    @Override
    protected int[] outputSlots() {
        return java.util.stream.IntStream.range(0, SLOTS).toArray();
    }
}
