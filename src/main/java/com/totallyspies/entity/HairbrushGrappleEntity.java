package com.totallyspies.entity;

import com.google.common.collect.MapMaker;
import com.totallyspies.item.HairbrushItem;
import com.totallyspies.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Projectile and persistent pink-rope tether entity fired by the Pink Hairbrush.
 * - Block latch:
 *   - Hold Right-click to reel straight up vertically.
 *   - Hang suspended on the pink rope and use WASD / ZQSD to slide-swing smoothly in that direction.
 *   - Shift + Right-click to let go of the hook.
 * - Dropped item hit: snatches up to 4 nearby items straight to the player.
 * - Living entity hit: yanks the target toward the player with brief Slowness II stagger.
 */
public class HairbrushGrappleEntity extends Projectile {
    public static final int STATE_FLYING = 0;
    public static final int STATE_LATCHED_BLOCK = 1;
    public static final int STATE_REELING_ITEM = 2;
    public static final int STATE_YANKED_MOB = 3;

    private static final int MAX_FLIGHT_TICKS = 38;
    private static final int REEL_ITEM_MAX_TICKS = 10;
    private static final int YANK_DISPLAY_TICKS = 8;
    private static final float MIN_ROPE_LENGTH = 1.2F;
    private static final float MAX_ROPE_LENGTH = 40.0F;
    private static final double MAX_TETHER_DISTANCE = 50.0D;

