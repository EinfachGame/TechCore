package de.einfachgame.techcore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.einfachgame.techcore.block.CableConnectorBlock;
import de.einfachgame.techcore.block.entity.CableConnectorBlockEntity;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Zeichnet die hängenden Kabel zwischen Kabelanschlüssen.
 *
 * <p>Form: Das Kabel hängt durch wie ein echtes Kabel (je länger, desto mehr) und schwingt leicht im Wind.
 * Fahren die Anschlüsse auseinander, wird es straffer (es ist elastisch); kurz vor dem Reißen hängt es kaum noch
 * durch. Gezeichnet wird ein schmales Band in zwei Richtungen (über Kreuz), damit es von allen Seiten sichtbar ist.
 * Nur auf dem Client, nur für geladene Anschlüsse. Jedes Kabel wird einmal gezeichnet (vom Ende mit der kleineren
 * Position aus).
 */
public final class CableRenderer {

    private static final int SEGMENTS = 20;
    private static final float HALF_WIDTH = 0.035f;
    private static final double MAX_DRAW_DISTANCE_SQ = 96.0 * 96.0;

    private CableRenderer() {
    }

    public static void register() {
        LevelRenderEvents.AFTER_SOLID_FEATURES.register(CableRenderer::render);
    }

    private static void render(LevelRenderContext context) {
        if (CableConnectorBlockEntity.CLIENT_LOADED.isEmpty()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        Vec3 camera = context.levelState().cameraRenderState.pos;
        if (camera == null) {
            return;
        }
        double time = (System.currentTimeMillis() % 10_000_000L) / 50.0; // in Ticks, gleichmäßig
        PoseStack matrices = context.poseStack();
        context.submitNodeCollector().submitCustomGeometry(matrices, RenderTypes.debugQuads(), (pose, buffer) -> {
        Matrix4f matrix = pose.pose();
        for (CableConnectorBlockEntity connector : CableConnectorBlockEntity.CLIENT_LOADED) {
            if (connector.isRemoved() || connector.getLevel() != client.level) {
                continue;
            }
            BlockPos pos = connector.getBlockPos();
            double dx = pos.getX() + 0.5 - camera.x;
            double dy = pos.getY() + 0.5 - camera.y;
            double dz = pos.getZ() + 0.5 - camera.z;
            if (dx * dx + dy * dy + dz * dz > MAX_DRAW_DISTANCE_SQ) {
                continue;
            }
            Vec3 a = tipOf(client, pos);
            for (BlockPos other : connector.getLinks()) {
                if (other.asLong() < pos.asLong()) {
                    continue; // das andere Ende zeichnet dieses Kabel
                }
                Vec3 b = tipOf(client, other);
                drawCable(buffer, matrix, a.subtract(camera), b.subtract(camera), time, pos.asLong() ^ other.asLong());
            }
        }
        });
    }

    private static Vec3 tipOf(Minecraft client, BlockPos pos) {
        BlockState state = client.level.getBlockState(pos);
        Direction facing = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.UP;
        return CableConnectorBlock.tip(pos, facing);
    }

    private static void drawCable(VertexConsumer buffer, Matrix4f matrix, Vec3 a, Vec3 b, double time, long seed) {
        double length = a.distanceTo(b);
        if (length < 0.01) {
            return;
        }
        // Durchhang: kurze Kabel wenig, lange mehr; gedehnte Kabel (länger als verlegt) werden straffer.
        double sag = Math.min(2.5, 0.06 * length + 0.02 * length * length / 8.0);
        double stretch = Math.max(0.0, (length - 24.0) / 8.0);
        sag *= Math.max(0.15, 1.0 - stretch);
        // Seitliches Schwingen im Wind
        double phase = (seed & 0xFFFF) / 65535.0 * Math.PI * 2;
        double sway = Math.sin(time * 0.05 + phase) * 0.12 * Math.min(1.5, length / 8.0) * (1.0 - Math.min(1.0, stretch));
        Vec3 dir = b.subtract(a);
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();

        Vec3[] points = new Vec3[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = (double) i / SEGMENTS;
            double hang = 4 * t * (1 - t);
            points[i] = a.add(dir.scale(t)).add(0, -sag * hang, 0).add(side.scale(sway * hang));
        }
        for (int i = 0; i < SEGMENTS; i++) {
            Vec3 p = points[i];
            Vec3 q = points[i + 1];
            int color = (i % 2 == 0) ? 0xFF2A2420 : 0xFF3A302A; // dunkle Gummi-Isolierung, leicht gestreift
            // Band waagerecht
            quad(buffer, matrix, p, q, side.scale(HALF_WIDTH), color);
            // Band senkrecht
            quad(buffer, matrix, p, q, new Vec3(0, HALF_WIDTH, 0), color);
        }
    }

    private static void quad(VertexConsumer buffer, Matrix4f matrix, Vec3 p, Vec3 q, Vec3 off, int color) {
        buffer.addVertex(matrix, (float) (p.x - off.x), (float) (p.y - off.y), (float) (p.z - off.z)).setColor(color);
        buffer.addVertex(matrix, (float) (p.x + off.x), (float) (p.y + off.y), (float) (p.z + off.z)).setColor(color);
        buffer.addVertex(matrix, (float) (q.x + off.x), (float) (q.y + off.y), (float) (q.z + off.z)).setColor(color);
        buffer.addVertex(matrix, (float) (q.x - off.x), (float) (q.y - off.y), (float) (q.z - off.z)).setColor(color);
    }
}
