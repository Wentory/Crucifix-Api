package com.wentory.crucifix_api.api.event;

import com.wentory.crucifix_api.api.CrucifixContext;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired on NeoForge.EVENT_BUS before selecting an integration. Cancellation prevents all API costs/actions. */
public final class CrucifixUseEvent extends Event implements ICancellableEvent {
    private final CrucifixContext context;
    public CrucifixUseEvent(CrucifixContext context) { this.context = context; }
    public CrucifixContext context() { return context; }
}
