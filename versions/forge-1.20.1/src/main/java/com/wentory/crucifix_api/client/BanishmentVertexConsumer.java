package com.wentory.crucifix_api.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Applies banishment after a model (including a modded model) emits its vertices. */
public final class BanishmentVertexConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final float opacity;
    private final float flash;
    private final float verticalOffset;

    public BanishmentVertexConsumer(VertexConsumer delegate, float progress) {
        this(delegate, progress, 0);
    }

    public BanishmentVertexConsumer(VertexConsumer delegate, float progress, float verticalOffset) {
        this.delegate = delegate;
        this.verticalOffset = verticalOffset;
        float p = net.minecraft.util.Mth.clamp((progress - 0.2F) / 0.8F, 0, 1);
        opacity = 1 - p * p * (3 - 2 * p);
        flash = net.minecraft.util.Mth.clamp((0.2F - progress) / 0.1F, 0, 1);
    }

    @Override public VertexConsumer vertex(double x, double y, double z) {
        delegate.vertex(x, y + verticalOffset, z);
        return this;
    }

    @Override public VertexConsumer color(int red, int green, int blue, int alpha) {
        delegate.color(tint(red, 85), tint(green, 221), tint(blue, 255), Math.round(alpha * opacity));
        return this;
    }

    private int tint(int original, int target) {
        return Math.round(original + (target - original) * flash);
    }

    @Override public VertexConsumer uv(float u, float v) {
        delegate.uv(u, v);
        return this;
    }

    @Override public VertexConsumer overlayCoords(int u, int v) {
        delegate.overlayCoords(u, v);
        return this;
    }

    @Override public VertexConsumer uv2(int u, int v) {
        delegate.uv2(flash > 0 ? 240 : u, flash > 0 ? 240 : v);
        return this;
    }

    @Override public VertexConsumer normal(float x, float y, float z) {
        delegate.normal(x, y, z);
        return this;
    }
    @Override public void endVertex() { delegate.endVertex(); }
    @Override public void defaultColor(int red, int green, int blue, int alpha) {
        delegate.defaultColor(tint(red, 85), tint(green, 221), tint(blue, 255), Math.round(alpha * opacity));
    }
    @Override public void unsetDefaultColor() { delegate.unsetDefaultColor(); }
}
