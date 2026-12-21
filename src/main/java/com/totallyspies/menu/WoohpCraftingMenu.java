package com.totallyspies.menu;

import com.totallyspies.blockentity.WoohpCraftingTableBlockEntity;
import com.totallyspies.recipe.WoohpCraftingRecipe;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModMenus;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Container menu for the dedicated WOOHP Crafting Table.
 * Exclusively matches recipes of type {@link ModRecipeTypes#WOOHP_CRAFTING}.
 */
public class WoohpCraftingMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = 0;
    public static final int CRAFT_SLOT_START = 1;
    public static final int CRAFT_SLOT_END = 10;
    public static final int INV_SLOT_START = 10;
    public static final int INV_SLOT_END = 37;
    public static final int HOTBAR_SLOT_START = 37;
    public static final int HOTBAR_SLOT_END = 46;

    // Pixel-aligned layout constants shared with WoohpCraftingScreen
    public static final int GRID_X = 137;
    public static final int GRID_Y = 28;
    public static final int RESULT_X = 219;
    public static final int RESULT_Y = 47;
    public static final int INV_X = 151;
    public static final int INV_Y = 130;
    public static final int HOTBAR_Y = 188;

    private final CraftingContainer craftSlots = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer resultSlots = new ResultContainer();
    private final ContainerLevelAccess access;
    private final Player player;
    private final BlockPos blockPos;
    @Nullable
    private final WoohpCraftingTableBlockEntity blockEntity;

    public WoohpCraftingMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData));
    }

    public WoohpCraftingMenu(int containerId, Inventory playerInventory, @Nullable WoohpCraftingTableBlockEntity blockEntity) {
        super(ModMenus.WOOHP_CRAFTING.get(), containerId);
        this.player = playerInventory.player;
        this.blockEntity = blockEntity;
        this.blockPos = blockEntity != null ? blockEntity.getBlockPos() : playerInventory.player.blockPosition();
        this.access = blockEntity != null && blockEntity.getLevel() != null
                ? ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos())
                : ContainerLevelAccess.NULL;

        // Slot 0: Crafting Output
        this.addSlot(new WoohpResultSlot(playerInventory.player, this.craftSlots, this.resultSlots, 0, RESULT_X, RESULT_Y));

        // Slots 1..9: 3x3 WOOHP Crafting Grid
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(this.craftSlots, col + row * 3, GRID_X + col * 18, GRID_Y + row * 18));
            }
        }

        // Slots 10..36: Player Main Inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }

        // Slots 37..45: Player Hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, INV_X + col * 18, HOTBAR_Y));
        }
    }

    @Nullable
    private static WoohpCraftingTableBlockEntity resolveBlockEntity(Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        return be instanceof WoohpCraftingTableBlockEntity tableBe ? tableBe : null;
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    public ItemStack getResultPreview() {
        return resultSlots.getItem(0);
    }

    @Override
    public void slotsChanged(Container container) {
        this.access.execute((level, pos) -> updateCraftingResult(level));
    }

    private void updateCraftingResult(Level level) {
        if (level.isClientSide) {
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer) this.player;
        ItemStack result = ItemStack.EMPTY;
        Optional<WoohpCraftingRecipe> match = level.getServer().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), this.craftSlots, level);

        if (match.isPresent()) {
            WoohpCraftingRecipe recipe = match.get();
            if (this.resultSlots.setRecipeUsed(level, serverPlayer, recipe)) {
                ItemStack assembled = recipe.assemble(this.craftSlots, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) {
                    result = assembled;
                }
            }
        }

        this.resultSlots.setItem(0, result);
        setRemoteSlot(0, result);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(this.containerId, incrementStateId(), 0, result));

        // Update the in-world hologram preview when a valid recipe is assembled
        if (!result.isEmpty() && blockEntity != null) {
            blockEntity.setPreviewItem(result);
        }
    }

    /**
     * Clears the 3x3 crafting grid back into the player's inventory (or drops if full).
     */
    public void clearGrid() {
        for (int i = 0; i < craftSlots.getContainerSize(); i++) {
            ItemStack stack = craftSlots.removeItemNoUpdate(i);
            if (!stack.isEmpty()) {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
        slotsChanged(craftSlots);
        broadcastChanges();
    }

    /**
     * Auto-fills the 3x3 crafting grid with ingredients from the player's inventory for a WOOHP recipe.
     */
    public void autoFillRecipe(ResourceLocation recipeId) {
        Level level = player.level();
        if (level.isClientSide || level.getServer() == null) {
            return;
        }

        Optional<WoohpCraftingRecipe> recipeOpt = level.getServer().getRecipeManager()
                .byKey(recipeId)
                .filter(r -> r instanceof WoohpCraftingRecipe)
                .map(r -> (WoohpCraftingRecipe) r);

        if (recipeOpt.isEmpty()) {
            return;
        }

        WoohpCraftingRecipe recipe = recipeOpt.get();
        clearGrid();

        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        int width = recipe.getPatternWidth();
        int height = recipe.getPatternHeight();

        if (width > 0 && height > 0) {
            // Shaped recipe: place in exact pattern slots
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    int idx = col + row * width;
                    if (idx >= ingredients.size()) {
                        continue;
                    }
                    Ingredient ing = ingredients.get(idx);
                    if (ing.isEmpty()) {
                        continue;
                    }
                    ItemStack taken = takeMatchingFromPlayer(ing);
                    if (!taken.isEmpty()) {
                        craftSlots.setItem(col + row * 3, taken);
                    }
                }
            }
        } else {
            // Shapeless recipe: place sequentially into slots 0..8
            int slotIdx = 0;
            for (Ingredient ing : ingredients) {
                if (ing.isEmpty() || slotIdx >= 9) {
                    continue;
                }
                ItemStack taken = takeMatchingFromPlayer(ing);
                if (!taken.isEmpty()) {
                    craftSlots.setItem(slotIdx, taken);
                }
                slotIdx++;
            }
        }

        slotsChanged(craftSlots);
        broadcastChanges();
    }

    /**
     * Updates the in-world holographic projection on top of the table to match a selected blueprint.
     */
    public void updateTablePreview(ResourceLocation recipeId) {
        Level level = player.level();
        if (level.isClientSide || level.getServer() == null || blockEntity == null) {
            return;
        }
        level.getServer().getRecipeManager()
                .byKey(recipeId)
                .filter(r -> r instanceof WoohpCraftingRecipe)
                .map(r -> r.getResultItem(level.registryAccess()))
                .ifPresent(blockEntity::setPreviewItem);
    }

    private ItemStack takeMatchingFromPlayer(Ingredient ingredient) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack candidate = inv.items.get(i);
            if (!candidate.isEmpty() && ingredient.test(candidate)) {
                ItemStack single = candidate.split(1);
                if (candidate.isEmpty()) {
                    inv.items.set(i, ItemStack.EMPTY);
                }
                return single;
            }
        }
        return ItemStack.EMPTY;
    }

    private void onCraftSuccess(ItemStack crafted) {
        this.access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 1.35F);
                level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5F, 1.55F);
                serverLevel.sendParticles(
                        ParticleTypes.END_ROD,
                        pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D,
                        14, 0.28D, 0.22D, 0.28D, 0.045D
                );
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D,
                        10, 0.25D, 0.15D, 0.25D, 0.06D
                );
            }
            if (blockEntity != null) {
                blockEntity.triggerCraftPulse(crafted);
            }
        });
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.craftSlots));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.WOOHP_CRAFTING_TABLE.get());
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.resultSlots && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index == RESULT_SLOT) {
                this.access.execute((level, pos) -> stack.getItem().onCraftedBy(stack, level, player));
                if (!this.moveItemStackTo(stack, INV_SLOT_START, HOTBAR_SLOT_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index >= INV_SLOT_START && index < HOTBAR_SLOT_END) {
                if (!this.moveItemStackTo(stack, CRAFT_SLOT_START, CRAFT_SLOT_END, false)) {
                    if (index < INV_SLOT_END) {
                        if (!this.moveItemStackTo(stack, HOTBAR_SLOT_START, HOTBAR_SLOT_END, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, INV_SLOT_START, INV_SLOT_END, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(stack, INV_SLOT_START, HOTBAR_SLOT_END, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, stack);
            if (index == RESULT_SLOT) {
                player.drop(stack, false);
            }
        }
        return copy;
    }

    /**
     * Custom result slot that consumes WOOHP recipe ingredients (preserving container remainders)
     * and fires the WOOHP fabrication sound, particles, and holographic pulse.
     */
    private final class WoohpResultSlot extends Slot {
        private final CraftingContainer craftGrid;
        private final Player slotPlayer;
        private int removeCount;

        private WoohpResultSlot(Player player, CraftingContainer craftGrid, Container resultContainer, int slot, int x, int y) {
            super(resultContainer, slot, x, y);
            this.slotPlayer = player;
            this.craftGrid = craftGrid;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack remove(int amount) {
            if (this.hasItem()) {
                this.removeCount += Math.min(amount, this.getItem().getCount());
            }
            return super.remove(amount);
        }

        @Override
        protected void onQuickCraft(ItemStack stack, int amount) {
            this.removeCount += amount;
            this.checkTakeAchievements(stack);
        }

        @Override
        protected void onSwapCraft(int amount) {
            this.removeCount += amount;
        }

        @Override
        protected void checkTakeAchievements(ItemStack stack) {
            if (this.removeCount > 0) {
                stack.onCraftedBy(this.slotPlayer.level(), this.slotPlayer, this.removeCount);
                ForgeEventFactory.firePlayerCraftingEvent(this.slotPlayer, stack, this.craftGrid);
            }
            if (this.container instanceof ResultContainer rc) {
                rc.awardUsedRecipes(this.slotPlayer, this.craftGrid.getItems());
            }
            this.removeCount = 0;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            this.checkTakeAchievements(stack);
            ForgeHooks.setCraftingPlayer(player);
            NonNullList<ItemStack> remaining = player.level().getRecipeManager()
                    .getRemainingItemsFor(ModRecipeTypes.WOOHP_CRAFTING.get(), this.craftGrid, player.level());
            ForgeHooks.setCraftingPlayer(null);

            for (int i = 0; i < remaining.size(); i++) {
                ItemStack gridStack = this.craftGrid.getItem(i);
                ItemStack remStack = remaining.get(i);
                if (!gridStack.isEmpty()) {
                    this.craftGrid.removeItem(i, 1);
                    gridStack = this.craftGrid.getItem(i);
                }
                if (!remStack.isEmpty()) {
                    if (gridStack.isEmpty()) {
                        this.craftGrid.setItem(i, remStack);
                    } else if (ItemStack.isSameItemSameTags(gridStack, remStack)) {
                        remStack.grow(gridStack.getCount());
                        this.craftGrid.setItem(i, remStack);
                    } else if (!this.slotPlayer.getInventory().add(remStack)) {
                        this.slotPlayer.drop(remStack, false);
                    }
                }
            }

            onCraftSuccess(stack);
            slotsChanged(this.craftGrid);
        }
    }
}
