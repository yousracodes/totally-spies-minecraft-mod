package com.totallyspies.spy;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

public enum SpySuit {
    NONE("none", "No Spy Suit", null),
    RED("red", "Red Spy Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/red_spysuit.png")),
    SAM("sam", "Sam Spy Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/sam_spysuit.png")),
    ALEX("alex", "Alex Spy Suit", new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/alex_spysuit.png"));

    private static final SpySuit[] GUI_VALUES = {NONE, RED, SAM, ALEX};

    private final String id;
    private final String displayName;
    private final ResourceLocation texture;

    SpySuit(String id, String displayName, ResourceLocation texture) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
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
