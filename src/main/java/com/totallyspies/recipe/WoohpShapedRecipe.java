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
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Shaped 3x3 recipe that can only be crafted inside the WOOHP Crafting Table.
 * Delegates matching & JSON/network parsing to vanilla's ShapedRecipe for full compatibility.
 */
public class WoohpShapedRecipe implements WoohpCraftingRecipe {
    private final ShapedRecipe delegate;

    public WoohpShapedRecipe(ShapedRecipe delegate) {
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
    public int getPatternWidth() {
        return delegate.getWidth();
    }

    @Override
    public int getPatternHeight() {
        return delegate.getHeight();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.WOOHP_SHAPED.get();
    }

    public static class Serializer implements RecipeSerializer<WoohpShapedRecipe> {
        @Override
        public WoohpShapedRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            ShapedRecipe shaped = RecipeSerializer.SHAPED_RECIPE.fromJson(recipeId, json);
            return new WoohpShapedRecipe(shaped);
        }

        @Nullable
        @Override
        public WoohpShapedRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
            ShapedRecipe shaped = RecipeSerializer.SHAPED_RECIPE.fromNetwork(recipeId, buffer);
            return shaped != null ? new WoohpShapedRecipe(shaped) : null;
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, WoohpShapedRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe.delegate);
        }
    }
}
