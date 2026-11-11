package de.einfachgame.techcore.rail;

import de.einfachgame.techcore.block.entity.DriveRailBlockEntity;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.registry.ModRails;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Antriebsschiene mit Strom: wie die Vanilla-Antriebsschiene, aber statt Redstone braucht sie TechCore-Strom
 * (Kabel daneben). Hat sie Strom, beschleunigt sie jede Lore; ohne Strom bremst sie. Nur wenn wirklich eine Lore
 * darüber fährt, wird Strom verbraucht.
 */
public class ElectricRailBlock extends PoweredRailBlock implements EntityBlock, EnergyConnectable {

    @SuppressWarnings({"unchecked", "rawtypes"})

    public ElectricRailBlock(Properties settings) {
        super(settings);
    }


    /** Redstone ändert hier nichts: "an" oder "aus" bestimmt allein der Strom (siehe Block-Speicher). */
    @Override
    protected void updateState(BlockState state, Level world, BlockPos pos, Block neighbor) {
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DriveRailBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide() || type != ModRails.DRIVE_RAIL_ENTITY) {
            return null;
        }
        return (w, p, s, be) -> DriveRailBlockEntity.tick(w, p, s, (DriveRailBlockEntity) be);
    }
}
