package com.deathamir.loyaldestroyer.client.model;

import com.deathamir.loyaldestroyer.entity.BomberEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class BomberModel extends HierarchicalModel<BomberEntity> {
    private final ModelPart root;
    private final ModelPart bomb;

    public BomberModel(ModelPart root) {
        this.root = root;
        this.bomb = root.getChild("bomb");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("center_wing",
                CubeListBuilder.create().texOffs(0, 0).addBox(-13.0F, -1.5F, -17.0F, 26.0F, 3.0F, 34.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_inner_wing",
                CubeListBuilder.create().texOffs(0, 40).addBox(-26.0F, -1.2F, -8.0F, 13.0F, 2.4F, 26.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_inner_wing",
                CubeListBuilder.create().texOffs(0, 40).addBox(13.0F, -1.2F, -8.0F, 13.0F, 2.4F, 26.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_outer_wing",
                CubeListBuilder.create().texOffs(0, 74).addBox(-34.0F, -0.8F, 1.0F, 8.0F, 1.6F, 17.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_outer_wing",
                CubeListBuilder.create().texOffs(0, 74).addBox(26.0F, -0.8F, 1.0F, 8.0F, 1.6F, 17.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(76, 0).addBox(-5.0F, -1.8F, -23.0F, 10.0F, 3.6F, 10.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("cockpit",
                CubeListBuilder.create().texOffs(76, 16).addBox(-2.8F, -2.2F, -19.0F, 5.6F, 1.2F, 5.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_engine_intake",
                CubeListBuilder.create().texOffs(76, 26).addBox(-10.0F, -2.0F, 1.0F, 5.0F, 1.0F, 9.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_intake",
                CubeListBuilder.create().texOffs(76, 26).addBox(5.0F, -2.0F, 1.0F, 5.0F, 1.0F, 9.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_elevon",
                CubeListBuilder.create().texOffs(76, 38).addBox(-24.0F, -1.8F, 14.0F, 10.0F, 1.0F, 5.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_elevon",
                CubeListBuilder.create().texOffs(76, 38).addBox(14.0F, -1.8F, 14.0F, 10.0F, 1.0F, 5.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("bomb",
                CubeListBuilder.create().texOffs(76, 50).addBox(-2.0F, 1.5F, -5.0F, 4.0F, 4.0F, 10.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(BomberEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        bomb.visible = !entity.hasDroppedBomb();
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
