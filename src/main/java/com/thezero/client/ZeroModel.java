package com.thezero.client;

import com.thezero.TheZeroMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Wysoka, chuda postac z rogami i rekami do kolan. */
public class ZeroModel extends EntityModel<ZeroRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TheZeroMod.id("the_zero"), "main");

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public ZeroModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        body = root.getChild("body");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, -10, 0));
        head.addOrReplaceChild("right_horn",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1, -6, -1, 2, 6, 2), PartPose.offsetAndRotation(-3, -7, 0, 0, 0, -0.45F));
        head.addOrReplaceChild("left_horn",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1, -6, -1, 2, 6, 2), PartPose.offsetAndRotation(3, -7, 0, 0, 0, 0.45F));
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-5, -16, -2.5F, 10, 16, 5), PartPose.offset(0, 6, 0));
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 16).addBox(-1.5F, -2, -1.5F, 3, 22, 3), PartPose.offset(-6.5F, -8, 0));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(32, 16).mirror().addBox(-1.5F, -2, -1.5F, 3, 22, 3), PartPose.offset(6.5F, -8, 0));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(46, 16).addBox(-2, 0, -2, 4, 18, 4), PartPose.offset(-2.5F, 6, 0));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(46, 16).mirror().addBox(-2, 0, -2, 4, 18, 4), PartPose.offset(2.5F, 6, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(ZeroRenderState state) {
        super.setupAnim(state);
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD;

        float swing = state.walkAnimationPos * 0.55F;
        float amount = Math.min(1.0F, state.walkAnimationSpeed);
        rightLeg.xRot = Mth.cos(swing) * amount;
        leftLeg.xRot = -Mth.cos(swing) * amount;

        float breath = Mth.sin(state.ageInTicks * 0.08F) * 0.06F;
        if (state.casting) {
            rightArm.xRot = -2.4F + breath;
            leftArm.xRot = -2.4F - breath;
            rightArm.zRot = 0.35F;
            leftArm.zRot = -0.35F;
        } else {
            rightArm.xRot = -Mth.cos(swing) * 0.7F * amount;
            leftArm.xRot = Mth.cos(swing) * 0.7F * amount;
            rightArm.zRot = 0.08F + breath;
            leftArm.zRot = -0.08F - breath;
        }
        if (state.phaseTwo) {
            body.xRot = 0.08F;
            head.zRot = Mth.sin(state.ageInTicks * 1.7F) * 0.05F;
        }
    }
}
