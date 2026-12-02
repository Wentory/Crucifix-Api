package com.wentory.crucifix_api.api.event;

import com.wentory.crucifix_api.api.CrucifixContext;

/** Fired on NeoForge.EVENT_BUS before selecting an integration. Cancellation prevents all API costs/actions. */
public final class CrucifixUseEvent {
    private boolean canceled;
    public void setCanceled(boolean canceled) { this.canceled = canceled; }
    public boolean isCanceled() { return canceled; }
    private final CrucifixContext context;
    public CrucifixUseEvent(CrucifixContext context) { this.context = context; }
    public CrucifixContext context() { return context; }
}
