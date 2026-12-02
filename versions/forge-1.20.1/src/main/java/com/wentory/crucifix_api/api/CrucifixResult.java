package com.wentory.crucifix_api.api;

import java.util.Objects;

/** An integration performs its action and returns the cost and cooldown to apply once. */
public record CrucifixResult(Outcome outcome, int durabilityCost, int cooldownTicks) {
    public enum Outcome { PASS, SUCCESS, RESISTED }
    public static final CrucifixResult PASS = new CrucifixResult(Outcome.PASS, 0, 0);

    public CrucifixResult {
        Objects.requireNonNull(outcome);
        if (durabilityCost < 0 || cooldownTicks < 0 || cooldownTicks > 72000)
            throw new IllegalArgumentException("Costs must be nonnegative; cooldown must be at most one hour");
        if (outcome == Outcome.PASS && (durabilityCost != 0 || cooldownTicks != 0))
            throw new IllegalArgumentException("PASS cannot spend durability or start a cooldown");
    }
    public boolean handled() { return outcome != Outcome.PASS; }
    public boolean successful() { return outcome == Outcome.SUCCESS; }
    public static CrucifixResult success(int cost, int cooldown) { return new CrucifixResult(Outcome.SUCCESS, cost, cooldown); }
    public static CrucifixResult resisted(int cost, int cooldown) { return new CrucifixResult(Outcome.RESISTED, cost, cooldown); }
}
