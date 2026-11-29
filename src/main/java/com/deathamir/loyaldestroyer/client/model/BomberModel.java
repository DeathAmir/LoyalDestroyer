package com.deathamir.loyaldestroyer.client.model;

import com.deathamir.loyaldestroyer.entity.BomberEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartPose;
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

        root.addOrReplaceChild("fuselage",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -22.0F, 8.0F, 6.0F, 44.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("wings",
                CubeListBuilder.create().texOffs(0, 52).addBox(-32.0F, -1.0F, -7.0F, 64.0F, 2.0F, 17.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(0, 76).addBox(-13.0F, -1.0F, 13.0F, 26.0F, 2.0F, 8.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("fin",
                CubeListBuilder.create().texOffs(70, 52).addBox(-2.0F, -8.0F, 14.0F, 4.0F, 9.0F, 7.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("engine_left",
                CubeListBuilder.create().texOffs(70, 70).addBox(-18.0F, 1.0F, -2.0F, 5.0F, 4.0F, 12.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("engine_right",
                CubeListBuilder.create().texOffs(70, 70).addBox(13.0F, 1.0F, -2.0F, 5.0F, 4.0F, 12.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("bomb",
                CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 3.0F, -5.0F, 4.0F, 4.0F, 10.0F),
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
