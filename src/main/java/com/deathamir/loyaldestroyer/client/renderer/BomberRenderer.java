package com.deathamir.loyaldestroyer.client.renderer;

import com.deathamir.loyaldestroyer.client.LoyalDestroyerClient;
import com.deathamir.loyaldestroyer.client.model.BomberModel;
import com.deathamir.loyaldestroyer.entity.BomberEntity;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class BomberRenderer extends EntityRenderer<BomberEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "textures/entity/b29_superfortress.png");
    private final BomberModel model;

    public BomberRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new BomberModel(context.bakeLayer(LoyalDestroyerClient.BOMBER_LAYER));
        shadowRadius = 4.0F;
    }

    @Override
    public void render(BomberEntity entity, float entityYaw, float partialTick,
                       com.mojang.blaze3d.vertex.PoseStack poseStack,
                       net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        poseStack.scale(0.23F, 0.23F, 0.23F);
        model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, 0.0F, 0.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                packedLight, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BomberEntity entity) {
        return TEXTURE;
    }
}
