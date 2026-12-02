package com.wentory.crucifix_api.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class CrucifixNetworking {
    private CrucifixNetworking() {}
    public static void register() { PayloadTypeRegistry.clientboundPlay().register(VisualPayload.TYPE, VisualPayload.CODEC); }
    public static void sendTo(ServerPlayer player, VisualPayload payload) {
        if (ServerPlayNetworking.canSend(player, VisualPayload.TYPE)) ServerPlayNetworking.send(player, payload);
    }
    public static void send(ServerLevel level, VisualPayload payload) {
        for (var player : level.players()) sendTo(player, payload);
    }
}
