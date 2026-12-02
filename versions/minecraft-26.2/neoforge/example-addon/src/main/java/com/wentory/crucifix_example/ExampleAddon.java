package com.wentory.crucifix_example;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(ExampleRules.ID)
public final class ExampleAddon {
    public ExampleAddon(IEventBus bus) {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ExampleRules::register));
    }
}
