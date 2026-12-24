package com.totallyspies.entity;

import com.totallyspies.item.AntigravityMotorcycleItem;
import com.totallyspies.menu.AntigravityMotorcycleMenu;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.NonNullList;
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
import net.minecraft.world.ContainerHelper;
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

/**
 * Coal-powered anti-gravity motorcycle. Flies like the hoverboard (movement keys steer,
 * jump gives upward thrust, sprint boosts) but the rider sits on the seat in a riding pose.
 */
public final class AntigravityMotorcycleEntity extends Entity implements HasCustomInventoryScreen {
    public static final int COAL_BURN_TICKS = 1600;
    public static final int STORAGE_ROWS = 2;
    public static final int STORAGE_COLS = 9;
    public static final int STORAGE_SLOTS = STORAGE_ROWS * STORAGE_COLS;
    /** Height of the rider's feet above the bike's origin, so the hips land on the seat. */
    public static final double RIDER_Y_OFFSET = 0.36D;
    private static final EntityDataAccessor<Integer> BURN_TICKS =
            SynchedEntityData.defineId(AntigravityMotorcycleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> POWERED =
            SynchedEntityData.defineId(AntigravityMotorcycleEntity.class, EntityDataSerializers.BOOLEAN);
    private final SimpleContainer fuel = new SimpleContainer(1);
    private final SimpleContainer storage = new SimpleContainer(STORAGE_SLOTS);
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
    private float travelled;
    private float travelledO;
    private float speed;

    public AntigravityMotorcycleEntity(EntityType<? extends AntigravityMotorcycleEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        setMaxUpStep(1.0F);
    }

    public AntigravityMotorcycleEntity(Level level, double x, double y, double z) {
        this(ModEntities.ANTIGRAVITY_MOTORCYCLE.get(), level);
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

    public static boolean canStoreItem(ItemStack stack) {
        return !(stack.getItem() instanceof AntigravityMotorcycleItem) && stack.getItem().canFitInsideContainerItems();
    }

    public SimpleContainer getFuelContainer() {
        return fuel;
    }

    public SimpleContainer getStorageContainer() {
        return storage;
    }

    public int getBurnTicks() {
        return entityData.get(BURN_TICKS);
    }

    public boolean isPowered() {
        return entityData.get(POWERED);
    }

    /** Client side: horizontal distance travelled, for spinning the wheels. */
    public float getTravelled(float partialTick) {
        return Mth.lerp(partialTick, travelledO, travelled);
    }

    /** Client side: smoothed horizontal speed in blocks per tick. */
    public float getSpeed() {
        return speed;
    }

    public boolean canAccess(Player player) {
        return !isRemoved() && player.distanceToSqr(this) <= 64.0D
                && (getControllingPassenger() == null || getControllingPassenger() == player);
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
            float moved = (float) Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo));
            travelledO = travelled;
            travelled += moved;
            speed += (moved - speed) * 0.3F;
            if (isPowered()) {
                exhaustParticles();
            }
            return;
        }

