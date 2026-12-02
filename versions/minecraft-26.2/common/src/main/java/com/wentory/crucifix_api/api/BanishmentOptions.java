package com.wentory.crucifix_api.api;

/** Capture settings. Setting fadeTarget enables the built-in target descent and fade on success. */
public record BanishmentOptions(int captureTicks, int visualTicks, float scale,
                                boolean freezeTarget, boolean protectTarget, boolean fadeTarget) {
    public static final BanishmentOptions DEFAULT = new BanishmentOptions(100, 180, 1, true, true, false);

    public BanishmentOptions withTiming(int captureTicks, int visualTicks) {
        return new BanishmentOptions(captureTicks, visualTicks, scale, freezeTarget, protectTarget, fadeTarget);
    }

    public BanishmentOptions withScale(float scale) {
        return new BanishmentOptions(captureTicks, visualTicks, scale, freezeTarget, protectTarget, fadeTarget);
    }

    public BanishmentOptions withTargetFrozen(boolean frozen) {
        return new BanishmentOptions(captureTicks, visualTicks, scale, frozen, protectTarget, fadeTarget);
    }

    public BanishmentOptions withDamageProtection(boolean protectedFromDamage) {
        return new BanishmentOptions(captureTicks, visualTicks, scale, freezeTarget, protectedFromDamage, fadeTarget);
    }

    public BanishmentOptions withTargetAnimation() {
        return new BanishmentOptions(captureTicks, visualTicks, scale, freezeTarget, protectTarget, true);
    }

    /** Elapsed ticks before the successful ritual enters its absorption phase. */
    public int absorptionStartTick() {
        return Math.min(captureTicks - 1, (captureTicks * 7 + 9) / 10);
    }
    public BanishmentOptions {
        if (captureTicks < 1 || captureTicks > 1200 || visualTicks < captureTicks || visualTicks > 2400)
            throw new IllegalArgumentException("Capture must be 1..1200 ticks; visuals must be capture..2400 ticks");
        if (!Float.isFinite(scale) || scale < 0.1F || scale > 8)
            throw new IllegalArgumentException("Effect scale must be finite and between 0.1 and 8");
    }
}
