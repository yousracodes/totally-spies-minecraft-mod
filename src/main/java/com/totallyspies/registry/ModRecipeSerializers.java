package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.recipe.FreezeSprayRefillRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, TotallySpies.MOD_ID);

    public static final RegistryObject<RecipeSerializer<FreezeSprayRefillRecipe>> FREEZE_SPRAY_REFILL =
            RECIPE_SERIALIZERS.register(
                    "freeze_spray_refill",
                    () -> new SimpleCraftingRecipeSerializer<>(FreezeSprayRefillRecipe::new)
            );

    private ModRecipeSerializers() {
    }

    public static void register(IEventBus eventBus) {
        RECIPE_SERIALIZERS.register(eventBus);
    }
}