        Player rider = getControllingPassenger();
        if (rider == null || lastInputTick == Long.MIN_VALUE || level().getGameTime() - lastInputTick > 10L) {
            clearInput();
        }
        boolean submerged = isInWaterOrBubble() || isInLava();
        boolean wasPowered = isPowered();
        // Left/right keys steer the bike (handled client-side by turning the rider), so only forward input drives it.
        boolean moving = Math.abs(forward) > 0.01F;
        boolean powered = rider != null && !submerged && (jumpHeld || moving) && consumeFuelTick();
        entityData.set(POWERED, powered);
        if (powered && !wasPowered) {
            level().playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.2F, 1.3F);
        }

        boolean boosting = powered && boostHeld;
        double speedLimit = boosting ? 0.85D : 0.55D;
        double acceleration = boosting ? 0.075D : 0.048D;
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
                Vec3 direction = new Vec3(-Math.sin(radians) * forward, 0.0D, Math.cos(radians) * forward);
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
            // Include the seated rider when testing walls and ceilings.
            double riderTop = RIDER_Y_OFFSET + rider.getBbHeight() - getBbHeight();
            AABB clearance = getBoundingBox().expandTowards(0.0D, Math.max(0.0D, riderTop), 0.0D);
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
        Vec3 seat = position().add(0.0D, RIDER_Y_OFFSET, 0.0D);
        // Only blocks matter here: the seated rider always overlaps the bike's own hitbox.
        AABB riderBox = player.getDimensions(Pose.STANDING).makeBoundingBox(seat).deflate(1.0E-4D);
        if (level().getBlockCollisions(player, riderBox).iterator().hasNext()) {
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
                    (id, inventory, viewer) -> new AntigravityMotorcycleMenu(id, inventory, this),
                    Component.translatable("container.totallyspies.antigravity_motorcycle")),
                    buffer -> buffer.writeVarInt(getId()));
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
        return true;
    }

    @Override
    public double getPassengersRidingOffset() {
        return RIDER_Y_OFFSET;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (hasPassenger(passenger)) {
            move.accept(passenger, getX(), getY() + RIDER_Y_OFFSET, getZ());
            if (passenger instanceof LivingEntity living) {
                // Keep the rider's body facing along the bike; the head can still look around.
                living.setYBodyRot(getYRot());
                living.yBodyRotO = yRotO;
            }
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double radians = Math.toRadians(getYRot());
        Vec3 side = new Vec3(Math.cos(radians), 0.0D, Math.sin(radians));
        for (Vec3 offset : List.of(side.scale(1.1D), side.scale(-1.1D),
                new Vec3(0.0D, 0.0D, 1.4D), new Vec3(0.0D, 0.0D, -1.4D))) {
            Vec3 target = position().add(offset.x, 0.1D, offset.z);
            if (level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(target))) {
                return target;
            }
        }
        return position().add(0.0D, getBbHeight(), 0.0D);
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
        if (isInvulnerableTo(source) || !(source.getEntity() instanceof Player player) || isVehicle()) {
            return false;
        }
        if (!level().isClientSide && !isRemoved()) {
            boolean hasContents = !fuel.isEmpty() || getBurnTicks() > 0 || !storage.isEmpty();
            ItemStack stack = getDropStack();
            fuel.clearContent();
            storage.clearContent();
            entityData.set(BURN_TICKS, 0);
            discard();
            if (!player.getAbilities().instabuild || hasContents) {
                if (player.getInventory().add(stack)) {
                    level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.45F, 1.2F);
                } else if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                    spawnAtLocation(stack);
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return getDropStack();
    }

    public ItemStack getDropStack() {
        ItemStack stack = new ItemStack(ModItems.ANTIGRAVITY_MOTORCYCLE.get());
        if (!fuel.isEmpty() || getBurnTicks() > 0 || !storage.isEmpty()) {
            CompoundTag data = new CompoundTag();
            writeVehicleData(data);
            stack.getOrCreateTag().put("MotorcycleData", data);
        }
        if (hasCustomName()) {
            stack.setHoverName(getCustomName());
        }
        return stack;
    }

    public void restoreFromItem(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("MotorcycleData")) {
            readVehicleData(stack.getTag().getCompound("MotorcycleData"));
        }
        if (stack.hasCustomHoverName()) {
            setCustomName(stack.getHoverName());
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        writeVehicleData(tag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        readVehicleData(tag);
        clearInput();
        entityData.set(POWERED, false);
    }

    private void writeVehicleData(CompoundTag tag) {
        tag.put("Fuel", fuel.getItem(0).save(new CompoundTag()));
        tag.putInt("BurnTicks", getBurnTicks());
        if (!storage.isEmpty()) {
            NonNullList<ItemStack> items = NonNullList.withSize(STORAGE_SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < STORAGE_SLOTS; i++) {
                items.set(i, storage.getItem(i));
            }
            CompoundTag storageTag = new CompoundTag();
            ContainerHelper.saveAllItems(storageTag, items);
            tag.put("Storage", storageTag);
        }
    }

    private void readVehicleData(CompoundTag tag) {
        ItemStack stack = ItemStack.of(tag.getCompound("Fuel"));
        if (!isFuel(stack)) {
            stack = ItemStack.EMPTY;
        } else {
            stack.setCount(Math.min(64, stack.getCount()));
        }
        fuel.setItem(0, stack);
        entityData.set(BURN_TICKS, Mth.clamp(tag.getInt("BurnTicks"), 0, COAL_BURN_TICKS));

        storage.clearContent();
        if (tag.contains("Storage")) {
            NonNullList<ItemStack> items = NonNullList.withSize(STORAGE_SLOTS, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound("Storage"), items);
            for (int i = 0; i < STORAGE_SLOTS; i++) {
                ItemStack stored = items.get(i);
                if (!stored.isEmpty() && canStoreItem(stored)) {
                    storage.setItem(i, stored);
                }
            }
        }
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
        // The two exhaust tips sit low at the back of the bike, either side of the rear wheel.
        double radians = Math.toRadians(getYRot());
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        double back = 0.85D;
        for (double side : new double[]{0.28D, -0.28D}) {
            double x = getX() + sin * back + cos * side;
            double z = getZ() - cos * back + sin * side;
            level().addParticle(ParticleTypes.FLAME, x, getY() + 0.55D, z, sin * 0.05D, 0.0D, -cos * 0.05D);
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.SMOKE, x, getY() + 0.55D, z, sin * 0.03D, 0.01D, -cos * 0.03D);
            }
        }
        if (tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.05D, getZ(), 0.0D, -0.05D, 0.0D);
        }
    }
}
