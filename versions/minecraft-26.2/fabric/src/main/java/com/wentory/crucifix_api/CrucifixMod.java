package com.wentory.crucifix_api;

import com.wentory.crucifix_api.api.CrucifixBanishments;
import com.wentory.crucifix_api.internal.CrucifixInteractions;
import com.wentory.crucifix_api.network.CrucifixNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class CrucifixMod implements ModInitializer {
    public static final String MOD_ID = "crucifix_api";
    public static final Item CRUCIFIX = Registry.register(BuiltInRegistries.ITEM, id("crucifix"),
            new CrucifixItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("crucifix"))).durability(100)));
    public static final SoundEvent BANISH = sound("banish");
    public static final SoundEvent FAIL = sound("fail");

    private static SoundEvent sound(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id(name), SoundEvent.createVariableRangeEvent(id(name)));
    }
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

    @Override public void onInitialize() {
        CrucifixNetworking.register();
        CrucifixInteractions.register();
        CrucifixBanishments.register();
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(CRUCIFIX));
    }
}
