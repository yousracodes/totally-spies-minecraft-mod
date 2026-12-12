package com.totallyspies.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.totallyspies.TotallySpies;
import com.totallyspies.spy.ServerCustomOutfitStore;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Loads up to SpyOutfit.MAX_CUSTOM_IMPORTS (16) custom 64x64 PNG outfit layers from
 * <gameDir>/totallyspies/outfits/ and caches synced multiplayer custom textures.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientCustomOutfitManager {
    private static final Map<String, LocalOutfitEntry> LOCAL_OUTFITS = new LinkedHashMap<>();
    private static final Map<UUID, RemoteOutfitEntry> REMOTE_OUTFITS = new ConcurrentHashMap<>();
    private static List<String> cachedLocalIds = List.of();
    private static boolean initialized;
    private static int lastSkippedCount;

    private ClientCustomOutfitManager() {
    }

    public static Path getOutfitsFolder() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve(TotallySpies.MOD_ID)
                .resolve("outfits");
    }

    public static void ensureLoaded() {
        if (!initialized) {
            reloadLocalOutfits();
        }
    }

    public static void ensureFolderReady() {
        Path folder = getOutfitsFolder();
        try {
            Files.createDirectories(folder);
            Path readme = folder.resolve("README.txt");
            if (!Files.exists(readme)) {
                String text = """
                        Totally Spies Custom Outfit Layers
                        ==================================
                        Drop up to 16 custom 64x64 PNG files (standard Minecraft skin UV, max 32 KB each)
                        into this folder, then click RELOAD inside the Compowder -> Wardrobe -> CUSTOM tab.

                        Tips:
                        - Use transparent pixels for unused areas (especially for Outerwear or Headwear layers).
                        - You can combine a custom PNG layer with built-in suits and save it to any Preset slot!
                        """;
                Files.writeString(readme, text, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            TotallySpies.LOGGER.warn("Failed to create custom outfits folder {}", folder, e);
        }
    }

    public static void openOutfitsFolder() {
        ensureFolderReady();
        Util.getPlatform().openFile(getOutfitsFolder().toFile());
    }

    public static int reloadLocalOutfits() {
        initialized = true;
        ensureFolderReady();
        Minecraft mc = Minecraft.getInstance();

        // Release previously registered local dynamic textures
        for (LocalOutfitEntry entry : LOCAL_OUTFITS.values()) {
            mc.getTextureManager().release(entry.location);
        }
        LOCAL_OUTFITS.clear();
        cachedLocalIds = List.of();
        lastSkippedCount = 0;

        Path folder = getOutfitsFolder();
        List<Path> pngFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.list(folder)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .forEach(pngFiles::add);
        } catch (IOException e) {
            TotallySpies.LOGGER.warn("Failed to scan custom outfits folder {}", folder, e);
            return 0;
        }

        for (Path file : pngFiles) {
            if (LOCAL_OUTFITS.size() >= SpyOutfit.MAX_CUSTOM_IMPORTS) {
                lastSkippedCount++;
                continue;
            }
            try {
                byte[] bytes = Files.readAllBytes(file);
                if (!ServerCustomOutfitStore.isValid64x64Png(bytes)) {
                    lastSkippedCount++;
                    continue;
                }
                NativeImage image = NativeImage.read(new ByteArrayInputStream(bytes));
                if (image.getWidth() != 64 || image.getHeight() != 64) {
                    image.close();
                    lastSkippedCount++;
                    continue;
                }

                String rawName = file.getFileName().toString();
                String id = sanitizeId(rawName.substring(0, rawName.length() - 4));
                if (id.isEmpty() || LOCAL_OUTFITS.containsKey(id)) {
                    image.close();
                    lastSkippedCount++;
                    continue;
                }

                ResourceLocation loc = new ResourceLocation(TotallySpies.MOD_ID, "dynamic/outfit_local_" + id);
                DynamicTexture texture = new DynamicTexture(image);
                mc.getTextureManager().register(loc, texture);
                LOCAL_OUTFITS.put(id, new LocalOutfitEntry(id, formatDisplayName(rawName.substring(0, rawName.length() - 4)), loc, bytes));
            } catch (Exception e) {
                lastSkippedCount++;
                TotallySpies.LOGGER.warn("Skipping invalid custom outfit PNG {}", file.getFileName(), e);
            }
        }

        cachedLocalIds = List.copyOf(LOCAL_OUTFITS.keySet());
        return LOCAL_OUTFITS.size();
    }

    public static List<String> getLocalIds() {
        ensureLoaded();
        return cachedLocalIds;
    }

    public static int getLocalCount() {
        ensureLoaded();
        return LOCAL_OUTFITS.size();
    }

    public static int getLastSkippedCount() {
        return lastSkippedCount;
    }

    public static String getDisplayName(String textureId) {
        if (textureId == null || textureId.isBlank()) {
            return "None";
        }
        ensureLoaded();
        LocalOutfitEntry entry = LOCAL_OUTFITS.get(textureId);
        return entry != null ? entry.displayName : textureId;
    }

    public static byte[] getLocalPngBytes(String textureId) {
        if (textureId == null || textureId.isBlank()) {
            return new byte[0];
        }
        ensureLoaded();
        LocalOutfitEntry entry = LOCAL_OUTFITS.get(textureId);
        return entry != null ? entry.pngBytes : new byte[0];
    }

    public static void registerRemoteTexture(UUID playerId, String textureId, byte[] pngBytes) {
        if (playerId == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (textureId == null || textureId.isBlank() || !ServerCustomOutfitStore.isValid64x64Png(pngBytes)) {
            RemoteOutfitEntry old = REMOTE_OUTFITS.remove(playerId);
            if (old != null) {
                mc.getTextureManager().release(old.location);
            }
            return;
        }

        RemoteOutfitEntry existing = REMOTE_OUTFITS.get(playerId);
        if (existing != null && existing.textureId.equals(textureId)) {
            return;
        }

        try {
            NativeImage image = NativeImage.read(new ByteArrayInputStream(pngBytes));
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                image.close();
                return;
            }
            if (existing != null) {
                mc.getTextureManager().release(existing.location);
            }
            String safeUuid = playerId.toString().replace("-", "");
            ResourceLocation loc = new ResourceLocation(TotallySpies.MOD_ID, "dynamic/outfit_remote_" + safeUuid);
            DynamicTexture texture = new DynamicTexture(image);
            mc.getTextureManager().register(loc, texture);
            REMOTE_OUTFITS.put(playerId, new RemoteOutfitEntry(textureId, loc));
        } catch (Exception e) {
            TotallySpies.LOGGER.warn("Failed to decode synced custom outfit for player {}", playerId, e);
        }
    }

    public static ResourceLocation resolveTexture(UUID playerId, String textureId, boolean allowPreview) {
        if (textureId == null || textureId.isBlank()) {
            return null;
        }
        if (allowPreview) {
            ensureLoaded();
            LocalOutfitEntry local = LOCAL_OUTFITS.get(textureId);
            if (local != null) {
                return local.location;
            }
        }
        RemoteOutfitEntry remote = REMOTE_OUTFITS.get(playerId);
        if (remote != null && remote.textureId.equals(textureId)) {
            return remote.location;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getUUID().equals(playerId)) {
            ensureLoaded();
            LocalOutfitEntry local = LOCAL_OUTFITS.get(textureId);
            if (local != null) {
                return local.location;
            }
        }
        return null;
    }

    private static String sanitizeId(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_");
        while (lower.contains("__")) {
            lower = lower.replace("__", "_");
        }
        lower = lower.replaceAll("^_+|_+$", "");
        if (lower.length() > 48) {
            lower = lower.substring(0, 48);
        }
        return lower;
    }

    private static String formatDisplayName(String raw) {
        String cleaned = raw.replace('_', ' ').replace('-', ' ').trim();
        if (cleaned.isEmpty()) {
            return "Custom Layer";
        }
        if (cleaned.length() > 24) {
            return cleaned.substring(0, 24);
        }
        return cleaned;
    }

    private record LocalOutfitEntry(String id, String displayName, ResourceLocation location, byte[] pngBytes) {
    }

    private record RemoteOutfitEntry(String textureId, ResourceLocation location) {
    }
}
