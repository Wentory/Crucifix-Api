package com.wentory.crucifix_api;

import com.wentory.crucifix_api.network.CrucifixNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers only the Crucifix item, its presentation resources and networking. */
@Mod(CrucifixMod.MOD_ID)
public final class CrucifixMod {
    public static final String MOD_ID = "crucifix_api";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    public static final DeferredHolder<Item, CrucifixItem> CRUCIFIX = ITEMS.register("crucifix",
            () -> new CrucifixItem(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, id("crucifix"))).durability(100)));
    public static final DeferredHolder<SoundEvent, SoundEvent> BANISH = SOUNDS.register("banish",
            () -> SoundEvent.createVariableRangeEvent(id("banish")));
    public static final DeferredHolder<SoundEvent, SoundEvent> FAIL = SOUNDS.register("fail",
            () -> SoundEvent.createVariableRangeEvent(id("fail")));

    public CrucifixMod(IEventBus bus) {
        ITEMS.register(bus);
        SOUNDS.register(bus);
        bus.addListener(CrucifixNetworking::register);
        bus.addListener(CrucifixMod::creativeTab);
    }

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(CRUCIFIX.get());
    }
}
