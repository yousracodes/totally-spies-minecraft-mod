package com.totallyspies.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FastColor;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Creates a golden copy of each source texture once, then reuses it until resources reload. */
final class GoldenTextureCache {
    private static final Map<ResourceLocation, ResourceLocation> CACHE = new HashMap<>();
    private static final Set<ResourceLocation> FAILED = new HashSet<>();

    private GoldenTextureCache() {
    }

    static Optional<RenderStateShard.TextureStateShard> getTextureState(ResourceLocation source) {
        if (FAILED.contains(source)) {
            return Optional.empty();
        }

        ResourceLocation golden = CACHE.get(source);
        if (golden == null) {
            golden = create(source);
            if (golden == null) {
                FAILED.add(source);
                return Optional.empty();
            }
            CACHE.put(source, golden);
        }
        return Optional.of(new RenderStateShard.TextureStateShard(golden, false, false));
    }

    private static ResourceLocation create(ResourceLocation source) {
        Minecraft minecraft = Minecraft.getInstance();
        Optional<Resource> resource = minecraft.getResourceManager().getResource(source);
        if (resource.isEmpty()) {
            return null;
        }

        try (InputStream stream = resource.get().open()) {
            NativeImage image = NativeImage.read(stream);
            recolor(image);
            ResourceLocation golden = new ResourceLocation(
                    TotallySpies.MOD_ID,
                    "golden/" + source.getNamespace() + "/" + source.getPath()
            );
            minecraft.getTextureManager().register(golden, new DynamicTexture(image));
            return golden;
        } catch (IOException | RuntimeException exception) {
            TotallySpies.LOGGER.debug("Texture {} cannot be cached as gold; using the shader fallback", source, exception);
            return null;
        }
    }

    private static void recolor(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getPixelRGBA(x, y);
                int alpha = FastColor.ABGR32.alpha(pixel);
                if (alpha == 0) {
                    continue;
                }

                double red = FastColor.ABGR32.red(pixel) / 255.0D;
                double green = FastColor.ABGR32.green(pixel) / 255.0D;
                double blue = FastColor.ABGR32.blue(pixel) / 255.0D;
                double luminance = red * 0.2126D + green * 0.7152D + blue * 0.0722D;
                double shade = 0.28D + luminance * 0.78D;
                int goldRed = clamp255(255.0D * shade);
                int goldGreen = clamp255(171.0D * shade);
                int goldBlue = clamp255(38.0D * shade);
                image.setPixelRGBA(x, y, FastColor.ABGR32.color(alpha, goldBlue, goldGreen, goldRed));
            }
        }
    }

    private static int clamp255(double value) {
        return (int) Math.max(0.0D, Math.min(255.0D, Math.round(value)));
    }

    static void clear() {
        Minecraft minecraft = Minecraft.getInstance();
        CACHE.values().forEach(minecraft.getTextureManager()::release);
        CACHE.clear();
        FAILED.clear();
        GoldenPetrificationRenderer.clearRenderTypeCache();
    }
}
