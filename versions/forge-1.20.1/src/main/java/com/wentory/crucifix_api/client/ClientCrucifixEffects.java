package com.wentory.crucifix_api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wentory.crucifix_api.CrucifixBanishmentTiming;
import com.wentory.crucifix_api.CrucifixMod;
import com.wentory.crucifix_api.api.FailureTiming;
import com.wentory.crucifix_api.network.CrucifixNetworking;
import com.wentory.crucifix_api.network.VisualPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/** Client-only presentation. Custom entity renderers may query progress() without changing server behavior. */
@EventBusSubscriber(modid = CrucifixMod.MOD_ID, value = Dist.CLIENT)
public final class ClientCrucifixEffects {
    private static final Map<UUID, VisualPayload> EFFECTS = new HashMap<>();
    private static final Map<UUID, CrucifixBlockIllumination> LIGHTS = new HashMap<>();
    private static final float RED_TRANSITION_TICKS = 30;
    private static final float RED_AFTERGLOW_TICKS = 10;
    private static final int FAILURE_BURST_TICKS = 36;
    private static final ResourceLocation CHAIN = CrucifixMod.id("textures/item/crucifix/chain.png");
    private static final ResourceLocation FAILURE_STAR = CrucifixMod.id("textures/item/crucifix/moonlight_star_normal.png");
    private static net.minecraft.client.renderer.ShaderInstance circleShader;
    private static long lastParticleTick = Long.MIN_VALUE;
    static net.minecraft.client.renderer.ShaderInstance shader() { return circleShader; }
    private ClientCrucifixEffects() {}

    public static void accept(VisualPayload payload) {
        if (!payload.active()) EFFECTS.remove(payload.id());
        else EFFECTS.put(payload.id(), payload);
    }

    /** Returns -1 when the renderer should leave the entity untouched; otherwise the capture progress 0..1. */
    public static float targetOffset(LivingEntity entity, float partial) {
        for (var payload : EFFECTS.values()) {
            if (payload.failure() || !payload.fadeTarget() || !payload.target().equals(entity.getUUID())
                    || !payload.dimension().equals(entity.level().dimension().location())) continue;
            float age = entity.level().getGameTime() - payload.startTick() + partial;
            if (age >= 0 && age < payload.captureTicks())
                return CrucifixBanishmentTiming.targetOffset(age / payload.captureTicks(), entity.getBbHeight());
        }
        return 0;
    }

