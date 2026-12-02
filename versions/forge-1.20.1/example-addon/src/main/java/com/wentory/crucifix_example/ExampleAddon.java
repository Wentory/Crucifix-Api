package com.wentory.crucifix_example;

import com.wentory.crucifix_api.api.BanishmentStyle;
import com.wentory.crucifix_api.api.CrucifixApi;
import com.wentory.crucifix_api.api.CrucifixBanishments;
import com.wentory.crucifix_api.api.CrucifixResult;
import com.wentory.crucifix_api.api.CrucifixTarget;
import com.wentory.crucifix_api.api.CrucifixTrigger;
import com.wentory.crucifix_api.api.CrucifixVisuals;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;

/** Compiled separately. Installing the API alone does not register any of these rules. */
@Mod(ExampleAddon.ID)
@EventBusSubscriber(modid = ExampleAddon.ID)
public final class ExampleAddon {
    public static final String ID = "crucifix_api_example";
    public ExampleAddon() { FMLJavaModLoadingContext.get().getModEventBus().addListener(ExampleAddon::setup); }

    private static ResourceLocation id(String path) { return new ResourceLocation(ID, path); }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Replace EntityType.ZOMBIE with your mod's registered EntityType.
            CrucifixApi.registerBanishment(id("zombie"), EntityType.ZOMBIE, BanishmentStyle.CIRCLE);
            CrucifixApi.registerEntity(id("enderman"), 0, EntityType.ENDERMAN, context -> {
                var target = (LivingEntity) ((CrucifixTarget.EntityTarget) context.target()).entity();
                var capture = CrucifixBanishments.startFailure(context, target, 1);
                return CrucifixResult.resisted(0, capture.isPresent()
                        ? com.wentory.crucifix_api.api.FailureTiming.RELEASE : 0);
            });
            // Demonstrates block handling without destroying the chest or changing its contents.
            CrucifixApi.registerBlock(id("chest"), 0, Blocks.CHEST, context -> {
                var block = (CrucifixTarget.BlockTarget) context.target();
                CrucifixVisuals.circle(context.level(), Vec3.atBottomCenterOf(block.pos().above()), 160, 0.65F);
                return CrucifixResult.success(2, 20);
            });
            CrucifixApi.register(id("air"), 0,
                    context -> context.trigger() == CrucifixTrigger.USE_AIR && context.player().isShiftKeyDown(),
                    context -> {
                        CrucifixVisuals.circle(context.level(), context.player().position(), 120, 1);
                        return CrucifixResult.success(0, 20);
                    });
        });
    }

    @SubscribeEvent public static void holdEnderman(EntityTeleportEvent.EnderEntity event) {
        if (event.getEntity().getType() == EntityType.ENDERMAN && CrucifixBanishments.isActive(event.getEntity()))
            event.setCanceled(true);
    }

    /** An addon can trigger the same server API in response to an attack, with either hand. */
    @SubscribeEvent public static void defend(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().getEntity() == null
                || event.getSource().getEntity().getType() != EntityType.ZOMBIE) return;
        var hand = CrucifixApi.isCrucifix(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        var result = CrucifixApi.tryUse(player, hand,
                new CrucifixTarget.EntityTarget(event.getSource().getEntity()), CrucifixTrigger.AUTOMATIC);
        if (result.successful()) event.setCanceled(true);
    }
}
