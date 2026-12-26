package za.co.neroland.nerologistics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
//? if >=1.21.9 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerologistics.NeroLogisticsCommon;
import za.co.neroland.nerologistics.entity.FreightTrainEntity;

/** Draws the vehicles of a Freight Train. The model is baked here, so no model-layer registry is needed. */
//? if >=1.21.2 {
public class FreightTrainRenderer extends EntityRenderer<FreightTrainEntity, FreightTrainRenderState> {
//?} else {
/*public class FreightTrainRenderer extends EntityRenderer<FreightTrainEntity> {
*///?}

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NeroLogisticsCommon.MOD_ID, "textures/entity/freight_train.png");

    private final FreightTrainModel model;

    public FreightTrainRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FreightTrainModel(FreightTrainModel.createBodyLayer().bakeRoot());
        this.shadowRadius = 0.4F;
    }

    /** From the world into the model's own space: heading, slope, then y down with the rail at 24. */
    private static void pose(PoseStack poseStack, float yaw, float pitch) {
        //? if >=26.3 {
        poseStack.rotate(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.rotate(Axis.XP.rotationDegrees(-pitch));
        //?} else {
        /*poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        *///?}
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);
    }

    //? if >=1.21.2 {
    @Override
    public FreightTrainRenderState createRenderState() {
        return new FreightTrainRenderState();
    }

    @Override
    public void extractRenderState(FreightTrainEntity train, FreightTrainRenderState state, float partialTick) {
        super.extractRenderState(train, state, partialTick);
        state.locomotive = train.isLocomotive();
        state.crates = train.crates();
        state.waiting = train.isWaiting();
        state.yaw = train.getYRot(partialTick);
        state.pitch = train.getXRot(partialTick);
    }
    //?}

    //? if >=1.21.9 {
    @Override
    public void submit(FreightTrainRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState cameraState) {
        poseStack.pushPose();
        pose(poseStack, state.yaw, state.pitch);
        //? if >=26.3 {
        collector.order(0).submitModel(this.model, state, poseStack, this.model.renderType(TEXTURE),
                state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        //?} else {
        /*collector.order(0).submitModel(this.model, state, poseStack, this.model.renderType(TEXTURE),
                state.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, 0, null);
        *///?}
        poseStack.popPose();
        super.submit(state, poseStack, collector, cameraState);
    }
    //?}
    //? if >=1.21.2 && <1.21.9 {
    /*@Override
    public void render(FreightTrainRenderState state, PoseStack poseStack,
            net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        pose(poseStack, state.yaw, state.pitch);
        this.model.setupAnim(state);
        this.model.renderToBuffer(poseStack, buffers.getBuffer(this.model.renderType(TEXTURE)), light,
                OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(state, poseStack, buffers, light);
    }
    *///?}
    //? if <1.21.2 {
    /*@Override
    public void render(FreightTrainEntity train, float entityYaw, float partialTick, PoseStack poseStack,
            net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        pose(poseStack, net.minecraft.util.Mth.rotLerp(partialTick, train.yRotO, train.getYRot()),
                net.minecraft.util.Mth.lerp(partialTick, train.xRotO, train.getXRot()));
        this.model.setupAnim(train, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        draw(poseStack, buffers.getBuffer(this.model.renderType(TEXTURE)), light);
        poseStack.popPose();
        super.render(train, entityYaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public Identifier getTextureLocation(FreightTrainEntity train) {
        return TEXTURE;
    }
    *///?}

    //? if >=1.21 && <1.21.2 {
    /*private void draw(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light) {
        this.model.renderToBuffer(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, -1);
    }
    *///?} else if <1.21 {
    /*private void draw(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light) {
        this.model.renderToBuffer(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
    }
    *///?}
}
