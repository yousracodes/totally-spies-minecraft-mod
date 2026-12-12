package com.totallyspies.spy;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

public enum SpySuit {
    NONE("none", "No Spy Suit", null, false),
    RED("red", "Clover Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/red_spysuit.png"), false),
    SAM("sam", "Sam Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/sam_spysuit.png"), false),
    ALEX("alex", "Alex Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/alex_spysuit.png"), false),
    STEALTH("stealth", "Stealth Ops Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/stealth_spysuit.png"), false),
    ARCTIC("arctic", "Arctic Spy Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/arctic_spysuit.png"), false),
    CUSTOM("custom", "Custom Catsuit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/custom_spysuit.png"), true);

    private static final SpySuit[] GUI_VALUES = {NONE, RED, SAM, ALEX, STEALTH, ARCTIC, CUSTOM};

    private final String id;
    private final String displayName;
    private final ResourceLocation texture;
    private final boolean tintable;

    SpySuit(String id, String displayName, ResourceLocation texture, boolean tintable) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.tintable = tintable;
    }

    public boolean isTintable() {
        return tintable;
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

    public SpySuit nextForGui() {
        int index = Arrays.asList(GUI_VALUES).indexOf(this);
        return GUI_VALUES[(index + 1) % GUI_VALUES.length];
    }

    public SpySuit previousForGui() {
        int index = Arrays.asList(GUI_VALUES).indexOf(this);
        return GUI_VALUES[(index - 1 + GUI_VALUES.length) % GUI_VALUES.length];
    }

    public static SpySuit byId(String id) {
        for (SpySuit suit : values()) {
            if (suit.id.equals(id)) {
                return suit;
            }
        }
        return NONE;
    }
}
