package com.totallyspies.submarine;

import com.totallyspies.submarine.SubmarineGeometry.Seat;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.submarine.math.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.*;

/**
 * The walkable submarine HQ: one fixed-size entity with a local coordinate system.
 *
 * - The hull is never "ridden" by walking occupants. Occupants are any entities whose feet are inside the
 *   cabin/airlock volumes in local space; they keep walking normally and are carried rigidly when the hull moves.
 * - Only the pilot chair and the three sofa seats use the vanilla passenger system (sitting is a real seat).
 * - Movement is server-authoritative: the pilot sends key states, the server simulates, clients interpolate.
 * - Collision for other entities is compound: {@link SubmarineCollision} (called from a mixin on Entity#collide)
 *   clips movement against the local boxes in {@link SubmarineGeometry}. The hull itself is tested against
 *   terrain with a separating-axis test on a handful of coarse slabs.
 */
public class SubmarineEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_DOORS = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_WATER = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_THROTTLE = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_LIGHT_MODE = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_FUEL = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.INT);
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Optional<UUID>>[] DATA_SEATS = new EntityDataAccessor[HullShape.MAX_SEATS];
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<ItemStack>[] DATA_TABLE_ITEMS = new EntityDataAccessor[HullShape.MAX_TABLES];
    static {
        for (int i = 0; i < DATA_SEATS.length; i++)
            DATA_SEATS[i] = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.OPTIONAL_UUID);
        for (int i = 0; i < DATA_TABLE_ITEMS.length; i++)
            DATA_TABLE_ITEMS[i] = SynchedEntityData.defineId(SubmarineEntity.class, EntityDataSerializers.ITEM_STACK);
    }

    private static final int FLAG_LIGHTS = 1, FLAG_THRUSTERS = 2, FLAG_IN_WATER = 4;
    public static final int LIGHT_MODES = 3;   // 0 = magenta, 1 = cyan, 2 = dim
    public static final String TAG_SUBMARINE_DATA = "SubmarineData";

    /** Local-space geometry of this kind of hull. Called from the Entity constructor, so it must not use fields. */
    public HullShape shape() { return HullShape.SUBMARINE; }

    /** Part of the translation keys ("message.totallyspies.<key>.no_fuel" and so on). */
    public String hullKey() { return "submarine"; }

    protected Component message(String id, Object... args) { return Component.translatable("message.totallyspies." + hullKey() + "." + id, args); }

    protected SubPhysics.Tuning tuning() { return SubmarineConfig.tuning(); }

    protected double maxHealth() { return SubmarineConfig.hullHealth(); }

    // ---- state ----------------------------------------------------------------------------------------------
    public final AirlockController airlock = new AirlockController();
    protected final SubPhysics physics = new SubPhysics();
    protected final SubPhysics.Env env = new SubPhysics.Env();
    protected int pilotInput;
    private int lightsToggleCooldown;
    private float health = -1;
    private int lightMode;
    private final Map<UUID, Integer> lastSeat = new HashMap<>();
    private final Map<UUID, Long> lastAction = new HashMap<>();
    private final SimpleContainer portStorage = new SubContainer(27);
    private final SimpleContainer starboardStorage = new SubContainer(27);
    private final SimpleContainer engineFuel = new SubContainer(9);
    private int fuelTicks;
    private final SubmarineHeadlights headlights = new SubmarineHeadlights();
    private int noFuelNotifyCooldown;
    private double lastSweepX = Double.NaN, lastSweepY, lastSweepZ; private float lastSweepYaw;

    /** Yaw change applied during the current tick (degrees); used to turn seated passengers like boats do. */
    private float deltaYaw;
    // client interpolation
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    /** Client only: the frame the local player's position is currently consistent with (see SubmarineClientEvents). */
    @Nullable public SubFrame clientCollisionFrame;
    public float propellerAngle, propellerAngleO, thrusterDeploy, thrusterDeployO;
    public float outerProgressO, innerProgressO;

    public SubmarineEntity(EntityType<? extends SubmarineEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
        this.noCulling = false;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_YAW, 0F);
        entityData.define(DATA_HEALTH, (float) maxHealth());
        entityData.define(DATA_DOORS, (byte) 0);
        entityData.define(DATA_WATER, (byte) 0);
        entityData.define(DATA_FLAGS, (byte) 0);
        entityData.define(DATA_THROTTLE, (byte) 0);
        entityData.define(DATA_LIGHT_MODE, (byte) 0);
        entityData.define(DATA_FUEL, 0);
        for (EntityDataAccessor<Optional<UUID>> a : DATA_SEATS) entityData.define(a, Optional.empty());
        for (EntityDataAccessor<ItemStack> a : DATA_TABLE_ITEMS) entityData.define(a, ItemStack.EMPTY);
    }

    // ---- frames -----------------------------------------------------------------------------------------------
    public SubFrame frame() { return new SubFrame(getX(), getY(), getZ(), getYRot()); }

    /** Frame used for collision with {@code e}. The client's own player uses the frame it was last carried with. */
    public SubFrame collisionFrameFor(Entity e) {
        if (level().isClientSide && clientCollisionFrame != null && e instanceof Player p && p.isLocalPlayer()) return clientCollisionFrame;
        return frame();
    }

    public List<Box> solidBoxes() {
        return shape().solid(airlock.outerSolid(), airlock.innerSolid());
    }

    @Override
    protected AABB makeBoundingBox() {
        Box b = new SubFrame(getX(), getY(), getZ(), getYRot()).enclosingWorldBox(shape().extent);
        return new AABB(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(lightsOn() ? 28 : 5);   // 5: exterior detail (wings, engines, nose) pokes past the hull box
    }

    @Override public boolean isPickable() { return false; }        // interactions use local-space raycasts instead
    @Override public boolean canBeCollidedWith() { return false; } // compound collision is handled in SubmarineCollision
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean shouldRiderSit() { return true; }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean isAttackable() { return false; }       // vanilla melee never targets it; see PartActionPacket

    // ---- occupancy --------------------------------------------------------------------------------------------
    /** True when the entity's feet are inside the cabin or airlock (in the given frame). Seated passengers excluded. */
    public boolean feetInside(SubFrame f, Entity e) {
        double lx = f.localX(e.getX(), e.getZ()), ly = f.localY(e.getY()) + 0.05, lz = f.localZ(e.getX(), e.getZ());
        for (Box b : shape().cabin) if (b.inflate(0.05).contains(lx, ly, lz)) return true;
        for (Box b : shape().airlock) if (b.inflate(0.05).contains(lx, ly, lz)) return true;
        return false;
    }

    public boolean isOccupant(Entity e, SubFrame f) { return !e.isPassenger() && e != this && feetInside(f, e); }

    /** Sealed: inside the cabin, or inside a drained airlock. Used by the fluid mixin (breathing, swimming, fog). */
    public boolean isSealedFor(Entity e) {
        if (e.getVehicle() == this) return true;
        SubFrame f = collisionFrameFor(e);
        double lx = f.localX(e.getX(), e.getZ()), lz = f.localZ(e.getX(), e.getZ());
        double ly = f.localY(e.getY()) + 0.05, ey = f.localY(e.getEyeY());
        for (Box b : shape().cabin) if (b.inflate(0.05).contains(lx, ly, lz) && b.inflate(0.3).contains(lx, ey, lz)) return true;
        if (!shape().airlock.isEmpty() && airlock.airlockDry(isInWaterFlag())) for (Box b : shape().airlock) if (b.inflate(0.05).contains(lx, ly, lz)) return true;
        return false;
    }

    public boolean pointSealed(double wx, double wy, double wz, SubFrame f) {
        double lx = f.localX(wx, wz), ly = f.localY(wy), lz = f.localZ(wx, wz);
        for (Box b : shape().cabin) if (b.contains(lx, ly, lz)) return true;
        if (!shape().airlock.isEmpty() && airlock.airlockDry(isInWaterFlag())) for (Box b : shape().airlock) if (b.contains(lx, ly, lz)) return true;
        return false;
    }

    // ---- tick -------------------------------------------------------------------------------------------------
    @Override
    public void tick() {
        SubFrame prev = frame();
        super.tick();
        if (level().isClientSide) clientTick(prev);
        else serverTick(prev);
    }

    private void clientTick(SubFrame prev) {
        float targetYaw = entityData.get(DATA_YAW);
        if (lerpSteps > 0) {
            double nx = getX() + (lerpX - getX()) / lerpSteps;
            double ny = getY() + (lerpY - getY()) / lerpSteps;
            double nz = getZ() + (lerpZ - getZ()) / lerpSteps;
            float nyaw = getYRot() + Mth.wrapDegrees(targetYaw - getYRot()) / lerpSteps;
            lerpSteps--;
            setYRot(nyaw);
            setPos(nx, ny, nz);
        } else if (getYRot() != targetYaw) {
            setYRot(getYRot() + Mth.wrapDegrees(targetYaw - getYRot()) * 0.5F);
            reapplyPosition();
        }
        deltaYaw = getYRot() - prev.yaw;
        byte doors = entityData.get(DATA_DOORS);
        airlock.outerTarget = (doors & 1) != 0;
        airlock.innerTarget = (doors & 2) != 0;
        airlock.water = entityData.get(DATA_WATER) / 20F;
        outerProgressO = airlock.outerProgress;
        innerProgressO = airlock.innerProgress;
        airlock.animate();
        thrusterDeployO = thrusterDeploy;
        thrusterDeploy = Mth.approach(thrusterDeploy, thrustersDeployed() ? 1F : 0F, 0.05F);
        propellerAngleO = propellerAngle;
        propellerAngle += throttle() * 40F * thrusterDeploy;
        if (clientCollisionFrame == null) clientCollisionFrame = frame();
        clientEffects();
    }

    protected void clientEffects() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.totallyspies.submarine.client.SubmarineClientFx.tick(this));
    }

    private void serverTick(SubFrame prev) {
        if (health < 0) health = (float) maxHealth();
        validateSeats();
        LivingEntity pilot = pilot();
        if (pilot == null) pilotInput = testInput;
        if (lightsToggleCooldown > 0) lightsToggleCooldown--;
        if (noFuelNotifyCooldown > 0) noFuelNotifyCooldown--;

        int moveInput = pilotInput & SubPhysics.MOVE_MASK;
        if (moveInput != 0 && testInput == 0) {
            if (!burnFuel()) {
                moveInput = 0;
                if (pilot instanceof ServerPlayer sp && noFuelNotifyCooldown <= 0) {
                    sp.displayClientMessage(message("no_fuel"), true);
                    level().playSound(null, getX(), getY(), getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.NEUTRAL, 0.4F, 0.8F);
                    noFuelNotifyCooldown = 40;
                }
            } else if (pilot instanceof ServerPlayer sp && tickCount % 20 == 0) {
                sp.displayClientMessage(message("fuel_status", formatFuel(totalFuelTicks())), true);
            }
        }

        boolean isIdleParked = TotallySpiesConfig.idleSubmarineOptimization()
                && pilot == null
                && moveInput == 0
                && Math.abs(physics.forward) < 1.0E-4
                && Math.abs(physics.vertical) < 1.0E-4
                && Math.abs(physics.yawRate) < 1.0E-4
                && canIdle();

        if (!isIdleParked) {
            sampleEnvironment();
            physics.step(moveInput, env, tuning());
            moveWithTerrainCollision(prev);
            SubFrame next = frame();
            deltaYaw = next.yaw - prev.yaw;
            carryOccupants(prev, next);
            interceptProjectiles(next);
            sweepPlants(next);
        } else {
            deltaYaw = 0F;
            if ((tickCount & 3) == 0) {
                sampleEnvironment();
                carryOccupants(prev, prev);
                interceptProjectiles(prev);
            }
        }

        headlights.tick(this);
        airlock.tick(hatchSubmerged());
        entityData.set(DATA_DOORS, (byte) ((airlock.outerTarget ? 1 : 0) | (airlock.innerTarget ? 2 : 0)));
        entityData.set(DATA_WATER, (byte) Math.round(airlock.water * 20));
        entityData.set(DATA_YAW, getYRot());
        entityData.set(DATA_HEALTH, health);
        // Only drives the furnace gauge: twice a second is plenty, and saves a fuel lookup and a packet every tick.
        if (tickCount % 10 == 0) entityData.set(DATA_FUEL, totalFuelTicks());
        int flags = entityData.get(DATA_FLAGS) & FLAG_LIGHTS;
        if (thrustersActive(pilot)) flags |= FLAG_THRUSTERS;
        if (env.inWater) flags |= FLAG_IN_WATER;
        entityData.set(DATA_FLAGS, (byte) flags);
        entityData.set(DATA_THROTTLE, (byte) Mth.clamp(Math.round(physics.forward / tuning().maxForward * 100), -100, 100));

        if (tickCount % 20 == 0) {
            refreshOccupantEffects();
            SubmarineServerEvents.placePendingOccupants(this);
        }
    }

    /** A parked hull may skip physics. The submarine always may: it hovers, or lies where it settled. */
    protected boolean canIdle() { return true; }

    protected boolean thrustersActive(@Nullable LivingEntity pilot) {
        return (pilot != null && hasFuel()) || Math.abs(physics.forward) > 0.01;
    }

    protected boolean hasFuel() { return fuelTicks > 0 || hasQueuedFuel(); }

    protected void sampleEnvironment() {
        SubFrame f = frame();
        env.inWater = waterAt(f, 0, 0.3, 0) || waterAt(f, 0, 0.3, 4) || waterAt(f, 0, 0.3, -4);
        env.canRise = waterAt(f, 0, 1.15, 0);
    }

    protected boolean waterAt(SubFrame f, double lx, double ly, double lz) {
        BlockPos p = BlockPos.containing(f.worldX(lx, lz), f.worldY(ly), f.worldZ(lx, lz));
        return level().getFluidState(p).is(FluidTags.WATER);
    }

    public boolean hatchSubmerged() {
        SubFrame f = frame();
        return waterAt(f, 0, 1.6, -5.8) || waterAt(f, 0, 2.6, -5.8);
    }

    /** Both sides sample the same blocks, so client prediction of "is the airlock dry" matches the server. */
    public boolean isInWaterFlag() { return hatchSubmerged(); }

    // ---- movement ---------------------------------------------------------------------------------------------
    private void moveWithTerrainCollision(SubFrame cur) {
        double fwd = physics.forward, dy = physics.vertical;
        float dyaw = (float) physics.yawRate;
        SubFrame f = cur;
        if (dyaw != 0) {
            SubFrame c = new SubFrame(f.x, f.y, f.z, f.yaw + dyaw);
            if (!blocked(c)) f = c; else physics.yawRate = 0;
        }
        env.onGround = false;
        if (dy != 0) {
            SubFrame c = new SubFrame(f.x, f.y + dy, f.z, f.yaw);
            if (!blocked(c)) f = c;
            else {
                // settle: binary search the largest free vertical step
                double lo = 0, hi = dy;
                for (int i = 0; i < 5; i++) {
                    double mid = (lo + hi) / 2;
                    if (blocked(new SubFrame(f.x, f.y + mid, f.z, f.yaw))) hi = mid; else lo = mid;
                }
                f = new SubFrame(f.x, f.y + lo, f.z, f.yaw);
                if (dy < 0) env.onGround = true;
                physics.vertical = 0;
            }
        }
        if (fwd != 0) {
            double r = Math.toRadians(f.yaw);
            double dx = -Math.sin(r) * fwd, dz = Math.cos(r) * fwd;
            SubFrame c = new SubFrame(f.x + dx, f.y, f.z + dz, f.yaw);
            if (!blocked(c)) f = c;
            else {
                SubFrame cx = new SubFrame(f.x + dx, f.y, f.z, f.yaw), cz = new SubFrame(f.x, f.y, f.z + dz, f.yaw);
                if (Math.abs(dx) > 1e-4 && !blocked(cx)) { f = cx; physics.forward *= 0.6; }
                else if (Math.abs(dz) > 1e-4 && !blocked(cz)) { f = cz; physics.forward *= 0.6; }
                else {
                    if (Math.abs(physics.forward) > 0.25) level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.4F, 0.6F);
                    physics.forward = 0;
                }
            }
        }
        if (f != cur) {
            setYRot(f.yaw);
            setPos(f.x, f.y, f.z);
        }
    }

    /** Hull vs terrain: coarse hull slabs (oriented boxes) against block collision shapes, plus loaded-chunk check. */
    public boolean blocked(SubFrame f) {
        Box enc = f.enclosingWorldBox(shape().terrainExtent);
        AABB area = new AABB(enc.minX, enc.minY, enc.minZ, enc.maxX, enc.maxY, enc.maxZ);
        if (!level().hasChunksAt(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ)))
            return true;
        if (!level().getWorldBorder().isWithinBounds(area)) return true;
        if (onlyAir(enc)) return false;
        for (VoxelShape shape : level().getBlockCollisions(null, area)) {
            for (AABB a : shape.toAabbs()) {
                Box w = new Box(a.minX, a.minY, a.minZ, a.maxX, a.maxY, a.maxZ);
                if (ObbTerrain.anyHit(shape().terrain, f, List.of(w), 1.0E-3)) return true;
            }
        }
        return false;
    }

    /** Fast way out for hulls in the open sky: true if every chunk section the box touches is empty.
     *  Looks one block further, because fences and walls collide above their own block. Chunks must be loaded. */
    private boolean onlyAir(Box b) {
        Level level = level();
        int minY = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(Mth.floor(b.minY) - 1));
        int maxY = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(Mth.floor(b.maxY) + 1));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(b.maxX) + 1), maxZ = SectionPos.blockToSectionCoord(Mth.floor(b.maxZ) + 1);
        for (int cx = SectionPos.blockToSectionCoord(Mth.floor(b.minX) - 1); cx <= maxX; cx++) {
            for (int cz = SectionPos.blockToSectionCoord(Mth.floor(b.minZ) - 1); cz <= maxZ; cz++) {
                ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) return false;
                for (int sy = minY; sy <= maxY; sy++) if (!chunk.getSection(level.getSectionIndexFromSectionY(sy)).hasOnlyAir()) return false;
            }
        }
        return true;
    }

    /** Server side: rigidly move non-player occupants (mobs, items, armour stands) with the hull. Players move
     *  themselves on their own client (client-authoritative player movement), see SubmarineClientEvents. */
    private void carryOccupants(SubFrame prev, SubFrame next) {
        boolean moved = prev.x != next.x || prev.y != next.y || prev.z != next.z || prev.yaw != next.yaw;
        AABB area = getBoundingBox().inflate(1.0);
        for (Entity e : level().getEntities(this, area, e -> !(e instanceof Player) && !(e instanceof SubmarineEntity) && !e.isPassenger() && !e.noPhysics)) {
            if (moved && feetInside(prev, e)) {
                double[] p = prev.carry(next, e.getX(), e.getY(), e.getZ());
                e.setPos(p[0], p[1], p[2]);
                e.setYRot(e.getYRot() + deltaYaw);
                if (e instanceof LivingEntity le) { le.setYHeadRot(le.getYHeadRot() + deltaYaw); le.yBodyRot += deltaYaw; }
            }
            pushOut(e, next);
        }
        // Server-side players are only checked for being crushed into geometry by a fast turn; their client fixes it.
    }

    private void pushOut(Entity e, SubFrame f) {
        AABB bb = e.getBoundingBox();
        double lx = f.localX(e.getX(), e.getZ()), lz = f.localZ(e.getX(), e.getZ());
        Box m = Box.feet(lx, f.localY(bb.minY), lz, bb.getXsize() / 2, bb.getYsize());
        double[] push = LocalCollider.depenetrate(m, solidBoxes(), e.maxUpStep());
        if (push[0] != 0 || push[1] != 0 || push[2] != 0) {
            double[] w = f.dirToWorld(push[0], push[2]);
            e.setPos(e.getX() + w[0], e.getY() + push[1], e.getZ() + w[1]);
        }
    }

    /** Intercepts projectiles (arrows, tridents, fireballs, etc.) hitting the hull's solid walls/windows so they
     *  hit the submarine instead of flying through to damage occupants inside. */
    private void interceptProjectiles(SubFrame f) {
        AABB area = getBoundingBox().inflate(2.0);
        List<Box> boxes = solidBoxes();
        for (Projectile proj : level().getEntitiesOfClass(Projectile.class, area, Entity::isAlive)) {
            Vec3 vel = proj.getDeltaMovement();
            double speed = vel.length();
            if (speed < 1.0E-4) continue;
            Vec3 from = proj.position();
            double ox = f.localX(from.x, from.z), oy = f.localY(from.y), oz = f.localZ(from.x, from.z);
            double[] ld = f.dirToLocal(vel.x / speed, vel.z / speed);
            double bestT = Double.MAX_VALUE;
            for (Box b : boxes) {
                if (b.contains(ox, oy, oz)) continue;
                double t = LocalRay.hit(b, ox, oy, oz, ld[0], vel.y / speed, ld[1], speed + 0.35);
                if (t >= 0 && t < bestT) bestT = t;
            }
            if (bestT <= speed + 0.35) {
                level().playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 0.7F, 1.1F);
                hurt(proj.damageSources().generic(), 1.0F);
                proj.discard();
            }
        }
    }

    /** Replaceable / no-collision plants (seagrass, kelp, coral fans) the hull sweeps through are broken, like
     *  boats breaking lily pads. Runs only after the hull moved ~1/4 block or turned 3 degrees. */
    private void sweepPlants(SubFrame f) {
        if (!Double.isNaN(lastSweepX) && Math.abs(f.x - lastSweepX) + Math.abs(f.y - lastSweepY) + Math.abs(f.z - lastSweepZ) < 0.25
                && Math.abs(Mth.wrapDegrees(f.yaw - lastSweepYaw)) < 3) return;
        lastSweepX = f.x; lastSweepY = f.y; lastSweepZ = f.z; lastSweepYaw = f.yaw;
        Box enc = f.enclosingWorldBox(shape().terrainExtent);
        if (onlyAir(enc)) return;
        List<Box> singleCell = new ArrayList<>(1);
        singleCell.add(null);
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(enc.minX), Mth.floor(enc.minY), Mth.floor(enc.minZ),
                Mth.floor(enc.maxX), Mth.floor(enc.maxY), Mth.floor(enc.maxZ))) {
            BlockState s = level().getBlockState(p);
            if (s.isAir() || s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) continue;
            if (!s.getCollisionShape(level(), p).isEmpty()) continue;
            if (!(s.canBeReplaced() || s.getPistonPushReaction() == PushReaction.DESTROY)) continue;
            singleCell.set(0, new Box(p.getX() + 0.25, p.getY() + 0.25, p.getZ() + 0.25, p.getX() + 0.75, p.getY() + 0.75, p.getZ() + 0.75));
            if (ObbTerrain.anyHit(shape().terrain, f, singleCell, 0)) level().destroyBlock(p.immutable(), false);
        }
    }

    private void refreshOccupantEffects() {
        if (!SubmarineConfig.interiorLightBoost() || lightMode == 2) return;
        SubFrame f = frame();
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox())) {
            if ((p.getVehicle() == this || feetInside(f, p)) && isInWaterFlag()) {
                MobEffectInstance cur = p.getEffect(MobEffects.NIGHT_VISION);
                if (cur == null || (cur.isAmbient() && cur.getDuration() < 300))
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
            }
        }
    }

    // ---- client interpolation ---------------------------------------------------------------------------------
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x; lerpY = y; lerpZ = z;
        lerpSteps = 3;   // same as remote players, so other occupants and the hull share interpolation lag
    }

    // ---- seats ------------------------------------------------------------------------------------------------
    public int seatOf(Entity e) {
        UUID id = e.getUUID();
        for (int i = 0; i < DATA_SEATS.length; i++) if (entityData.get(DATA_SEATS[i]).filter(id::equals).isPresent()) return i;
        return -1;
    }

    @Nullable public LivingEntity pilot() {
        Optional<UUID> id = entityData.get(DATA_SEATS[0]);
        if (id.isEmpty()) return null;
        for (Entity p : getPassengers()) if (p.getUUID().equals(id.get()) && p instanceof LivingEntity le) return le;
        return null;
    }

    public boolean isPilot(Entity e) { return seatOf(e) == 0 && e.getVehicle() == this; }

    private void validateSeats() {
        for (int i = 0; i < DATA_SEATS.length; i++) {
            Optional<UUID> id = entityData.get(DATA_SEATS[i]);
            if (id.isPresent() && getPassengers().stream().noneMatch(p -> p.getUUID().equals(id.get()))
                    && tickCount > 40) entityData.set(DATA_SEATS[i], Optional.empty());
        }
    }

    public boolean trySit(Player player, int seat) {
        if (player.isPassenger() || seat < 0 || seat >= shape().seats.length) return false;
        Optional<UUID> cur = entityData.get(DATA_SEATS[seat]);
        if (cur.isPresent() && getPassengers().stream().anyMatch(p -> p.getUUID().equals(cur.get()))) {
            player.displayClientMessage(message("seat_taken"), true);
            return false;
        }
        entityData.set(DATA_SEATS[seat], Optional.of(player.getUUID()));
        if (!player.startRiding(this)) { entityData.set(DATA_SEATS[seat], Optional.empty()); return false; }
        if (seat == 0) player.displayClientMessage(message("pilot_help"), true);
        return true;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return seatOf(passenger) >= 0 && getPassengers().size() < shape().seats.length;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        int seat = seatOf(passenger);
        super.removePassenger(passenger);
        if (seat >= 0) {
            lastSeat.put(passenger.getUUID(), seat);
            if (!level().isClientSide) entityData.set(DATA_SEATS[seat], Optional.empty());
            if (seat == 0) pilotInput = 0;
        }
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        int seat = seatOf(passenger);
        if (seat < 0) { super.positionRider(passenger, move); return; }
        Seat s = shape().seats[seat];
        SubFrame f = frame();
        move.accept(passenger, f.worldX(s.x(), s.z()), f.worldY(s.y() - 0.45) + passenger.getMyRidingOffset(), f.worldZ(s.x(), s.z()));
        passenger.setYRot(passenger.getYRot() + deltaYaw);
        passenger.setYHeadRot(passenger.getYHeadRot() + deltaYaw);
        clampRotation(passenger, f.yaw + s.yawOffset());
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        int seat = seatOf(passenger);
        if (seat >= 0) clampRotation(passenger, getYRot() + shape().seats[seat].yawOffset());
    }

    private static void clampRotation(Entity passenger, float seatYaw) {
        passenger.setYBodyRot(seatYaw);
        float d = Mth.wrapDegrees(passenger.getYRot() - seatYaw);
        float c = Mth.clamp(d, -105.0F, 105.0F);
        passenger.yRotO += c - d;
        passenger.setYRot(passenger.getYRot() + c - d);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /** Stand-up spot inside the cabin. The client is also told the spot in local coordinates, because its view of
     *  the hull lags the server's by the interpolation delay. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Integer seat = lastSeat.remove(passenger.getUUID());
        if (seat == null) seat = seatOf(passenger);
        if (seat < 0) return super.getDismountLocationForPassenger(passenger);
        SubFrame f = frame();
        AABB bb = passenger.getBoundingBox();
        double half = bb.getXsize() / 2, h = bb.getYsize();
        for (double[] sp : shape().seats[seat].standSpots()) {
            Box local = Box.feet(sp[0], sp[1], sp[2], half, h);
            if (LocalCollider.anyIntersect(local, solidBoxes())) continue;
            double wx = f.worldX(sp[0], sp[2]), wy = f.worldY(sp[1]), wz = f.worldZ(sp[0], sp[2]);
            if (!level().noCollision(passenger, passenger.getDimensions(Pose.STANDING).makeBoundingBox(wx, wy, wz))) continue;
            if (passenger instanceof ServerPlayer sp2 && sp2.connection != null && sp2.connection.connection.isConnected())
                SubmarineNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp2),
                        new SubmarineNetwork.PlaceLocalPacket(getId(), (float) sp[0], (float) sp[1], (float) sp[2], Float.NaN));
            return new Vec3(wx, wy, wz);
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    /** GameTest hook: drive without a pilot. */
    void setInputForTest(int bits) { testInput = bits; }
    protected int testInput;

    // ---- controls & interaction -------------------------------------------------------------------------------
    public void setPilotInput(ServerPlayer sender, int bits) {
        if (!isPilot(sender)) return;
        if ((bits & SubPhysics.LIGHTS_TOGGLE) != 0 && lightsToggleCooldown == 0) { toggleLights(); lightsToggleCooldown = 8; }
        pilotInput = bits & (canBoost() ? SubPhysics.MOVE_MASK | SubPhysics.BOOST : SubPhysics.MOVE_MASK);
    }

    public void toggleLights() {
        byte f = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (f ^ FLAG_LIGHTS));
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.5F, 1.3F);
    }

    public boolean canBoost() { return false; }

    /** Whether right-clicking the bare hull with this item does something (see interactHull). */
    public boolean canUseOnHull(ItemStack held) { return false; }

    /** Server: a validated right-click on the bare hull. */
    public void interactHull(ServerPlayer player) {}

    /** Server: limits each player to one action per 4 ticks. */
    protected boolean actionTooSoon(ServerPlayer player) {
        long now = level().getGameTime();
        Long last = lastAction.get(player.getUUID());
        if (last != null && now - last < 4) return true;
        lastAction.put(player.getUUID(), now);
        return false;
    }

    /** Server: a validated click on one of the parts (see SubmarineNetwork.PartActionPacket). */
    public void interactPart(ServerPlayer player, HullShape.Part part) {
        if (actionTooSoon(player)) return;
        switch (part.action()) {
            case SEAT -> trySit(player, part.index());
            case HATCH_OUTER -> { airlock.clickOuter(); playDoor(); }
            case DOOR_INNER -> { airlock.clickInner(); playDoor(); }
            case STORAGE_PORT -> openContainer(player, portStorage, 3, "storage_port");
            case STORAGE_STARBOARD -> openContainer(player, starboardStorage, 3, "storage_starboard");
            case ENGINE -> openContainer(player, engineFuel, 1, "engine");
            case CONSOLE -> toggleLights();
            case LIGHT_PANEL -> {
                lightMode = (lightMode + 1) % LIGHT_MODES;
                entityData.set(DATA_LIGHT_MODE, (byte) lightMode);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.NEUTRAL, 0.5F, 1.4F);
            }
            case TABLE -> interactTableSpot(player, part.index());
        }
    }

    private void interactTableSpot(ServerPlayer player, int idx) {
        ItemStack current = getTableItem(idx);
        ItemStack held = player.getMainHandItem();
        if (current.isEmpty()) {
            if (held.isEmpty() || held.getItem() instanceof SubmarineItem) return;
            ItemStack placed = held.copyWithCount(1);
            setTableItem(idx, placed);
            if (!player.getAbilities().instabuild) held.shrink(1);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.NEUTRAL, 0.6F, 1.1F);
        } else {
            ItemStack taken = current.copy();
            setTableItem(idx, ItemStack.EMPTY);
            if (!player.addItem(taken)) player.drop(taken, false);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.NEUTRAL, 0.6F, 1.0F);
        }
    }

    public ItemStack getTableItem(int idx) {
        return idx >= 0 && idx < DATA_TABLE_ITEMS.length ? entityData.get(DATA_TABLE_ITEMS[idx]) : ItemStack.EMPTY;
    }

    public void setTableItem(int idx, ItemStack stack) {
        if (idx >= 0 && idx < DATA_TABLE_ITEMS.length) entityData.set(DATA_TABLE_ITEMS[idx], stack == null ? ItemStack.EMPTY : stack);
    }

    private void playDoor() {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.8F, 0.8F);
    }

    private void openContainer(ServerPlayer player, SimpleContainer c, int rows, String title) {
        MenuType<?> type = rows == 3 ? MenuType.GENERIC_9x3 : rows == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x1;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new NoNestingChestMenu(type, id, inv, c, rows),
                Component.translatable("container.totallyspies." + hullKey() + "." + title)));
    }

    /** ChestMenu variant that prevents placing another Spy Submarine HQ inside a submarine's own containers. */
    private static final class NoNestingChestMenu extends ChestMenu {
        NoNestingChestMenu(MenuType<?> type, int id, Inventory inv, Container container, int rows) {
            super(type, id, inv, container, rows);
            int containerSlots = rows * 9;
            for (int i = 0; i < containerSlots; i++) {
                Slot old = this.slots.get(i);
                Slot guarded = new Slot(container, old.getContainerSlot(), old.x, old.y) {
                    @Override public boolean mayPlace(ItemStack stack) { return !(stack.getItem() instanceof SubmarineItem); }
                };
                guarded.index = i;
                this.slots.set(i, guarded);
            }
        }
    }

    // ---- engine fuel ------------------------------------------------------------------------------------------
    /** Uses one tick's worth of fuel; false if there is none. */
    protected boolean burnFuel() {
        if (fuelTicks > 0) {
            fuelTicks--;
            return true;
        }
        for (int i = 0; i < engineFuel.getContainerSize(); i++) {
            ItemStack stack = engineFuel.getItem(i);
            if (stack.isEmpty()) continue;
            int burn = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
            if (burn > 0) {
                ItemStack remainder = stack.hasCraftingRemainingItem() ? stack.getCraftingRemainingItem() : ItemStack.EMPTY;
                stack.shrink(1);
                if (stack.isEmpty() && !remainder.isEmpty()) engineFuel.setItem(i, remainder);
                engineFuel.setChanged();
                fuelTicks = burn - 1;
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.NEUTRAL, 0.5F, 1.0F);
                return true;
            }
        }
        return false;
    }

    private boolean hasQueuedFuel() {
        for (int i = 0; i < engineFuel.getContainerSize(); i++) {
            ItemStack stack = engineFuel.getItem(i);
            if (!stack.isEmpty() && ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0) return true;
        }
        return false;
    }

    private int totalFuelTicks() {
        int total = fuelTicks;
        for (int i = 0; i < engineFuel.getContainerSize(); i++) {
            ItemStack stack = engineFuel.getItem(i);
            if (stack.isEmpty()) continue;
            int burn = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
            if (burn > 0) total += burn * stack.getCount();
        }
        return total;
    }

    public static String formatFuel(int ticks) {
        int secs = Math.max(0, (ticks + 19) / 20);
        int mins = secs / 60;
        int rem = secs % 60;
        return mins > 0 ? String.format("%dm %02ds", mins, rem) : secs + "s";
    }

    /** Containers stay valid only while the hull exists and the player is close to it. */
    private final class SubContainer extends SimpleContainer {
        SubContainer(int size) { super(size); }
        @Override public boolean stillValid(Player p) { return isAlive() && p.distanceToSqr(SubmarineEntity.this) < 12 * 12; }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return !(stack.getItem() instanceof SubmarineItem); }
    }

    // ---- item packing (shulker-style persistence) -------------------------------------------------------------
    public boolean hasStoredContents() {
        if (fuelTicks > 0) return true;
        if (!portStorage.isEmpty() || !starboardStorage.isEmpty() || !engineFuel.isEmpty()) return true;
        for (int i = 0; i < DATA_TABLE_ITEMS.length; i++) if (!getTableItem(i).isEmpty()) return true;
        return false;
    }

    private ListTag saveTableItemsTag() {
        ListTag list = new ListTag();
        for (int i = 0; i < DATA_TABLE_ITEMS.length; i++) {
            ItemStack st = getTableItem(i);
            if (!st.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putInt("Slot", i);
                st.save(itemTag);
                list.add(itemTag);
            }
        }
        return list;
    }

    private void loadTableItemsTag(ListTag list) {
        for (int i = 0; i < DATA_TABLE_ITEMS.length; i++) setTableItem(i, ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemTag = list.getCompound(i);
            int slot = itemTag.getInt("Slot");
            if (slot >= 0 && slot < DATA_TABLE_ITEMS.length) setTableItem(slot, ItemStack.of(itemTag));
        }
    }

    protected Item packedItem() { return SubmarineRegistry.SUBMARINE_ITEM.get(); }

    public ItemStack createPackedItem() {
        ItemStack stack = new ItemStack(packedItem());
        if (hasStoredContents() || lightMode != 0 || lightsOn()) {
            CompoundTag data = new CompoundTag();
            data.put("PortStorage", portStorage.createTag());
            data.put("StarboardStorage", starboardStorage.createTag());
            data.put("EngineFuel", engineFuel.createTag());
            data.put("TableItems", saveTableItemsTag());
            data.putInt("FuelTicks", fuelTicks);
            data.putInt("LightMode", lightMode);
            data.putBoolean("Lights", lightsOn());
            int storedStacks = countNonEmpty(portStorage) + countNonEmpty(starboardStorage);
            for (int i = 0; i < DATA_TABLE_ITEMS.length; i++) if (!getTableItem(i).isEmpty()) storedStacks++;
            data.putInt("StoredStacks", storedStacks);
            data.putInt("TotalFuelTicks", totalFuelTicks());
            stack.getOrCreateTag().put(TAG_SUBMARINE_DATA, data);
        }
        return stack;
    }

    public void loadFromPackedItem(ItemStack stack) {
        CompoundTag data = stack.getTagElement(TAG_SUBMARINE_DATA);
        if (data == null) return;
        portStorage.fromTag(data.getList("PortStorage", Tag.TAG_COMPOUND));
        starboardStorage.fromTag(data.getList("StarboardStorage", Tag.TAG_COMPOUND));
        engineFuel.fromTag(data.getList("EngineFuel", Tag.TAG_COMPOUND));
        if (data.contains("TableItems")) loadTableItemsTag(data.getList("TableItems", Tag.TAG_COMPOUND));
        fuelTicks = Math.max(0, data.getInt("FuelTicks"));
        entityData.set(DATA_FUEL, totalFuelTicks());
        lightMode = Mth.clamp(data.getInt("LightMode"), 0, LIGHT_MODES - 1);
        entityData.set(DATA_LIGHT_MODE, (byte) lightMode);
        if (data.getBoolean("Lights")) {
            entityData.set(DATA_FLAGS, (byte) (entityData.get(DATA_FLAGS) | FLAG_LIGHTS));
        }
    }

    private static int countNonEmpty(SimpleContainer c) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) n++;
        return n;
    }

    // ---- damage & destruction ---------------------------------------------------------------------------------
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isInvulnerableTo(source)) return false;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) amount *= 0.5F;
        boolean creative = source.getEntity() instanceof Player p && p.getAbilities().instabuild;
        health -= amount;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_HIT, SoundSource.NEUTRAL, 0.5F, 0.7F);
        if (creative || health <= 0) {
            destroy(!creative || hasStoredContents());
        } else if (source.getEntity() instanceof ServerPlayer sp) {
            int cur = Math.max(1, Mth.ceil(health));
            int max = Math.max(1, Mth.ceil((float) maxHealth()));
            sp.displayClientMessage(message("hull_hp", cur, max), true);
        }
        return true;
    }

    @Override
    public void kill() { destroy(false); }

    public void destroy(boolean dropItem) {
        if (level().isClientSide || isRemoved()) return;
        SubFrame f = frame();
        List<Player> inside = new ArrayList<>();
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(1)))
            if (p.getVehicle() == this || feetInside(f, p)) inside.add(p);
        ejectPassengers();
        for (Player p : inside) onEvacuated(p);
        if (dropItem) {
            spawnAtLocation(createPackedItem(), 2.0F);
        }
        discard();
    }

    /** The dry cabin is gone: give occupants time to swim up. */
    protected void onEvacuated(Player p) { p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 30 * 20, 0)); }

    // ---- sync accessors ---------------------------------------------------------------------------------------
    SubmarineHeadlights headlights() { return headlights; }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        // Not on chunk unload: touching blocks there is unsafe, and orphaned light blocks clean themselves up.
        if (reason.shouldDestroy() && level() instanceof net.minecraft.server.level.ServerLevel server) headlights.clear(server);
    }

    public boolean lightsOn() { return (entityData.get(DATA_FLAGS) & FLAG_LIGHTS) != 0; }
    public boolean thrustersDeployed() { return (entityData.get(DATA_FLAGS) & FLAG_THRUSTERS) != 0; }
    public boolean syncedInWater() { return (entityData.get(DATA_FLAGS) & FLAG_IN_WATER) != 0; }
    public float throttle() { return entityData.get(DATA_THROTTLE) / 100F; }
    public int lightMode() { return entityData.get(DATA_LIGHT_MODE); }
    public float health() { return entityData.get(DATA_HEALTH); }
    public boolean hasFuelVisual() { return entityData.get(DATA_FUEL) > 0; }

    /** Furnace gauge, 0 (empty) to 4 hearts: any fuel, then roughly 16, 64 and 192 coal. */
    public int fuelLevel() {
        int ticks = entityData.get(DATA_FUEL);
        return ticks <= 0 ? 0 : ticks < 16 * 1600 ? 1 : ticks < 64 * 1600 ? 2 : ticks < 192 * 1600 ? 3 : 4;
    }
    public float deltaYaw() { return deltaYaw; }
    /** Call after placing so the first sync already carries the right heading (no spin-in on spawn). */
    public void syncYaw() { entityData.set(DATA_YAW, getYRot()); yRotO = getYRot(); }
    /** Server: current speed in blocks per tick (used for lag slack in packet validation). */
    public double serverSpeed() { return Math.abs(physics.forward) + Math.abs(physics.vertical); }

    // ---- persistence ------------------------------------------------------------------------------------------
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("HullYaw", getYRot());
        tag.putFloat("Health", health < 0 ? (float) maxHealth() : health);
        tag.putDouble("Forward", physics.forward);
        tag.putDouble("YawRate", physics.yawRate);
        tag.putDouble("Vertical", physics.vertical);
        tag.putBoolean("OuterOpen", airlock.outerTarget);
        tag.putBoolean("InnerOpen", airlock.innerTarget);
        tag.putFloat("OuterProgress", airlock.outerProgress);
        tag.putFloat("InnerProgress", airlock.innerProgress);
        tag.putFloat("AirlockWater", airlock.water);
        tag.putString("AirlockPending", airlock.pending.name());
        tag.putBoolean("Lights", lightsOn());
        tag.putInt("LightMode", lightMode);
        ListTag seats = new ListTag();
        for (int i = 0; i < DATA_SEATS.length; i++) {
            final int idx = i;
            entityData.get(DATA_SEATS[i]).ifPresent(id -> {
                CompoundTag s = new CompoundTag(); s.putInt("Seat", idx); s.putUUID("Id", id); seats.add(s);
            });
        }
        tag.put("Seats", seats);
        tag.put("PortStorage", portStorage.createTag());
        tag.put("StarboardStorage", starboardStorage.createTag());
        tag.put("EngineFuel", engineFuel.createTag());
        tag.put("TableItems", saveTableItemsTag());
        tag.putInt("FuelTicks", fuelTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setYRot(tag.getFloat("HullYaw"));
        entityData.set(DATA_YAW, getYRot());
        health = tag.contains("Health") ? tag.getFloat("Health") : (float) maxHealth();
        physics.forward = tag.getDouble("Forward");
        physics.yawRate = tag.getDouble("YawRate");
        physics.vertical = tag.getDouble("Vertical");
        airlock.outerTarget = tag.getBoolean("OuterOpen");
        airlock.innerTarget = tag.getBoolean("InnerOpen");
        airlock.outerProgress = tag.getFloat("OuterProgress");
        airlock.innerProgress = tag.getFloat("InnerProgress");
        airlock.water = tag.getFloat("AirlockWater");
        try { airlock.pending = AirlockController.Pending.valueOf(tag.getString("AirlockPending")); }
        catch (IllegalArgumentException ex) { airlock.pending = AirlockController.Pending.NONE; }
        entityData.set(DATA_FLAGS, (byte) (tag.getBoolean("Lights") ? FLAG_LIGHTS : 0));
        lightMode = Mth.clamp(tag.getInt("LightMode"), 0, LIGHT_MODES - 1);
        entityData.set(DATA_LIGHT_MODE, (byte) lightMode);
        ListTag seats = tag.getList("Seats", Tag.TAG_COMPOUND);
        for (int i = 0; i < seats.size(); i++) {
            CompoundTag s = seats.getCompound(i);
            int idx = s.getInt("Seat");
            if (idx >= 0 && idx < DATA_SEATS.length && s.hasUUID("Id")) entityData.set(DATA_SEATS[idx], Optional.of(s.getUUID("Id")));
        }
        portStorage.fromTag(tag.getList("PortStorage", Tag.TAG_COMPOUND));
        starboardStorage.fromTag(tag.getList("StarboardStorage", Tag.TAG_COMPOUND));
        if (tag.contains("EngineFuel")) engineFuel.fromTag(tag.getList("EngineFuel", Tag.TAG_COMPOUND));
        else if (tag.contains("GadgetStation")) engineFuel.fromTag(tag.getList("GadgetStation", Tag.TAG_COMPOUND));
        if (tag.contains("TableItems")) loadTableItemsTag(tag.getList("TableItems", Tag.TAG_COMPOUND));
        fuelTicks = Math.max(0, tag.getInt("FuelTicks"));
        entityData.set(DATA_FUEL, totalFuelTicks());
        reapplyPosition();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        SubmarineTracker.add(this);
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        SubmarineTracker.remove(this);
    }

    @Override
    public ItemStack getPickResult() { return new ItemStack(packedItem()); }
}
