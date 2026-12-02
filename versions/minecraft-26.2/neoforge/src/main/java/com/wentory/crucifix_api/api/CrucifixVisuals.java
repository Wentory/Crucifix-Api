package com.wentory.crucifix_api.api;

import com.wentory.crucifix_api.CrucifixMod;
import com.wentory.crucifix_api.network.CrucifixNetworking;
import com.wentory.crucifix_api.network.VisualPayload;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Plays only presentation. This API never deletes blocks, changes inventories or chooses a target reaction. */
public final class CrucifixVisuals {
    private CrucifixVisuals() {}

    public static UUID circle(ServerLevel level, Vec3 anchor, int ticks, float scale) {
        var options = new BanishmentOptions(Math.min(100, ticks), ticks, scale, false, false, false);
        var payload = new VisualPayload(UUID.randomUUID(), level.dimension().identifier(), anchor, anchor.add(0, 1.4, 0),
                VisualPayload.NO_ENTITY, level.getGameTime(), options.captureTicks(), ticks, scale, true, false);
        play(level, payload);
        return payload.id();
    }

    /** Send a profile constructed by an addon. It is presentation only, not authority to remove an entity. */
    public static void play(ServerLevel level, VisualPayload payload) {
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Crucifix effects must run on the server thread");
        if (!payload.dimension().equals(level.dimension().identifier())) throw new IllegalArgumentException("Effect dimension mismatch");
        CrucifixNetworking.send(level, payload);
        level.playSound(null, payload.anchor().x, payload.anchor().y, payload.anchor().z,
                payload.failure() ? CrucifixMod.FAIL.get() : CrucifixMod.BANISH.get(), SoundSource.PLAYERS, 1, 1);
    }
}
