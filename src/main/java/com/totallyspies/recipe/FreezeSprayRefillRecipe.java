package com.totallyspies.recipe;

import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeSerializers;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class FreezeSprayRefillRecipe extends CustomRecipe implements WoohpCraftingRecipe {
    public FreezeSprayRefillRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.WOOHP_CRAFTING.get();
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        RefillInput input = findInput(container);
        return input.freezeSpray != null && input.snowballs > 0 && input.snowballs <= input.freezeSpray.getDamageValue();
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        RefillInput input = findInput(container);
        if (input.freezeSpray == null || input.snowballs <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack repaired = input.freezeSpray.copy();
        repaired.setCount(1);
        repaired.setDamageValue(Math.max(0, repaired.getDamageValue() - input.snowballs));
        return repaired;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.FREEZE_SPRAY_REFILL.get();
    }

    private static RefillInput findInput(CraftingContainer container) {
        ItemStack freezeSpray = null;
        int snowballs = 0;

        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.is(ModItems.FREEZE_SPRAY.get())) {
                if (freezeSpray != null) {
                    return RefillInput.invalid();
                }
                freezeSpray = stack;
            } else if (stack.is(Items.SNOWBALL)) {
                snowballs++;
            } else {
                return RefillInput.invalid();
            }
        }

        return new RefillInput(freezeSpray, snowballs);
    }

    private record RefillInput(ItemStack freezeSpray, int snowballs) {
        private static RefillInput invalid() {
            return new RefillInput(null, 0);
        }
    }
}
