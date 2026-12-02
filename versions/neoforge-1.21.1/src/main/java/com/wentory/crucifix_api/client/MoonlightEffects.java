package com.wentory.crucifix_api.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class MoonlightEffects {
    static final float PULSE_CHANCE = 0.25F;
    static final float FADE_IN_TICKS = 4;
    static final Profile AMBIENT = new Profile(1, 0.09, 0.008, 0.11F, 80, 30, 0.985, 0.004, 0, 24);
    static final double AMBIENT_SOURCE_RADIUS = 2.7;
    static final double AMBIENT_FADE_END_MIN = 2;
    static final double AMBIENT_FADE_END_MAX = 4;
    static final float ROTATION_CHANCE = 0.25F;
    static final float ROTATION_DEGREES_PER_SECOND = 10;
    static final Profile GEYSER = new Profile(8, 0.62, 0.04, 0.12F, 45, 15, 0.95, 0.003, 0.0015, 12);
    static final double GEYSER_FADE_START_MIN = 2;
    static final double GEYSER_FADE_START_MAX = 3;
    static final double GEYSER_FADE_END_MIN = 3;
    static final double GEYSER_FADE_END_MAX = 6;
    static final Profile CRUCIFIX = new Profile(12, 0, 0.10, 0.09F, 30, 20, 0.91, 0, 0, 18);
    private static final double CIRCLE_SOURCE_RADIUS = 2.0;
    private static final RandomSource RANDOM = RandomSource.create();
    record Profile(int count, double upwardSpeed, double outwardSpeed, float size,
                   int lifeMin, int lifeVariation, double drag, double drift, double spreadAcceleration,
                   float fadeOutTicks) {}

    static void circleStream(ClientLevel level, Vec3 anchor, Profile profile) {
        for (int i = 0; i < profile.count(); i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double radius = Math.sqrt(RANDOM.nextDouble())
                    * (profile == AMBIENT ? AMBIENT_SOURCE_RADIUS : CIRCLE_SOURCE_RADIUS);
            Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 position = anchor.add(0, 0.12, 0).add(outward.scale(radius));
            Vec3 velocity = outward.scale(profile.outwardSpeed() * 0.15 * variation())
                    .add(0, profile.upwardSpeed() * variation(), 0);
            spawn(level, position, velocity, outward, profile, false);
        }
    }

    private static double variation() { return 0.8 + RANDOM.nextDouble() * 0.4; }

    static void crucifixBurst(ClientLevel level, Vec3 center, boolean failure) {
        for (int i = 0; i < CRUCIFIX.count(); i++) {
            double y = RANDOM.nextDouble() * 2 - 1;
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double horizontal = Math.sqrt(1 - y * y);
            Vec3 direction = new Vec3(horizontal * Math.cos(angle), y, horizontal * Math.sin(angle));
            Vec3 position = center.add(direction.scale(0.2 * Math.cbrt(RANDOM.nextDouble())));
            Vec3 velocity = direction.scale(CRUCIFIX.outwardSpeed() * variation());
            spawn(level, position, velocity, Vec3.ZERO, CRUCIFIX, failure);
        }
    }

    private static void spawn(ClientLevel level, Vec3 position, Vec3 velocity, Vec3 outward, Profile profile, boolean failure) {
        Minecraft.getInstance().particleEngine.add(new MoonlightParticle(level, position, velocity, outward, profile, failure));
    }

}
