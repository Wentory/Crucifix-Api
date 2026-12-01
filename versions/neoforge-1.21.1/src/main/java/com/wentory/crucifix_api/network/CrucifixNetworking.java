package com.wentory.crucifix_api.network;

import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client callback is installed by a Dist.CLIENT subscriber; loading this class on a server is safe. */
public final class CrucifixNetworking {
    private static Consumer<VisualPayload> clientHandler = ignored -> {};
    private CrucifixNetworking() {}
    public static void bindClient(Consumer<VisualPayload> handler) { clientHandler = Objects.requireNonNull(handler); }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(VisualPayload.TYPE, VisualPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
    public static void send(ServerLevel level, VisualPayload payload) {
        for (var player : level.players()) {
            if (player.connection.hasChannel(VisualPayload.TYPE)) PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
