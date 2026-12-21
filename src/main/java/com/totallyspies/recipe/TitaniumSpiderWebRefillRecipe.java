package com.totallyspies.recipe;

import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeSerializers;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class TitaniumSpiderWebRefillRecipe extends CustomRecipe implements WoohpCraftingRecipe {
    public TitaniumSpiderWebRefillRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.WOOHP_CRAFTING.get();
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        RefillInput input = findInput(container);
        return input.gadget != null && input.metallicCobwebs > 0
                && input.metallicCobwebs <= input.gadget.getDamageValue();
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        RefillInput input = findInput(container);
        if (input.gadget == null || input.metallicCobwebs <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack refilled = input.gadget.copy();
        refilled.setCount(1);
        refilled.setDamageValue(Math.max(0, refilled.getDamageValue() - input.metallicCobwebs));
        return refilled;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.TITANIUM_SPIDER_WEB_REFILL.get();
    }

    private static RefillInput findInput(CraftingContainer container) {
        ItemStack gadget = null;
        int metallicCobwebs = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.TITANIUM_SPIDER_WEB.get())) {
                if (gadget != null) {
                    return RefillInput.invalid();
                }
                gadget = stack;
            } else if (stack.is(ModItems.METALLIC_COBWEB.get())) {
                metallicCobwebs++;
            } else {
                return RefillInput.invalid();
            }
        }
        return new RefillInput(gadget, metallicCobwebs);
    }

    private record RefillInput(ItemStack gadget, int metallicCobwebs) {
        private static RefillInput invalid() {
            return new RefillInput(null, 0);
        }
    }
}
