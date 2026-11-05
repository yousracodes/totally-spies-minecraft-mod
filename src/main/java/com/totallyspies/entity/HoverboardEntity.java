package com.totallyspies.entity;

import com.totallyspies.menu.HoverboardMenu;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;

public final class HoverboardEntity extends Entity implements HasCustomInventoryScreen {
    public static final int COAL_BURN_TICKS = 1600;
    private static final EntityDataAccessor<Integer> BURN_TICKS = SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> POWERED = SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.BOOLEAN);
    private final SimpleContainer fuel = new SimpleContainer(1);
    private float forward;
    private float strafe;
    private boolean jumpHeld;
    private boolean boostHeld;
    private long lastInputTick = Long.MIN_VALUE;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpYaw;

    public HoverboardEntity(EntityType<? extends HoverboardEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    public HoverboardEntity(Level level, double x, double y, double z) {
        this(ModEntities.HOVERBOARD.get(), level);
        setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(BURN_TICKS, 0);
        entityData.define(POWERED, false);
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
    }

    public SimpleContainer getFuelContainer() {
        return fuel;
    }

    public int getBurnTicks() {
        return entityData.get(BURN_TICKS);
    }

    public boolean isPowered() {
        return entityData.get(POWERED);
    }

    public boolean canAccess(Player player) {
        return !isRemoved() && player.distanceToSqr(this) <= 64.0D
                && (getControllingPassenger() == null || getControllingPassenger() == player);
    }

    public void acceptInput(Player sender, float forward, float strafe, boolean jump) {
        acceptInput(sender, forward, strafe, jump, false);
    }

    public void acceptInput(Player sender, float forward, float strafe, boolean jump, boolean boost) {
        if (level().isClientSide || getControllingPassenger() != sender || !sender.isAlive()
                || !Float.isFinite(forward) || !Float.isFinite(strafe)) {
            return;
        }
        this.forward = Mth.clamp(forward, -1.0F, 1.0F);
        this.strafe = Mth.clamp(strafe, -1.0F, 1.0F);
        jumpHeld = jump;
        boostHeld = boost;
        lastInputTick = level().getGameTime();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            tickInterpolation();
            if (isPowered()) {
                exhaustParticles();
            }
            return;
        }

        Player rider = getControllingPassenger();
        if (rider == null || level().getGameTime() - lastInputTick > 10L || lastInputTick == Long.MIN_VALUE) {
            clearInput();
        }
        boolean submerged = isInWaterOrBubble() || isInLava();
        boolean wasPowered = isPowered();
        boolean moving = Math.abs(forward) + Math.abs(strafe) > 0.01F;
        boolean powered = rider != null && !submerged && (jumpHeld || moving) && consumeFuelTick();
        entityData.set(POWERED, powered);
        if (powered && !wasPowered) {
            level().playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.15F, 1.7F);
        }

        boolean boosting = powered && boostHeld;
        double speedLimit = boosting ? 0.8D : 0.5D;
        double acceleration = boosting ? 0.072D : 0.045D;
        Vec3 motion = getDeltaMovement();
        double vx = motion.x * (onGround() ? 0.75D : 0.91D);
        double vz = motion.z * (onGround() ? 0.75D : 0.91D);
        double vy = Mth.clamp(motion.y - 0.04D + (powered && jumpHeld ? (boosting ? 0.12D : 0.09D) : 0.0D),
                -0.5D, boosting ? 0.88D : 0.55D);
        if (rider != null) {
            setYRot(Mth.approachDegrees(getYRot(), rider.getYRot(), 12.0F));
            rider.fallDistance = 0.0F;
            if (powered && moving) {
                double radians = Math.toRadians(getYRot());
                Vec3 direction = new Vec3(-Math.sin(radians) * forward + Math.cos(radians) * strafe * 0.75D,
                        0.0D, Math.cos(radians) * forward + Math.sin(radians) * strafe * 0.75D);
                if (direction.lengthSqr() > 1.0D) {
                    direction = direction.normalize();
                }
                vx += direction.x * acceleration;
                vz += direction.z * acceleration;
            }
        }
        Vec3 horizontal = new Vec3(vx, 0.0D, vz);
        if (horizontal.lengthSqr() > speedLimit * speedLimit) {
            horizontal = horizontal.normalize().scale(speedLimit);
        }
        Vec3 requested = new Vec3(horizontal.x, vy, horizontal.z);
        if (rider != null) {
            // Include the standing rider when testing walls and ceilings.
            AABB clearance = getBoundingBox().expandTowards(0.0D, rider.getBbHeight(), 0.0D);
            Vec3 allowed = Entity.collideBoundingBox(this, requested, clearance, level(), List.of());
            requested = new Vec3(allowed.x, vy > 0.0D ? allowed.y : vy, allowed.z);
        }
        setDeltaMovement(requested);
        move(MoverType.SELF, requested);
        fallDistance = 0.0F;
    }

    private boolean consumeFuelTick() {
        int remaining = getBurnTicks();
        if (remaining == 0) {
            ItemStack stack = fuel.getItem(0);
            if (!isFuel(stack)) {
                return false;
            }
            stack.shrink(1);
            fuel.setChanged();
            remaining = COAL_BURN_TICKS;
        }
        entityData.set(BURN_TICKS, remaining - 1);
        return true;
    }

    private void clearInput() {
        forward = 0.0F;
        strafe = 0.0F;
        jumpHeld = false;
        boostHeld = false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            openCustomInventoryScreen(player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isVehicle() || player.isPassenger() || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        Vec3 feet = position().add(0.0D, getPassengersRidingOffset(), 0.0D);
        if (!level().noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(feet).deflate(1.0E-4D))) {
            return InteractionResult.FAIL;
        }
        if (!level().isClientSide) {
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (player instanceof ServerPlayer serverPlayer && canAccess(player)) {
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                    (id, inventory, viewer) -> new HoverboardMenu(id, inventory, this),
                    Component.translatable("container.totallyspies.hoverboard")), buffer -> buffer.writeVarInt(getId()));
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().isEmpty();
    }

    @Nullable
    @Override
    public Player getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        clearInput();
        entityData.set(POWERED, false);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public double getPassengersRidingOffset() {
        return getBbHeight();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (hasPassenger(passenger)) {
            move.accept(passenger, getX(), getY() + getPassengersRidingOffset(), getZ());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (Vec3 offset : List.of(new Vec3(1.0D, 0.28D, 0.0D), new Vec3(-1.0D, 0.28D, 0.0D),
                new Vec3(0.0D, 0.28D, 1.0D), new Vec3(0.0D, 0.28D, -1.0D))) {
            Vec3 target = position().add(offset);
            if (level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(target))) {
                return target;
            }
        }
        return position().add(0.0D, getPassengersRidingOffset(), 0.0D);
    }

    @Override
    public boolean isControlledByLocalInstance() {
        // Clients send controls only. Vehicle positions and fuel are simulated by the server.
        return !level().isClientSide;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || !(source.getEntity() instanceof Player) || isVehicle()) {
            return false;
        }
        if (!level().isClientSide && !isRemoved()) {
            ItemStack stack = getDropStack();
            fuel.clearContent();
            entityData.set(BURN_TICKS, 0);
            discard();
            if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                spawnAtLocation(stack);
            }
        }
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.HOVERBOARD.get());
    }

    public ItemStack getDropStack() {
        ItemStack stack = new ItemStack(ModItems.HOVERBOARD.get());
        if (!fuel.isEmpty() || getBurnTicks() > 0) {
            CompoundTag data = new CompoundTag();
            writeFuelData(data);
            stack.getOrCreateTag().put("HoverboardData", data);
        }
        if (hasCustomName()) {
            stack.setHoverName(getCustomName());
        }
        return stack;
    }

    public void restoreFromItem(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("HoverboardData")) {
            readFuelData(stack.getTag().getCompound("HoverboardData"));
        }
        if (stack.hasCustomHoverName()) {
            setCustomName(stack.getHoverName());
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        writeFuelData(tag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        readFuelData(tag);
        clearInput();
        entityData.set(POWERED, false);
    }

    private void writeFuelData(CompoundTag tag) {
        tag.put("Fuel", fuel.getItem(0).save(new CompoundTag()));
        tag.putInt("BurnTicks", getBurnTicks());
    }

    private void readFuelData(CompoundTag tag) {
        ItemStack stack = ItemStack.of(tag.getCompound("Fuel"));
        if (!isFuel(stack)) {
            stack = ItemStack.EMPTY;
        } else {
            stack.setCount(Math.min(64, stack.getCount()));
        }
        fuel.setItem(0, stack);
        entityData.set(BURN_TICKS, Mth.clamp(tag.getInt("BurnTicks"), 0, COAL_BURN_TICKS));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = teleport ? 1 : Math.max(1, Math.min(steps, 2));
    }

    private void tickInterpolation() {
        if (lerpSteps > 0) {
            setPos(getX() + (lerpX - getX()) / lerpSteps, getY() + (lerpY - getY()) / lerpSteps,
                    getZ() + (lerpZ - getZ()) / lerpSteps);
            setYRot(getYRot() + Mth.wrapDegrees(lerpYaw - getYRot()) / lerpSteps);
            --lerpSteps;
        }
    }

    private void exhaustParticles() {
        double radians = Math.toRadians(getYRot());
        for (double offset : new double[]{0.42D, -0.46D}) {
            double x = getX() - Math.sin(radians) * offset;
            double z = getZ() + Math.cos(radians) * offset;
            level().addParticle(ParticleTypes.FLAME, x, getY() + 0.06D, z, 0.0D, -0.08D, 0.0D);
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.SMOKE, x, getY() + 0.04D, z, 0.0D, -0.025D, 0.0D);
            }
        }
    }
}
