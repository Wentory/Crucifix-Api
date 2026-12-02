package com.wentory.crucifix_api.network;

import com.wentory.crucifix_api.CrucifixMod;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class CrucifixNetworking {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            CrucifixMod.id("visual"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static Consumer<VisualPayload> clientHandler = ignored -> {};

    private CrucifixNetworking() {}
    public static void bindClient(Consumer<VisualPayload> handler) {
        clientHandler = Objects.requireNonNull(handler);
    }
    public static void register() {
        CHANNEL.messageBuilder(VisualPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(VisualPayload::encode).decoder(VisualPayload::decode)
                .consumerMainThread((payload, context) -> clientHandler.accept(payload)).add();
    }
    public static void sendTo(ServerPlayer player, VisualPayload payload) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
    }
    public static void send(ServerLevel level, VisualPayload payload) {
        for (ServerPlayer player : level.players()) sendTo(player, payload);
    }
}
