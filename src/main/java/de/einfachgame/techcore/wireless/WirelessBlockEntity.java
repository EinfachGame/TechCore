package de.einfachgame.techcore.wireless;

import de.einfachgame.techcore.industry.Diagnosable;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModIndustry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Gemeinsamer Block-Speicher für Funksender und Funkempfänger: der Kanal (0-63). */
public class WirelessBlockEntity extends BlockEntity implements Diagnosable {

    private int channel;
    private final boolean sender;

    public WirelessBlockEntity(BlockPos pos, BlockState state) {
        super(ModIndustry.WIRELESS_ENTITY, pos, state);
        this.sender = state.getBlock() instanceof WirelessSenderBlock;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, WirelessBlockEntity be) {
        if ((world.getGameTime() + pos.asLong()) % 4 != 0) {
            return;
        }
        if (state.getBlock() instanceof WirelessSenderBlock) {
            boolean on = world.hasNeighborSignal(pos);
            WirelessNetwork.updateSender(world, pos, be.channel, on);
            if (state.getValue(BlockStateProperties.POWERED) != on) {
                world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, on), 2);
            }
        } else {
            boolean on = WirelessNetwork.isOn(world, pos, be.channel);
            if (state.getValue(BlockStateProperties.POWERED) != on) {
                world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, on), 3);
            }
        }
    }

    public int channel() {
        return channel;
    }

    public void setChannel(int c) {
        channel = Math.floorMod(c, WirelessNetwork.CHANNELS);
        setChanged();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide() && sender) {
            WirelessNetwork.removeSender(level, worldPosition);
        }
    }

    @Override
    public MachineStatus machineStatus() {
        return getBlockState().getValue(BlockStateProperties.POWERED) ? MachineStatus.WORKING : MachineStatus.IDLE;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        lines.add(Component.translatable("scanner.techcore.channel", channel));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Kanal", channel);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        channel = Math.floorMod(view.getIntOr("Kanal", 0), WirelessNetwork.CHANNELS);
    }
}