    private static final DustParticleOptions PINK_SPARK =
            new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.65F), 1.0F);

    private static final Map<Player, HairbrushGrappleEntity> ACTIVE_HOOKS =
            new MapMaker().weakKeys().makeMap();
    /** Hooks loaded in the client level, so the tether renderer need not scan every rendered entity each frame. */
    private static final Set<HairbrushGrappleEntity> CLIENT_HOOKS =
            Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    private static final EntityDataAccessor<Integer> DATA_OWNER_ID =
            SynchedEntityData.defineId(HairbrushGrappleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(HairbrushGrappleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_ROPE_LENGTH =
            SynchedEntityData.defineId(HairbrushGrappleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_MAIN_HAND =
            SynchedEntityData.defineId(HairbrushGrappleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_TRACKED_ENTITY_ID =
            SynchedEntityData.defineId(HairbrushGrappleEntity.class, EntityDataSerializers.INT);

    private final List<Integer> snatchedItemIds = new ArrayList<>();
    private int actionTicks;
    private int reelSoundTicks;

    // Live player movement inputs for vertical reeling & ZQSD/WASD slide-swing physics
    private boolean inputReelUp;
    private float inputForward;
    private float inputStrafe;

    public HairbrushGrappleEntity(EntityType<? extends HairbrushGrappleEntity> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
    }

    public HairbrushGrappleEntity(Level level, Player owner, boolean mainHand) {
        this(ModEntities.HAIRBRUSH_GRAPPLE.get(), level);
        setOwner(owner);
        setMainHand(mainHand);
        setPos(owner.getX(), owner.getEyeY() - 0.12D, owner.getZ());

        HairbrushGrappleEntity existing = ACTIVE_HOOKS.get(owner);
        if (existing != null && existing != this && existing.isAlive()) {
            existing.discard();
        }
        ACTIVE_HOOKS.put(owner, this);
    }

    @Override
    public void setOwner(@Nullable Entity owner) {
        super.setOwner(owner);
        this.entityData.set(DATA_OWNER_ID, owner != null ? owner.getId() : -1);
    }

    @Nullable
    @Override
    public Entity getOwner() {
        Entity owner = super.getOwner();
        if (owner != null) {
            return owner;
        }
        int ownerId = this.entityData.get(DATA_OWNER_ID);
        if (ownerId >= 0 && level() != null) {
            Entity resolved = level().getEntity(ownerId);
            if (resolved != null) {
                super.setOwner(resolved);
                return resolved;
            }
        }
        return null;
    }

    public int getOwnerEntityId() {
        return this.entityData.get(DATA_OWNER_ID);
    }

    @Nullable
    public static HairbrushGrappleEntity getActiveHook(@Nullable Player player) {
        if (player == null) {
            return null;
        }
        HairbrushGrappleEntity hook = ACTIVE_HOOKS.get(player);
        if (hook != null && (!hook.isAlive() || hook.isRemoved() || hook.level() != player.level())) {
            ACTIVE_HOOKS.remove(player, hook);
            return null;
        }
        return hook;
    }

    /**
     * Returns true when the player is actively hanging in midair from the hairbrush rope.
     */
    public static boolean isPlayerHanging(@Nullable Player player) {
        HairbrushGrappleEntity hook = getActiveHook(player);
        return hook != null && hook.isHangingInAir(player);
    }

    public boolean isHangingInAir(@Nullable Player player) {
        return player != null
                && isLatchedToBlock()
                && !player.onGround()
                && this.getY() > player.getY() + 0.45D;
    }

    public int getHookState() {
        return this.entityData.get(DATA_STATE);
    }

    private void setHookState(int state) {
        this.entityData.set(DATA_STATE, state);
    }

    public float getRopeLength() {
        return this.entityData.get(DATA_ROPE_LENGTH);
    }

    private void setRopeLength(float length) {
        this.entityData.set(DATA_ROPE_LENGTH, Mth.clamp(length, MIN_ROPE_LENGTH, MAX_ROPE_LENGTH));
    }

    public boolean isMainHand() {
        return this.entityData.get(DATA_MAIN_HAND);
    }

    private void setMainHand(boolean mainHand) {
        this.entityData.set(DATA_MAIN_HAND, mainHand);
    }

    public boolean isLatchedToBlock() {
        return getHookState() == STATE_LATCHED_BLOCK;
    }

    public boolean isTaut() {
        return getHookState() != STATE_FLYING;
    }

    public void setPlayerInput(boolean reelUp, float forward, float strafe) {
        this.inputReelUp = reelUp;
        this.inputForward = Mth.clamp(forward, -1.0F, 1.0F);
        this.inputStrafe = Mth.clamp(strafe, -1.0F, 1.0F);
    }

    /**
     * Releases the hook when the player Shift + Right-clicks.
     */
    public void releaseFromOwner(boolean giveHop) {
        Entity owner = getOwner();
        if (giveHop && isLatchedToBlock() && owner instanceof Player player && !level().isClientSide) {
            Vec3 currentVel = player.getDeltaMovement();
            double hopY = Math.max(0.32D, currentVel.y + 0.22D);
            Vec3 released = new Vec3(
                    Mth.clamp(currentVel.x * 1.15D, -1.5D, 1.5D),
                    Mth.clamp(hopY, 0.25D, 0.78D),
                    Mth.clamp(currentVel.z * 1.15D, -1.5D, 1.5D)
            );
            player.setDeltaMovement(released);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.7F, 1.4F);
        }
        if (!level().isClientSide) {
            discard();
        }
    }

    /** Client-side hooks currently in a level; may include hooks of a level being unloaded, so check the level. */
    public static Iterable<HairbrushGrappleEntity> clientHooks() {
        return CLIENT_HOOKS;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level().isClientSide) {
            CLIENT_HOOKS.add(this);
        }
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        CLIENT_HOOKS.remove(this);
        if (getOwner() instanceof Player player) {
            ACTIVE_HOOKS.remove(player, this);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (getOwner() instanceof Player player) {
            ACTIVE_HOOKS.remove(player, this);
        }
    }

    @Override
    public void tick() {
        super.tick();

        Entity ownerEntity = getOwner();
        if (!(ownerEntity instanceof Player owner) || !owner.isAlive() || owner.isSpectator()
                || owner.level() != this.level()) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }

        if (ACTIVE_HOOKS.get(owner) != this) {
            ACTIVE_HOOKS.put(owner, this);
        }

        // Auto-retract if the player puts away the hairbrush
        if (!HairbrushItem.isHolding(owner)) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }

        int state = getHookState();
        switch (state) {
            case STATE_LATCHED_BLOCK -> tickLatchedBlock(owner);
            case STATE_REELING_ITEM -> tickReelingItem(owner);
            case STATE_YANKED_MOB -> tickYankedMob();
            default -> tickFlying(owner);
        }
    }

    private void tickFlying(Player owner) {
        Vec3 currentPos = position();
        Vec3 delta = getDeltaMovement();
        Vec3 nextPos = currentPos.add(delta);

        // 1. Check for dropped items first (ItemEntity is not pickable by ProjectileUtil)
        if (!level().isClientSide) {
            AABB itemSweep = getBoundingBox().expandTowards(delta).inflate(0.75D);
            List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, itemSweep,
                    item -> item.isAlive() && !item.isRemoved());
            if (!items.isEmpty()) {
                snatchItems(owner, items.get(0));
                return;
            }
        }

        // 2. Check blocks & living entities
        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS) {
            onHit(hitResult);
            if (getHookState() != STATE_FLYING) {
                return;
            }
        }

        setPos(nextPos.x, nextPos.y, nextPos.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.25F);

        if (!level().isClientSide && (tickCount > MAX_FLIGHT_TICKS || distanceTo(owner) > MAX_TETHER_DISTANCE)) {
            discard();
        }
    }

    private void tickLatchedBlock(Player owner) {
        if (distanceTo(owner) > MAX_TETHER_DISTANCE) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }

        // Run hanging / vertical reel / ZQSD slide-swing physics on both controlling client and server
        if (!level().isClientSide || owner.isLocalPlayer()) {
            applyTetherPhysics(owner);
        }
    }

    private void applyTetherPhysics(Player player) {
        Vec3 anchor = position();
        Vec3 playerPivot = player.position().add(0.0D, player.getBbHeight() * 0.85D, 0.0D);
        Vec3 toAnchor = anchor.subtract(playerPivot);
        double dist = toAnchor.length();
        if (dist < 0.001D) {
            return;
        }

        Vec3 dirToAnchor = toAnchor.scale(1.0D / dist);
        float ropeLen = getRopeLength();
        Vec3 vel = player.getDeltaMovement();

        boolean reelingUp = inputReelUp || HairbrushItem.isReelingUp(player);

        // 1. HOLD RIGHT-CLICK -> Reel straight up vertically along the rope!
        if (reelingUp) {
            ropeLen = Math.max(MIN_ROPE_LENGTH, (float) Math.min(ropeLen, dist) - 0.42F);
            if (!level().isClientSide) {
                setRopeLength(ropeLen);
                if (++reelSoundTicks >= 5) {
                    reelSoundTicks = 0;
                    level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.3F, 1.85F);
                }
            }

            // Smooth vertical climb toward the anchor
            player.setOnGround(false);
            double liftY = anchor.y > playerPivot.y - 0.3D
                    ? Mth.clamp(Math.max(vel.y + 0.18D, 0.38D), 0.28D, 0.60D)
                    : vel.y + dirToAnchor.y * 0.15D;
            vel = new Vec3(
                    vel.x * 0.88D + dirToAnchor.x * 0.14D,
                    liftY,
                    vel.z * 0.88D + dirToAnchor.z * 0.14D
            );
        } else {
            reelSoundTicks = 0;
        }

        // 2. HANGING & SLIDE-SWING WITH WASD / ZQSD
        boolean hanging = !player.onGround() && anchor.y > playerPivot.y - 0.35D;
        if (hanging && !reelingUp) {
            // Counteract Minecraft's harsh 0.91 midair horizontal drag so swinging glides like a slide!
            double horizPreserve = 1.08D; // 0.91 * 1.08 ~= 0.983 smooth pendulum glide
            vel = new Vec3(vel.x * horizPreserve, vel.y, vel.z * horizPreserve);

            // Apply responsive ZQSD / WASD directional slide-swing thrust tangent to the rope
            if (Math.abs(inputForward) > 0.01F || Math.abs(inputStrafe) > 0.01F) {
                float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
                double sin = Mth.sin(yawRad);
                double cos = Mth.cos(yawRad);
                double moveX = (inputStrafe * cos - inputForward * sin);
                double moveZ = (inputForward * cos + inputStrafe * sin);
                double moveLen = Math.sqrt(moveX * moveX + moveZ * moveZ);
                if (moveLen > 0.001D) {
                    Vec3 inputDir = new Vec3(moveX / moveLen, 0.0D, moveZ / moveLen);
                    // Project onto the tangent plane of the rope so you swing smoothly in that direction
                    double radialPart = inputDir.dot(dirToAnchor);
                    Vec3 tangent = inputDir.subtract(dirToAnchor.scale(radialPart));
                    double tangentLen = tangent.length();
                    if (tangentLen > 0.001D) {
                        vel = vel.add(tangent.scale(0.095D / tangentLen));
                    }
                }
            }
        }

        // 3. Taut rope pendulum constraint (holds you hanging smoothly on the rope arc)
        if (dist > ropeLen) {
            Vec3 radialOut = dirToAnchor.scale(-1.0D);
            double outwardSpeed = vel.dot(radialOut);
            if (outwardSpeed > 0.0D) {
                vel = vel.subtract(radialOut.scale(outwardSpeed));
            }
            double stretch = Math.min(dist - ropeLen, 3.0D);
            vel = vel.add(dirToAnchor.scale(stretch * 0.30D));

            // Keep hanging rock-steady vertically when nearly beneath the anchor
            if (!reelingUp && vel.y < -0.04D && dirToAnchor.y > 0.55D) {
                vel = new Vec3(vel.x, Math.max(vel.y, -0.02D), vel.z);
            }
        }

        // Clamp max speed for smooth, controllable swinging
        double maxSpeed = 1.45D;
        double speedSqr = vel.lengthSqr();
        if (speedSqr > maxSpeed * maxSpeed) {
            vel = vel.normalize().scale(maxSpeed);
        }

        player.setDeltaMovement(vel);
        player.fallDistance = 0.0F;
    }

    private void tickReelingItem(Player owner) {
        actionTicks++;
        Vec3 targetPos = owner.getEyePosition().add(0.0D, -0.25D, 0.0D);

        if (!level().isClientSide) {
            boolean anyAlive = false;
            ItemEntity primary = null;
            for (int id : snatchedItemIds) {
                Entity e = level().getEntity(id);
                if (e instanceof ItemEntity item && item.isAlive()) {
                    anyAlive = true;
                    if (primary == null) {
                        primary = item;
                    }
                    Vec3 diff = targetPos.subtract(item.position());
                    double dist = diff.length();
                    if (dist <= 1.6D || actionTicks >= REEL_ITEM_MAX_TICKS) {
                        item.setPos(owner.getX(), owner.getY() + 0.5D, owner.getZ());
                        item.setDeltaMovement(Vec3.ZERO);
                        item.setNoPickUpDelay();
                    } else {
                        Vec3 pull = diff.normalize().scale(Math.min(1.65D, dist * 0.45D));
                        item.setDeltaMovement(pull);
                        item.hurtMarked = true;
                    }
                }
            }

            if (primary != null) {
                setPos(primary.getX(), primary.getY() + 0.2D, primary.getZ());
            }

            if (!anyAlive || actionTicks >= REEL_ITEM_MAX_TICKS) {
                level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.55F, 1.3F);
                discard();
            }
        } else {
            int trackedId = this.entityData.get(DATA_TRACKED_ENTITY_ID);
            Entity tracked = level().getEntity(trackedId);
            if (tracked != null && tracked.isAlive()) {
                setPos(tracked.getX(), tracked.getY() + 0.2D, tracked.getZ());
            }
        }
    }

    private void tickYankedMob() {
        actionTicks++;
        int trackedId = this.entityData.get(DATA_TRACKED_ENTITY_ID);
        Entity tracked = level().getEntity(trackedId);
        if (tracked != null && tracked.isAlive()) {
            setPos(tracked.getX(), tracked.getY() + tracked.getBbHeight() * 0.55D, tracked.getZ());
        }
        if (!level().isClientSide && (actionTicks >= YANK_DISPLAY_TICKS || tracked == null || !tracked.isAlive())) {
            discard();
        }
    }

    private void snatchItems(Player owner, ItemEntity primary) {
        setHookState(STATE_REELING_ITEM);
        setDeltaMovement(Vec3.ZERO);
        setPos(primary.getX(), primary.getY() + 0.2D, primary.getZ());
        this.entityData.set(DATA_TRACKED_ENTITY_ID, primary.getId());
        actionTicks = 0;

        snatchedItemIds.clear();
        AABB cluster = primary.getBoundingBox().inflate(1.35D);
        List<ItemEntity> nearby = level().getEntitiesOfClass(ItemEntity.class, cluster,
                item -> item.isAlive() && !item.isRemoved());
        int count = 0;
        for (ItemEntity item : nearby) {
            snatchedItemIds.add(item.getId());
            if (++count >= 4) {
                break;
            }
        }

        level().playSound(null, primary.getX(), primary.getY(), primary.getZ(),
                SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.7F, 1.55F);
        spawnPinkSparks(primary.position().add(0.0D, 0.25D, 0.0D), 6);
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        if (getHookState() != STATE_FLYING) {
            return;
        }
        Vec3 hitPos = hitResult.getLocation();
        setPos(hitPos.x, hitPos.y, hitPos.z);
        setDeltaMovement(Vec3.ZERO);
        setHookState(STATE_LATCHED_BLOCK);

        Entity owner = getOwner();
        if (owner != null) {
            Vec3 playerPivot = owner.position().add(0.0D, owner.getBbHeight() * 0.85D, 0.0D);
            setRopeLength((float) hitPos.distanceTo(playerPivot));
        }

        if (!level().isClientSide) {
            level().playSound(null, hitPos.x, hitPos.y, hitPos.z,
                    SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.75F, 1.6F);
            spawnPinkSparks(hitPos, 10);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (getHookState() != STATE_FLYING || level().isClientSide) {
            return;
        }
        Entity target = hitResult.getEntity();
        Entity ownerEntity = getOwner();
        if (!(ownerEntity instanceof Player owner) || target == owner) {
            return;
        }

        if (target instanceof ItemEntity item) {
            snatchItems(owner, item);
            return;
        }

        if (target instanceof LivingEntity living) {
            living.hurt(damageSources().thrown(this, owner), 2.0F);
            Vec3 toOwner = owner.position().add(0.0D, 0.4D, 0.0D).subtract(living.position());
            double dist = toOwner.length();
            if (dist > 0.1D) {
                double strength = Mth.clamp(dist * 0.145D, 0.65D, 1.55D);
                Vec3 yank = toOwner.scale(strength / dist);
                living.setDeltaMovement(yank.x, Math.max(0.32D, yank.y + 0.26D), yank.z);
                living.hurtMarked = true;
            }
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));

            setHookState(STATE_YANKED_MOB);
            setDeltaMovement(Vec3.ZERO);
            setPos(living.getX(), living.getY() + living.getBbHeight() * 0.55D, living.getZ());
            this.entityData.set(DATA_TRACKED_ENTITY_ID, living.getId());
            actionTicks = 0;

            level().playSound(null, living.getX(), living.getY(), living.getZ(),
                    SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.8F, 1.2F);
            level().playSound(null, living.getX(), living.getY(), living.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.65F, 1.35F);
            spawnPinkSparks(living.position().add(0.0D, living.getBbHeight() * 0.55D, 0.0D), 10);
        }
    }

    private void spawnPinkSparks(Vec3 pos, int count) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(PINK_SPARK, pos.x, pos.y, pos.z, count, 0.18D, 0.18D, 0.18D, 0.02D);
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && entity != getOwner();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0D;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER_ID, -1);
        this.entityData.define(DATA_STATE, STATE_FLYING);
        this.entityData.define(DATA_ROPE_LENGTH, 8.0F);
        this.entityData.define(DATA_MAIN_HAND, true);
        this.entityData.define(DATA_TRACKED_ENTITY_ID, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setHookState(tag.getInt("HookState"));
        setRopeLength(tag.getFloat("RopeLength"));
        setMainHand(tag.getBoolean("MainHand"));
        actionTicks = tag.getInt("ActionTicks");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("HookState", getHookState());
        tag.putFloat("RopeLength", getRopeLength());
        tag.putBoolean("MainHand", isMainHand());
        tag.putInt("ActionTicks", actionTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return super.getAddEntityPacket();
    }
}
