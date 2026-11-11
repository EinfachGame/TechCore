package de.einfachgame.techcore.client.render;

import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Was zum Zeichnen des Autos gebraucht wird (wird jedes Bild aus dem Auto übernommen). */
public class CarRenderState extends EntityRenderState {
    public boolean sports;
    public float yaw;
    public float wheelRotation;
    public float steer;
    /** Die drei Block-Modelle des Autos (Vorderwagen, Heck, Rad), wie ein fallender Block gezeichnet. */
    public final MovingBlockRenderState front = new MovingBlockRenderState();
    public final MovingBlockRenderState rear = new MovingBlockRenderState();
    public final MovingBlockRenderState wheel = new MovingBlockRenderState();
}
