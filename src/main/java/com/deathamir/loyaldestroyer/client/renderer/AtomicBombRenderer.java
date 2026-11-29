package com.deathamir.loyaldestroyer.client.renderer;

import com.deathamir.loyaldestroyer.client.ExplosionRenderType;
import com.deathamir.loyaldestroyer.client.model.ObjMesh;
import com.deathamir.loyaldestroyer.entity.AtomicBombEntity;
import com.deathamir.loyaldestroyer.entity.BombKind;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class AtomicBombRenderer extends EntityRenderer<AtomicBombEntity> {
    private static final ResourceLocation FAT_MAN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "textures/entity/third_party/hbm/fat_man.png");
    private static final ResourceLocation LITTLE_BOY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "textures/entity/third_party/hbm/little_boy.png");
    private static final ResourceLocation TSAR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "textures/entity/third_party/hbm/tsar_bomba.png");
    private static final ResourceLocation GBU_57_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "textures/entity/third_party/incoming/gbu_57_mop.png");

    private final ObjMesh fatManModel;
    private final ObjMesh littleBoyModel;
    private final ObjMesh tsarModel;
    private final ObjMesh gbu57Model;

    public AtomicBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        fatManModel = ObjMesh.load(
                ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "models/third_party/hbm/fat_man.obj"), true);
        littleBoyModel = ObjMesh.load(
                ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "models/third_party/hbm/little_boy.obj"), true);
        tsarModel = ObjMesh.load(
                ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "models/third_party/hbm/tsar_bomba.obj"), true);
        gbu57Model = ObjMesh.load(
                ResourceLocation.fromNamespaceAndPath("loyaldestroyer", "models/third_party/incoming/gbu_57_mop.obj"), false);
        shadowRadius = 1.8F;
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

        BombKind kind = entity.getKind();
        ObjMesh model = switch (kind) {
            case FAT_MAN -> fatManModel;
            case LITTLE_BOY -> littleBoyModel;
            case TSAR_BOMBA -> tsarModel;
            case GBU_57_MOP -> gbu57Model;
        };

        poseStack.pushPose();
        if (kind == BombKind.GBU_57_MOP) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        } else {
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
        model.render(poseStack.last(), buffer.getBuffer(RenderType.entityCutoutNoCull(textureFor(kind))), packedLight);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private ResourceLocation textureFor(BombKind kind) {
        return switch (kind) {
            case FAT_MAN -> FAT_MAN_TEXTURE;
            case LITTLE_BOY -> LITTLE_BOY_TEXTURE;
            case TSAR_BOMBA -> TSAR_TEXTURE;
            case GBU_57_MOP -> GBU_57_TEXTURE;
        };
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
        var consumer = buffer.getBuffer(ExplosionRenderType.cloud());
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
        return textureFor(entity.getKind());
    }
}
