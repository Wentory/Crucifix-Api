package com.wentory.crucifix_api.mixin;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(RenderPipelines.class)
public interface CrucifixPipelineRegistry {
    @Invoker("register") static RenderPipeline ransom$register(RenderPipeline pipeline) { throw new AssertionError(); }
}
