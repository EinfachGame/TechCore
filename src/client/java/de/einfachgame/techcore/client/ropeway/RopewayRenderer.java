package de.einfachgame.techcore.client.ropeway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.einfachgame.techcore.ropeway.RopewayRoute;
import de.einfachgame.techcore.ropeway.RopewayStationBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Zeichnet die Seile aller Seilbahnen, die Seilräder (Umlenkräder) an den Endstationen und die Säule darunter.
 * Das Zugseil ist gestreift; läuft die Bahn, wandern die Streifen mit der Geschwindigkeit der Bahn, das Seilrad
 * dreht sich. Nur auf dem Client, nur für geladene Antriebsstationen, nur Abschnitte in Sichtweite.
 */
public final class RopewayRenderer {

    private static final float ROPE = 0.045f;
    private static final double MAX_DIST_SQ = 224.0 * 224.0;
    private static final int DARK = 0xFF2C2F34;
    private static final int LIGHT = 0xFF5A5F68;
    private static final int STEEL = 0xFF7A828E;
    private static final int WHEEL = 0xFF3A3F47;

    private RopewayRenderer() {
    }

    public static void register() {
        LevelRenderEvents.AFTER_SOLID_FEATURES.register(RopewayRenderer::render);
    }

    private static void render(LevelRenderContext context) {
        if (RopewayStationBlockEntity.CLIENT_LOADED.isEmpty()) {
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
        double ticks = (System.currentTimeMillis() % 100_000_000L) / 50.0;
        PoseStack matrices = context.poseStack();
        context.submitNodeCollector().submitCustomGeometry(matrices, RenderTypes.debugQuads(), (pose, buffer) -> {
            Matrix4f m = pose.pose();
            for (RopewayStationBlockEntity st : RopewayStationBlockEntity.CLIENT_LOADED) {
                if (st.isRemoved() || st.getLevel() != client.level || !st.isDrive()) {
                    continue;
                }
                RopewayRoute g = st.geometry();
                if (g == null) {
                    continue;
                }
                double travel = st.isRunning() ? ticks * 0.05 * st.speedLevel() : 0;
                for (int side = -1; side <= 1; side += 2) {
                    drawLane(buffer, m, camera, g.lane(side), st.ropes(), side > 0 ? travel : -travel);
                }
                drawTerminal(buffer, m, camera, g, true, travel, st.route().get(0));
                drawTerminal(buffer, m, camera, g, false, travel, st.route().get(st.route().size() - 1));
                // Mittelstationen: nur die Säule
                for (int i = 1; i < st.route().size() - 1; i++) {
                    if (st.isStationPoint(i)) {
                        BlockPos p = st.route().get(i);
                        Vec3 top = RopewayStationBlockEntity.ropePoint(p, true);
                        beam(buffer, m, new Vec3(top.x, p.getY() + 1, top.z).subtract(camera),
                                top.add(0, 0.3, 0).subtract(camera), 0.12f, STEEL);
                    }
                }
            }
        });
    }

    private static void drawLane(VertexConsumer buffer, Matrix4f m, Vec3 camera, List<Vec3> lane, int ropes,
                                 double travel) {
        for (int i = 0; i < lane.size() - 1; i++) {
            Vec3 a = lane.get(i);
            Vec3 b = lane.get(i + 1);
            Vec3 mid = a.add(b).scale(0.5);
            if (mid.distanceToSqr(camera) > MAX_DIST_SQ) {
                continue;
            }
            Vec3 dir = b.subtract(a);
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
            // Zugseil (gestreift, läuft mit)
            stripedRope(buffer, m, a.subtract(camera), b.subtract(camera), travel);
            // Tragseile daneben (bei 2 oder 3 Seilen)
            if (ropes >= 2) {
                Vec3 off = side.scale(0.16);
                Vec3 up = new Vec3(0, 0.22, 0);
                rope(buffer, m, a.add(off).add(up).subtract(camera), b.add(off).add(up).subtract(camera), DARK);
                if (ropes == 3) {
                    rope(buffer, m, a.subtract(off).add(up).subtract(camera), b.subtract(off).add(up).subtract(camera),
                            DARK);
                }
            }
        }
    }

    private static void stripedRope(VertexConsumer buffer, Matrix4f m, Vec3 a, Vec3 b, double travel) {
        double length = a.distanceTo(b);
        if (length < 0.01) {
            return;
        }
        Vec3 dir = b.subtract(a).scale(1.0 / length);
        double phase = travel % 2.0;
        if (phase < 0) {
            phase += 2.0;
        }
        double pos = -phase;
        int index = 0;
        while (pos < length) {
            double s0 = Math.max(0, pos);
            double s1 = Math.min(length, pos + 1.0);
            if (s1 > s0) {
                rope(buffer, m, a.add(dir.scale(s0)), a.add(dir.scale(s1)), index % 2 == 0 ? DARK : LIGHT);
            }
            pos += 1.0;
            index++;
        }
    }

    private static void drawTerminal(VertexConsumer buffer, Matrix4f m, Vec3 camera, RopewayRoute g, boolean first,
                                     double travel, BlockPos stationPos) {
        Vec3[] fr = g.terminalFrame(first);
        Vec3 center = fr[0];
        if (center.distanceToSqr(camera) > MAX_DIST_SQ) {
            return;
        }
        Vec3 right = fr[1];
        Vec3 out = fr[2].scale(first ? -1 : 1);
        double r = RopewayRoute.LANE;
        int seg = 28;
        Vec3 prev = null;
        for (int k = 0; k <= seg; k++) {
            double ang = Math.PI * 2 * k / seg;
            Vec3 p = center.add(right.scale(r * Math.cos(ang))).add(out.scale(r * Math.sin(ang)));
            if (prev != null) {
                beam(buffer, m, prev.subtract(camera), p.subtract(camera), 0.09f, WHEEL);
            }
            prev = p;
        }
        // Speichen drehen sich mit dem Seil
        double turn = travel / r;
        for (int k = 0; k < 6; k++) {
            double ang = turn + Math.PI * k / 3;
            Vec3 p = center.add(right.scale(r * Math.cos(ang))).add(out.scale(r * Math.sin(ang)));
            beam(buffer, m, center.subtract(camera), p.subtract(camera), 0.05f, STEEL);
        }
        // Säule vom Stationsblock bis zum Rad
        beam(buffer, m, new Vec3(center.x, stationPos.getY() + 1, center.z).subtract(camera),
                center.add(0, 0.2, 0).subtract(camera), 0.14f, STEEL);
    }

    private static void rope(VertexConsumer buffer, Matrix4f m, Vec3 p, Vec3 q, int color) {
        beam(buffer, m, p, q, ROPE, color);
    }

    /** Dünner Balken als zwei gekreuzte Bänder (von allen Seiten sichtbar). */
    private static void beam(VertexConsumer buffer, Matrix4f m, Vec3 p, Vec3 q, float half, int color) {
        Vec3 dir = q.subtract(p);
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        if (side.lengthSqr() < 1e-6) {
            side = new Vec3(1, 0, 0);
        }
        side = side.normalize().scale(half);
        Vec3 up = dir.cross(side);
        up = up.lengthSqr() < 1e-9 ? new Vec3(0, half, 0) : up.normalize().scale(half);
        quad(buffer, m, p, q, side, color);
        quad(buffer, m, p, q, up, color);
    }

    private static void quad(VertexConsumer buffer, Matrix4f m, Vec3 p, Vec3 q, Vec3 off, int color) {
        buffer.addVertex(m, (float) (p.x - off.x), (float) (p.y - off.y), (float) (p.z - off.z)).setColor(color);
        buffer.addVertex(m, (float) (p.x + off.x), (float) (p.y + off.y), (float) (p.z + off.z)).setColor(color);
        buffer.addVertex(m, (float) (q.x + off.x), (float) (q.y + off.y), (float) (q.z + off.z)).setColor(color);
        buffer.addVertex(m, (float) (q.x - off.x), (float) (q.y - off.y), (float) (q.z - off.z)).setColor(color);
    }
}
