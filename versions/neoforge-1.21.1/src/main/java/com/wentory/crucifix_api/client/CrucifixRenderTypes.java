package com.wentory.crucifix_api.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Uses vanilla shaders, including the entity vertex format required by emissive circle layers. */
final class CrucifixRenderTypes extends RenderStateShard {
    private static final Map<ResourceLocation, RenderType> UNLIT = new HashMap<>();
    private CrucifixRenderTypes() { super("crucifix", () -> {}, () -> {}); }

    static final RenderType BLOCK_GLOW = RenderType.create(
            "crucifix_block_glow", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 4096, false, true,
            RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS, false, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setLayeringState(POLYGON_OFFSET_LAYERING)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private static final Map<ResourceLocation, RenderType> UNLIT_FADE_TYPES = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> UNLIT_TYPES = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> SHINE_COMPAT_TYPES = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> SHINE_SHADER_TYPES = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> BANISHMENT_TYPES = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> CIRCLE_TRANSLUCENT_TYPES = new HashMap<>();
    static RenderType crucifixUnlit(ResourceLocation texture, boolean fading) {
        var cache = fading ? UNLIT_FADE_TYPES : UNLIT_TYPES;
        return cache.computeIfAbsent(texture, key -> RenderType.create(
                "crucifix_api_crucifix_unlit", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(key, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(fading ? COLOR_WRITE : COLOR_DEPTH_WRITE)
                        .createCompositeState(false)));
    }

    static RenderType crucifixShine(ResourceLocation texture, boolean compatible) {
        var cache = compatible ? SHINE_COMPAT_TYPES : SHINE_SHADER_TYPES;
        return cache.computeIfAbsent(texture, key -> RenderType.create(
                "crucifix_api_crucifix_shine", compatible ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(compatible ? RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER
                                : new ShaderStateShard(ClientCrucifixEffects::shader))
                        .setTextureState(new TextureStateShard(key, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setOverlayState(OVERLAY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false)));
    }
    static RenderType banishmentSprite(ResourceLocation texture) {
        return BANISHMENT_TYPES.computeIfAbsent(texture, key -> RenderType.create(
                "crucifix_api_banishment_sprite", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        // Iris maps the emissive shader to SpiderEyes, whose pack-defined
                        // additive blending loses the dark parts of Ransom's face.
                        // Full-bright vertex light supplies visibility through the ordinary entity pass.
                        .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                        .setTextureState(new TextureStateShard(key, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setOverlayState(OVERLAY)
                        .setLightmapState(LIGHTMAP)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false)));
    }
    static RenderType crucifixCircle(ResourceLocation texture) {
        return CIRCLE_TRANSLUCENT_TYPES.computeIfAbsent(texture, key -> RenderType.create(
                "crucifix_api_crucifix_translucent",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(ClientCrucifixEffects::shader))
                        .setTextureState(new TextureStateShard(key, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false)));
    }

}
