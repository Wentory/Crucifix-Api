package com.wentory.crucifix_api.api.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

public final class CrucifixEvents {
    public static final Event<Use> USE = EventFactory.createArrayBacked(Use.class, listeners -> event -> {
        for (Use listener : listeners) listener.onUse(event);
    });
    public static final Event<Used> USED = EventFactory.createArrayBacked(Used.class, listeners -> event -> {
        for (Used listener : listeners) listener.onUsed(event);
    });
    public static final Event<Banishment> BANISHMENT = EventFactory.createArrayBacked(Banishment.class, listeners -> event -> {
        for (Banishment listener : listeners) listener.onBanishment(event);
    });

    private CrucifixEvents() {}
    @FunctionalInterface public interface Use { void onUse(CrucifixUseEvent event); }
    @FunctionalInterface public interface Used { void onUsed(CrucifixUsedEvent event); }
    @FunctionalInterface public interface Banishment { void onBanishment(CrucifixBanishmentEvent event); }
}
