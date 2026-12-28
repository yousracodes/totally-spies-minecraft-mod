package com.totallyspies.submarine;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** Places the hull with its stern (hatch) at the clicked spot and the bow pointing away from the player. */
public class SubmarineItem extends Item {
    public SubmarineItem(Properties props) { super(props); }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.totallyspies.submarine.client.SubmarineItemRenderer.clientExtension());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        boolean water = level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER);
        float yaw = player.getYRot();
        double r = Math.toRadians(yaw);
        Vec3 at = hit.getLocation();
        SubmarineEntity sub = createHull(level);
        if (sub == null) return InteractionResultHolder.fail(stack);
        positionHull(sub, at, yaw, r, water ? hit.getBlockPos().getY() : Double.NaN);
        sub.syncYaw();
        if (sub.blocked(sub.frame()) || !level.noCollision(sub, placementBox(sub))) {
            player.displayClientMessage(Component.translatable("message.totallyspies." + sub.hullKey() + ".no_room"), true);
            return InteractionResultHolder.fail(stack);
        }
        sub.loadFromPackedItem(stack);
        level.addFreshEntity(sub);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Nullable
    protected SubmarineEntity createHull(Level level) { return SubmarineRegistry.SUBMARINE.get().create(level); }

    /** waterY: y of the clicked water block, or NaN on land. */
    protected void positionHull(SubmarineEntity hull, Vec3 at, float yaw, double yawRad, double waterY) {
        double y = Double.isNaN(waterY) ? at.y : waterY + 0.05;   // floating: keel in the water, deck at the surface
        hull.moveTo(at.x - Math.sin(yawRad) * 6.0, y, at.z + Math.cos(yawRad) * 6.0, yaw, 0);
        hull.setYRot(yaw);
    }

    /** Extra coarse check on top of the exact hull test. */
    protected AABB placementBox(SubmarineEntity hull) { return hull.getBoundingBox().deflate(2.5, 0.5, 2.5); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = stack.getTagElement(SubmarineEntity.TAG_SUBMARINE_DATA);
        if (data == null) return;
        int stacks = data.getInt("StoredStacks");
        int fuel = data.getInt("TotalFuelTicks");
        if (stacks > 0) {
            tooltip.add(Component.translatable("tooltip.totallyspies.submarine.stored_items", stacks)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (fuel > 0) {
            tooltip.add(Component.translatable("tooltip.totallyspies.submarine.stored_fuel", SubmarineEntity.formatFuel(fuel))
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
