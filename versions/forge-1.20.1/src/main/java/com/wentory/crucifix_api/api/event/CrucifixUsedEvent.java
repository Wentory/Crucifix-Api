package com.wentory.crucifix_api.api.event;

import com.wentory.crucifix_api.api.CrucifixContext;
import com.wentory.crucifix_api.api.CrucifixResult;
import net.minecraftforge.eventbus.api.Event;

/** Fired on MinecraftForge.EVENT_BUS after a handled interaction and its durability/cooldown have been applied. */
public final class CrucifixUsedEvent extends Event {
    private final CrucifixContext context;
    private final CrucifixResult result;
    public CrucifixUsedEvent(CrucifixContext context, CrucifixResult result) { this.context = context; this.result = result; }
    public CrucifixContext context() { return context; }
    public CrucifixResult result() { return result; }
}
