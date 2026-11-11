package de.einfachgame.techcore.industry;

import de.einfachgame.techcore.energy.EnergyConductor;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.mechanical.MechanicalNetwork;
import de.einfachgame.techcore.mechanical.MechanicalPart;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Fabrik-Scanner.
 * Rechtsklick auf einen Block: Zustand der Maschine, ihr Stromnetz (Erzeuger, Verbraucher, Engpässe), ihr
 * Antriebsnetz (Drehzahl, Last), Flüssigkeiten und Inventar. Die Maschinen des Stromnetzes leuchten kurz auf
 * (grün = Erzeuger, weiß = Verbraucher, rot = hat zu wenig Strom).
 * Rechtsklick in die Luft: Fehlerliste aller Maschinen im Umkreis von 32 Blöcken.
 */
public class ScannerItem extends Item {

    public ScannerItem(Properties settings) {
        super(settings);
    }

    private static MutableComponent head(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.AQUA);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (world instanceof ServerLevel server) {
            scanBlock(server, context.getClickedPos(), player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (world instanceof ServerLevel server) {
            scanArea(server, user);
        }
        return InteractionResult.SUCCESS;
    }

    private static void scanBlock(ServerLevel world, BlockPos pos, Player player) {
        BlockState state = world.getBlockState(pos);
        BlockEntity be = world.getBlockEntity(pos);
        List<Component> out = new ArrayList<>();
        out.add(Component.literal("=== ").append(state.getBlock().getName()).append(" ===").withStyle(ChatFormatting.GOLD));

        if (be instanceof Diagnosable d) {
            out.add(head("scanner.techcore.status").append(d.machineStatus().text()));
            d.appendDiagnosis(out);
        } else if (be instanceof EnergyConsumer c) {
            out.add(head("scanner.techcore.status").append(
                    (c.isStarved() ? MachineStatus.NO_POWER : MachineStatus.WORKING).text()));
        }
        if (!(be instanceof Diagnosable) && be instanceof FluidHolder h) {
            for (FluidTank t : h.fluidTanks()) {
                out.add(t.describe());
            }
        }
        if (be instanceof Container inv && !(be instanceof Diagnosable)) {
            int used = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (!inv.getItem(i).isEmpty()) {
                    used++;
                }
            }
            out.add(Component.translatable("scanner.techcore.inventory", used, inv.getContainerSize()));
        }
        // Stromnetz
        if (state.getBlock() instanceof EnergyConductor || state.getBlock() instanceof EnergyConnectable) {
            EnergyNetwork.Scan scan = EnergyNetwork.scan(world, pos);
            int prod = 0;
            int used = 0;
            long stored = 0;
            List<BlockPos> starved = new ArrayList<>();
            for (EnergyProducer p : scan.producers()) {
                prod += p.getProducedPerSecond();
                stored += p.getEnergyBuffer().getAmount();
                if (p instanceof BlockEntity pb) {
                    mark(world, pb.getBlockPos(), 0);
                }
            }
            for (EnergyConsumer c : scan.consumers()) {
                used += c.getUsedPerSecond();
                if (c instanceof BlockEntity cb) {
                    if (c.isStarved()) {
                        starved.add(cb.getBlockPos());
                        mark(world, cb.getBlockPos(), 2);
                    } else {
                        mark(world, cb.getBlockPos(), 1);
                    }
                }
            }
            out.add(head("scanner.techcore.power_net"));
            out.add(Component.translatable("scanner.techcore.power_line", scan.producers().size(), scan.consumers().size(),
                    prod, used, stored));
            if (prod > 0 || used > 0) {
                int eff = prod <= 0 ? 0 : Math.min(999, Math.round(used * 100f / prod));
                out.add(Component.translatable("scanner.techcore.power_load", eff));
            }
            if (scan.cableLimit() != Integer.MAX_VALUE) {
                out.add(Component.translatable("scanner.techcore.cable_limit", scan.cableLimit() * 20));
                if (used >= scan.cableLimit() * 20 * 0.9) {
                    out.add(Component.translatable("scanner.techcore.bottleneck_cable").withStyle(ChatFormatting.RED));
                }
            }
            if (!starved.isEmpty()) {
                out.add(Component.translatable("scanner.techcore.starved", starved.size()).withStyle(ChatFormatting.RED));
                for (int i = 0; i < Math.min(3, starved.size()); i++) {
                    BlockPos s = starved.get(i);
                    out.add(Component.literal("  - ").append(world.getBlockState(s).getBlock().getName())
                            .append(" @ " + s.getX() + " " + s.getY() + " " + s.getZ()).withStyle(ChatFormatting.RED));
                }
                if (prod < used + 1) {
                    out.add(Component.translatable("scanner.techcore.bottleneck_power").withStyle(ChatFormatting.RED));
                }
            }
        }
        // Antriebsnetz
        if (state.getBlock() instanceof MechanicalPart) {
            MechanicalNetwork.Result r = MechanicalNetwork.solve(world, pos);
            out.add(head("scanner.techcore.mech_net"));
            out.add(MechanicalNetwork.describe(world, pos));
            out.add(Component.translatable("scanner.techcore.mech_line", r.nodes.size(), r.sources.size(), r.consumers.size(),
                    r.load, r.capacity));
            if (r.overloaded) {
                out.add(Component.translatable("scanner.techcore.bottleneck_mech").withStyle(ChatFormatting.RED));
            }
            for (BlockPos p : r.nodes.keySet()) {
                mark(world, p, 1);
            }
        }
        for (Component t : out) {
            player.sendSystemMessage(t);
        }
    }

