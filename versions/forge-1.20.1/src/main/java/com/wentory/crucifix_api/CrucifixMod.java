package com.wentory.crucifix_api;

import com.wentory.crucifix_api.network.CrucifixNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

/** Registers only the Crucifix item, its presentation resources and networking. */
@Mod(CrucifixMod.MOD_ID)
public final class CrucifixMod {
    public static final String MOD_ID = "crucifix_api";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    public static final RegistryObject<CrucifixItem> CRUCIFIX = ITEMS.register("crucifix",
            () -> new CrucifixItem(new Item.Properties().durability(100)));
    public static final RegistryObject<SoundEvent> BANISH = SOUNDS.register("banish",
            () -> SoundEvent.createVariableRangeEvent(id("banish")));
    public static final RegistryObject<SoundEvent> FAIL = SOUNDS.register("fail",
            () -> SoundEvent.createVariableRangeEvent(id("fail")));

    public CrucifixMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        SOUNDS.register(bus);
        CrucifixNetworking.register();
        bus.addListener(CrucifixMod::creativeTab);
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(MOD_ID, path); }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(CRUCIFIX.get());
    }
}
