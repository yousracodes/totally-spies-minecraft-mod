package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.recipe.WoohpCraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipeTypes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, TotallySpies.MOD_ID);

    public static final RegistryObject<RecipeType<WoohpCraftingRecipe>> WOOHP_CRAFTING =
            RECIPE_TYPES.register(
                    "woohp_crafting",
                    () -> new RecipeType<>() {
                        @Override
                        public String toString() {
                            return TotallySpies.MOD_ID + ":woohp_crafting";
                        }
                    }
            );

    private ModRecipeTypes() {
    }

    public static void register(IEventBus eventBus) {
        RECIPE_TYPES.register(eventBus);
    }
}
