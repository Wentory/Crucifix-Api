package com.wentory.crucifix_api.api.event;

import com.wentory.crucifix_api.api.CrucifixContext;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.Cancelable;

/** Fired on MinecraftForge.EVENT_BUS before selecting an integration. Cancellation prevents all API costs/actions. */
@Cancelable
    public final class CrucifixUseEvent extends Event {
    private final CrucifixContext context;
    public CrucifixUseEvent(CrucifixContext context) { this.context = context; }
    public CrucifixContext context() { return context; }
}
