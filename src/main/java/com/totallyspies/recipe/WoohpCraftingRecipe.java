package com.totallyspies.recipe;

import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Marker interface for all recipes crafted exclusively in the WOOHP Crafting Table.
 */
public interface WoohpCraftingRecipe extends Recipe<CraftingContainer> {
    @Override
    default RecipeType<?> getType() {
        return ModRecipeTypes.WOOHP_CRAFTING.get();
    }

    @Override
    default ItemStack getToastSymbol() {
        return new ItemStack(ModBlocks.WOOHP_CRAFTING_TABLE.get());
    }

    /**
     * Returns the shaped pattern width (1..3), or 0 for shapeless / special recipes.
     */
    default int getPatternWidth() {
        return 0;
    }

    /**
     * Returns the shaped pattern height (1..3), or 0 for shapeless / special recipes.
     */
    default int getPatternHeight() {
        return 0;
    }
}
