package com.deathamir.loyaldestroyer.client;

import com.deathamir.loyaldestroyer.core.AircraftSpec;
import com.deathamir.loyaldestroyer.core.AircraftType;
import com.deathamir.loyaldestroyer.core.BayLayout;
import com.deathamir.loyaldestroyer.core.BombType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

import java.util.List;

/** Draws an aircraft (animated parts + loaded bombs); shared by the entity and the 3D item renderer. */
public final class AircraftModelRenderer {
    /** Animation inputs, all in degrees except gear/door which are 0..1 fractions. */
    public record Pose(float prop, float gear, float door, float wheel) {
    }

    public static void render(AircraftType type, PoseStack ps, MultiBufferSource buf, int light, Pose pose,
                              boolean firstPerson, BombType bombKind, int bombCount) {
        AircraftSpec spec = type.spec();
        ObjModel model = ObjModels.get(type.id());
        ResourceLocation tex = ObjModels.texture(type.id());
        VertexConsumer solid = null;
        // opaque parts first, translucent glass last (separate render types are flushed one after another)
        for (int pass = 0; pass < 2; pass++) {
            boolean glassPass = pass == 1;
            if (!glassPass) {
                solid = buf.getBuffer(RenderType.entityCutoutNoCull(tex));
            } else {
                solid = buf.getBuffer(RenderType.entityTranslucent(tex));
            }
            for (AircraftSpec.Part part : spec.parts.values()) {
                if (part.glass() != glassPass) {
                    continue;
                }
                if (part.fpvOnly() && !firstPerson) {
                    continue;
                }
                if (firstPerson && hidden(spec, part.name())) {
                    continue;
                }
                ObjModel.Group g = model.group(part.name());
                if (g == null) {
                    continue;
                }
                ps.pushPose();
                apply(ps, spec, part, pose);
                ObjModel.render(g, ps.last(), solid, light, OverlayTexture.NO_OVERLAY, 255, 255, 255, 255);
                ps.popPose();
            }
            if (!glassPass && bombCount > 0 && bombKind != null) {
                renderBombs(ps, buf, light, spec, bombKind, bombCount);
            }
        }
    }

    private static void renderBombs(PoseStack ps, MultiBufferSource buf, int light, AircraftSpec spec,
                                    BombType kind, int count) {
        List<BayLayout.Slot> slots = BayLayout.slots(spec.bay, kind);
        ObjModel bomb = ObjModels.get(kind.id());
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(ObjModels.texture(kind.id())));
        for (int i = 0; i < Math.min(count, slots.size()); i++) {
            BayLayout.Slot s = slots.get(i);
            ps.pushPose();
            ps.translate(s.x(), s.y(), s.z());
            for (ObjModel.Group g : bomb.groups().values()) {
                if (!g.name.equals("parachute")) {
                    ObjModel.render(g, ps.last(), vc, light, OverlayTexture.NO_OVERLAY, 255, 255, 255, 255);
                }
            }
            ps.popPose();
        }
    }

    private static boolean hidden(AircraftSpec spec, String name) {
        for (String h : spec.hideInFirstPerson) {
            if (h.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static void apply(PoseStack ps, AircraftSpec spec, AircraftSpec.Part part, Pose pose) {
        if (part.parent() != null) {
            apply(ps, spec, spec.parts.get(part.parent()), pose);
        }
        switch (part.type()) {
            case "prop" -> rotate(ps, part, pose.prop() * (float) part.dir());
            case "gear" -> rotate(ps, part, pose.gear() * (float) part.angle());
            case "door" -> rotate(ps, part, pose.door() * (float) part.angle());
            case "wheel" -> rotate(ps, part, pose.wheel());
            default -> {
            }
        }
    }

    private static void rotate(PoseStack ps, AircraftSpec.Part part, float degrees) {
        if (part.pivot() == null || part.axis() == null || degrees == 0.0F) {
            return;
        }
        double[] p = part.pivot();
        double[] a = part.axis();
        ps.translate(p[0], p[1], p[2]);
        ps.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(degrees), (float) a[0], (float) a[1],
                (float) a[2]));
        ps.translate(-p[0], -p[1], -p[2]);
    }

    private AircraftModelRenderer() {
    }
}