    public static float progress(LivingEntity entity, float partial) {
        for (var payload : EFFECTS.values()) {
            if (!payload.fadeTarget() || !payload.target().equals(entity.getUUID())
                    || !payload.dimension().equals(entity.level().dimension().location())) continue;
            float age = entity.level().getGameTime() - payload.startTick() + partial;
            if (age >= 0 && age < payload.visualTicks()) return Math.min(1, age / payload.captureTicks());
        }
        return -1;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        EFFECTS.clear();
        LIGHTS.clear();
        lastParticleTick = Long.MIN_VALUE;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.level == null) { EFFECTS.clear(); LIGHTS.clear(); return; }
        var level = minecraft.level;
        EFFECTS.values().removeIf(p -> !p.dimension().equals(level.dimension().location()));
        long now = level.getGameTime();
        if (minecraft.isPaused() || lastParticleTick == now) return;
        lastParticleTick = now;
        var effects = EFFECTS.values().iterator();
        while (effects.hasNext()) {
            var p = effects.next();
            long age = now - p.startTick();
            if (age >= p.visualTicks() && (!p.failure() || age >= evaporationStart(p) + FAILURE_BURST_TICKS)) {
                effects.remove();
                LIGHTS.remove(p.id());
                continue;
            }
            if (age < 0 || age >= p.visualTicks()) continue;
            if (p.failure() && age >= FailureTiming.RED) continue;
            if (age < p.captureTicks() && age % 3 == 0)
                MoonlightEffects.circleStream(level, p.anchor(), MoonlightEffects.AMBIENT);
            else if (age >= p.captureTicks() + 20 && age < p.captureTicks() + 50)
                MoonlightEffects.circleStream(level, p.anchor(), MoonlightEffects.GEYSER);
            if (age == p.captureTicks() + CrucifixBanishmentTiming.MOON_FADE_START - CrucifixBanishmentTiming.CAPTURE_END)
                MoonlightEffects.crucifixBurst(level, projectionPosition(p, age));
        }
        LIGHTS.keySet().retainAll(EFFECTS.keySet());
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        var ordered = new ArrayList<>(EFFECTS.values());
        ordered.sort(Comparator.comparingDouble((VisualPayload p) -> camera.distanceToSqr(p.anchor())).reversed());
        var buffers = minecraft.renderBuffers().bufferSource();
        float partial = event.getPartialTick();
        for (var p : ordered) {
            if (!p.dimension().equals(minecraft.level.dimension().location()) || camera.distanceToSqr(p.anchor()) > 16384) continue;
            float age = minecraft.level.getGameTime() - p.startTick() + partial;
            if (age < 0) continue;
            if (p.failure()) {
                float burstAge = age - evaporationStart(p);
                if (burstAge >= 0 && burstAge < FAILURE_BURST_TICKS)
                    renderFailureBurst(p, burstAge, event, buffers);
            }
            if (age >= p.visualTicks()) continue;
            float strength = 0.55F * Mth.clamp((age - 10) / 35, 0, 1);
            float retreat = p.failure()
                    ? 1 - Mth.clamp((age - FailureTiming.RED) / RED_TRANSITION_TICKS, 0, 1)
                    : 1 - Mth.clamp((age - p.captureTicks()) / 30, 0, 1);
            int lightColor = blendColor(0x55D2FF, 0xFF3838, failureTint(p, age));
            if (strength > 0 && retreat > 0)
                LIGHTS.computeIfAbsent(p.id(), id -> new CrucifixBlockIllumination())
                        .render(p.anchor(), strength, retreat, lightColor, event.getPoseStack(), buffers, camera);
            renderEffect(p, age, event.getPoseStack(), buffers, camera);
        }
    }

    private static void renderFailureBurst(VisualPayload payload, float age, RenderLevelStageEvent event,
                                           MultiBufferSource.BufferSource buffers) {
        var pose = event.getPoseStack();
        var camera = event.getCamera();
        Vec3 origin = projectionPosition(payload, evaporationStart(payload)).subtract(camera.getPosition());
        var type = CrucifixRenderTypes.crucifixUnlit(FAILURE_STAR, true);
        var vertices = buffers.getBuffer(type);
        float progress = age / FAILURE_BURST_TICKS;
        int alpha = Math.round(255 * (1 - ease(progress)));
        for (int i = 0; i < 18; i++) {
            double y = 1 - 2 * (i + 0.5) / 18;
            double horizontal = Math.sqrt(1 - y * y);
            double angle = i * Math.PI * (3 - Math.sqrt(5));
            double distance = (0.25 + 1.65 * ease(progress)) * payload.scale() * (0.75 + (i % 4) * 0.14);
            float size = (0.09F + (i % 3) * 0.032F) * payload.scale();
            pose.pushPose();
            pose.translate(origin.x + Math.cos(angle) * horizontal * distance,
                    origin.y + y * distance, origin.z + Math.sin(angle) * horizontal * distance);
            pose.mulPose(camera.rotation());
            pose.mulPose(Axis.ZP.rotationDegrees(i * 37 + age * 2));
            int color = alpha << 24 | 0xFF4C4C;
            chainVertex(vertices, pose, new Vec3(-size, -size, 0), 0, 1, color);
            chainVertex(vertices, pose, new Vec3(size, -size, 0), 1, 1, color);
            chainVertex(vertices, pose, new Vec3(size, size, 0), 1, 0, color);
            chainVertex(vertices, pose, new Vec3(-size, size, 0), 0, 0, color);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void renderEffect(VisualPayload p, float age, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        float authoredAge = authoredAge(p, age);
        float redness = failureTint(p, age);
        var shader = CrucifixIrisCompatibility.useCompatibleRenderer() ? null : circleShader;
        int tint = blendColor(shader == null ? 0x93EFFF : 0xFFFFFF, 0xFF3838, redness);
        pose.pushPose();
        try {
            pose.translate(p.anchor().x - camera.x, p.anchor().y - camera.y + 0.04, p.anchor().z - camera.z);
            float growth = p.scale();
            pose.scale(growth, p.scale(), growth);
            pose.mulPose(Axis.YP.rotationDegrees(age * 0.25F));
            CrucifixCircleModel.INSTANCE.render(pose, buffers, authoredAge / 20, false, shader, false, true, false, tint);
            CrucifixCircleModel.INSTANCE.render(pose, buffers, authoredAge / 20, false, shader, true, true, false, tint);
        } finally { pose.popPose(); }
        Vec3 direction = new Vec3(p.anchor().x - p.projection().x, 0, p.anchor().z - p.projection().z).normalize();
        Vec3 projection = projectionPosition(p, age);
        float evaporation = 1 - CrucifixBanishmentTiming.fade(authoredAge, CrucifixBanishmentTiming.MOON_FADE_START, CrucifixBanishmentTiming.MOON_FADE_TICKS);
        pose.pushPose();
        try {
            pose.translate(projection.x - camera.x, projection.y - camera.y, projection.z - camera.z);
            float scale = 0.85F * p.scale() * (1 + evaporation * 0.65F);
            pose.scale(scale, scale, scale);
            float yaw = (float) Math.toDegrees(Math.atan2(direction.x, direction.z));
            pose.mulPose(Axis.YP.rotationDegrees(yaw + Mth.sin(age * 0.04F) * 12));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.065F) * 5));
            CrucifixProjectionModel.INSTANCE.render(pose, buffers, evaporation, blendColor(0xFFFFFF, 0xFF3838, redness));
        } finally { pose.popPose(); }
        if (age < p.captureTicks() && !p.target().equals(VisualPayload.NO_ENTITY)) {
            float breaking = p.failure() ? Mth.clamp((age - FailureTiming.CHAINS_BREAK) / 7, 0, 1) : 0;
            if (breaking < 1) renderChains(p, chainTarget(p, age), pose, buffers, camera, age, tint, breaking);
        }
    }

    private static float evaporationStart(VisualPayload payload) {
        float phase = (float) (CrucifixBanishmentTiming.MOON_FADE_START - CrucifixBanishmentTiming.CAPTURE_END)
                / (CrucifixBanishmentTiming.VISUAL_END - CrucifixBanishmentTiming.CAPTURE_END);
        return payload.captureTicks() + phase * (payload.visualTicks() - payload.captureTicks());
    }

    private static float authoredAge(VisualPayload payload, float age) {
        if (age < payload.captureTicks())
            return age / payload.captureTicks() * CrucifixBanishmentTiming.CAPTURE_END;
        return CrucifixBanishmentTiming.CAPTURE_END
                + (age - payload.captureTicks()) / Math.max(1, payload.visualTicks() - payload.captureTicks())
                * (CrucifixBanishmentTiming.VISUAL_END - CrucifixBanishmentTiming.CAPTURE_END);
    }

    private static float failureTint(VisualPayload payload, float age) {
        return payload.failure() ? ease((age - FailureTiming.RED) / RED_TRANSITION_TICKS) : 0;
    }

    private static float ease(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static int blendColor(int from, int to, float progress) {
        int red = Math.round(Mth.lerp(progress, from >> 16 & 255, to >> 16 & 255));
        int green = Math.round(Mth.lerp(progress, from >> 8 & 255, to >> 8 & 255));
        int blue = Math.round(Mth.lerp(progress, from & 255, to & 255));
        return red << 16 | green << 8 | blue;
    }

    private static Vec3 projectionPosition(VisualPayload p, float age) {
        Vec3 direction = new Vec3(p.anchor().x - p.projection().x, 0, p.anchor().z - p.projection().z).normalize();
        float arrival = Mth.clamp(age / 15, 0, 1);
        return p.projection().add(direction.add(0, 0.3, 0).scale(arrival * arrival * (3 - 2 * arrival)));
    }

    private static Vec3 chainTarget(VisualPayload p, float age) {
        for (var entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity.getUUID().equals(p.target()))
                return entity.position().add(0, entity.getBbHeight() * 0.6
                        + (!p.failure() && p.fadeTarget()
                        ? CrucifixBanishmentTiming.targetOffset(age / p.captureTicks(), entity.getBbHeight()) : 0), 0);
        }
        return p.anchor().add(0, 1.2 * p.scale(), 0);
    }

    private static void renderChains(VisualPayload p, Vec3 top, PoseStack pose,
                                     MultiBufferSource.BufferSource buffers, Vec3 camera,
                                     float age, int tint, float breaking) {
        RenderType type = CrucifixRenderTypes.crucifixUnlit(CHAIN, breaking > 0);
        VertexConsumer consumer = buffers.getBuffer(type);
        double segmentLength = 0.09 * 2 * 48 / 3 * p.scale();
        float tension = p.failure()
                ? ease((age - FailureTiming.RED) / (RED_TRANSITION_TICKS + RED_AFTERGLOW_TICKS))
                : 0;
        for (Vec3 anchor : CrucifixCircleModel.INSTANCE.chainAnchors(age * 0.25F)) {
            Vec3 bottom = p.anchor().add(anchor.scale(p.scale()));
            Vec3 delta = bottom.subtract(top);
            double length = delta.length();
            if (length < 0.001) continue;
            Vec3 width = delta.cross(camera.subtract(top));
            if (width.lengthSqr() < 0.00001) width = delta.cross(new Vec3(0, 1, 0));
            if (width.lengthSqr() < 0.00001) width = delta.cross(new Vec3(1, 0, 0));
            width = width.normalize().scale(0.09 * p.scale());
            double phase = age * 0.015;
            double uvStart = (1 - (phase - Math.floor(phase))) % 1;
            double uvEnd = uvStart + length / segmentLength;
            for (int segment = 0; segment < (int) Math.ceil(uvEnd); segment++) {
                double from = Math.max(uvStart, segment);
                double to = Math.min(uvEnd, segment + 1);
                if (to - from <= 0.000001) continue;
                Vec3 drift = anchor.scale(breaking * (0.1 + segment * 0.055))
                        .add(0, -breaking * breaking * (0.1 + segment * 0.03), 0);
                double firstProgress = (from - uvStart) * segmentLength / length;
                double lastProgress = (to - uvStart) * segmentLength / length;
                Vec3 first = chainPoint(top, bottom, width, firstProgress, age, anchor, tension)
                        .add(drift).subtract(camera);
                Vec3 last = chainPoint(top, bottom, width, lastProgress, age, anchor, tension)
                        .add(drift).subtract(camera);
                int color = Math.round(255 * (1 - breaking)) << 24 | tint;
                chainVertex(consumer, pose, first.subtract(width), 0, (float) (from - segment), color);
                chainVertex(consumer, pose, first.add(width), 1, (float) (from - segment), color);
                chainVertex(consumer, pose, last.add(width), 1, (float) (to - segment), color);
                chainVertex(consumer, pose, last.subtract(width), 0, (float) (to - segment), color);
            }
        }
        buffers.endBatch(type);
    }

    private static Vec3 chainPoint(Vec3 top, Vec3 bottom, Vec3 width, double progress,
                                   float age, Vec3 anchor, float tension) {
        Vec3 point = top.lerp(bottom, progress);
        double wave = Math.sin(age * 2.1 + progress * 10 + anchor.x * 4 + anchor.z * 3);
        return point.add(width.scale(0.45 * tension * wave * Math.sin(Math.PI * progress)));
    }

    private static void chainVertex(VertexConsumer consumer, PoseStack pose, Vec3 point, float u, float v, int color) {
        consumer.vertex(pose.last().pose(), (float) point.x, (float) point.y, (float) point.z)
                .uv(u, v).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    @EventBusSubscriber(modid = CrucifixMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> CrucifixNetworking.bindClient(ClientCrucifixEffects::accept));
        }
        @SubscribeEvent public static void shaders(net.minecraftforge.client.event.RegisterShadersEvent event)
                throws java.io.IOException {
            event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(),
                    CrucifixMod.id("crucifix_circle"), com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR),
                    shader -> circleShader = shader);
        }

        @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(CrucifixCircleModel.INSTANCE);
            event.registerReloadListener(CrucifixProjectionModel.INSTANCE);
        }
    }
}
