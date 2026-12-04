package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.entity.BombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class BombRenderer extends EntityRenderer<BombEntity> {
    public BombRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BombEntity entity) {
        return ObjModels.texture(entity.getKind().id());
    }

    @Override
    public boolean shouldRender(BombEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BombEntity entity, float entityYaw, float partial, PoseStack ps, MultiBufferSource buffer,
                       int light) {
        BombType kind = entity.getKind();
        ObjModel model = ObjModels.get(kind.id());
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(ObjModels.texture(kind.id())));
        float yaw = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        boolean chute = entity.hasChute();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        if (chute) {
            ps.mulPose(Axis.ZP.rotationDegrees((float) Math.sin((entity.tickCount + partial) * 0.07) * 4.0F));
        }
        for (ObjModel.Group g : model.groups().values()) {
            if (g.name.equals("parachute") && !chute) {
                continue;
            }
            ObjModel.render(g, ps.last(), vc, light, OverlayTexture.NO_OVERLAY, 255, 255, 255, 255);
        }
        ps.popPose();
        super.render(entity, entityYaw, partial, ps, buffer, light);
    }
}
