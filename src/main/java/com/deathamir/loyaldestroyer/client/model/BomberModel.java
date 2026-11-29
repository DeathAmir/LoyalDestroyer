package com.deathamir.loyaldestroyer.client.model;

import com.deathamir.loyaldestroyer.entity.BomberEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class BomberModel extends HierarchicalModel<BomberEntity> {
    private final ModelPart root;
    private final ModelPart bombBay;

    public BomberModel(ModelPart root) {
        this.root = root;
        this.bombBay = root.getChild("bomb_bay");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("center_fuselage",
                CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -1.7F, -22.0F, 14.0F, 3.4F, 42.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("nose_section",
                CubeListBuilder.create().texOffs(0, 92).addBox(-4.5F, -1.25F, -29.0F, 9.0F, 2.5F, 12.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_inner_wing",
                CubeListBuilder.create().texOffs(112, 0).addBox(-25.0F, -1.25F, -8.0F, 20.0F, 2.5F, 30.0F),
                PartPose.offset(-6.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_inner_wing",
                CubeListBuilder.create().texOffs(112, 0).addBox(5.0F, -1.25F, -8.0F, 20.0F, 2.5F, 30.0F),
                PartPose.offset(6.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("left_outer_wing",
                CubeListBuilder.create().texOffs(112, 72).addBox(-34.0F, -0.9F, 0.0F, 12.0F, 1.8F, 20.0F),
                PartPose.offset(-5.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_outer_wing",
                CubeListBuilder.create().texOffs(112, 72).addBox(22.0F, -0.9F, 0.0F, 12.0F, 1.8F, 20.0F),
                PartPose.offset(5.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("left_tip",
                CubeListBuilder.create().texOffs(176, 0).addBox(-39.0F, -0.55F, 8.0F, 7.0F, 1.1F, 11.0F),
                PartPose.offset(-4.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_tip",
                CubeListBuilder.create().texOffs(176, 0).addBox(32.0F, -0.55F, 8.0F, 7.0F, 1.1F, 11.0F),
                PartPose.offset(4.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("cockpit_frame",
                CubeListBuilder.create().texOffs(176, 32).addBox(-3.1F, -2.0F, -21.0F, 6.2F, 1.0F, 7.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("cockpit_glass",
                CubeListBuilder.create().texOffs(176, 44).addBox(-2.2F, -2.08F, -20.0F, 4.4F, 0.25F, 4.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_engine_inlet",
                CubeListBuilder.create().texOffs(176, 56).addBox(-12.0F, -1.9F, 2.0F, 6.0F, 0.7F, 9.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_inlet",
                CubeListBuilder.create().texOffs(176, 56).addBox(6.0F, -1.9F, 2.0F, 6.0F, 0.7F, 9.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_elevon",
                CubeListBuilder.create().texOffs(176, 72).addBox(-25.0F, -1.55F, 17.0F, 11.0F, 0.7F, 5.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_elevon",
                CubeListBuilder.create().texOffs(176, 72).addBox(14.0F, -1.55F, 17.0F, 11.0F, 0.7F, 5.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_engine_hump",
                CubeListBuilder.create().texOffs(176, 88).addBox(-11.0F, -2.3F, 0.0F, 5.0F, 0.8F, 8.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_hump",
                CubeListBuilder.create().texOffs(176, 88).addBox(6.0F, -2.3F, 0.0F, 5.0F, 0.8F, 8.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("bomb_bay",
                CubeListBuilder.create().texOffs(176, 104).addBox(-2.2F, 1.5F, -3.0F, 4.4F, 2.5F, 9.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(BomberEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        bombBay.visible = entity.hasBombs();
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
