package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.CatFightGloveItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Adds the glove and snappy alternating feline slash motion to the first-person right arm. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class CatFightGloveFirstPersonEvents {
    private static float lastAttackAnim = 0.0F;
    private static int slashSign = 1;

    private CatFightGloveFirstPersonEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void applySlashTransform(RenderArmEvent event) {
        if (event.isCanceled() || event.getArm() != HumanoidArm.RIGHT || event.getPlayer().isSpectator()) {
            return;
        }
        ItemStack glove = event.getPlayer().getItemBySlot(EquipmentSlot.CHEST);
        if (!glove.is(ModItems.CAT_FIGHT_GLOVE.get()) || !CatFightGloveItem.areClawsExtended(glove)) {
            return;
        }

        float attackAnim = event.getPlayer().getAttackAnim(Minecraft.getInstance().getFrameTime());
        if (attackAnim > 0.0F && (lastAttackAnim <= 0.0F || attackAnim < lastAttackAnim - 0.15F)) {
            slashSign = -slashSign;
        }
        lastAttackAnim = attackAnim;

        if (attackAnim <= 0.0F) {
            return;
        }

        // Fast, snappy feline rake: quick peak at ~35% of swing, crisp snap-back
        float t = Mth.clamp(attackAnim * 1.45F, 0.0F, 1.0F);
        float slash = Mth.sin(t * Mth.PI);
        float rake = Mth.sin(attackAnim * Mth.PI);

        PoseStack pose = event.getPoseStack();
        pose.translate(-0.18F * slash * slashSign, 0.06F * slash, -0.22F * slash);
        pose.mulPose(Axis.ZP.rotationDegrees(26.0F * slash * slashSign));
        pose.mulPose(Axis.XP.rotationDegrees(-24.0F * slash));
        pose.mulPose(Axis.YP.rotationDegrees(18.0F * rake * slashSign));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void renderArm(RenderArmEvent event) {
        if (event.isCanceled() || event.getArm() != HumanoidArm.RIGHT || event.getPlayer().isSpectator()) {
            return;
        }
        ItemStack glove = event.getPlayer().getItemBySlot(EquipmentSlot.CHEST);
        if (!glove.is(ModItems.CAT_FIGHT_GLOVE.get())) {
            return;
        }

        float attackAnim = event.getPlayer().getAttackAnim(Minecraft.getInstance().getFrameTime());
        CatFightGloveModel.get(event.getPlayer().getModelName().equals("slim"))
                .renderFirstPerson(glove, attackAnim, event.getPoseStack(),
                        event.getMultiBufferSource(), event.getPackedLight());
    }
}
