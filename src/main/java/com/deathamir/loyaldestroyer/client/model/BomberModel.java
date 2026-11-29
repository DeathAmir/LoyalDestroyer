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
    private final ModelPart[] propellers = new ModelPart[4];

    public BomberModel(ModelPart root) {
        this.root = root;
        bombBay = root.getChild("bomb_bay");
        propellers[0] = root.getChild("propeller_left_outer");
        propellers[1] = root.getChild("propeller_left_inner");
        propellers[2] = root.getChild("propeller_right_inner");
        propellers[3] = root.getChild("propeller_right_outer");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("main_fuselage",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.2F, -3.2F, -25.0F, 8.4F, 6.4F, 49.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("nose_cone",
                CubeListBuilder.create().texOffs(0, 64).addBox(-3.2F, -2.6F, -34.0F, 6.4F, 5.2F, 13.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("rear_fuselage",
                CubeListBuilder.create().texOffs(0, 88).addBox(-3.0F, -2.5F, 19.0F, 6.0F, 5.0F, 12.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_inner_wing",
                CubeListBuilder.create().texOffs(112, 0).addBox(-27.0F, -1.8F, -8.0F, 23.0F, 3.2F, 27.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_inner_wing",
                CubeListBuilder.create().texOffs(112, 0).addBox(4.0F, -1.8F, -8.0F, 23.0F, 3.2F, 27.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_outer_wing",
                CubeListBuilder.create().texOffs(112, 64).addBox(-40.0F, -1.3F, -1.0F, 14.0F, 2.4F, 22.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_outer_wing",
                CubeListBuilder.create().texOffs(112, 64).addBox(26.0F, -1.3F, -1.0F, 14.0F, 2.4F, 22.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_engine_outer",
                CubeListBuilder.create().texOffs(0, 112).addBox(-32.0F, -3.0F, -10.0F, 6.0F, 6.0F, 18.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_engine_inner",
                CubeListBuilder.create().texOffs(48, 112).addBox(-19.0F, -3.2F, -11.0F, 6.5F, 6.4F, 19.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_inner",
                CubeListBuilder.create().texOffs(48, 112).addBox(12.5F, -3.2F, -11.0F, 6.5F, 6.4F, 19.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_outer",
                CubeListBuilder.create().texOffs(0, 112).addBox(26.0F, -3.0F, -10.0F, 6.0F, 6.0F, 18.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_engine_cowling_1",
                CubeListBuilder.create().texOffs(0, 144).addBox(-32.8F, -3.7F, -8.0F, 7.6F, 1.0F, 14.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_engine_cowling_2",
                CubeListBuilder.create().texOffs(48, 144).addBox(-19.8F, -3.9F, -9.0F, 8.0F, 1.0F, 15.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_cowling_1",
                CubeListBuilder.create().texOffs(0, 144).addBox(25.2F, -3.7F, -8.0F, 7.6F, 1.0F, 14.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_engine_cowling_2",
                CubeListBuilder.create().texOffs(48, 144).addBox(11.8F, -3.9F, -9.0F, 8.0F, 1.0F, 15.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("cockpit_upper",
                CubeListBuilder.create().texOffs(0, 176).addBox(-3.0F, -5.0F, -26.0F, 6.0F, 2.4F, 9.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("cockpit_glass",
                CubeListBuilder.create().texOffs(32, 176).addBox(-2.5F, -5.6F, -24.0F, 5.0F, 1.2F, 5.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_cheek",
                CubeListBuilder.create().texOffs(64, 176).addBox(-4.0F, -3.8F, -25.0F, 1.2F, 2.0F, 7.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_cheek",
                CubeListBuilder.create().texOffs(64, 176).addBox(2.8F, -3.8F, -25.0F, 1.2F, 2.0F, 7.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("vertical_tail",
                CubeListBuilder.create().texOffs(96, 176).addBox(-1.4F, -10.0F, 21.0F, 2.8F, 12.0F, 8.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("left_tailplane",
                CubeListBuilder.create().texOffs(112, 112).addBox(-13.0F, -2.0F, 21.0F, 13.0F, 2.0F, 7.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_tailplane",
                CubeListBuilder.create().texOffs(112, 112).addBox(0.0F, -2.0F, 21.0F, 13.0F, 2.0F, 7.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("bomb_bay",
                CubeListBuilder.create().texOffs(160, 112).addBox(-2.4F, 3.0F, -1.0F, 4.8F, 4.0F, 13.0F),
                PartPose.ZERO);

        addPropeller(root, "propeller_left_outer", -29.0F);
        addPropeller(root, "propeller_left_inner", -16.0F);
        addPropeller(root, "propeller_right_inner", 16.0F);
        addPropeller(root, "propeller_right_outer", 29.0F);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void addPropeller(PartDefinition root, String name, float x) {
        root.addOrReplaceChild(name,
                CubeListBuilder.create()
                        .texOffs(208, 0).addBox(-0.65F, -7.0F, -12.0F, 1.3F, 6.0F, 0.8F)
                        .texOffs(208, 0).addBox(-0.65F, 1.0F, -12.0F, 1.3F, 6.0F, 0.8F)
                        .texOffs(224, 0).addBox(-1.2F, -1.2F, -12.4F, 2.4F, 2.4F, 1.6F),
                PartPose.offset(x, -0.8F, -10.0F));
    }

    @Override
    public void setupAnim(BomberEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        bombBay.visible = entity.hasBombs();
        float spin = ageInTicks * 1.35F;
        for (int i = 0; i < propellers.length; i++) {
            propellers[i].zRot = spin * (i % 2 == 0 ? 1.0F : -1.0F);
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
