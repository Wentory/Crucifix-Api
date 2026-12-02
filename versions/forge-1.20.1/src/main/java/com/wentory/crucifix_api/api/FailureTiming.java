package com.wentory.crucifix_api.api;

/** Server ticks measured from the start of the failure sound. */
public final class FailureTiming {
    public static final int RED = 70;
    public static final int CHAINS_BREAK = 180;
    public static final int RELEASE = 190;
    public static final int VISUAL_END = RELEASE + com.wentory.crucifix_api.CrucifixBanishmentTiming.VISUAL_END
            - com.wentory.crucifix_api.CrucifixBanishmentTiming.CAPTURE_END;

    private FailureTiming() {}

}
