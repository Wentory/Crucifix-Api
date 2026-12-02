package com.wentory.crucifix_api.api;

import com.wentory.crucifix_api.CrucifixMod;
import com.wentory.crucifix_api.api.event.CrucifixBanishmentEvent;
import com.wentory.crucifix_api.api.event.CrucifixBanishmentEvent.EndReason;
import com.wentory.crucifix_api.network.CrucifixNetworking;
import com.wentory.crucifix_api.network.VisualPayload;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import com.wentory.crucifix_api.api.event.CrucifixEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Optional timed capture. A target is never discarded unless the integration's completion callback does it. */
public final class CrucifixBanishments {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Set<LivingEntity> STARTING = new HashSet<>();
    private CrucifixBanishments() {}

    public static Optional<UUID> start(CrucifixContext context, LivingEntity target, BanishmentOptions options,
                                        Consumer<LivingEntity> completed) {
        return start(context, target, options, completed, false);
    }

    /** Plays the resistance scene and restores the target at release. */
    public static Optional<UUID> startFailure(CrucifixContext context, LivingEntity target, float scale) {
        return start(context, target, new BanishmentOptions(FailureTiming.RELEASE, FailureTiming.VISUAL_END,
                scale, true, true, false), ignored -> {}, true);
    }

    private static Optional<UUID> start(CrucifixContext context, LivingEntity target, BanishmentOptions options,
                                        Consumer<LivingEntity> completed, boolean failure) {
        Objects.requireNonNull(context); Objects.requireNonNull(target); Objects.requireNonNull(options); Objects.requireNonNull(completed);
        ServerLevel level = context.level();
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Banishment must start on the server thread");
        if (!context.player().isAlive() || !target.isAlive() || target.level() != level || isActive(target)) return Optional.empty();
        UUID id = UUID.randomUUID();
        if (!STARTING.add(target)) return Optional.empty();
        try {
            var start = new CrucifixBanishmentEvent.Start(id, context, target, options);
            CrucifixEvents.BANISHMENT.invoker().onBanishment(start);
            if (start.isCanceled()) return Optional.empty();
            if (!target.isAlive() || target.level() != level || !context.player().isAlive() || isActive(target)) return Optional.empty();
            var session = new Session(id, context, target, options, completed, failure);
            SESSIONS.put(id, session);
            try {
                session.freeze();
                CrucifixVisuals.play(level, session.payload);
                session.phase(failure ? CrucifixBanishmentEvent.Stage.FAILURE_STARTED
                        : CrucifixBanishmentEvent.Stage.SUCCESS_STARTED);
                return Optional.of(id);
            } catch (RuntimeException | Error error) {
                end(session, EndReason.CANCELED);
                throw error;
            }
        } finally { STARTING.remove(target); }
    }

    public static boolean isActive(Entity target) {
        return SESSIONS.values().stream().anyMatch(s -> s.target == target);
    }

