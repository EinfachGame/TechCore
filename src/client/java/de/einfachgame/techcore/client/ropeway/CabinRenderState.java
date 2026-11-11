package de.einfachgame.techcore.client.ropeway;

import de.einfachgame.techcore.ropeway.CabinKind;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Was zum Zeichnen einer Seilbahn-Kabine gebraucht wird (wird jedes Bild aus der Kabine übernommen). */
public class CabinRenderState extends EntityRenderState {
    public float yaw;
    public float door;
    public float swing;
    public float hang;
    public CabinKind kind = CabinKind.GONDOLA_8;
    public final MovingBlockRenderState body = new MovingBlockRenderState();
    public final MovingBlockRenderState doorPanel = new MovingBlockRenderState();
    public final MovingBlockRenderState extra = new MovingBlockRenderState();
    public final MovingBlockRenderState grip = new MovingBlockRenderState();
    public final MovingBlockRenderState pole = new MovingBlockRenderState();
}
