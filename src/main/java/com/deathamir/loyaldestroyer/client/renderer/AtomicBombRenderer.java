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
            if (entity.isNuclear()) {
                renderCloud(entity, poseStack, buffer, packedLight, partialTick);
            }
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

    private void renderCloud(AtomicBombEntity entity, com.mojang.blaze3d.vertex.PoseStack poseStack,
                             net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight,
                             float partialTick) {
        float age = entity.getVisualAge() + partialTick;
        float progress = Math.min(1.0F, age / 95.0F);
        float scale = (0.8F + progress * 1.8F) * entity.getCloudScale();
        poseStack.pushPose();
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        var pose = poseStack.last();
        var consumer = buffer.getBuffer(com.deathamir.loyaldestroyer.client.ExplosionRenderType.cloud());
        drawCloudQuad(consumer, pose, -9.0F * scale, 4.0F * scale, 9.0F * scale,
                12.0F * scale, 0.0F, 1.0F, 0.0F, 1.0F, 210);
        drawCloudQuad(consumer, pose, -2.7F * scale, -2.0F * scale, 2.7F * scale,
                15.0F * scale, 0.0F, 1.0F, 0.0F, 1.0F, 175);
        poseStack.popPose();
    }

    private void drawCloudQuad(com.mojang.blaze3d.vertex.VertexConsumer consumer,
                               com.mojang.blaze3d.vertex.PoseStack.Pose pose,
                               float left, float bottom, float right, float top,
                               float minU, float maxU, float minV, float maxV, int alpha) {
        consumer.addVertex(pose, left, bottom, 0.0F).setColor(255, 255, 255, alpha)
                .setUv(minU, maxV).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(15728880).setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, right, bottom, 0.0F).setColor(255, 255, 255, alpha)
                .setUv(maxU, maxV).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(15728880).setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, right, top, 0.0F).setColor(255, 255, 255, alpha)
                .setUv(maxU, minV).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(15728880).setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, left, top, 0.0F).setColor(255, 255, 255, alpha)
                .setUv(minU, minV).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(15728880).setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(AtomicBombEntity entity) {
        return TEXTURE;
    }
}