    /** Cancel only a session belonging to this server; restores the original target state. */
    public static boolean cancel(MinecraftServer server, UUID id) {
        if (!server.isSameThread()) throw new IllegalStateException("Banishment cancellation must run on the server thread");
        var session = SESSIONS.get(id);
        if (session == null || session.level.getServer() != server) return false;
        end(session, EndReason.CANCELED);
        return true;
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(CrucifixBanishments::tick);
        EntityTrackingEvents.START_TRACKING.register(CrucifixBanishments::tracking);
        ServerLifecycleEvents.SERVER_STOPPING.register(CrucifixBanishments::stopping);
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> entityLeft(entity));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> recover(entity));
    }

    private static void tick(MinecraftServer server) {
        for (var session : List.copyOf(SESSIONS.values())) {
            if (SESSIONS.get(session.id) != session) continue;
            if (session.level.getServer() != server) continue;
            var owner = session.context.player();
            if (!owner.isAlive() || server.getPlayerList().getPlayer(owner.getUUID()) != owner)
                end(session, EndReason.OWNER_UNAVAILABLE);
            else if (!session.target.isAlive() || session.target.isRemoved()) end(session, EndReason.TARGET_UNAVAILABLE);
            else if (owner.level() != session.level || session.target.level() != session.level) end(session, EndReason.DIMENSION_CHANGED);
            else session.tick();
        }
    }
    private static void tracking(Entity target, ServerPlayer player) {
        for (var session : SESSIONS.values()) {
            if (session.target == target) CrucifixNetworking.sendTo(player, session.payload);
        }
    }
    private static void stopping(MinecraftServer server) {
        for (var session : List.copyOf(SESSIONS.values()))
            if (session.level.getServer() == server) end(session, EndReason.SERVER_STOPPED);
    }

    private static void entityLeft(Entity entity) {
        for (var session : List.copyOf(SESSIONS.values()))
            if (session.target == entity) end(session, EndReason.TARGET_UNAVAILABLE);
    }

    private static void recover(Entity entity) {
        if (entity instanceof LivingEntity target && !isActive(target)) restoreSnapshot(target);
    }

    private static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<net.minecraft.nbt.CompoundTag> RECOVERY =
            AttachmentRegistry.<net.minecraft.nbt.CompoundTag>builder().persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .buildAndRegister(CrucifixMod.id("capture_recovery"));

    private static void restoreSnapshot(LivingEntity target) {
        var saved = target.getAttached(RECOVERY);
        if (saved == null) return;
        if (saved.getBooleanOr("protect", false)) target.setInvulnerable(saved.getBooleanOr("invulnerable", false));
        if (saved.getBooleanOr("freeze", false)) {
            if (target instanceof Mob mob) mob.setNoAi(saved.getBooleanOr("noAi", false));
            target.setNoGravity(saved.getBooleanOr("noGravity", false));
            target.setDeltaMovement(saved.getDoubleOr("vx", 0), saved.getDoubleOr("vy", 0), saved.getDoubleOr("vz", 0));
        }
        target.removeAttached(RECOVERY);
    }

    private static void end(Session session, EndReason reason) {
        if (!SESSIONS.remove(session.id, session)) return;
        session.restore();
        if (reason != EndReason.COMPLETED && reason != EndReason.RESISTED && reason != EndReason.SERVER_STOPPED)
            CrucifixNetworking.send(session.level, session.payload.stopped());
        try {
            if (reason == EndReason.COMPLETED) session.completed.accept(session.target);
        } catch (RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger(CrucifixBanishments.class).error("Crucifix completion callback failed for {}", session.id, error);
        } finally {
            CrucifixEvents.BANISHMENT.invoker().onBanishment(new CrucifixBanishmentEvent.End(session.id, session.context, session.target, session.options, reason));
        }
    }

    private static final class Session {
        final UUID id;
        final CrucifixContext context;
        final LivingEntity target;
        final BanishmentOptions options;
        final Consumer<LivingEntity> completed;
        final ServerLevel level;
        final Vec3 position;
        final VisualPayload payload;
        boolean turnedRed;
        boolean absorptionStarted;
        boolean chainsBroken;

        Session(UUID id, CrucifixContext context, LivingEntity target, BanishmentOptions options, Consumer<LivingEntity> completed, boolean failure) {
            this.id = id; this.context = context; this.target = target; this.options = options; this.completed = completed;
            level = context.level(); position = target.position();
            var saved = new CompoundTag();
            saved.putBoolean("freeze", options.freezeTarget()); saved.putBoolean("protect", options.protectTarget());
            saved.putBoolean("noAi", target instanceof Mob mob && mob.isNoAi());
            saved.putBoolean("noGravity", target.isNoGravity()); saved.putBoolean("invulnerable", target.isInvulnerable());
            var velocity = target.getDeltaMovement();
            saved.putDouble("vx", velocity.x); saved.putDouble("vy", velocity.y); saved.putDouble("vz", velocity.z);
            payload = new VisualPayload(id, level.dimension().identifier(), position, context.player().getEyePosition(),
                    target.getUUID(), level.getGameTime(), options.captureTicks(), options.visualTicks(), options.scale(), true, options.fadeTarget(), failure);
            target.setAttached(RECOVERY, saved);
        }
        void phase(CrucifixBanishmentEvent.Stage stage) {
            CrucifixEvents.BANISHMENT.invoker().onBanishment(new CrucifixBanishmentEvent.Phase(id, context, target, options, stage));
        }

        void tick() {
            long age = level.getGameTime() - payload.startTick();
            if (!payload.failure() && !absorptionStarted && age >= options.absorptionStartTick()) {
                absorptionStarted = true;
                phase(CrucifixBanishmentEvent.Stage.ABSORPTION_STARTED);
            }
            if (SESSIONS.get(id) != this) return;
            if (payload.failure() && !turnedRed && age >= FailureTiming.RED) {
                turnedRed = true;
                phase(CrucifixBanishmentEvent.Stage.TURNED_RED);
            }
            if (SESSIONS.get(id) != this) return;
            if (payload.failure() && !chainsBroken && age >= FailureTiming.CHAINS_BREAK) {
                chainsBroken = true;
                phase(CrucifixBanishmentEvent.Stage.CHAINS_BROKEN);
            }
            if (SESSIONS.get(id) != this) return;
            if (age >= options.captureTicks()) end(this, payload.failure() ? EndReason.RESISTED : EndReason.COMPLETED);
            else freeze();
        }

        void freeze() {
            if (options.protectTarget()) target.setInvulnerable(true);
            if (!options.freezeTarget()) return;
            if (target instanceof Mob mob) { mob.setNoAi(true); mob.getNavigation().stop(); }
            target.setNoGravity(true);
            target.setDeltaMovement(Vec3.ZERO);
            target.setPos(position.x, position.y, position.z);
        }
        void restore() {
            restoreSnapshot(target);
        }
    }
}
