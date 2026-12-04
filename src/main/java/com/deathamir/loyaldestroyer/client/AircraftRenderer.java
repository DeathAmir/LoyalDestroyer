package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftSpec;
import com.deathamir.loyaldestroyer.entity.AircraftEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AircraftRenderer extends EntityRenderer<AircraftEntity> {
    public AircraftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AircraftEntity entity) {
        return ObjModels.texture(entity.aircraftType().id());
    }

    @Override
    public boolean shouldRender(AircraftEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBox().inflate(48.0, 20.0, 48.0));
    }

    @Override
    public void render(AircraftEntity entity, float entityYaw, float partial, PoseStack ps,
                       MultiBufferSource buffer, int light) {
        AircraftSpec spec = entity.spec();
        Minecraft mc = Minecraft.getInstance();
        boolean fpv = mc.options.getCameraType().isFirstPerson() && mc.player != null
                && mc.player.getVehicle() == entity;
        float yaw = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        float roll = Mth.lerp(partial, entity.rollO, entity.roll);

        ps.pushPose();
        ps.translate(0.0, spec.pivotY, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.ZP.rotationDegrees(roll));
        ps.translate(0.0, -spec.pivotY, 0.0);
        AircraftModelRenderer.Pose pose = new AircraftModelRenderer.Pose(
                Mth.rotLerp(partial, entity.propAngleO, entity.propAngle),
                Mth.lerp(partial, entity.gearAnimO, entity.gearAnim),
                Mth.lerp(partial, entity.doorAnimO, entity.doorAnim),
                Mth.rotLerp(partial, entity.wheelAngleO, entity.wheelAngle));
        AircraftModelRenderer.render(entity.aircraftType(), ps, buffer, light, pose, fpv,
                entity.getBombKind(), entity.getBombCount());
        ps.popPose();
        super.render(entity, entityYaw, partial, ps, buffer, light);
    }
}
