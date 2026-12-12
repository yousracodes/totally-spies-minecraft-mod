package com.totallyspies.spy;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;

public enum OutfitOuterwear {
    NONE("none", "None", null, false),
    SPY_BELT("spy_belt", "WOOHP Belt",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/outer_spy_belt.png"), false),
    TRENCH_COAT("trench_coat", "Trench Coat",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/outer_trench_coat.png"), false),
    TECH_JACKET("tech_jacket", "Cyber Jacket",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/outer_tech_jacket.png"), true),
    WINTER_PARKA("winter_parka", "Arctic Parka",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/outer_winter_parka.png"), true);

    private final String id;
    private final String displayName;
    private final ResourceLocation texture;
    private final boolean tintable;

    OutfitOuterwear(String id, String displayName, ResourceLocation texture, boolean tintable) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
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

    public boolean isTintable() {
        return tintable;
    }

    public OutfitOuterwear next() {
        OutfitOuterwear[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public OutfitOuterwear previous() {
        OutfitOuterwear[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    public static OutfitOuterwear byId(String id) {
        if (id == null || id.isEmpty()) {
            return NONE;
        }
        for (OutfitOuterwear value : values()) {
            if (value.id.equals(id)) {
                return value;
            }
        }
        return NONE;
    }
}
