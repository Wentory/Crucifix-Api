package com.wentory.crucifix_api.api;

/** Optional presentation/control settings. Completion behavior (discard, cure, release, etc.) belongs to the addon. */
public record BanishmentOptions(int captureTicks, int visualTicks, float scale,
                                boolean freezeTarget, boolean protectTarget, boolean fadeTarget) {
    public static final BanishmentOptions DEFAULT = new BanishmentOptions(100, 180, 1, true, true, true);
    public BanishmentOptions {
        if (captureTicks < 1 || captureTicks > 1200 || visualTicks < captureTicks || visualTicks > 2400)
            throw new IllegalArgumentException("Capture must be 1..1200 ticks; visuals must be capture..2400 ticks");
        if (!Float.isFinite(scale) || scale < 0.1F || scale > 8)
            throw new IllegalArgumentException("Effect scale must be finite and between 0.1 and 8");
    }
}
