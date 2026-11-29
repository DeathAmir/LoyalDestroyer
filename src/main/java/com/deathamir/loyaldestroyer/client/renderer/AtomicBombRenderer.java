package com.deathamir.loyaldestroyer.client.renderer;

import com.deathamir.loyaldestroyer.client.LoyalDestroyerClient;
import com.deathamir.loyaldestroyer.client.model.AtomicBombModel;
import com.deathamir.loyaldestroyer.entity.AtomicBombEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class AtomicBombRenderer extends EntityRenderer<AtomicBombEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/block/iron_block.png");
    private final AtomicBombModel model;

    public AtomicBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new AtomicBombModel(context.bakeLayer(LoyalDestroyerClient.BOMB_LAYER));
        shadowRadius = 0.45F;
    }

    @Override
    public void render(AtomicBombEntity entity, float entityYaw, float partialTick,
                       com.mojang.blaze3d.vertex.PoseStack poseStack,
                       net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        if (entity.isDetonated()) {
            return;
        }
        poseStack.pushPose();
        poseStack.scale(0.72F, 0.72F, 0.72F);
        model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, 0.0F, 0.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                packedLight, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(AtomicBombEntity entity) {
        return TEXTURE;
    }
}
