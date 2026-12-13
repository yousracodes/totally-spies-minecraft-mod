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
 * Client-side spyglass behavior and Totally Spies binocular scope HUD rendering.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class BinocularsClientEvents {
    public static final ResourceLocation BINOCULARS_SCOPE_LOCATION =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/misc/binoculars_scope.png");

    private static final int TEXTURE_WIDTH = 160;
    private static final int TEXTURE_HEIGHT = 90;
    private static final float INITIAL_SCOPE_SCALE = 0.55F;
    private static final int OUTER_FRAME_COLOR = 0xFF1C0726;

    private static float scopeScale = INITIAL_SCOPE_SCALE;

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
        if (mc.options.getCameraType().isFirstPerson()
                && BinocularsItem.isScopingWithBinoculars(mc.player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.SPYGLASS.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()
                || !BinocularsItem.isScopingWithBinoculars(player)) {
            scopeScale = INITIAL_SCOPE_SCALE;
            return;
        }

        float deltaFrameTime = mc.getDeltaFrameTime();
        scopeScale = Mth.lerp(0.5F * deltaFrameTime, scopeScale, 1.0F);

        renderBinocularsScope(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight(), scopeScale);
    }

    private static void renderBinocularsScope(GuiGraphics graphics, int screenWidth, int screenHeight, float scale) {
        // Fit the 16:9 binocular HUD cleanly without squashing the twin circles, scaled by the smooth zoom-in factor.
        float targetAspect = (float) TEXTURE_WIDTH / (float) TEXTURE_HEIGHT;
        float screenAspect = (float) screenWidth / Math.max(1.0F, (float) screenHeight);

        int baseW;
        int baseH;
        if (screenAspect >= targetAspect) {
            baseH = screenHeight;
            baseW = Mth.ceil(screenHeight * targetAspect);
        } else {
            baseW = screenWidth;
            baseH = Mth.ceil(screenWidth / targetAspect);
        }

        int drawW = Math.max(1, Mth.ceil(baseW * scale));
        int drawH = Math.max(1, Mth.ceil(baseH * scale));
        int left = (screenWidth - drawW) / 2;
        int top = (screenHeight - drawH) / 2;
        int right = left + drawW;
        int bottom = top + drawH;

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Fill any outer margins beyond the scaled HUD frame with matching deep violet-black
        if (top > 0) {
            graphics.fill(0, 0, screenWidth, top, OUTER_FRAME_COLOR);
        }
        if (bottom < screenHeight) {
            graphics.fill(0, bottom, screenWidth, screenHeight, OUTER_FRAME_COLOR);
        }
        if (left > 0) {
            graphics.fill(0, Math.max(0, top), left, Math.min(screenHeight, bottom), OUTER_FRAME_COLOR);
        }
        if (right < screenWidth) {
            graphics.fill(right, Math.max(0, top), screenWidth, Math.min(screenHeight, bottom), OUTER_FRAME_COLOR);
        }

        graphics.blit(
                BINOCULARS_SCOPE_LOCATION,
                left, top,
                drawW, drawH,
                0.0F, 0.0F,
                TEXTURE_WIDTH, TEXTURE_HEIGHT,
                TEXTURE_WIDTH, TEXTURE_HEIGHT
        );

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
