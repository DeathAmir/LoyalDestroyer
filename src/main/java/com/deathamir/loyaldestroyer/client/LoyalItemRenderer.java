package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BombType;
import com.deathamir.loyaldestroyer.item.AircraftItem;
import com.deathamir.loyaldestroyer.item.BombItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the real 3D OBJ models as items (inventory, hand, ground, frames) with a slow spin animation. */
public class LoyalItemRenderer extends BlockEntityWithoutLevelRenderer {
    public LoyalItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ps, MultiBufferSource buffer,
                             int light, int overlay) {
        float millis = (float) (Util.getMillis() % 3600000L);
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        float spin = switch (context) {
            case GUI -> millis * 0.03F;
            case GROUND, FIXED -> millis * 0.015F;
            default -> 0.0F;
        };
        if (context == ItemDisplayContext.GUI) {
            ps.mulPose(Axis.XP.rotationDegrees(22.0F));
        }
        ps.mulPose(Axis.YP.rotationDegrees(spin));
        if (stack.getItem() instanceof AircraftItem aircraft) {
            renderAircraft(aircraft.type(), ps, buffer, light, millis);
        } else if (stack.getItem() instanceof BombItem bomb) {
            renderBomb(bomb.type(), ps, buffer, light, overlay);
        }
        ps.popPose();
    }

    private void renderAircraft(AircraftType type, PoseStack ps, MultiBufferSource buffer, int light, float millis) {
        ObjModel model = ObjModels.get(type.id());
        float[] c = model.centre(n -> true);
        float size = Math.max(c[3], Math.max(c[4], c[5]));
        float scale = 0.95F / size;
        ps.scale(scale, scale, scale);
        ps.translate(-c[0], -c[1], -c[2]);
        float prop = (millis * 0.9F) % 360.0F;
        AircraftModelRenderer.render(type, ps, buffer, light, new AircraftModelRenderer.Pose(prop, 0.0F, 0.0F, 0.0F),
                false, null, 0);
    }

    private void renderBomb(BombType type, PoseStack ps, MultiBufferSource buffer, int light, int overlay) {
        ObjModel model = ObjModels.get(type.id());
        float[] c = model.centre(n -> !n.equals("parachute"));
        float size = Math.max(c[3], Math.max(c[4], c[5]));
        float scale = 0.95F / size;
        ps.scale(scale, scale, scale);
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(ObjModels.texture(type.id())));
        for (ObjModel.Group g : model.groups().values()) {
            if (!g.name.equals("parachute")) {
                ObjModel.render(g, ps.last(), vc, light, OverlayTexture.NO_OVERLAY, 255, 255, 255, 255);
            }
        }
    }
}
