package com.wentory.crucifix_api.mixin;
import com.wentory.crucifix_api.client.CrucifixRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class CrucifixRenderStateMixin implements CrucifixRenderState {
    @Unique private float crucifix$progress = -1;
    @Unique private float crucifix$verticalOffset;
    @Override public float crucifix$verticalOffset() { return crucifix$verticalOffset; }
    @Override public void crucifix$verticalOffset(float value) { crucifix$verticalOffset = value; }
    @Override public float crucifix$progress() { return crucifix$progress; }
    @Override public void crucifix$progress(float value) { crucifix$progress = value; }
}
