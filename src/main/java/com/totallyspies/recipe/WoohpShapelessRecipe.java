package com.totallyspies.recipe;

import com.google.gson.JsonObject;
import com.totallyspies.registry.ModRecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Shapeless recipe that can only be crafted inside the WOOHP Crafting Table.
 */
public class WoohpShapelessRecipe implements WoohpCraftingRecipe {
    private final ShapelessRecipe delegate;

    public WoohpShapelessRecipe(ShapelessRecipe delegate) {
        this.delegate = delegate;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return delegate.matches(container, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        return delegate.assemble(container, registryAccess);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return delegate.canCraftInDimensions(width, height);
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return delegate.getResultItem(registryAccess);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return delegate.getIngredients();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        return delegate.getRemainingItems(container);
    }

    @Override
    public ResourceLocation getId() {
        return delegate.getId();
    }

    @Override
    public String getGroup() {
        return delegate.getGroup();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.WOOHP_SHAPELESS.get();
    }

    public static class Serializer implements RecipeSerializer<WoohpShapelessRecipe> {
        @Override
        public WoohpShapelessRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            ShapelessRecipe shapeless = RecipeSerializer.SHAPELESS_RECIPE.fromJson(recipeId, json);
            return new WoohpShapelessRecipe(shapeless);
        }

        @Nullable
        @Override
        public WoohpShapelessRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
            ShapelessRecipe shapeless = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(recipeId, buffer);
            return shapeless != null ? new WoohpShapelessRecipe(shapeless) : null;
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, WoohpShapelessRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer, recipe.delegate);
        }
    }
}
