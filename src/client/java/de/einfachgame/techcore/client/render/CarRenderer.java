package de.einfachgame.techcore.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.einfachgame.techcore.block.CarPartBlock;
import de.einfachgame.techcore.entity.CarEntity;
import de.einfachgame.techcore.registry.ModCars;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.core.BlockPos;

/**
 * Zeichnet das Elektroauto aus drei Block-Modellen: Vorderwagen, Heck und Rad (viermal). Die Räder drehen sich mit
 * der gefahrenen Strecke, die Vorderräder schlagen beim Lenken ein.
 *
 * <p>Maße (in Blöcken): 2 breit, 4,5 lang, etwa 1,3 hoch. Die Modelle liegen in models/block/car_front.json,
 * car_rear.json und car_wheel.json.
 */
public class CarRenderer extends EntityRenderer<CarEntity, CarRenderState> {

    private static final float WHEEL_X = 0.86f;      // Abstand der Radmitte von der Mitte (seitlich)
    private static final float WHEEL_Y = 0.375f;     // Höhe der Radmitte
    private static final float WHEEL_Z_FRONT = 1.4f;
    private static final float WHEEL_Z_REAR = -1.4f;

    public CarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.2f;
    }

    @Override
    public CarRenderState createRenderState() {
        return new CarRenderState();
    }

    @Override
    public void extractRenderState(CarEntity entity, CarRenderState state, float tickProgress) {
        super.extractRenderState(entity, state, tickProgress);
        state.yaw = entity.getYRot(tickProgress);
        state.wheelRotation = entity.getWheelRotation(tickProgress);
        state.steer = entity.getSteer();
        int base = entity instanceof de.einfachgame.techcore.entity.SportsCarEntity ? 3 : 0;
        state.sports = base == 3;
        fill(state.front, entity, base);
        fill(state.rear, entity, base + 1);
        fill(state.wheel, entity, base + 2);
    }

    private static void fill(MovingBlockRenderState block, CarEntity entity, int part) {
        BlockPos pos = entity.blockPosition();
        block.blockState = ModCars.CAR_PART.defaultBlockState().setValue(CarPartBlock.PART, part);
        block.blockPos = pos;
        block.randomSeedPos = pos;
        if (entity.level() instanceof ClientLevel level) {
            block.biome = level.getBiome(pos);
            block.cardinalLighting = level.cardinalLighting();
            block.lightEngine = level.getLightEngine();
        }
    }

    @Override
    public void submit(CarRenderState state, PoseStack matrices, SubmitNodeCollector queue,
                       CameraRenderState cameraState) {
        matrices.pushPose();
        matrices.rotate(Axis.YP.rotationDegrees(-state.yaw));
        if (state.sports) {
            matrices.scale(0.8f, 0.8f, 0.8f); // Sportwagen: kompakter
        }

        // Vorderwagen: Modell-z -4..32 Pixel entspricht 0..2,25 Blöcke nach vorne
        matrices.pushPose();
        matrices.translate(-1.0f + 1.0f / 16.0f, 0.0f, 0.25f + 1.0f / 16.0f); // Modell ist um 1 Pixel verschoben
        queue.submitMovingBlock(matrices, state.front, state.outlineColor);
        matrices.popPose();

        // Heck: Modell-z -4..32 Pixel entspricht -2,25..0 Blöcke
        matrices.pushPose();
        matrices.translate(-1.0f, 0.0f, -2.0f);
        queue.submitMovingBlock(matrices, state.rear, state.outlineColor);
        matrices.popPose();

        // Räder
        float[][] wheels = {{WHEEL_X, WHEEL_Z_FRONT, 1}, {-WHEEL_X, WHEEL_Z_FRONT, 1},
                {WHEEL_X, WHEEL_Z_REAR, 0}, {-WHEEL_X, WHEEL_Z_REAR, 0}};
        for (float[] w : wheels) {
            matrices.pushPose();
            matrices.translate(w[0], WHEEL_Y, w[1]);
            if (w[2] > 0) {
                matrices.rotate(Axis.YP.rotationDegrees(-state.steer * 25.0f));
            }
            matrices.rotate(Axis.XP.rotation(state.wheelRotation));
            matrices.translate(-0.5f, -0.5f, -0.5f);
            queue.submitMovingBlock(matrices, state.wheel, state.outlineColor);
            matrices.popPose();
        }
        matrices.popPose();
        super.submit(state, matrices, queue, cameraState);
    }
}
