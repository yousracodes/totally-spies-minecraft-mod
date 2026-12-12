package com.totallyspies.spy;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;

public enum OutfitHeadwear {
    NONE("none", "None", null, false, false),
    SUNGLASSES("sunglasses", "Spy Shades",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/head_sunglasses.png"), false, false),
    COMMS_HEADSET("comms_headset", "WOOHP Headset",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/head_comms_headset.png"), false, false),
    BERET("beret", "Undercover Beret",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/head_beret.png"), false, true),
    HOLO_VISOR("holo_visor", "Holo Visor",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/head_holo_visor.png"), true, true);

    private final String id;
    private final String displayName;
    private final ResourceLocation texture;
    private final boolean emissive;
    private final boolean tintable;

    OutfitHeadwear(String id, String displayName, ResourceLocation texture, boolean emissive, boolean tintable) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.emissive = emissive;
        this.tintable = tintable;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ResourceLocation getTexture() {
        return texture;
    }

    public boolean hasTexture() {
        return texture != null;
    }

    public boolean isEmissive() {
        return emissive;
    }

    public boolean isTintable() {
        return tintable;
    }

    public OutfitHeadwear next() {
        OutfitHeadwear[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public OutfitHeadwear previous() {
        OutfitHeadwear[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    public static OutfitHeadwear byId(String id) {
        if (id == null || id.isEmpty()) {
            return NONE;
        }
        for (OutfitHeadwear value : values()) {
            if (value.id.equals(id)) {
                return value;
            }
        }
        return NONE;
    }
}
