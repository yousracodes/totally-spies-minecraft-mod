package com.totallyspies.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.menu.WoohpCraftingMenu;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.WoohpCraftingActionPacket;
import com.totallyspies.recipe.WoohpCraftingRecipe;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Custom animated WOOHP Crafting Table UI:
 * - Left sidebar with live search, craftability indicators, scrollable WOOHP blueprint list,
 *   and a color-coded Required Ingredients breakdown panel.
 * - Center 3x3 crafting grid with ghost ingredient overlays, Auto-Fill & Clear buttons,
 *   and an animated energy flow arrow into the glowing output slot.
 * - Right 3D Holographic Model Preview viewport (auto-spinning & mouse-draggable)
 *   that displays the gadget's actual 3D model before and during crafting.
 */
public final class WoohpCraftingScreen extends AbstractContainerScreen<WoohpCraftingMenu> {
    private static final int SIDEBAR_W = 124;
    private static final int MAIN_X = 126;
    private static final int MAIN_W = 212;

    // Sidebar list bounds (relative to leftPos / topPos)
    private static final int LIST_X = 6;
    private static final int LIST_Y = 40;
    private static final int LIST_W = 112;
    private static final int ROW_H = 19;
    private static final int VISIBLE_ROWS = 5;

    // Ingredients panel bounds (bottom of sidebar)
    private static final int ING_X = 6;
    private static final int ING_Y = 142;
    private static final int ING_W = 112;
    private static final int ING_H = 66;

    // 3D Hologram Preview Stage bounds (top-right of main deck)
    private static final int HOLO_X = 246;
    private static final int HOLO_Y = 24;
    private static final int HOLO_W = 84;
    private static final int HOLO_H = 82;

    private final List<WoohpCraftingRecipe> allRecipes = new ArrayList<>();
    private final List<WoohpCraftingRecipe> filteredRecipes = new ArrayList<>();
    private final Map<WoohpCraftingRecipe, List<IngredientRequirement>> ingredientCache = new java.util.IdentityHashMap<>();
    private final Map<WoohpCraftingRecipe, Boolean> craftableCache = new java.util.IdentityHashMap<>();
    private int[] selectedHaveCounts = new int[0];
    @Nullable
    private WoohpCraftingRecipe selectedRecipe;
    private int scrollOffset = 0;

    private EditBox searchBox;
    private Button autoFillButton;
    private Button clearButton;

    // Animations & interactive 3D preview state
    private float animTicks = 0.0F;
    private float craftBurstTimer = 0.0F;
    private ItemStack lastObservedResult = ItemStack.EMPTY;
    private float previewYaw = 25.0F;
    private float previewPitch = -14.0F;
    private boolean draggingPreview = false;
    private double lastDragX = 0.0D;
    private double lastDragY = 0.0D;
    private long lastRowClickMs = 0L;
    @Nullable
    private WoohpCraftingRecipe lastClickedRecipe;

    public WoohpCraftingScreen(WoohpCraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 338;
        this.imageHeight = 214;
        this.titleLabelX = MAIN_X + 8;
        this.titleLabelY = 7;
        this.inventoryLabelX = WoohpCraftingMenu.INV_X;
        this.inventoryLabelY = WoohpCraftingMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        loadWoohpRecipes();

        this.searchBox = new EditBox(this.font, leftPos + LIST_X + 1, topPos + 23, LIST_W - 2, 13,
                Component.translatable("gui.totallyspies.woohp_crafting.search"));
        this.searchBox.setMaxLength(40);
        this.searchBox.setBordered(true);
        this.searchBox.setTextColor(0xFFE0FFFF);
        this.searchBox.setHint(Component.translatable("gui.totallyspies.woohp_crafting.search"));
        this.searchBox.setResponder(text -> {
            scrollOffset = 0;
            rebuildFilteredList();
        });
        addRenderableWidget(this.searchBox);

        this.autoFillButton = addRenderableWidget(
                Button.builder(Component.translatable("gui.totallyspies.woohp_crafting.autofill"), btn -> {
                            if (selectedRecipe != null) {
                                ModNetworking.CHANNEL.sendToServer(
                                        new WoohpCraftingActionPacket(WoohpCraftingActionPacket.ACTION_AUTO_FILL, selectedRecipe.getId()));
                            }
                        })
                        .bounds(leftPos + WoohpCraftingMenu.GRID_X, topPos + 88, 56, 16)
                        .build()
        );

        this.clearButton = addRenderableWidget(
                Button.builder(Component.translatable("gui.totallyspies.woohp_crafting.clear"), btn ->
                                ModNetworking.CHANNEL.sendToServer(
                                        new WoohpCraftingActionPacket(WoohpCraftingActionPacket.ACTION_CLEAR, null)))
                        .bounds(leftPos + WoohpCraftingMenu.GRID_X + 60, topPos + 88, 42, 16)
                        .build()
        );

        rebuildFilteredList();
        if (selectedRecipe == null && !filteredRecipes.isEmpty()) {
            selectRecipe(filteredRecipes.get(0), false);
        }
    }

