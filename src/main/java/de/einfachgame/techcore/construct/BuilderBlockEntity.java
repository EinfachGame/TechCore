package de.einfachgame.techcore.construct;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModConstruct;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Bauroboter: Blaupause und Material ins Inventar legen. Er baut das Bauwerk Block für Block direkt vor sich
 * (mittig, so wie es gespeichert wurde), von unten nach oben. Für jeden Block verbraucht er den passenden
 * Gegenstand. Belegte Stellen lässt er aus. 5 Strom je Block. Redstone hält ihn an.
 */
public class BuilderBlockEntity extends IndustrialMachineBlockEntity {

    private int cursor;
    private int fingerprint;
    private int placed;
    private int skipped;
    private String missing = "";

    public BuilderBlockEntity(BlockPos pos, BlockState state) {
        super(ModConstruct.BUILDER_ENTITY, pos, state, 2000, 4);
    }

    private ItemStack blueprintStack() {
        for (ItemStack s : items) {
            if (s.getItem() instanceof BlueprintItem && BlueprintItem.hasBlueprint(s)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Ecke (kleinste Koordinaten) des Bauwerks in der Welt. */
    static BlockPos origin(BlockPos pos, Direction facing, Blueprint bp) {
        int sx = bp.size.getX();
        int sz = bp.size.getZ();
        return switch (facing) {
            case NORTH -> new BlockPos(pos.getX() - sx / 2, pos.getY(), pos.getZ() - sz);
            case SOUTH -> new BlockPos(pos.getX() - sx / 2, pos.getY(), pos.getZ() + 1);
            case WEST -> new BlockPos(pos.getX() - sx, pos.getY(), pos.getZ() - sz / 2);
            default -> new BlockPos(pos.getX() + 1, pos.getY(), pos.getZ() - sz / 2);
        };
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        ItemStack bpStack = blueprintStack();
        Blueprint bp = bpStack.isEmpty() ? null : Blueprint.read(bpStack);
        if (bp == null) {
            missing = "";
            return MachineStatus.NO_RECIPE;
        }
        int fp = bp.fingerprint();
        if (fp != fingerprint) {
            fingerprint = fp;
            cursor = 0;
            placed = 0;
            skipped = 0;
        }
        BlockPos origin = origin(pos, state.getValue(BlockStateProperties.HORIZONTAL_FACING), bp);
        int total = bp.cells.length;
        // Luft und schon fertige Stellen überspringen (bis zu 64 Zellen pro Schritt)
        for (int guard = 0; guard < 64 && cursor < total; guard++) {
            int c = bp.cells[cursor];
            int x = cursor % bp.size.getX();
            int z = (cursor / bp.size.getX()) % bp.size.getZ();
            int y = cursor / (bp.size.getX() * bp.size.getZ());
            BlockPos target = origin.offset(x, y, z);
            if (c < 0) {
                cursor++;
                continue;
            }
            BlockState want = bp.palette.get(c);
            BlockState have = world.getBlockState(target);
            if (have.equals(want)) {
                cursor++;
                continue;
            }
            if (!(have.isAir() || have.canBeReplaced()) || target.equals(pos) || !world.hasChunkAt(target)) {
                skipped++;
                cursor++;
                continue;
            }
            boolean free = Blueprint.isFreeHalf(want);
            Item need = Blueprint.itemFor(want);
            int slot = free ? -1 : findItem(need);
            if (!free && slot < 0) {
                missing = new ItemStack(need).getHoverName().getString();
                return MachineStatus.NO_INPUT;
            }
            if (!useEnergy(5)) {
                return MachineStatus.NO_POWER;
            }
            if (slot >= 0) {
                items.get(slot).shrink(1);
            }
            world.setBlock(target, want, Block.UPDATE_ALL);
            missing = "";
            placed++;
            cursor++;
            setChanged();
            return MachineStatus.WORKING;
        }
        if (cursor >= total) {
            missing = "";
            return MachineStatus.NO_TARGET; // fertig
        }
        return MachineStatus.WORKING;
    }

    private int findItem(Item item) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = items.get(i);
            if (s.is(item) && !(s.getItem() instanceof BlueprintItem)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        ItemStack bpStack = blueprintStack();
        Blueprint bp = bpStack.isEmpty() ? null : Blueprint.read(bpStack);
        if (bp != null) {
            lines.add(Component.translatable("scanner.techcore.builder", placed, bp.blockCount(), skipped,
                    Math.min(100, cursor * 100 / Math.max(1, bp.cells.length))));
        }
        if (!missing.isEmpty()) {
            lines.add(Component.translatable("scanner.techcore.builder_missing", missing));
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Zeiger", cursor);
        view.putInt("Kennung", fingerprint);
        view.putInt("Gesetzt", placed);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        cursor = view.getIntOr("Zeiger", 0);
        fingerprint = view.getIntOr("Kennung", 0);
        placed = view.getIntOr("Gesetzt", 0);
    }
}
