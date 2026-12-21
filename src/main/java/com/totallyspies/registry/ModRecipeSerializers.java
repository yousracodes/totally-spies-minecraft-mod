package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.recipe.FreezeSprayRefillRecipe;
import com.totallyspies.recipe.TitaniumSpiderWebRefillRecipe;
import com.totallyspies.recipe.WoohpShapedRecipe;
import com.totallyspies.recipe.WoohpShapelessRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, TotallySpies.MOD_ID);

    public static final RegistryObject<RecipeSerializer<WoohpShapedRecipe>> WOOHP_SHAPED =
            RECIPE_SERIALIZERS.register("woohp_shaped", WoohpShapedRecipe.Serializer::new);

    public static final RegistryObject<RecipeSerializer<WoohpShapelessRecipe>> WOOHP_SHAPELESS =
            RECIPE_SERIALIZERS.register("woohp_shapeless", WoohpShapelessRecipe.Serializer::new);

    public static final RegistryObject<RecipeSerializer<FreezeSprayRefillRecipe>> FREEZE_SPRAY_REFILL =
            RECIPE_SERIALIZERS.register(
                    "freeze_spray_refill",
                    () -> new SimpleCraftingRecipeSerializer<>(FreezeSprayRefillRecipe::new)
            );

    public static final RegistryObject<RecipeSerializer<TitaniumSpiderWebRefillRecipe>> TITANIUM_SPIDER_WEB_REFILL =
            RECIPE_SERIALIZERS.register(
                    "titanium_spider_web_refill",
                    () -> new SimpleCraftingRecipeSerializer<>(TitaniumSpiderWebRefillRecipe::new)
            );

    private ModRecipeSerializers() {
    }

    public static void register(IEventBus eventBus) {
        RECIPE_SERIALIZERS.register(eventBus);
    }
}
