package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public final class ModDimensions {
    public static final ResourceKey<Level> WOOHP_LEVEL = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation(TotallySpies.MOD_ID, "woohp")
    );

    public static final ResourceKey<DimensionType> WOOHP_TYPE = ResourceKey.create(
            Registries.DIMENSION_TYPE,
            new ResourceLocation(TotallySpies.MOD_ID, "woohp")
    );

    private ModDimensions() {
    }
}