    private void loadWoohpRecipes() {
        allRecipes.clear();
        ingredientCache.clear();
        craftableCache.clear();
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        var registryAccess = minecraft.level.registryAccess();
        for (WoohpCraftingRecipe recipe : minecraft.level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.WOOHP_CRAFTING.get())) {
            if (!recipe.isSpecial() && !recipe.getResultItem(registryAccess).isEmpty()) {
                allRecipes.add(recipe);
                ingredientCache.put(recipe, computeAggregatedIngredients(recipe));
            }
        }
        allRecipes.sort(Comparator.comparing(r ->
                r.getResultItem(registryAccess).getHoverName().getString().toLowerCase(Locale.ROOT)));
        refreshCraftabilityCache();
    }

    private void rebuildFilteredList() {
        filteredRecipes.clear();
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        String query = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        var registryAccess = minecraft.level.registryAccess();
        for (WoohpCraftingRecipe recipe : allRecipes) {
            if (query.isEmpty() || recipe.getResultItem(registryAccess).getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)) {
                filteredRecipes.add(recipe);
            }
        }
        int maxScroll = Math.max(0, filteredRecipes.size() - VISIBLE_ROWS);
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);
    }

    private void selectRecipe(WoohpCraftingRecipe recipe, boolean playSound) {
        this.selectedRecipe = recipe;
        refreshSelectedHaveCounts();
        if (playSound && minecraft != null && minecraft.player != null) {
            minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.4F);
        }
        ModNetworking.CHANNEL.sendToServer(
                new WoohpCraftingActionPacket(WoohpCraftingActionPacket.ACTION_PREVIEW, recipe.getId()));
    }

    private void refreshCraftabilityCache() {
        for (WoohpCraftingRecipe recipe : allRecipes) {
            boolean craftable = true;
            for (IngredientRequirement req : getAggregatedIngredients(recipe)) {
                if (countPlayerMatching(req.ingredient) < req.needed) {
                    craftable = false;
                    break;
                }
            }
            craftableCache.put(recipe, craftable);
        }
        refreshSelectedHaveCounts();
    }

    private void refreshSelectedHaveCounts() {
        if (selectedRecipe == null) {
            selectedHaveCounts = new int[0];
            return;
        }
        List<IngredientRequirement> reqs = getAggregatedIngredients(selectedRecipe);
        if (selectedHaveCounts.length != reqs.size()) {
            selectedHaveCounts = new int[reqs.size()];
        }
        for (int i = 0; i < reqs.size(); i++) {
            selectedHaveCounts[i] = countPlayerMatching(reqs.get(i).ingredient);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        animTicks += 1.0F;
        if (craftBurstTimer > 0.0F) {
            craftBurstTimer = Math.max(0.0F, craftBurstTimer - 1.0F);
        }
        if (searchBox != null) {
            searchBox.tick();
        }
        if (autoFillButton != null) {
            autoFillButton.active = selectedRecipe != null;
        }

        // Refresh craftability & ingredient counts at 10 Hz (every 2 ticks) instead of every render frame
        if (((int) animTicks & 1) == 0) {
            refreshCraftabilityCache();
        }

        // Detect when a crafted output was just taken out of slot 0 to play the UI burst FX
        ItemStack currentResult = menu.getResultPreview();
        if (!lastObservedResult.isEmpty() && currentResult.isEmpty()) {
            craftBurstTimer = 18.0F;
            refreshCraftabilityCache();
        }
        lastObservedResult = currentResult.copy();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderSidebarTooltips(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        float time = animTicks + partialTick;
        int x = leftPos;
        int y = topPos;

        // 1. Left Sidebar Chassis (WOOHP Blueprints + Ingredients)
        drawTechPanel(graphics, x, y, SIDEBAR_W, imageHeight, 0xFF0E1D33, 0xFF22C7F0, 0xFF141122);
        graphics.fill(x + 3, y + 3, x + SIDEBAR_W - 3, y + 18, 0xFF163B59);
        graphics.fill(x + 3, y + 18, x + SIDEBAR_W - 3, y + 19, 0xFF3CE8FF);
        graphics.drawString(font, Component.translatable("gui.totallyspies.woohp_crafting.blueprints"),
                x + 7, y + 7, 0xFF9DF7FF, false);

        // 2. Right Main Fabrication Deck Chassis
        int mx = x + MAIN_X;
        drawTechPanel(graphics, mx, y, MAIN_W, imageHeight, 0xFF8C0D52, 0xFFE8268F, 0xFF1A1324);
        graphics.fill(mx + 3, y + 3, mx + MAIN_W - 3, y + 18, 0xFFC71A77);
        graphics.fill(mx + 3, y + 18, mx + MAIN_W - 3, y + 19, 0xFFFF88CC);

        // Animated holographic scan sweep across main header
        int sweepX = mx + 6 + (int) ((time * 2.2F) % (MAIN_W - 36));
        graphics.fill(sweepX, y + 3, sweepX + 24, y + 18, 0x2840F4FF);

        // Decorative WOOHP status LEDs in top-right header
        float ledPulse = 0.5F + 0.5F * Mth.sin(time * 0.22F);
        int cyanLed = ledPulse > 0.5F ? 0xFF40F8FF : 0xFF1A7C99;
        graphics.fill(mx + MAIN_W - 22, y + 8, mx + MAIN_W - 18, y + 12, cyanLed);
        graphics.fill(mx + MAIN_W - 14, y + 8, mx + MAIN_W - 10, y + 12, 0xFFFFD038);

        // 3. 3x3 Crafting Grid Bay
        boolean hasResult = !menu.getResultPreview().isEmpty();
        int gridGlow = hasResult ? 0xFF28E0FF : 0xFF4D3460;
        graphics.fill(x + WoohpCraftingMenu.GRID_X - 3, y + WoohpCraftingMenu.GRID_Y - 3,
                x + WoohpCraftingMenu.GRID_X + 55, y + WoohpCraftingMenu.GRID_Y + 55, 0xFF120C1A);
        drawOutline(graphics, x + WoohpCraftingMenu.GRID_X - 3, y + WoohpCraftingMenu.GRID_Y - 3, 58, 58, gridGlow);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawSlotBox(graphics, x + WoohpCraftingMenu.GRID_X + col * 18 - 1,
                        y + WoohpCraftingMenu.GRID_Y + row * 18 - 1, 0xFF2A1D36, 0xFF4E3861);
            }
        }

        // Ghost ingredient hints inside empty 3x3 grid slots when a sidebar recipe is selected
        renderGhostIngredients(graphics, x, y, time);

        // 4. Animated Energy Flow Arrow
        renderAnimatedArrow(graphics, x + 195, y + 51, time, hasResult);

        // 5. Glowing Output Pod around Result Slot
        int rx = x + WoohpCraftingMenu.RESULT_X;
        int ry = y + WoohpCraftingMenu.RESULT_Y;
        int podBorder = hasResult ? (0xFF28F0FF) : 0xFF5D3F69;
        if (craftBurstTimer > 0.0F) {
            podBorder = 0xFFFFFFFF;
        }
        graphics.fill(rx - 4, ry - 4, rx + 20, ry + 20, 0xFF141024);
        drawOutline(graphics, rx - 4, ry - 4, 24, 24, podBorder);
        drawSlotBox(graphics, rx - 1, ry - 1, 0xFF261E38, hasResult ? 0xFF44D8FF : 0xFF5A4069);

        // Craft burst ring animation around the result slot
        if (craftBurstTimer > 0.0F) {
            float p = 1.0F - (craftBurstTimer / 18.0F);
            int expand = (int) (p * 14.0F);
            int alpha = (int) ((1.0F - p) * 220.0F) << 24;
            drawOutline(graphics, rx - 4 - expand, ry - 4 - expand, 24 + expand * 2, 24 + expand * 2, alpha | 0x0040F8FF);
        }

        // 6. 3D Holographic Model Preview Viewport
        renderHologramPreviewStage(graphics, x + HOLO_X, y + HOLO_Y, time, mouseX, mouseY);

        // 7. Player Inventory & Hotbar Bay
        graphics.fill(x + WoohpCraftingMenu.INV_X - 4, y + WoohpCraftingMenu.INV_Y - 4,
                x + WoohpCraftingMenu.INV_X + 164, y + WoohpCraftingMenu.HOTBAR_Y + 19, 0xFF120C1A);
        drawOutline(graphics, x + WoohpCraftingMenu.INV_X - 4, y + WoohpCraftingMenu.INV_Y - 4, 168, 81, 0xFF442E54);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(graphics, x + WoohpCraftingMenu.INV_X + col * 18 - 1,
                        y + WoohpCraftingMenu.INV_Y + row * 18 - 1, 0xFF2A1D36, 0xFF4E3861);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBox(graphics, x + WoohpCraftingMenu.INV_X + col * 18 - 1,
                    y + WoohpCraftingMenu.HOTBAR_Y - 1, 0xFF332342, 0xFF6B4880);
        }

        // 8. Sidebar Recipe List & Required Ingredients Breakdown
        renderRecipeSidebar(graphics, x, y, mouseX, mouseY);
        renderIngredientsPanel(graphics, x, y, time);
    }

    private void renderGhostIngredients(GuiGraphics graphics, int x, int y, float time) {
        if (selectedRecipe == null || minecraft == null || minecraft.level == null) {
            return;
        }
        NonNullList<Ingredient> ingredients = selectedRecipe.getIngredients();
        int width = selectedRecipe.getPatternWidth();
        int height = selectedRecipe.getPatternHeight();
        int cycle = (int) (time / 24.0F);

        if (width > 0 && height > 0) {
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    int idx = col + row * width;
                    if (idx >= ingredients.size()) continue;
                    int gridSlot = col + row * 3;
                    drawGhostInSlot(graphics, x, y, gridSlot, ingredients.get(idx), cycle);
                }
            }
        } else {
            int slotIdx = 0;
            for (Ingredient ing : ingredients) {
                if (ing.isEmpty() || slotIdx >= 9) continue;
                drawGhostInSlot(graphics, x, y, slotIdx, ing, cycle);
                slotIdx++;
            }
        }
    }

    private void drawGhostInSlot(GuiGraphics graphics, int x, int y, int gridSlot, Ingredient ing, int cycle) {
        if (ing.isEmpty()) {
            return;
        }
        // Only show ghost if the crafting slot is currently empty
        if (!menu.slots.get(WoohpCraftingMenu.CRAFT_SLOT_START + gridSlot).getItem().isEmpty()) {
            return;
        }
        ItemStack[] matching = ing.getItems();
        if (matching.length == 0) {
            return;
        }
        ItemStack ghost = matching[Math.floorMod(cycle, matching.length)];
        int sx = x + WoohpCraftingMenu.GRID_X + (gridSlot % 3) * 18;
        int sy = y + WoohpCraftingMenu.GRID_Y + (gridSlot / 3) * 18;

        graphics.renderFakeItem(ghost, sx, sy);
        // Subtle cyan hologram veil over ghost item so it clearly reads as a blueprint guide
        graphics.fill(sx, sy, sx + 16, sy + 16, 0x8816283D);
    }

    private void renderAnimatedArrow(GuiGraphics graphics, int ax, int ay, float time, boolean active) {
        // 3 animated energy chevrons flowing left -> right
        for (int i = 0; i < 3; i++) {
            float wave = Mth.sin(time * 0.25F - i * 1.1F);
            int color;
            if (active) {
                color = wave > 0.1F ? 0xFF3CF6FF : 0xFFE8268F;
            } else {
                color = wave > 0.3F ? 0xFF5A4970 : 0xFF352845;
            }
            int cx = ax + i * 6;
            graphics.fill(cx, ay + 1, cx + 2, ay + 9, color);
            graphics.fill(cx + 2, ay + 3, cx + 4, ay + 7, color);
        }
    }

    private void renderHologramPreviewStage(GuiGraphics graphics, int px, int py, float time, int mouseX, int mouseY) {
        // Dark sci-fi holographic chamber
        graphics.fill(px, py, px + HOLO_W, py + HOLO_H, 0xFF0A1424);
        drawOutline(graphics, px, py, HOLO_W, HOLO_H, 0xFF22C7F0);

        // Glowing cyan corner brackets
        int br = 0xFF58FAFF;
        graphics.fill(px, py, px + 8, py + 2, br);
        graphics.fill(px, py, px + 2, py + 8, br);
        graphics.fill(px + HOLO_W - 8, py, px + HOLO_W, py + 2, br);
        graphics.fill(px + HOLO_W - 2, py, px + HOLO_W, py + 8, br);
        graphics.fill(px, py + HOLO_H - 2, px + 8, py + HOLO_H, br);
        graphics.fill(px, py + HOLO_H - 8, px + 2, py + HOLO_H, br);
        graphics.fill(px + HOLO_W - 8, py + HOLO_H - 2, px + HOLO_W, py + HOLO_H, br);
        graphics.fill(px + HOLO_W - 2, py + HOLO_H - 8, px + HOLO_W, py + HOLO_H, br);

        // Subtle horizontal holographic grid lines
        for (int gy = py + 8; gy < py + HOLO_H - 14; gy += 6) {
            graphics.fill(px + 2, gy, px + HOLO_W - 2, gy + 1, 0x1638E8FF);
        }

        // Animated scanline sweeping top -> bottom
        int scanY = py + 3 + (int) ((time * 1.3F) % (HOLO_H - 18));
        graphics.fill(px + 2, scanY, px + HOLO_W - 2, scanY + 2, 0x4440F8FF);

        // Holo emitter base glow pad
        graphics.fill(px + 14, py + HOLO_H - 17, px + HOLO_W - 14, py + HOLO_H - 15, 0x8838F0FF);

        // Determine which gadget model to display: live crafted output takes priority, else selected blueprint
        ItemStack previewStack = menu.getResultPreview();
        if (previewStack.isEmpty() && selectedRecipe != null && minecraft != null && minecraft.level != null) {
            previewStack = selectedRecipe.getResultItem(minecraft.level.registryAccess());
        }

        if (!previewStack.isEmpty()) {
            float spinYaw = draggingPreview ? previewYaw : (previewYaw + time * 2.1F);
            float bob = Mth.sin(time * 0.10F) * 2.5F;
            float scale = 36.0F + (craftBurstTimer > 0.0F ? Mth.sin((craftBurstTimer / 18.0F) * Mth.PI) * 8.0F : 0.0F);
            render3DItemModel(graphics, previewStack, px + HOLO_W / 2.0F, py + 37.0F + bob, scale, spinYaw, previewPitch);

            // Gadget name banner at bottom of hologram stage
            String name = previewStack.getHoverName().getString();
            String clipped = font.plainSubstrByWidth(name, HOLO_W - 8);
            int nameW = font.width(clipped);
            graphics.fill(px + 2, py + HOLO_H - 13, px + HOLO_W - 2, py + HOLO_H - 2, 0xCC11263F);
            graphics.drawString(font, clipped, px + (HOLO_W - nameW) / 2, py + HOLO_H - 11, 0xFF9DF7FF, false);
        } else {
            String empty = "NO MODEL";
            graphics.drawString(font, empty, px + (HOLO_W - font.width(empty)) / 2, py + 34, 0xFF4B6D8A, false);
        }
    }

    /**
     * Renders an item's actual 3D baked model inside the GUI with smooth rotation & 3D lighting.
     */
    private void render3DItemModel(GuiGraphics graphics, ItemStack stack, float centerX, float centerY,
                                   float scale, float yawDeg, float pitchDeg) {
        if (minecraft == null) {
            return;
        }
        ItemRenderer itemRenderer = minecraft.getItemRenderer();
        BakedModel model = itemRenderer.getModel(stack, minecraft.level, minecraft.player, 0);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, centerY, 150.0F);
        // Flip Y for GUI space while keeping positive Z for 3D depth
        pose.mulPoseMatrix(new Matrix4f().scaling(1.0F, -1.0F, 1.0F));
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        pose.mulPose(Axis.YP.rotationDegrees(yawDeg));

        boolean flatLight = !model.usesBlockLight();
        if (flatLight) {
            Lighting.setupForFlatItems();
        } else {
            Lighting.setupFor3DItems();
        }

        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        itemRenderer.render(
                stack,
                ItemDisplayContext.GUI,
                false,
                pose,
                bufferSource,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                model
        );
        bufferSource.endBatch();
        RenderSystem.enableDepthTest();
        if (flatLight) {
            Lighting.setupFor3DItems();
        }
        pose.popPose();
    }

    private void renderRecipeSidebar(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        int lx = x + LIST_X;
        int ly = y + LIST_Y;
        int listHeight = VISIBLE_ROWS * ROW_H;

        graphics.fill(lx, ly, lx + LIST_W, ly + listHeight, 0xFF0D0B18);
        drawOutline(graphics, lx, ly, LIST_W, listHeight, 0xFF265C7A);

        if (minecraft == null || minecraft.level == null) {
            return;
        }
        var registryAccess = minecraft.level.registryAccess();

        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int recipeIdx = scrollOffset + i;
            if (recipeIdx >= filteredRecipes.size()) {
                break;
            }
            WoohpCraftingRecipe recipe = filteredRecipes.get(recipeIdx);
            ItemStack out = recipe.getResultItem(registryAccess);
            int ry = ly + i * ROW_H;
            boolean isSelected = recipe == selectedRecipe;
            boolean isHovered = mouseX >= lx + 1 && mouseX < lx + LIST_W - 6 && mouseY >= ry && mouseY < ry + ROW_H;
            boolean craftable = canPlayerCraft(recipe);

            int bg = isSelected ? 0xFF204A6E : (isHovered ? 0xFF192B45 : 0xFF121222);
            graphics.fill(lx + 1, ry + 1, lx + LIST_W - 6, ry + ROW_H - 1, bg);
            if (isSelected) {
                drawOutline(graphics, lx + 1, ry + 1, LIST_W - 7, ROW_H - 2, 0xFF3CF6FF);
            }

            // Item icon
            graphics.renderItem(out, lx + 3, ry + 1);

            // Truncated gadget name
            String label = font.plainSubstrByWidth(out.getHoverName().getString(), LIST_W - 34);
            int textColor = isSelected ? 0xFFFFFFFF : (craftable ? 0xFFD9F7FF : 0xFF9BA4B5);
            graphics.drawString(font, label, lx + 21, ry + 6, textColor, false);

            // Craftable status LED dot (green = have all ingredients, dim pink = missing)
            int dotColor = craftable ? 0xFF45FF8A : 0xFF993355;
            graphics.fill(lx + LIST_W - 11, ry + 7, lx + LIST_W - 8, ry + 10, dotColor);
        }

        // Scrollbar track & thumb
        int sbX = lx + LIST_W - 5;
        graphics.fill(sbX, ly + 1, sbX + 4, ly + listHeight - 1, 0xFF181D2E);
        if (filteredRecipes.size() > VISIBLE_ROWS) {
            int maxScroll = filteredRecipes.size() - VISIBLE_ROWS;
            int thumbH = Math.max(12, (listHeight - 2) * VISIBLE_ROWS / filteredRecipes.size());
            int thumbY = ly + 1 + (int) ((listHeight - 2 - thumbH) * (scrollOffset / (float) maxScroll));
            graphics.fill(sbX, thumbY, sbX + 4, thumbY + thumbH, 0xFF35D4FF);
        }
    }

    private void renderIngredientsPanel(GuiGraphics graphics, int x, int y, float time) {
        int ix = x + ING_X;
        int iy = y + ING_Y;

        graphics.fill(ix, iy, ix + ING_W, iy + ING_H, 0xFF0D0B18);
        drawOutline(graphics, ix, iy, ING_W, ING_H, 0xFF265C7A);
        graphics.fill(ix + 1, iy + 1, ix + ING_W - 1, iy + 12, 0xFF162D47);
        graphics.drawString(font, Component.translatable("gui.totallyspies.woohp_crafting.ingredients"),
                ix + 4, iy + 3, 0xFF8BEFFF, false);

        if (selectedRecipe == null) {
            return;
        }

        List<IngredientRequirement> requirements = getAggregatedIngredients(selectedRecipe);
        int cycle = (int) (time / 24.0F);

        // Render up to 6 distinct ingredients in a clean 2-column x 3-row grid
        int colW = (ING_W - 6) / 2;
        for (int i = 0; i < Math.min(6, requirements.size()); i++) {
            IngredientRequirement req = requirements.get(i);
            int col = i % 2;
            int row = i / 2;
            int cellX = ix + 3 + col * colW;
            int cellY = iy + 14 + row * 17;

            ItemStack[] matches = req.ingredient.getItems();
            if (matches.length > 0) {
                ItemStack icon = matches[Math.floorMod(cycle, matches.length)];
                graphics.renderFakeItem(icon, cellX, cellY);
            }

            int have = i < selectedHaveCounts.length ? selectedHaveCounts[i] : 0;
            boolean ok = have >= req.needed;
            String countText = Math.min(have, 99) + "/" + req.needed;
            graphics.drawString(font, countText, cellX + 18, cellY + 4, ok ? 0xFF55FF88 : 0xFFFF6677, false);
        }
    }

    private void renderSidebarTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (selectedRecipe == null || minecraft == null) {
            return;
        }
        int ix = leftPos + ING_X;
        int iy = topPos + ING_Y;
        int colW = (ING_W - 6) / 2;
        List<IngredientRequirement> requirements = getAggregatedIngredients(selectedRecipe);
        int cycle = (int) (animTicks / 24.0F);

        for (int i = 0; i < Math.min(6, requirements.size()); i++) {
            int col = i % 2;
            int row = i / 2;
            int cellX = ix + 3 + col * colW;
            int cellY = iy + 14 + row * 17;
            if (mouseX >= cellX && mouseX < cellX + colW && mouseY >= cellY && mouseY < cellY + 16) {
                ItemStack[] matches = requirements.get(i).ingredient.getItems();
                if (matches.length > 0) {
                    ItemStack icon = matches[Math.floorMod(cycle, matches.length)];
                    graphics.renderTooltip(font, icon, mouseX, mouseY);
                }
                return;
            }
        }
    }

    private List<IngredientRequirement> getAggregatedIngredients(WoohpCraftingRecipe recipe) {
        return ingredientCache.computeIfAbsent(recipe, WoohpCraftingScreen::computeAggregatedIngredients);
    }

    private static List<IngredientRequirement> computeAggregatedIngredients(WoohpCraftingRecipe recipe) {
        Map<String, IngredientRequirement> map = new LinkedHashMap<>();
        for (Ingredient ing : recipe.getIngredients()) {
            if (ing.isEmpty()) continue;
            ItemStack[] items = ing.getItems();
            String key = items.length > 0 ? items[0].getDescriptionId() + "#" + items.length : ing.toJson().toString();
            map.compute(key, (k, existing) -> existing == null
                    ? new IngredientRequirement(ing, 1)
                    : new IngredientRequirement(existing.ingredient, existing.needed + 1));
        }
        return new ArrayList<>(map.values());
    }

    private boolean canPlayerCraft(WoohpCraftingRecipe recipe) {
        return Boolean.TRUE.equals(craftableCache.get(recipe));
    }

    private int countPlayerMatching(Ingredient ingredient) {
        if (minecraft == null || minecraft.player == null) {
            return 0;
        }
        int count = 0;
        Inventory inv = minecraft.player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                count += stack.getCount();
            }
        }
        // Also count items already placed in the 3x3 crafting grid
        for (int s = WoohpCraftingMenu.CRAFT_SLOT_START; s < WoohpCraftingMenu.CRAFT_SLOT_END; s++) {
            ItemStack stack = menu.slots.get(s).getItem();
            if (!stack.isEmpty() && ingredient.test(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFFFFFFF, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFE5C4DA, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Click inside 3D Hologram Preview Stage to drag-rotate
        int hx = leftPos + HOLO_X;
        int hy = topPos + HOLO_Y;
        if (button == 0 && mouseX >= hx && mouseX < hx + HOLO_W && mouseY >= hy && mouseY < hy + HOLO_H) {
            draggingPreview = true;
            lastDragX = mouseX;
            lastDragY = mouseY;
            return true;
        }

        // Click on a recipe row in the sidebar
        int lx = leftPos + LIST_X;
        int ly = topPos + LIST_Y;
        if (button == 0 && mouseX >= lx + 1 && mouseX < lx + LIST_W - 6
                && mouseY >= ly && mouseY < ly + VISIBLE_ROWS * ROW_H) {
            int row = (int) ((mouseY - ly) / ROW_H);
            int idx = scrollOffset + row;
            if (idx >= 0 && idx < filteredRecipes.size()) {
                WoohpCraftingRecipe clicked = filteredRecipes.get(idx);
                long now = System.currentTimeMillis();
                boolean doubleClick = clicked == lastClickedRecipe && (now - lastRowClickMs) < 350L;
                lastClickedRecipe = clicked;
                lastRowClickMs = now;

                selectRecipe(clicked, true);
                if (doubleClick || hasShiftDown()) {
                    ModNetworking.CHANNEL.sendToServer(
                            new WoohpCraftingActionPacket(WoohpCraftingActionPacket.ACTION_AUTO_FILL, clicked.getId()));
                }
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingPreview) {
            previewYaw += (float) ((mouseX - lastDragX) * 1.8D);
            previewPitch = Mth.clamp(previewPitch + (float) ((mouseY - lastDragY) * 1.2D), -60.0F, 60.0F);
            lastDragX = mouseX;
            lastDragY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingPreview = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int lx = leftPos + LIST_X;
        int ly = topPos + LIST_Y;
        if (mouseX >= lx && mouseX < lx + LIST_W && mouseY >= ly && mouseY < ly + VISIBLE_ROWS * ROW_H) {
            int maxScroll = Math.max(0, filteredRecipes.size() - VISIBLE_ROWS);
            scrollOffset = Mth.clamp(scrollOffset - (int) Math.signum(delta), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchBox.setFocused(false);
                return true;
            }
            if (searchBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            // Prevent inventory key (E) from closing the screen while typing in search
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static void drawTechPanel(GuiGraphics graphics, int x, int y, int w, int h, int outer, int highlight, int fill) {
        graphics.fill(x + 2, y, x + w - 2, y + h, outer);
        graphics.fill(x, y + 2, x + w, y + h - 2, outer);
        graphics.fill(x + 2, y + 1, x + w - 2, y + h - 1, highlight);
        graphics.fill(x + 1, y + 2, x + w - 1, y + h - 2, highlight);
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, fill);
    }

    private static void drawSlotBox(GuiGraphics graphics, int x, int y, int bg, int border) {
        graphics.fill(x, y, x + 18, y + 18, border);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, bg);
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    private record IngredientRequirement(Ingredient ingredient, int needed) {
    }
}
