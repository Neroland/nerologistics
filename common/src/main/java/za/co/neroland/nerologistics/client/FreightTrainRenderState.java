package za.co.neroland.nerologistics.client;

//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.EntityRenderState;
//?}

/** What the renderer needs to know about one vehicle of a Freight Train. */
//? if >=1.21.2 {
public class FreightTrainRenderState extends EntityRenderState {
//?} else {
/*// Before 1.21.2 there are no entity render states; the renderer reads the entity.
public class FreightTrainRenderState {
*///?}
    public boolean locomotive;
    public int crates;
    public boolean waiting;
    public float yaw;
    public float pitch;
}
