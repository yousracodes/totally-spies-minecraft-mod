package com.totallyspies.spy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record SpyOutfit(
        SpySuit baseSuit,
        OutfitOuterwear outerwear,
        OutfitHeadwear headwear,
        OutfitColor accentColor,
        boolean hideArmor,
        String customTextureId,
        CustomOutfitSlot customSlot
) {
    public static final SpyOutfit EMPTY = new SpyOutfit(
            SpySuit.NONE,
            OutfitOuterwear.NONE,
            OutfitHeadwear.NONE,
            OutfitColor.DEFAULT,
            false,
            "",
            CustomOutfitSlot.NONE
    );

    public static final int PRESET_COUNT = 6;
    public static final int MAX_CUSTOM_IMPORTS = 16;
    public static final int MAX_CUSTOM_PNG_BYTES = 32 * 1024;

    public static SpyOutfit defaultPreset(int slot) {
        return switch (slot) {
            case 0 -> new SpyOutfit(SpySuit.RED, OutfitOuterwear.SPY_BELT, OutfitHeadwear.COMMS_HEADSET, OutfitColor.CLOVER_RED, true, "", CustomOutfitSlot.NONE);
            case 1 -> new SpyOutfit(SpySuit.STEALTH, OutfitOuterwear.TRENCH_COAT, OutfitHeadwear.SUNGLASSES, OutfitColor.SAM_GREEN, true, "", CustomOutfitSlot.NONE);
            case 2 -> new SpyOutfit(SpySuit.ARCTIC, OutfitOuterwear.WINTER_PARKA, OutfitHeadwear.HOLO_VISOR, OutfitColor.CYBER_CYAN, true, "", CustomOutfitSlot.NONE);
            case 3 -> new SpyOutfit(SpySuit.SAM, OutfitOuterwear.TECH_JACKET, OutfitHeadwear.BERET, OutfitColor.SAM_GREEN, true, "", CustomOutfitSlot.NONE);
            case 4 -> new SpyOutfit(SpySuit.ALEX, OutfitOuterwear.SPY_BELT, OutfitHeadwear.SUNGLASSES, OutfitColor.ALEX_GOLD, true, "", CustomOutfitSlot.NONE);
            case 5 -> new SpyOutfit(SpySuit.CUSTOM, OutfitOuterwear.TECH_JACKET, OutfitHeadwear.HOLO_VISOR, OutfitColor.WOOHP_PINK, true, "", CustomOutfitSlot.NONE);
            default -> EMPTY;
        };
    }

    public SpyOutfit {
        baseSuit = baseSuit == null ? SpySuit.NONE : baseSuit;
        outerwear = outerwear == null ? OutfitOuterwear.NONE : outerwear;
        headwear = headwear == null ? OutfitHeadwear.NONE : headwear;
        accentColor = accentColor == null ? OutfitColor.DEFAULT : accentColor;
        customTextureId = customTextureId == null ? "" : customTextureId.trim();
        customSlot = customSlot == null ? CustomOutfitSlot.NONE : customSlot;
        if (customTextureId.isEmpty()) {
            customSlot = CustomOutfitSlot.NONE;
        }
    }

    public static SpyOutfit ofSuit(SpySuit suit) {
        return new SpyOutfit(suit, OutfitOuterwear.NONE, OutfitHeadwear.NONE, OutfitColor.DEFAULT, false, "", CustomOutfitSlot.NONE);
    }

    public boolean hasCustomLayer() {
        return !customTextureId.isEmpty() && customSlot != CustomOutfitSlot.NONE;
    }

    public boolean hasAnyVisualLayer() {
        return baseSuit.hasTexture() || outerwear.hasTexture() || headwear.hasTexture() || hasCustomLayer();
    }

    public int resolveHologramRgb() {
        if (accentColor != OutfitColor.DEFAULT) {
            return accentColor.getBeamRgb();
        }
        return switch (baseSuit) {
            case RED -> 0xFF4764;
            case SAM -> 0x3CE074;
            case ALEX -> 0xFFD645;
            case STEALTH -> 0x4CEBFF;
            case ARCTIC -> 0xA8E8FF;
            case CUSTOM, NONE -> 0xFF66C4;
        };
    }

    public SpyOutfit withBaseSuit(SpySuit nextSuit) {
        return new SpyOutfit(nextSuit, outerwear, headwear, accentColor, hideArmor, customTextureId, customSlot);
    }

    public SpyOutfit withOuterwear(OutfitOuterwear nextOuterwear) {
        return new SpyOutfit(baseSuit, nextOuterwear, headwear, accentColor, hideArmor, customTextureId, customSlot);
    }

    public SpyOutfit withHeadwear(OutfitHeadwear nextHeadwear) {
        return new SpyOutfit(baseSuit, outerwear, nextHeadwear, accentColor, hideArmor, customTextureId, customSlot);
    }

    public SpyOutfit withAccentColor(OutfitColor nextColor) {
        return new SpyOutfit(baseSuit, outerwear, headwear, nextColor, hideArmor, customTextureId, customSlot);
    }

    public SpyOutfit withHideArmor(boolean nextHideArmor) {
        return new SpyOutfit(baseSuit, outerwear, headwear, accentColor, nextHideArmor, customTextureId, customSlot);
    }

    public SpyOutfit withCustomLayer(String nextTextureId, CustomOutfitSlot nextSlot) {
        String safeId = nextTextureId == null ? "" : nextTextureId.trim();
        CustomOutfitSlot resolvedSlot = safeId.isEmpty() ? CustomOutfitSlot.NONE
                : (nextSlot == null || nextSlot == CustomOutfitSlot.NONE ? CustomOutfitSlot.OUTER : nextSlot);
        return new SpyOutfit(baseSuit, outerwear, headwear, accentColor, hideArmor, safeId, resolvedSlot);
    }

    public SpyOutfit withCustomSlot(CustomOutfitSlot nextSlot) {
        if (customTextureId.isEmpty()) {
            return this;
        }
        return new SpyOutfit(baseSuit, outerwear, headwear, accentColor, hideArmor, customTextureId, nextSlot);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("BaseSuit", baseSuit.getId());
        tag.putString("Outerwear", outerwear.getId());
        tag.putString("Headwear", headwear.getId());
        tag.putString("AccentColor", accentColor.getId());
        tag.putBoolean("HideArmor", hideArmor);
        if (!customTextureId.isEmpty()) {
            tag.putString("CustomTextureId", customTextureId);
            tag.putString("CustomSlot", customSlot.getId());
        }
        return tag;
    }

    public static SpyOutfit load(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return EMPTY;
        }
        return new SpyOutfit(
                SpySuit.byId(tag.getString("BaseSuit")),
                OutfitOuterwear.byId(tag.getString("Outerwear")),
                OutfitHeadwear.byId(tag.getString("Headwear")),
                OutfitColor.byId(tag.getString("AccentColor")),
                tag.getBoolean("HideArmor"),
                tag.getString("CustomTextureId"),
                CustomOutfitSlot.byId(tag.getString("CustomSlot"))
        );
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(baseSuit.getId(), 32);
        buffer.writeUtf(outerwear.getId(), 32);
        buffer.writeUtf(headwear.getId(), 32);
        buffer.writeUtf(accentColor.getId(), 32);
        buffer.writeBoolean(hideArmor);
        buffer.writeUtf(customTextureId, 64);
        buffer.writeUtf(customSlot.getId(), 16);
    }

    public static SpyOutfit decode(FriendlyByteBuf buffer) {
        return new SpyOutfit(
                SpySuit.byId(buffer.readUtf(32)),
                OutfitOuterwear.byId(buffer.readUtf(32)),
                OutfitHeadwear.byId(buffer.readUtf(32)),
                OutfitColor.byId(buffer.readUtf(32)),
                buffer.readBoolean(),
                buffer.readUtf(64),
                CustomOutfitSlot.byId(buffer.readUtf(16))
        );
    }
}
