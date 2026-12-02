package com.wentory.crucifix_api.internal;

import com.wentory.crucifix_api.api.CrucifixApi;
import com.wentory.crucifix_api.api.CrucifixTarget;
import com.wentory.crucifix_api.api.CrucifixTrigger;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CrucifixInteractions {
    private CrucifixInteractions() {}

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) ->
                use(player, hand, new CrucifixTarget.Air(), CrucifixTrigger.USE_AIR, false));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                use(player, hand, new CrucifixTarget.EntityTarget(entity), CrucifixTrigger.USE_ENTITY, false));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                use(player, hand, new CrucifixTarget.EntityTarget(entity), CrucifixTrigger.ATTACK_ENTITY, true));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                use(player, hand, new CrucifixTarget.BlockTarget(hit.getBlockPos(), hit), CrucifixTrigger.USE_BLOCK, false));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
                use(player, hand, new CrucifixTarget.BlockTarget(pos,
                        new BlockHitResult(Vec3.atCenterOf(pos), direction, pos, false)), CrucifixTrigger.ATTACK_BLOCK, true));
    }

    private static InteractionResult use(Player player, InteractionHand hand, CrucifixTarget target,
                                         CrucifixTrigger trigger, boolean suppressAttack) {
        if (player.isSpectator() || !CrucifixApi.isCrucifix(player.getItemInHand(hand))) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer && CrucifixApi.tryUse(serverPlayer, hand, target, trigger).handled())
            return InteractionResult.SUCCESS;
        // Let the client send its normal attack packet; cancel vanilla damage/breaking on the server.
        return suppressAttack && player instanceof ServerPlayer ? InteractionResult.FAIL : InteractionResult.PASS;
    }
}
