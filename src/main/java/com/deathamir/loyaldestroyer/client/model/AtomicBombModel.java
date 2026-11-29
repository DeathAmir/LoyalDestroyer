package com.deathamir.loyaldestroyer.client.model;

import com.deathamir.loyaldestroyer.entity.AtomicBombEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class AtomicBombModel extends HierarchicalModel<AtomicBombEntity> {
    private final ModelPart root;

    public AtomicBombModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -12.0F, -3.0F, 6.0F, 24.0F, 6.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, 10.0F, -2.0F, 4.0F, 5.0F, 4.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("fin_a",
                CubeListBuilder.create().texOffs(40, 0).addBox(-7.0F, -12.0F, -1.0F, 4.0F, 7.0F, 2.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("fin_b",
                CubeListBuilder.create().texOffs(40, 0).addBox(3.0F, -12.0F, -1.0F, 4.0F, 7.0F, 2.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("fin_c",
                CubeListBuilder.create().texOffs(40, 12).addBox(-1.0F, -12.0F, -7.0F, 2.0F, 7.0F, 4.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("fin_d",
                CubeListBuilder.create().texOffs(40, 12).addBox(-1.0F, -12.0F, 3.0F, 2.0F, 7.0F, 4.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(AtomicBombEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.xRot = (float) Math.toRadians(180.0);
    }

    @Override
    public ModelPart root() {
        return root;
    }
}
