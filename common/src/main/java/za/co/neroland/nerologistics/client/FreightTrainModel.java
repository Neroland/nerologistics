package za.co.neroland.nerologistics.client;

//? if >=1.21.2 {
import net.minecraft.client.model.EntityModel;
//?}
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import za.co.neroland.nerologistics.entity.FreightTrainEntity;

/**
 * Both vehicles of a Freight Train in one mesh: the locomotive's parts and the cargo car's, of which only one set shows.
 * They ride a hair above the rail on magnetic shoes, front towards -Z. The cube layout is shared with
 * {@code tools/gen_train_art.py}, which paints the sheet.
 */
//? if >=1.21.2 {
public class FreightTrainModel extends EntityModel<FreightTrainRenderState> {
//?} else {
/*public class FreightTrainModel extends net.minecraft.client.model.HierarchicalModel<FreightTrainEntity> {
*///?}

    private final ModelPart locomotive;
    private final ModelPart runLamp;
    private final ModelPart waitLamp;
    private final ModelPart car;
    private final ModelPart[] crates = new ModelPart[FreightTrainEntity.MAX_CRATES];

    //? if <1.21.2 {
    /*private final ModelPart root;
    *///?}

    public FreightTrainModel(ModelPart root) {
        //? if >=1.21.2 {
        super(root);
        //?} else {
        /*this.root = root;
        *///?}
        this.locomotive = root.getChild("locomotive");
        this.runLamp = this.locomotive.getChild("run_lamp");
        this.waitLamp = this.locomotive.getChild("wait_lamp");
        this.car = root.getChild("car");
        for (int i = 0; i < this.crates.length; i++) {
            this.crates[i] = this.car.getChild("crate_" + i);
        }
    }

    /** Shows the locomotive, or a car with {@code load} crates. */
    void show(boolean asLocomotive, int load, boolean waiting) {
        this.locomotive.visible = asLocomotive;
        this.runLamp.visible = !waiting;
        this.waitLamp.visible = waiting;
        this.car.visible = !asLocomotive;
        for (int i = 0; i < this.crates.length; i++) {
            this.crates[i].visible = i < load;
        }
    }

    //? if >=1.21.2 {
    @Override
    public void setupAnim(FreightTrainRenderState state) {
        super.setupAnim(state);
        show(state.locomotive, state.crates, state.waiting);
    }
    //?} else {
    /*@Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(FreightTrainEntity train, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        show(train.isLocomotive(), train.crates(), train.isWaiting());
    }
    *///?}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition locomotive = root.addOrReplaceChild("locomotive", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, 12.0F, -7.0F, 12.0F, 9.0F, 15.0F)
                .texOffs(54, 0).addBox(-5.0F, 7.0F, -3.0F, 10.0F, 5.0F, 9.0F)
                .texOffs(54, 14).addBox(-5.0F, 14.0F, -9.0F, 10.0F, 6.0F, 2.0F)
                .texOffs(0, 24).addBox(-4.0F, 21.0F, -8.0F, 8.0F, 2.0F, 16.0F)
                .texOffs(78, 14).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 2.0F, 6.0F)
                .texOffs(94, 0).addBox(-7.0F, 14.0F, -5.0F, 1.0F, 4.0F, 11.0F)
                .texOffs(94, 0).addBox(6.0F, 14.0F, -5.0F, 1.0F, 4.0F, 11.0F)
                .texOffs(94, 18).addBox(-1.0F, 18.0F, 8.0F, 2.0F, 2.0F, 3.0F),
                PartPose.ZERO);
        locomotive.addOrReplaceChild("run_lamp", CubeListBuilder.create()
                .texOffs(94, 15).addBox(-2.0F, 15.0F, -10.0F, 4.0F, 2.0F, 1.0F), PartPose.ZERO);
        locomotive.addOrReplaceChild("wait_lamp", CubeListBuilder.create()
                .texOffs(106, 15).addBox(-2.0F, 15.0F, -10.0F, 4.0F, 2.0F, 1.0F), PartPose.ZERO);

        PartDefinition car = root.addOrReplaceChild("car", CubeListBuilder.create()
                .texOffs(48, 24).addBox(-6.0F, 18.0F, -8.0F, 12.0F, 3.0F, 16.0F)
                .texOffs(0, 24).addBox(-4.0F, 21.0F, -8.0F, 8.0F, 2.0F, 16.0F)
                .texOffs(0, 43).addBox(-6.0F, 13.0F, -8.0F, 12.0F, 5.0F, 1.0F)
                .texOffs(0, 43).addBox(-6.0F, 13.0F, 7.0F, 12.0F, 5.0F, 1.0F)
                .texOffs(94, 18).addBox(-1.0F, 18.0F, 8.0F, 2.0F, 2.0F, 3.0F),
                PartPose.ZERO);
        for (int i = 0; i < FreightTrainEntity.MAX_CRATES; i++) {
            float x = i % 2 == 0 ? -5.5F : 0.5F;
            float z = -6.5F + 4.5F * (i / 2);
            boolean light = (i + i / 2) % 2 == 0;
            car.addOrReplaceChild("crate_" + i, CubeListBuilder.create()
                    .texOffs(light ? 26 : 44, 43).addBox(x, 13.0F, z, 5.0F, 5.0F, 4.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 64);
    }
}
