package com.wentory.crucifix_api.api;

/** Invoked only on the server thread. Return PASS to allow lower-priority integrations to try. */
@FunctionalInterface
public interface CrucifixInteraction {
    CrucifixResult interact(CrucifixContext context);
}
