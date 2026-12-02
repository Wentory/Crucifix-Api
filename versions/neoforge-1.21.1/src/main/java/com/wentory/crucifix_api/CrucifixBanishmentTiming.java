package com.wentory.crucifix_api;

/** Server ticks shared by the gameplay timer and the visual outro. */
public final class CrucifixBanishmentTiming {
    public static final int CAPTURE_END = 100;
    public static final int SHINE_FADE_TICKS = 10;
    public static final int OUTER_FADE_START = CAPTURE_END;
    public static final int CIRCLE_FADE_TICKS = 14;
    public static final int INNER_FADE_START = CAPTURE_END + 4;
    public static final int MOON_FADE_START = INNER_FADE_START + CIRCLE_FADE_TICKS;
    public static final int MOON_FADE_TICKS = 30;
    public static final int VISUAL_END = MOON_FADE_START + MOON_FADE_TICKS;
    public static final int LIGHT_END = VISUAL_END + 40;

    private CrucifixBanishmentTiming() {}

    /** Visual motion used for a successful capture, in world-space Y. */
    public static float targetOffset(float progress, float height) {
        float authoredTicks = progress * CAPTURE_END;
        float rise = 0.6F * smooth((authoredTicks - 60) / 10);
        float sink = smooth((authoredTicks - 70) / 30);
        return rise - sink * (height + rise);
    }

    private static float smooth(float progress) {
        float t = Math.max(0, Math.min(1, progress));
        return t * t * (3 - 2 * t);
    }

    public static float fade(float age, int start, int duration) {
        return 1 - Math.max(0, Math.min(1, (age - start) / duration));
    }
}
