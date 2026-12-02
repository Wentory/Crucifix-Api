package com.wentory.crucifix_example;

import net.fabricmc.api.ModInitializer;

public final class ExampleAddon implements ModInitializer {
    @Override public void onInitialize() {
        ExampleRules.register();
    }
}
