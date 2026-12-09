package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Handles left-click Iron Fist launches when attacking entities or aiming past blocks. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class IronFistEvents {
    private IronFistEvents() {
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!IronFistItem.canLaunchFromAttack(player)) {
            return;
        }

        event.setCanceled(true);
        if (!player.level().isClientSide) {
            IronFistItem.launch(player);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (!IronFistItem.canLaunchFromAttack(player)) {
            return;
        }

        ItemStack mainHand = player.getMainHandItem();
        boolean holdingFist = mainHand.is(ModItems.IRON_FIST.get());
        if (!holdingFist && !isAimingAtEntityBeforeBlock(player, event.getPos().getCenter())) {
            return;
        }

        event.setCanceled(true);
        if (!player.level().isClientSide) {
            IronFistItem.launch(player);
        }
    }

    private static boolean isAimingAtEntityBeforeBlock(Player player, Vec3 blockCenter) {
        Vec3 eyePos = player.getEyePosition();
        double reachDistance = eyePos.distanceTo(blockCenter) + 0.75D;
        Vec3 rayEnd = eyePos.add(player.getLookAngle().scale(reachDistance));
        AABB searchArea = player.getBoundingBox().expandTowards(player.getLookAngle().scale(reachDistance)).inflate(1.0D);

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eyePos,
                rayEnd,
                searchArea,
                entity -> isValidPunchTarget(player, entity)
        );
        return entityHit != null;
    }

    private static boolean isValidPunchTarget(Player player, Entity entity) {
        return entity instanceof LivingEntity
                && entity.isAlive()
                && entity != player
                && !entity.isSpectator()
                && entity.isPickable()
                && !player.isAlliedTo(entity);
    }
}
