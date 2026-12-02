package com.wentory.crucifix_api.client;
import com.mojang.blaze3d.pipeline.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import com.wentory.crucifix_api.mixin.CrucifixPipelineRegistry;
import java.util.Optional;
final class MoonlightPipelines {
    static final RenderPipeline PARTICLE=CrucifixPipelineRegistry.ransom$register(RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("crucifix_api","pipeline/moonlight_particle"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("crucifix_api","core/moonlight"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL,false))
            .withCull(false).build());
    private MoonlightPipelines(){}
    static void preload(){}
}
