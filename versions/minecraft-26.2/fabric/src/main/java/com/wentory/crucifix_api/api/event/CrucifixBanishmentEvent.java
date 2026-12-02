package com.wentory.crucifix_api.api.event;

import com.wentory.crucifix_api.api.BanishmentOptions;
import com.wentory.crucifix_api.api.CrucifixContext;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;

/** Server lifecycle notifications on NeoForge.EVENT_BUS, including cleanup after interruption. */
public abstract class CrucifixBanishmentEvent {
    public enum EndReason { COMPLETED, RESISTED, CANCELED, OWNER_UNAVAILABLE, TARGET_UNAVAILABLE, DIMENSION_CHANGED, SERVER_STOPPED }
    private final UUID id;
    private final CrucifixContext context;
    private final LivingEntity target;
    private final BanishmentOptions options;
    protected CrucifixBanishmentEvent(UUID id, CrucifixContext context, LivingEntity target, BanishmentOptions options) {
        this.id = id; this.context = context; this.target = target; this.options = options;
    }
    public UUID id() { return id; }
    public CrucifixContext context() { return context; }
    public LivingEntity target() { return target; }
    public BanishmentOptions options() { return options; }

    public static final class Start extends CrucifixBanishmentEvent {
        private boolean canceled;
        public void setCanceled(boolean canceled) { this.canceled = canceled; }
        public boolean isCanceled() { return canceled; }
        public Start(UUID id, CrucifixContext context, LivingEntity target, BanishmentOptions options) { super(id, context, target, options); }
    }
    public enum Stage { SUCCESS_STARTED, FAILURE_STARTED, TURNED_RED, CHAINS_BROKEN, ABSORPTION_STARTED }

    public static final class Phase extends CrucifixBanishmentEvent {
        private final Stage stage;

        public Phase(UUID id, CrucifixContext context, LivingEntity target, BanishmentOptions options, Stage stage) {
            super(id, context, target, options);
            this.stage = stage;
        }

        public Stage stage() { return stage; }
    }

    /** Target movement/AI/gravity/invulnerability have been restored before this event fires. */
    public static final class End extends CrucifixBanishmentEvent {
        private final EndReason reason;
        public End(UUID id, CrucifixContext context, LivingEntity target, BanishmentOptions options, EndReason reason) {
            super(id, context, target, options); this.reason = reason;
        }
        public EndReason reason() { return reason; }
    }
}
