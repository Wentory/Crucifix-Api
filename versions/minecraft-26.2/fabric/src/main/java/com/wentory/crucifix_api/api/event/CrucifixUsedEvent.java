package com.wentory.crucifix_api.api.event;

import com.wentory.crucifix_api.api.CrucifixContext;
import com.wentory.crucifix_api.api.CrucifixResult;

/** Fired on NeoForge.EVENT_BUS after a handled interaction and its durability/cooldown have been applied. */
public final class CrucifixUsedEvent {
    private final CrucifixContext context;
    private final CrucifixResult result;
    public CrucifixUsedEvent(CrucifixContext context, CrucifixResult result) { this.context = context; this.result = result; }
    public CrucifixContext context() { return context; }
    public CrucifixResult result() { return result; }
}
