package com.totallyspies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.BinocularsItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side handling for the Totally Spies Binoculars:
 * - Spyglass-equivalent optical zoom FOV (0.1x)
 * - Hiding first-person hands while scoping
 * - Rendering the Totally Spies twin-lens binocular HUD overlay with smooth zoom-in animation
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class BinocularsClientEvents {
    private static final ResourceLocation BINOCULARS_SCOPE_TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/misc/binoculars_scope.png");
    private static final int TEXTURE_WIDTH = 1024;
    private static final int TEXTURE_HEIGHT = 576;
    private static final int BORDER_FILL_COLOR = 0xFF0C0818;

    private static float scopeScale = 0.5F;

    private BinocularsClientEvents() {
    }

    @SubscribeEvent
    public static void onComputeFovModifier(ComputeFovModifierEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson()
                && BinocularsItem.isScopingWithBinoculars(event.getPlayer())) {
            event.setNewFovModifier(BinocularsItem.ZOOM_FOV_MODIFIER);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.options.getCameraType().isFirstPerson()
                && BinocularsItem.isScopingWithBinoculars(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderScopeOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.SPYGLASS.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            scopeScale = 0.5F;
            return;
        }
        if (!mc.options.getCameraType().isFirstPerson()
                || !BinocularsItem.isScopingWithBinoculars(player)) {
            scopeScale = 0.5F;
            return;
        }

        float deltaFrameTime = mc.getDeltaFrameTime();
        scopeScale = Mth.lerp(0.5F * deltaFrameTime, scopeScale, 1.0F);
        renderBinocularsScope(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight(), scopeScale);
    }

    private static void renderBinocularsScope(GuiGraphics graphics, int screenWidth, int screenHeight, float scale) {
        float aspect = (float) TEXTURE_WIDTH / (float) TEXTURE_HEIGHT;
        float baseWidth = screenWidth;
        float baseHeight = baseWidth / aspect;
        if (baseHeight > screenHeight) {
            baseHeight = screenHeight;
            baseWidth = baseHeight * aspect;
        }

        int drawWidth = Mth.ceil(baseWidth * scale);
        int drawHeight = Mth.ceil(baseHeight * scale);
        int left = (screenWidth - drawWidth) / 2;
        int top = (screenHeight - drawHeight) / 2;
        int right = left + drawWidth;
        int bottom = top + drawHeight;

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Fill any outer letterbox/pillarbox or zoom-in transition margins seamlessly
        if (top > 0) {
            graphics.fill(0, 0, screenWidth, top, BORDER_FILL_COLOR);
        }
        if (bottom < screenHeight) {
            graphics.fill(0, bottom, screenWidth, screenHeight, BORDER_FILL_COLOR);
        }
        if (left > 0) {
            graphics.fill(0, Math.max(0, top), left, Math.min(screenHeight, bottom), BORDER_FILL_COLOR);
        }
        if (right < screenWidth) {
            graphics.fill(right, Math.max(0, top), screenWidth, Math.min(screenHeight, bottom), BORDER_FILL_COLOR);
        }

        graphics.blit(
                BINOCULARS_SCOPE_TEXTURE,
                left, top,
                drawWidth, drawHeight,
                0.0F, 0.0F,
                TEXTURE_WIDTH, TEXTURE_HEIGHT,
                TEXTURE_WIDTH, TEXTURE_HEIGHT
        );

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
