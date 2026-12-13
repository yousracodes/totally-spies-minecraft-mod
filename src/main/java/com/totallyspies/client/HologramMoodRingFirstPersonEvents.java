package com.totallyspies.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.HologramProjectingMoodRingItem;
import com.totallyspies.item.HologramProjectingMoodRingItem.MoodState;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.ProjectHologramPacket;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Handles first-person rendering of the Hologram Projecting Mood Ring (both when worn in Curios/chest
 * and when held directly in either hand so it appears as a ring on the player's hand) and the
 * Project Hologram keybind.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class HologramMoodRingFirstPersonEvents {
    public static final KeyMapping KEY_PROJECT_HOLOGRAM = new KeyMapping(
            "key.totallyspies.project_hologram",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.totallyspies"
    );

    private HologramMoodRingFirstPersonEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }
        while (KEY_PROJECT_HOLOGRAM.consumeClick()) {
            if (HologramProjectingMoodRingItem.hasRingAvailable(mc.player)) {
                ModNetworking.CHANNEL.sendToServer(new ProjectHologramPacket());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onRenderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null || player.isSpectator() || player.isInvisible()) {
            return;
        }

        // Replace flat 2D item card with the player's own first-person arm wearing the 3D mood ring
        event.setCanceled(true);

        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        renderPlayerArmWithRing(
                mc,
                player,
                arm,
                event.getPoseStack(),
                event.getMultiBufferSource(),
                event.getPackedLight(),
                event.getEquipProgress(),
                event.getSwingProgress()
        );
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderArm(RenderArmEvent event) {
        if (event.isCanceled()) {
            return;
        }
        AbstractClientPlayer player = event.getPlayer();
        if (player.isSpectator() || player.isInvisible()) {
            return;
        }

        ItemStack ringStack = findRingForArm(player, event.getArm());
        if (ringStack.isEmpty()) {
            return;
        }

        MoodState mood = HologramProjectingMoodRingItem.resolveMood(player);
        HologramMoodRingModel.get("slim".equals(player.getModelName()))
                .renderFirstPerson(event.getArm(), ringStack, mood,
                        event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    private static ItemStack findRingForArm(AbstractClientPlayer player, HumanoidArm arm) {
        InteractionHand handForArm = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack held = player.getItemInHand(handForArm);
        if (held.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return held;
        }
        ItemStack worn = HologramProjectingMoodRingItem.getWornStack(player);
        if (!worn.isEmpty() && HologramMoodRingRenderLayer.resolveWornArm(player) == arm) {
            return worn;
        }
        return ItemStack.EMPTY;
    }

    private static void renderPlayerArmWithRing(Minecraft mc, AbstractClientPlayer player, HumanoidArm arm,
                                                PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                                float equipProgress, float swingProgress) {
        boolean isRight = arm != HumanoidArm.LEFT;
        float side = isRight ? 1.0F : -1.0F;
        float swingSqrt = Mth.sqrt(swingProgress);
        float f1 = -0.3F * Mth.sin(swingSqrt * (float) Math.PI);
        float f2 = 0.4F * Mth.sin(swingSqrt * ((float) Math.PI * 2.0F));
        float f3 = -0.4F * Mth.sin(swingProgress * (float) Math.PI);

        poseStack.pushPose();
        poseStack.translate(side * (f1 + 0.64000005F), f2 + -0.6F + equipProgress * -0.6F, f3 + -0.71999997F);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
        float f4 = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        float f5 = Mth.sin(swingSqrt * (float) Math.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * f5 * 70.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * f4 * -20.0F));
        poseStack.translate(side * -1.0F, 3.6F, 3.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
        poseStack.translate(side * 5.6F, 0.0F, 0.0F);

        if (!ForgeHooksClient.renderSpecificFirstPersonArm(poseStack, buffer, packedLight, player, arm)) {
            if (mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer) {
                if (isRight) {
                    playerRenderer.renderRightHand(poseStack, buffer, packedLight, player);
                } else {
                    playerRenderer.renderLeftHand(poseStack, buffer, packedLight, player);
                }
            }
        }
        poseStack.popPose();
    }
}
