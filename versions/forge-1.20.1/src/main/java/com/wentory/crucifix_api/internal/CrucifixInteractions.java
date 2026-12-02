package com.wentory.crucifix_api.internal;

import com.wentory.crucifix_api.CrucifixMod;
import com.wentory.crucifix_api.api.CrucifixApi;
import com.wentory.crucifix_api.api.CrucifixTarget;
import com.wentory.crucifix_api.api.CrucifixTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Only the vanilla validated interaction pipeline enters here; there is no custom client-to-server target packet. */
@EventBusSubscriber(modid = CrucifixMod.MOD_ID)
public final class CrucifixInteractions {
    private CrucifixInteractions() {}

    @SubscribeEvent(priority = EventPriority.HIGH) public static void air(PlayerInteractEvent.RightClickItem event) {
        if (!CrucifixApi.isCrucifix(event.getItemStack())) return;
        event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player)
            CrucifixApi.tryUse(player, event.getHand(), new CrucifixTarget.Air(), CrucifixTrigger.USE_AIR);
    }

    @SubscribeEvent(priority = EventPriority.HIGH) public static void attack(AttackEntityEvent event) {
        if (!CrucifixApi.isCrucifix(event.getEntity().getMainHandItem())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player)
            CrucifixApi.tryUse(player, InteractionHand.MAIN_HAND,
                    new CrucifixTarget.EntityTarget(event.getTarget()), CrucifixTrigger.ATTACK_ENTITY);
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void entity(PlayerInteractEvent.EntityInteract event) {
        if (!CrucifixApi.isCrucifix(event.getItemStack())) return;
        event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player)
            CrucifixApi.tryUse(player, event.getHand(), new CrucifixTarget.EntityTarget(event.getTarget()), CrucifixTrigger.USE_ENTITY);
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void entityAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!CrucifixApi.isCrucifix(event.getItemStack())) return;
        event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player)
            CrucifixApi.tryUse(player, event.getHand(), new CrucifixTarget.EntityTarget(event.getTarget()), CrucifixTrigger.USE_ENTITY);
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void block(PlayerInteractEvent.RightClickBlock event) {
        if (!CrucifixApi.isCrucifix(event.getItemStack())) return;
        // Predict a consumed item interaction on the client; only handled rules consume the server event.
        // Unhandled server events must reach normal chest/door logic and other mods' discovery hooks.
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        var result = CrucifixApi.tryUse(player, event.getHand(),
                new CrucifixTarget.BlockTarget(event.getPos(), event.getHitVec()), CrucifixTrigger.USE_BLOCK);
        if (result.handled()) {
            event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void attackBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!CrucifixApi.isCrucifix(event.getItemStack())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player && event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START)
            CrucifixApi.tryUse(player, event.getHand(), new CrucifixTarget.BlockTarget(event.getPos(),
                    new BlockHitResult(Vec3.atCenterOf(event.getPos()), event.getFace(), event.getPos(), false)), CrucifixTrigger.ATTACK_BLOCK);
    }
}
