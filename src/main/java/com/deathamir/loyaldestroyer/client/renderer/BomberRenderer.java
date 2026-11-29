package com.deathamir.loyaldestroyer.client.renderer;

import com.deathamir.loyaldestroyer.client.model.ObjMesh;
import com.deathamir.loyaldestroyer.entity.BomberEntity;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class BomberRenderer extends EntityRenderer<BomberEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "textures/entity/third_party/hbm/b29_0.png");
    private final ObjMesh model;

    public BomberRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = ObjMesh.load(
                ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "models/third_party/hbm/b29.obj"), true);
        shadowRadius = 12.0F;
    }

    @Override
    public void render(BomberEntity entity, float entityYaw, float partialTick,
                       com.mojang.blaze3d.vertex.PoseStack poseStack,
                       net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        poseStack.scale(9.567F, 9.567F, 9.735F);
        model.render(poseStack.last(), buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BomberEntity entity) {
        return TEXTURE;
    }
}
