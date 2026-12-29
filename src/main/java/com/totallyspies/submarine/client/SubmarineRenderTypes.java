package com.totallyspies.submarine.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * See-through submarine surfaces that leave the depth buffer alone. Vanilla's lightning() and entityTranslucent() write
 * depth, so table items, pets and fish drawn after the hull vanished behind a faint glow or a window.
 */
final class SubmarineRenderTypes extends RenderType {
    private SubmarineRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** lightning() without depth writes: ambient glows and headlight beams. */
    static final RenderType GLOW = create("totallyspies_submarine_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setOutputState(WEATHER_TARGET).createCompositeState(false));

    /** entityTranslucent() without depth writes: windows. */
    private static final Function<ResourceLocation, RenderType> GLASS = Util.memoize(texture -> create("totallyspies_submarine_glass",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true,
            CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(true)));

    static RenderType glass(ResourceLocation texture) { return GLASS.apply(texture); }
}
