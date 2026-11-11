package de.einfachgame.techcore.ropeway;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Seilbahn-Bauwerkzeug.
 * <ul>
 *   <li>Rechtsklick auf eine Station: Strecke beginnen (diese Station wird Antriebsstation).</li>
 *   <li>Dann der Reihe nach Stützenköpfe und Mittelstationen anklicken.</li>
 *   <li>Schleichen + Rechtsklick auf die letzte Station: Strecke fertig.</li>
 *   <li>Schleichen + Rechtsklick auf eine Station ohne angefangene Strecke: Auskunft.</li>
 *   <li>Schleichen + Rechtsklick in die Luft: angefangene Strecke verwerfen.</li>
 * </ul>
 * Jeder Abschnitt darf höchstens 96 Blöcke lang und höchstens 50 Grad steil sein.
 */
public class RopewayToolItem extends Item {

    private static final double MAX_SLOPE = 1.2;

    public RopewayToolItem(Properties settings) {
        super(settings);
    }

    private record Point(BlockPos pos, boolean station) {
    }

    private static List<Point> plan(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        List<Point> out = new ArrayList<>();
        String s = tag.getStringOr("Plan", "");
        if (s.isEmpty()) {
            return out;
        }
        for (String part : s.split(";")) {
            String[] c = part.split(":");
            if (c.length == 2) {
                try {
                    out.add(new Point(BlockPos.of(Long.parseLong(c[0])), "1".equals(c[1])));
                } catch (NumberFormatException ignored) {
                    // kaputter Eintrag: überspringen
                }
            }
        }
        return out;
    }

    private static void store(ItemStack stack, List<Point> plan) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        StringBuilder b = new StringBuilder();
        for (Point p : plan) {
            if (!b.isEmpty()) {
                b.append(';');
            }
            b.append(p.pos().asLong()).append(':').append(p.station() ? '1' : '0');
        }
        if (plan.isEmpty()) {
            tag.remove("Plan");
        } else {
            tag.putString("Plan", b.toString());
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static void say(Player player, Component text, ChatFormatting color) {
        player.sendOverlayMessage(text.copy().withStyle(color));
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!world.isClientSide()) {
                store(player.getItemInHand(hand), new ArrayList<>());
                say(player, Component.translatable("message.techcore.ropeway.tool.cancel"), ChatFormatting.YELLOW);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        BlockPos pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);
        boolean isStation = state.getBlock() instanceof RopewayStationBlock;
        boolean isPylon = state.getBlock() instanceof RopewayPylonBlock;
        if (!isStation && !isPylon) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        List<Point> plan = plan(stack);
        boolean sneak = player.isShiftKeyDown();

        if (plan.isEmpty()) {
            if (!isStation) {
                say(player, Component.translatable("message.techcore.ropeway.tool.start_at_station"), ChatFormatting.RED);
            } else if (sneak) {
                if (world.getBlockEntity(pos) instanceof RopewayStationBlockEntity st) {
                    say(player, st.describe(), ChatFormatting.AQUA);
                }
            } else {
                plan.add(new Point(pos, true));
                store(stack, plan);
                say(player, Component.translatable("message.techcore.ropeway.tool.started"), ChatFormatting.AQUA);
            }
            return InteractionResult.SUCCESS;
        }

        Point last = plan.get(plan.size() - 1);
        boolean finishOnly = sneak && isStation && last.pos().equals(pos) && plan.size() >= 2;
        if (!finishOnly) {
            for (Point p : plan) {
                if (p.pos().equals(pos)) {
                    say(player, Component.translatable("message.techcore.ropeway.tool.twice"), ChatFormatting.RED);
                    return InteractionResult.SUCCESS;
                }
            }
            if (plan.size() >= RopewayStationBlockEntity.MAX_POINTS) {
                say(player, Component.translatable("message.techcore.ropeway.tool.too_many",
                        RopewayStationBlockEntity.MAX_POINTS), ChatFormatting.RED);
                return InteractionResult.SUCCESS;
            }
            Vec3 a = RopewayStationBlockEntity.ropePoint(last.pos(), last.station());
            Vec3 b = RopewayStationBlockEntity.ropePoint(pos, isStation);
            double horizontal = Math.sqrt((b.x - a.x) * (b.x - a.x) + (b.z - a.z) * (b.z - a.z));
            double length = a.distanceTo(b);
            if (length > RopewayStationBlockEntity.MAX_SPAN) {
                say(player, Component.translatable("message.techcore.ropeway.tool.too_long", (int) Math.round(length),
                        RopewayStationBlockEntity.MAX_SPAN), ChatFormatting.RED);
                return InteractionResult.SUCCESS;
            }
            if (horizontal < 2 || Math.abs(b.y - a.y) / horizontal > MAX_SLOPE) {
                say(player, Component.translatable("message.techcore.ropeway.tool.too_steep"), ChatFormatting.RED);
                return InteractionResult.SUCCESS;
            }
            plan.add(new Point(pos, isStation));
            store(stack, plan);
            if (!(sneak && isStation)) {
                say(player, Component.translatable("message.techcore.ropeway.tool.added", plan.size(),
                        Component.translatable(isStation ? "message.techcore.ropeway.tool.station"
                                : "message.techcore.ropeway.tool.pylon"),
                        (int) Math.round(length), (int) Math.round(b.y - a.y)), ChatFormatting.AQUA);
                return InteractionResult.SUCCESS;
            }
        }
        finish(world, player, stack, plan);
        return InteractionResult.SUCCESS;
    }

    private static void finish(Level world, Player player, ItemStack stack, List<Point> plan) {
        Point first = plan.get(0);
        if (!(world.getBlockEntity(first.pos()) instanceof RopewayStationBlockEntity drive)) {
            store(stack, new ArrayList<>());
            say(player, Component.translatable("message.techcore.ropeway.tool.lost_start"), ChatFormatting.RED);
            return;
        }
        List<BlockPos> points = new ArrayList<>();
        List<Boolean> flags = new ArrayList<>();
        for (Point p : plan) {
            points.add(p.pos());
            flags.add(p.station());
        }
        // Andere Stationen gehören jetzt zu dieser Bahn; eine eigene Strecke dort wird aufgelöst.
        for (int i = 1; i < plan.size(); i++) {
            Point p = plan.get(i);
            if (p.station() && world.getBlockEntity(p.pos()) instanceof RopewayStationBlockEntity st) {
                if (st.isDrive()) {
                    st.clearRoute();
                }
                st.setDrive(first.pos());
            }
        }
        drive.setRoute(points, flags);
        // Stützenköpfe quer zur Strecke drehen
        for (int i = 1; i < plan.size() - 1; i++) {
            Point p = plan.get(i);
            BlockState state = world.getBlockState(p.pos());
            if (state.getBlock() instanceof RopewayPylonBlock) {
                BlockPos before = plan.get(i - 1).pos();
                BlockPos after = plan.get(i + 1).pos();
                int dx = Math.abs(after.getX() - before.getX());
                int dz = Math.abs(after.getZ() - before.getZ());
                Direction.Axis axis = dx > dz ? Direction.Axis.X : Direction.Axis.Z;
                world.setBlockAndUpdate(p.pos(), state.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis));
            }
        }
        store(stack, new ArrayList<>());
        say(player, drive.describe(), ChatFormatting.GREEN);
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("message.techcore.ropeway.tool.done").withStyle(ChatFormatting.GREEN));
        }
    }
}
