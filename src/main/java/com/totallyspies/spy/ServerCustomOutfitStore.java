package com.totallyspies.spy;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side cache of validated 64x64 custom outfit PNGs per player so tracking players receive them.
 */
public final class ServerCustomOutfitStore {
    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private static final Map<UUID, CustomEntry> ACTIVE_CUSTOM = new ConcurrentHashMap<>();

    private ServerCustomOutfitStore() {
    }

    public static boolean isValid64x64Png(byte[] bytes) {
        if (bytes == null || bytes.length < 24 || bytes.length > SpyOutfit.MAX_CUSTOM_PNG_BYTES) {
            return false;
        }
        for (int i = 0; i < PNG_SIGNATURE.length; i++) {
            if (bytes[i] != PNG_SIGNATURE[i]) {
                return false;
            }
        }
        // Check IHDR chunk type at offset 12..15
        if (bytes[12] != 'I' || bytes[13] != 'H' || bytes[14] != 'D' || bytes[15] != 'R') {
            return false;
        }
        int width = readBigEndianInt(bytes, 16);
        int height = readBigEndianInt(bytes, 20);
        return width == 64 && height == 64;
    }

    public static void put(UUID playerId, String textureId, byte[] pngBytes) {
        if (playerId == null || textureId == null || textureId.isBlank() || !isValid64x64Png(pngBytes)) {
            if (playerId != null) {
                ACTIVE_CUSTOM.remove(playerId);
            }
            return;
        }
        ACTIVE_CUSTOM.put(playerId, new CustomEntry(textureId, pngBytes.clone()));
    }

    public static byte[] getBytesIfMatching(UUID playerId, String textureId) {
        if (playerId == null || textureId == null || textureId.isBlank()) {
            return new byte[0];
        }
        CustomEntry entry = ACTIVE_CUSTOM.get(playerId);
        if (entry != null && entry.textureId.equals(textureId)) {
            return entry.pngBytes;
        }
        return new byte[0];
    }

    public static void clear(UUID playerId) {
        if (playerId != null) {
            ACTIVE_CUSTOM.remove(playerId);
        }
    }

    private static int readBigEndianInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24)
                | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8)
                | (data[offset + 3] & 0xFF);
    }

    private record CustomEntry(String textureId, byte[] pngBytes) {
    }
}
