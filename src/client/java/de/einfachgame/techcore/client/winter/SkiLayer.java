package de.einfachgame.techcore.client.winter;

import com.mojang.blaze3d.vertex.PoseStack;
import de.einfachgame.techcore.registry.ModWinter;
import de.einfachgame.techcore.winter.SkiPartBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;

/**
 * Zeichnet Ski oder Snowboard unter die Füße von Spielern, die sie tragen. Das Modell liegt in
 * models/block/ski_pair.json bzw. snowboard.json (über den Hilfsblock ski_part).
 */
public class SkiLayer<S extends HumanoidRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {

    private final MovingBlockRenderState block = new MovingBlockRenderState();

    public SkiLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, S state, float yRot, float xRot) {
        boolean ski = state.feetEquipment.is(ModWinter.SKI);
        boolean board = state.feetEquipment.is(ModWinter.SNOWBOARD);
        if ((!ski && !board) || state.isPassenger) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        BlockPos pos = BlockPos.containing(state.x, state.y + 0.2, state.z);
        block.blockState = ModWinter.SKI_PART.defaultBlockState().setValue(SkiPartBlock.PART, ski ? 0 : 1);
        block.blockPos = pos;
        block.randomSeedPos = pos;
        block.biome = level.getBiome(pos);
        block.cardinalLighting = level.cardinalLighting();
        block.lightEngine = level.getLightEngine();
        matrices.pushPose();
        // Das Modell des Spielers ist umgedreht und 1,5 Blöcke angehoben: zurück auf die Füße
        matrices.translate(0f, 1.501f, 0f);
        matrices.scale(-1f, -1f, 1f);
        matrices.translate(-0.5f, 0.0f, -0.5f);
        queue.submitMovingBlock(matrices, block, state.outlineColor);
        matrices.popPose();
    }
}
