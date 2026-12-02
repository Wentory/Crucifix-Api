package com.wentory.crucifix_example;

import com.wentory.crucifix_api.api.BanishmentStyle;
import com.wentory.crucifix_api.api.CrucifixApi;
import com.wentory.crucifix_api.api.CrucifixBanishments;
import com.wentory.crucifix_api.api.CrucifixResult;
import com.wentory.crucifix_api.api.CrucifixTarget;
import com.wentory.crucifix_api.api.FailureTiming;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;

public final class ExampleRules {
    public static final String ID = "crucifix_api_example";

    private ExampleRules() {}

    public static void register() {
        CrucifixApi.registerBanishment(Identifier.fromNamespaceAndPath(ID, "zombie"), EntityTypes.ZOMBIE, BanishmentStyle.CIRCLE);
        CrucifixApi.registerEntity(Identifier.fromNamespaceAndPath(ID, "enderman"), 0, EntityTypes.ENDERMAN, context -> {
            var target = (LivingEntity) ((CrucifixTarget.EntityTarget) context.target()).entity();
            boolean captured = CrucifixBanishments.startFailure(context, target, 1).isPresent();
            return CrucifixResult.resisted(0, captured ? FailureTiming.RELEASE : 0);
        });
    }
}
