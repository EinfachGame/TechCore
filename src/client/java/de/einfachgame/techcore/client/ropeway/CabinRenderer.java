package de.einfachgame.techcore.client.ropeway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.einfachgame.techcore.registry.ModRopeways;
import de.einfachgame.techcore.ropeway.CabinKind;
import de.einfachgame.techcore.ropeway.CabinPartBlock;
import de.einfachgame.techcore.ropeway.RopewayCabinEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * Zeichnet Gondeln, Sessel, Schleppbügel und Frachtkörbe aus Block-Modellen (models/block/cabin_*.json):
 * Klemme am Seil, Gehänge (wird auf die richtige Länge gestreckt), Kabine. Die Schiebetüren gleiten an den
 * Stationen auf, die Haube des Bubble-Sessels klappt hoch, beim Anfahren und Bremsen pendelt die Kabine leicht.
 */
public class CabinRenderer extends EntityRenderer<RopewayCabinEntity, CabinRenderState> {

    public CabinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0f;
    }

    @Override
    public CabinRenderState createRenderState() {
        return new CabinRenderState();
    }

    @Override
    protected AABB getBoundingBoxForCulling(RopewayCabinEntity entity, float tickProgress) {
        return entity.getBoundingBox().expandTowards(0, entity.hang() + 0.5, 0).inflate(1.5);
    }

    @Override
    public void extractRenderState(RopewayCabinEntity entity, CabinRenderState state, float tickProgress) {
        super.extractRenderState(entity, state, tickProgress);
        state.yaw = entity.getYRot(tickProgress);
        state.door = entity.door(tickProgress);
        state.swing = entity.swing(tickProgress);
        state.hang = entity.hang();
        state.kind = entity.kind();
        int color = entity.color();
        int body = switch (state.kind) {
            case GONDOLA_4 -> CabinPartBlock.GONDOLA_4;
            case GONDOLA_8, TRAM -> CabinPartBlock.GONDOLA_8;
            case PANORAMA -> CabinPartBlock.PANORAMA;
            case CHAIR_2 -> CabinPartBlock.CHAIR_2;
            case CHAIR_4 -> CabinPartBlock.CHAIR_4;
            case CHAIR_6, BUBBLE_6 -> CabinPartBlock.CHAIR_6;
            case T_BAR -> CabinPartBlock.T_BAR;
            case CARGO -> entity.loaded() ? CabinPartBlock.CARGO_FULL : CabinPartBlock.CARGO;
        };
        fill(state.body, entity, body, color);
        fill(state.doorPanel, entity, CabinPartBlock.DOOR, color);
        fill(state.extra, entity, CabinPartBlock.HOOD, color);
        fill(state.grip, entity, CabinPartBlock.GRIP, 0);
        fill(state.pole, entity, CabinPartBlock.POLE, 0);
    }

    private static void fill(MovingBlockRenderState block, RopewayCabinEntity entity, int part, int color) {
        BlockPos pos = entity.blockPosition();
        block.blockState = ModRopeways.CABIN_PART.defaultBlockState()
                .setValue(CabinPartBlock.PART, part).setValue(CabinPartBlock.COLOR, color);
        block.blockPos = pos;
        block.randomSeedPos = pos;
        if (entity.level() instanceof ClientLevel level) {
            block.biome = level.getBiome(pos);
            block.cardinalLighting = level.cardinalLighting();
            block.lightEngine = level.getLightEngine();
        }
    }

    /** Oberkante der Kabine, an der das Gehänge ansetzt (Blöcke über dem Boden, vor der Größenänderung). */
    private static float poleBottom(CabinKind kind) {
        return switch (kind) {
            case GONDOLA_4 -> 30f / 16f;
            case GONDOLA_8, PANORAMA, TRAM -> 34f / 16f;
            case CHAIR_2, CHAIR_4, CHAIR_6, BUBBLE_6 -> 26f / 16f;
            case T_BAR -> 2.0f;
            case CARGO -> 22f / 16f;
        };
    }

    /** Wo das Gehänge längs der Fahrtrichtung sitzt (Sessel: hinter der Lehne). */
    private static float poleZ(CabinKind kind) {
        return kind.chair && kind != CabinKind.T_BAR ? -15f / 16f : 0f;
    }

    @Override
    public void submit(CabinRenderState state, PoseStack matrices, SubmitNodeCollector queue,
                       CameraRenderState cameraState) {
        CabinKind kind = state.kind;
        float scale = kind.scale;
        float bottom = poleBottom(kind) * scale;
        float z = poleZ(kind) * scale;
        float hang = Math.max(0.5f, state.hang);

        matrices.pushPose();
        matrices.rotate(Axis.YP.rotationDegrees(-state.yaw));

        // Klemme am Seil (pendelt nicht mit)
        matrices.pushPose();
        matrices.translate(-0.5f, hang - 0.5f, z - 0.5f);
        queue.submitMovingBlock(matrices, state.grip, state.outlineColor);
        matrices.popPose();

        // Pendeln um den Aufhängepunkt
        matrices.translate(0f, hang, 0f);
        matrices.rotate(Axis.XP.rotationDegrees(state.swing));
        matrices.translate(0f, -hang, 0f);

        // Gehänge
        float poleLength = hang - 0.25f - bottom;
        if (poleLength > 0.05f) {
            matrices.pushPose();
            matrices.translate(-0.5f, bottom, z - 0.5f);
            matrices.scale(1f, poleLength, 1f);
            queue.submitMovingBlock(matrices, state.pole, state.outlineColor);
            matrices.popPose();
        }

        // Kabine
        matrices.pushPose();
        matrices.scale(scale, scale, scale);
        matrices.pushPose();
        matrices.translate(-0.5f, 0f, -0.5f);
        queue.submitMovingBlock(matrices, state.body, state.outlineColor);
        matrices.popPose();

        if (kind.doors) {
            float slide = state.door * 9f / 16f;
            float wall = kind == CabinKind.GONDOLA_4 ? 0f : -3f / 16f;
            for (int side = 0; side < 2; side++) {
                matrices.pushPose();
                matrices.rotate(Axis.YP.rotationDegrees(side * 180f));
                matrices.translate(-0.5f + wall, 0f, -0.5f + slide);
                queue.submitMovingBlock(matrices, state.doorPanel, state.outlineColor);
                matrices.popPose();
            }
        }
        if (kind.hood) {
            matrices.pushPose();
            matrices.translate(0f, 30f / 16f, -8f / 16f);
            matrices.rotate(Axis.XP.rotationDegrees(-state.door * 95f));
            matrices.translate(-0.5f, -30f / 16f, -0.5f + 8f / 16f);
            queue.submitMovingBlock(matrices, state.extra, state.outlineColor);
            matrices.popPose();
        }
        matrices.popPose();

        matrices.popPose();
        super.submit(state, matrices, queue, cameraState);
    }
}
