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
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/outfit/outer_winter_parka.png"), true),
    RED_THIEF("red_thief", "Red Thief",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/red_thief.png"),
            false, true, true, true, "FFTeller",
            "https://www.planetminecraft.com/skin/red-thief-6546788/");

    private final String id;
    private final String displayName;
    private final ResourceLocation texture;
    private final boolean tintable;
    private final boolean slimAuthored;
    private final boolean secondLayer;
    private final boolean headOverlay;
    private final String creatorCredit;
    private final String sourceUrl;

    OutfitOuterwear(String id, String displayName, ResourceLocation texture, boolean tintable) {
        this(id, displayName, texture, tintable, false, false, false, "", "");
    }

    OutfitOuterwear(String id, String displayName, ResourceLocation texture, boolean tintable,
                    boolean slimAuthored, boolean secondLayer, boolean headOverlay,
                    String creatorCredit, String sourceUrl) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.tintable = tintable;
        this.slimAuthored = slimAuthored;
        this.secondLayer = secondLayer;
        this.headOverlay = headOverlay;
        this.creatorCredit = creatorCredit;
        this.sourceUrl = sourceUrl;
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

    public boolean isSlimAuthored() {
        return slimAuthored;
    }

    public boolean hasSecondLayer() {
        return secondLayer;
    }

    public boolean hasHeadOverlay() {
        return headOverlay;
    }

    public String getCreatorCredit() {
        return creatorCredit;
    }

    public boolean hasCreatorCredit() {
        return creatorCredit != null && !creatorCredit.isEmpty();
    }

    public String getSourceUrl() {
        return sourceUrl;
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
