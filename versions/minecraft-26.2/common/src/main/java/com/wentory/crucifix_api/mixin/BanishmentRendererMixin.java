package com.wentory.crucifix_api.mixin;
import com.wentory.crucifix_api.client.ClientCrucifixEffects;
import com.wentory.crucifix_api.client.CrucifixRenderState;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LivingEntityRenderer.class)
public abstract class BanishmentRendererMixin {
    @Shadow public abstract net.minecraft.resources.Identifier getTextureLocation(LivingEntityRenderState state);
    @Unique private float crucifix$progress(LivingEntityRenderState state) {
        return ((CrucifixRenderState) state).crucifix$progress();
    }
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("RETURN"))
    private void crucifix$extract(LivingEntity entity, LivingEntityRenderState state, float partial,
                                  org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var capture = (CrucifixRenderState) state;
        capture.crucifix$progress(ClientCrucifixEffects.progress(entity, partial));
        capture.crucifix$verticalOffset(ClientCrucifixEffects.targetOffset(entity, partial));
    }
    @Inject(method="getRenderType",at=@At("RETURN"),cancellable=true)
    private void ransom$transparent(LivingEntityRenderState state,boolean visible,boolean transparent,boolean glowing,CallbackInfoReturnable<RenderType> ci){
        if(crucifix$progress(state)>=0 && visible)ci.setReturnValue(RenderTypes.entityTranslucent(getTextureLocation(state)));
    }
    @ModifyVariable(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at=@At("HEAD"), argsOnly=true, ordinal=0)
    private net.minecraft.client.renderer.SubmitNodeCollector ransom$banishmentCollector(
            net.minecraft.client.renderer.SubmitNodeCollector original, LivingEntityRenderState state,
            com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector,
            net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        float progress=crucifix$progress(state);
        return progress<0 ? original : new com.wentory.crucifix_api.client.BanishmentSubmitCollector(original, progress,
                ((CrucifixRenderState) state).crucifix$verticalOffset());
    }
}