    /** Fehlerliste: alle Maschinen im Umkreis mit Problem. */
    private static void scanArea(ServerLevel world, Player player) {
        BlockPos center = player.blockPosition();
        int r = 32;
        int problems = 0;
        int machines = 0;
        List<Component> lines = new ArrayList<>();
        ChunkPos min = ChunkPos.containing(center.offset(-r, 0, -r));
        ChunkPos max = ChunkPos.containing(center.offset(r, 0, r));
        for (int cx = min.x(); cx <= max.x(); cx++) {
            for (int cz = min.z(); cz <= max.z(); cz++) {
                if (!world.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = world.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (p.distSqr(center) > r * r) {
                        continue;
                    }
                    MachineStatus status = null;
                    if (be instanceof Diagnosable d) {
                        status = d.machineStatus();
                    } else if (be instanceof EnergyConsumer c) {
                        status = c.isStarved() ? MachineStatus.NO_POWER : MachineStatus.WORKING;
                    }
                    if (status == null) {
                        continue;
                    }
                    machines++;
                    if (status.isProblem()) {
                        problems++;
                        mark(world, p, 2);
                        if (lines.size() < 12) {
                            lines.add(Component.literal("- ").append(be.getBlockState().getBlock().getName())
                                    .append(" @ " + p.getX() + " " + p.getY() + " " + p.getZ() + ": ")
                                    .append(status.text()));
                        }
                    }
                }
            }
        }
        player.sendSystemMessage(head("scanner.techcore.area_head", machines, problems));
        for (Component t : lines) {
            player.sendSystemMessage(t);
        }
        if (problems == 0) {
            player.sendSystemMessage(Component.translatable("scanner.techcore.all_ok").withStyle(ChatFormatting.GREEN));
        }
    }

    /** Kurzes Leuchten über einer Maschine: 0 = Erzeuger, 1 = normal, 2 = Problem. */
    private static void mark(ServerLevel world, BlockPos p, int kind) {
        double x = p.getX() + 0.5;
        double y = p.getY() + 1.1;
        double z = p.getZ() + 0.5;
        switch (kind) {
            case 0 -> world.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 6, 0.3, 0.2, 0.3, 0);
            case 2 -> world.sendParticles(ParticleTypes.ANGRY_VILLAGER, x, y, z, 2, 0.2, 0.1, 0.2, 0);
            default -> world.sendParticles(ParticleTypes.END_ROD, x, y, z, 2, 0.2, 0.1, 0.2, 0);
        }
    }
}
