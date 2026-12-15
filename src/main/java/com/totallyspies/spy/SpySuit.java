package com.totallyspies.spy;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

public enum SpySuit {
    NONE("none", "No Spy Suit", null, false, false, false, false, 0xFF66C4, "", ""),
    RED("red", "Clover Suit",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/red_spysuit.png"),
            false, false, false, false, 0xFF4764, "", ""),
    SAM("sam", "Sam Suit",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/sam_spysuit.png"),
            false, false, false, false, 0x3CE074, "", ""),
    ALEX("alex", "Alex Suit",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/alex_spysuit.png"),
            false, false, false, false, 0xFFD645, "", ""),
    STEALTH("stealth", "Stealth Ops Suit",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/stealth_spysuit.png"),
            false, false, false, false, 0x4CEBFF, "", ""),
    ARCTIC("arctic", "Arctic Spy Suit",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/arctic_spysuit.png"),
            false, false, false, false, 0xA8E8FF, "", ""),
    CUSTOM("custom", "Custom Catsuit",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/custom_spysuit.png"),
            true, false, false, false, 0xFF66C4, "", ""),

    // Community PlanetMinecraft Outfits (all credited to their original creators)
    SEA_ANGEL("sea_angel", "Sea Angel",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/sea_angel.png"),
            false, true, true, true, 0x7CCBFF, "lynsomnia",
            "https://www.planetminecraft.com/skin/sea-angel-base-6172833/"),
    SAKURA_DRESS("sakura_dress", "Sakura Dress",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/sakura_dress.png"),
            false, true, true, false, 0xFF9ED2, "SearchSolace",
            "https://www.planetminecraft.com/skin/sakura-dress-ftu/"),
    PURPLE_POTION("purple_potion", "Purple Potion",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/purple_potion.png"),
            false, true, true, true, 0x9B52E8, "UwuIsOnFire",
            "https://www.planetminecraft.com/skin/purple-potion-base/"),
    RUBY_RED("ruby_red", "Ruby Red",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/ruby_red.png"),
            false, true, true, false, 0xD62839, "FFTeller",
            "https://www.planetminecraft.com/skin/ruby-red-massivelooks/"),
    DEARY_GREEN("deary_green", "Deary Green",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/deary_green.png"),
            false, true, true, false, 0x4CD97B, "FFTeller",
            "https://www.planetminecraft.com/skin/deary-green-massivelooks-ftu/"),
    FLOWERY_SWEATER("flowery_sweater", "Flowery Sweater",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/flowery_sweater.png"),
            false, true, true, false, 0x89C4F4, "NovaWillowlighter",
            "https://www.planetminecraft.com/skin/flowery-sweater-ob/"),
    SUMMERGAL("summergal", "Summergal",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/summergal.png"),
            false, true, true, false, 0x5CC8FF, "FFTeller",
            "https://www.planetminecraft.com/skin/summergal-massivelooks-ftu/"),
    CALL_ME_ANYTIME("call_me_anytime", "Call Me Anytime",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/call_me_anytime.png"),
            false, true, true, false, 0xF2849E, "NovaWillowlighter",
            "https://www.planetminecraft.com/skin/call-me-anytime-ob/"),
    FLURRY_VEST("flurry_vest", "Flurry Vest",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/flurry_vest.png"),
            false, true, true, false, 0xAEE4FF, "NovaWillowlighter",
            "https://www.planetminecraft.com/skin/flurry-vest-ob/"),
    DARK_ACADEMIA("dark_academia", "Dark Academia",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/dark_academia.png"),
            false, true, true, true, 0xC89B3C, "FFTeller",
            "https://www.planetminecraft.com/skin/dark-academia-massivelooks-ftu/"),
    DRIFTING_THOUGHTS("drifting_thoughts", "Drifting Thoughts",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/drifting_thoughts.png"),
            false, true, true, false, 0x7AA6F5, "FFTeller",
            "https://www.planetminecraft.com/skin/drifting-thoughts-massivelooks-ftu/"),
    RED_THIEF("red_thief", "Red Thief",
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/spysuit/red_thief.png"),
            false, true, true, true, 0xB81D24, "FFTeller",
            "https://www.planetminecraft.com/skin/red-thief-6546788/");

    private static final SpySuit[] GUI_VALUES = values();

    private final String id;
    private final String displayName;
    private final ResourceLocation texture;
    private final boolean tintable;
    private final boolean slimAuthored;
    private final boolean secondLayer;
    private final boolean headOverlay;
    private final int hologramRgb;
    private final String creatorCredit;
    private final String sourceUrl;

    SpySuit(String id, String displayName, ResourceLocation texture, boolean tintable,
            boolean slimAuthored, boolean secondLayer, boolean headOverlay,
            int hologramRgb, String creatorCredit, String sourceUrl) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.tintable = tintable;
        this.slimAuthored = slimAuthored;
        this.secondLayer = secondLayer;
        this.headOverlay = headOverlay;
        this.hologramRgb = hologramRgb;
        this.creatorCredit = creatorCredit;
        this.sourceUrl = sourceUrl;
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

    public int getHologramRgb() {
        return hologramRgb;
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

    public int guiIndex() {
        return Arrays.asList(GUI_VALUES).indexOf(this);
    }

    public static int guiCount() {
        return GUI_VALUES.length;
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
