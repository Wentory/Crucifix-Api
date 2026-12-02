package com.wentory.crucifix_api.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import java.util.Objects;

/** Server-only context. Hand/stack ownership is checked by CrucifixApi, not supplied by a client packet. */
public record CrucifixContext(ServerPlayer player, InteractionHand hand, ItemStack stack,
                              CrucifixTarget target, CrucifixTrigger trigger, int inventorySlot) {
    public CrucifixContext(ServerPlayer player, InteractionHand hand, ItemStack stack, CrucifixTarget target, CrucifixTrigger trigger) {
        this(player, hand, stack, target, trigger, hand == InteractionHand.OFF_HAND ? 40 : player.getInventory().getSelectedSlot());
    }
    public CrucifixContext {
        Objects.requireNonNull(player); Objects.requireNonNull(hand); Objects.requireNonNull(stack);
        Objects.requireNonNull(target); Objects.requireNonNull(trigger);
        if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize())
            throw new IllegalArgumentException("Invalid Crucifix inventory slot");
    }
    public ServerLevel level() { return player.level(); }
    public boolean held() {
        return inventorySlot == (hand == InteractionHand.OFF_HAND ? 40 : player.getInventory().getSelectedSlot())
                && player.getItemInHand(hand) == stack;
    }
}
