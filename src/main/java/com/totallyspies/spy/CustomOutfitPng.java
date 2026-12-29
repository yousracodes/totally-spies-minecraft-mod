package com.totallyspies.spy;

/**
 * Checks that an imported outfit picture is a real 64x64 PNG of acceptable size.
 */
public final class CustomOutfitPng {
    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private CustomOutfitPng() {
    }

    public static boolean isValid64x64(byte[] bytes) {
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

    private static int readBigEndianInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24)
                | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8)
                | (data[offset + 3] & 0xFF);
    }
}
