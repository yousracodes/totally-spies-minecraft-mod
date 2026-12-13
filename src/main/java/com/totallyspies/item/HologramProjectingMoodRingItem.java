package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.HologramMoodRingArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.HologramCloneEntity;
import com.totallyspies.gadget.HologramMoodRingEvents;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Gold mood ring gadget that projects a stationary translucent clone hologram of the wearer
 * to redirect enemy aggression and allow an escape.
 * Can be worn in hand (renders as a 3D ring on the hand), equipped in the Curios "ring" slot,
 * or worn in the chestplate slot as a vanilla fallback.
 */
public final class HologramProjectingMoodRingItem extends ArmorItem {
    public static final int COOLDOWN_TICKS = 80; // 4 seconds
    public static final int CREATIVE_COOLDOWN_TICKS = 10;
    public static final int MAX_DURABILITY = 64;
    public static final double PLACE_RANGE = 6.0D;

    private static final DustParticleOptions SPAWN_DUST =
            new DustParticleOptions(new Vector3f(0.30F, 0.92F, 1.0F), 0.72F);
    private static final long MOOD_CACHE_INTERVAL_TICKS = 10L;

    private static int cachedMoodEntityId = Integer.MIN_VALUE;
    private static long cachedMoodTick = Long.MIN_VALUE;
    private static MoodState cachedMoodState = MoodState.CALM;

    public enum MoodState {
        CALM(0.0F, 0x38D9FF),
        PROJECTING(0.25F, 0x4A78FF),
        PEACEFUL(0.50F, 0x42D874),
        HAPPY(0.75F, 0xFF7EB6),
        ALERT(1.0F, 0xFF8C2E);

        private final float propertyValue;
        private final int rgb;

        MoodState(float propertyValue, int rgb) {
            this.propertyValue = propertyValue;
            this.rgb = rgb;
        }

        public float propertyValue() {
            return propertyValue;
        }

        public int rgb() {
            return rgb;
        }
    }

    public HologramProjectingMoodRingItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(@Nullable LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return chest;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())
                .orElse(ItemStack.EMPTY);
    }

    public static boolean isHolding(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return entity.getMainHandItem().is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())
                || entity.getOffhandItem().is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get());
    }

    public static boolean hasRingAvailable(@Nullable LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isSpectator()
                && (isHolding(entity) || isWearing(entity));
    }

    public static MoodState resolveMood(@Nullable LivingEntity entity) {
        if (entity == null) {
            return MoodState.CALM;
        }
        if (entity instanceof Player player
                && player.getCooldowns().isOnCooldown(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return MoodState.PROJECTING;
        }
        if (entity.getHealth() <= entity.getMaxHealth() * 0.5F || entity.hurtTime > 0 || entity.isOnFire()) {
            return MoodState.ALERT;
        }

        Level level = entity.level();
        if (level == null) {
            return MoodState.CALM;
        }

        // Throttle entity-search mood queries to once every 10 ticks instead of every render frame
        long gameTime = level.getGameTime();
        int entityId = entity.getId();
        if (entityId == cachedMoodEntityId && Math.abs(gameTime - cachedMoodTick) < MOOD_CACHE_INTERVAL_TICKS) {
            return cachedMoodState;
        }

        MoodState computed = computeWorldMood(entity, level);
        cachedMoodEntityId = entityId;
        cachedMoodTick = gameTime;
        cachedMoodState = computed;
        return computed;
    }

    private static MoodState computeWorldMood(LivingEntity entity, Level level) {
        if (!level.getEntitiesOfClass(
                HologramCloneEntity.class,
                entity.getBoundingBox().inflate(20.0D),
                h -> h.isAlive() && h.isOwnedBy(entity)).isEmpty()) {
            return MoodState.PROJECTING;
        }
        if (!level.getEntitiesOfClass(
                Mob.class,
                entity.getBoundingBox().inflate(10.0D),
                mob -> mob.isAlive() && (mob instanceof Enemy || mob.getTarget() == entity)).isEmpty()) {
            return MoodState.ALERT;
        }
        if (entity.getHealth() >= entity.getMaxHealth()) {
            if (entity.isSprinting() || entity.getAbsorptionAmount() > 0.0F) {
                return MoodState.HAPPY;
            }
            if (level.isDay()) {
                return MoodState.PEACEFUL;
            }
        }
        return MoodState.CALM;
    }

    /**
     * Spawns a stationary translucent hologram clone of the player at the given world position.
     * Returns null if the ring is currently on cooldown or not called on a ServerLevel.
     */
    @Nullable
    public static HologramCloneEntity spawnHologram(ServerLevel level, Player player, Vec3 spawnPos, float yaw) {
        return spawnHologram(level, player, spawnPos, yaw, findActiveRingStack(player));
    }

    @Nullable
    public static HologramCloneEntity spawnHologram(ServerLevel level, Player player, Vec3 spawnPos, float yaw,
                                                    @Nullable ActiveRing activeRing) {
        if (player.isSpectator()
                || player.getCooldowns().isOnCooldown(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return null;
        }

        HologramMoodRingEvents.dismissExistingHolograms(level, player.getUUID());

        HologramCloneEntity hologram = new HologramCloneEntity(
                level,
                player,
                spawnPos,
                yaw,
                HologramCloneEntity.DEFAULT_LIFETIME_TICKS,
                HologramCloneEntity.DEFAULT_HOLOGRAM_COLOR
        );
        if (!level.addFreshEntity(hologram)) {
            return null;
        }

        HologramMoodRingEvents.trackActiveHologram(player.getUUID(), hologram);
        hologram.tauntNearbyEnemies();

        level.sendParticles(SPAWN_DUST,
                spawnPos.x, spawnPos.y + 0.95D, spawnPos.z,
                10, 0.30D, 0.62D, 0.30D, 0.03D);
        level.sendParticles(ParticleTypes.END_ROD,
                spawnPos.x, spawnPos.y + 0.95D, spawnPos.z,
                4, 0.22D, 0.52D, 0.22D, 0.04D);
        level.playSound(null, spawnPos.x, spawnPos.y + 0.9D, spawnPos.z,
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.65F, 1.75F);
        level.playSound(null, spawnPos.x, spawnPos.y + 0.9D, spawnPos.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75F, 1.45F);

        int cooldown = player.getAbilities().instabuild ? CREATIVE_COOLDOWN_TICKS : COOLDOWN_TICKS;
        player.getCooldowns().addCooldown(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get(), cooldown);

        if (!player.getAbilities().instabuild && activeRing != null && !activeRing.stack().isEmpty()) {
            EquipmentSlot breakSlot = activeRing.slot();
            activeRing.stack().hurtAndBreak(1, player, brokenPlayer -> {
                if (breakSlot != null) {
                    brokenPlayer.broadcastBreakEvent(breakSlot);
                }
            });
        }
        return hologram;
    }

    @Nullable
    private static ActiveRing findActiveRingStack(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return new ActiveRing(mainHand, EquipmentSlot.MAINHAND);
        }
        ItemStack offHand = player.getOffhandItem();
        if (offHand.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return new ActiveRing(offHand, EquipmentSlot.OFFHAND);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return new ActiveRing(chest, EquipmentSlot.CHEST);
        }
        Optional<ItemStack> curio = CuriosIntegration.findEquippedCurio(player, ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get());
        return curio.map(stack -> new ActiveRing(stack, null)).orElse(null);
    }

    /**
     * Projects a hologram from a player wearing or holding the ring: places on a targeted block
     * within PLACE_RANGE, or right at the player's current position if looking into open air.
     */
    public static boolean tryProjectFromPlayer(Player player) {
        if (!hasRingAvailable(player)
                || player.getCooldowns().isOnCooldown(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get())) {
            return false;
        }
        Level level = player.level();
        if (!(level instanceof ServerLevel serverLevel)) {
            return true;
        }

        Vec3 eyePos = player.getEyePosition();
        Vec3 reachEnd = eyePos.add(player.getLookAngle().scale(PLACE_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(
                eyePos, reachEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
        ));

        Vec3 spawnPos;
        if (hit.getType() == HitResult.Type.BLOCK) {
            spawnPos = resolvePlacementPos(level, hit.getBlockPos(), hit.getDirection());
        } else {
            spawnPos = player.position();
        }

        HologramCloneEntity spawned = spawnHologram(serverLevel, player, spawnPos, player.getYRot());
        if (spawned != null) {
            player.swing(InteractionHand.MAIN_HAND, true);
            return true;
        }
        return false;
    }

    public static Vec3 resolvePlacementPos(Level level, BlockPos clickedPos, Direction clickedFace) {
        BlockPos basePos = level.getBlockState(clickedPos).getCollisionShape(level, clickedPos).isEmpty()
                ? clickedPos
                : clickedPos.relative(clickedFace);

        // Snap gently down to solid ground if clicked on the side of a wall up to 2 blocks above floor
        for (int drop = 0; drop < 2; drop++) {
            BlockPos below = basePos.below();
            if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                basePos = below;
            } else {
                break;
            }
        }

        double y = basePos.getY();
        BlockPos support = basePos.below();
        var supportShape = level.getBlockState(support).getCollisionShape(level, support);
        if (!supportShape.isEmpty()) {
            y = support.getY() + supportShape.max(Direction.Axis.Y);
        }
        return new Vec3(basePos.getX() + 0.5D, y, basePos.getZ() + 0.5D);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        if (level instanceof ServerLevel serverLevel) {
            Vec3 spawnPos = resolvePlacementPos(level, context.getClickedPos(), context.getClickedFace());
            EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            if (spawnHologram(serverLevel, player, spawnPos, player.getYRot(),
                    new ActiveRing(context.getItemInHand(), slot)) == null) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Sneak-right-click in air equips the ring in the vanilla chestplate fallback slot
        if (player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            Vec3 eyePos = player.getEyePosition();
            Vec3 reachEnd = eyePos.add(player.getLookAngle().scale(PLACE_RANGE));
            BlockHitResult hit = level.clip(new ClipContext(
                    eyePos, reachEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
            ));
            Vec3 spawnPos = hit.getType() == HitResult.Type.BLOCK
                    ? resolvePlacementPos(level, hit.getBlockPos(), hit.getDirection())
                    : player.position();
            EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            if (spawnHologram(serverLevel, player, spawnPos, player.getYRot(), new ActiveRing(stack, slot)) == null) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repairCandidate) {
        return repairCandidate.is(Items.GOLD_INGOT) || super.isValidRepairItem(toRepair, repairCandidate);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/hologram_projecting_mood_ring.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(HologramMoodRingArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.hologram_projecting_mood_ring.use")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.hologram_projecting_mood_ring.decoy")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.hologram_projecting_mood_ring.equip")
                .withStyle(ChatFormatting.GRAY));
    }

    public record ActiveRing(ItemStack stack, @Nullable EquipmentSlot slot) {
    }
}
