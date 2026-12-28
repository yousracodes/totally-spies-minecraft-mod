package com.totallyspies.submarine;

import com.totallyspies.submarine.math.SubFrame;
import com.totallyspies.submarine.math.SubPhysics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;

/**
 * The Heartwing Spy Jet: a flying hull that works like the submarine (walk around inside, storage, table spots, packing
 * up with everything in it). Only the geometry, the flight rules and the paint differ.
 *
 * With a fuelled pilot it flies; without a pilot it hovers while someone is aboard and otherwise settles on the ground.
 * Out of fuel it glides down gently.
 */
public class JetEntity extends SubmarineEntity {
    private static final EntityDataAccessor<Byte> DATA_SKIN = SynchedEntityData.defineId(JetEntity.class, EntityDataSerializers.BYTE);
    public static final int SKINS = 6;   // pink, lilac, sky, cherry, green, yellow
    private static final String TAG_SKIN = "Skin";
    private static final double GROUND_PROBE = 0.06, GEAR_PROBE = 0.6;

    private final SubPhysics.Tuning flight = new SubPhysics.Tuning();
    private boolean airborne, occupied, grounded;
    /** Client: roll into turns, in degrees. Only shown to viewers outside the cabin. */
    public float bank, bankO;
    public boolean engineSoundPlaying;

    public JetEntity(EntityType<? extends JetEntity> type, Level level) {
        super(type, level);
        flight.accel = 0.025;
        flight.brake = 0.05;
        flight.coastDrag = 0.97;
        flight.yawAccel = 0.4;
        flight.verticalAccel = 0.03;
        flight.gravity = 0.02;
        flight.terminal = 0.25;
        flight.landFriction = 0.99;
        flight.maxForward = SubmarineConfig.jetSpeed();
    }

    @Override public HullShape shape() { return HullShape.JET; }
    @Override public String hullKey() { return "heartwing_jet"; }
    @Override protected SubPhysics.Tuning tuning() { return flight; }
    @Override protected double maxHealth() { return SubmarineConfig.jetHealth(); }
    @Override protected Item packedItem() { return SubmarineRegistry.JET_ITEM.get(); }
    @Override public boolean canBoost() { return true; }
    /** A plain side door: no airlock to flood. */
    @Override public boolean hatchSubmerged() { return false; }

    // ---- flight -----------------------------------------------------------------------------------------------
    private boolean boosting() { return (pilotInput & SubPhysics.BOOST) != 0 && (pilotInput & SubPhysics.FORWARD) != 0; }

    @Override
    protected void sampleEnvironment() {
        LivingEntity pilot = pilot();
        if (pilot != null) occupied = true;
        else if (tickCount % 10 == 0) occupied = anyoneAboard();
        boolean held = testInput != 0 || (pilot != null ? hasFuel() : occupied) || waterAt(frame(), 0, 0.3, 0);
        env.inWater = held;                                           // "inWater" is the physics model's word for "supported"
        env.canRise = getY() < level().getMaxBuildHeight() - 10;      // terrain checks need the hull inside the world
        double cruise = SubmarineConfig.jetSpeed();
        flight.maxForward = Mth.clamp(boosting() ? cruise * SubmarineConfig.jetBoost() : cruise, flight.maxForward - 0.02, flight.maxForward + 0.02);
        flight.maxReverse = cruise * 0.3;
        flight.maxVertical = SubmarineConfig.jetVerticalSpeed();
        flight.maxYawRate = SubmarineConfig.jetTurnRate();
        if (tickCount % 5 == 0) airborne = !waterAt(frame(), 0, 0.3, 0) && !blocked(below(GEAR_PROBE));
    }

    private SubFrame below(double d) { return new SubFrame(getX(), getY() - d, getZ(), getYRot()); }

    /** Players walking around inside trail the hull a little on the server while it moves, hence the margin. */
    private boolean anyoneAboard() {
        if (isVehicle()) return true;
        SubFrame f = frame();
        double speed = serverSpeed();
        AABB near = getBoundingBox().inflate(speed * 8);
        for (Player p : level().players()) {
            if (p.isSpectator() || !near.contains(p.position())) continue;
            if (speed > 0.05 || feetInside(f, p)) return true;
        }
        return false;
    }

    /** Parked for free while hovering with people aboard or standing on something; checks once a second that this still holds. */
    @Override
    protected boolean canIdle() {
        if (tickCount % 20 == 0) {
            occupied = anyoneAboard();
            grounded = blocked(below(GROUND_PROBE)) || waterAt(frame(), 0, 0.3, 0);
        } else if (env.onGround) {
            grounded = true;
        }
        return occupied || grounded;
    }

    @Override protected boolean thrustersActive(@Nullable LivingEntity pilot) { return airborne; }

    public boolean isAirborne() { return thrustersDeployed(); }

    @Override
    protected boolean burnFuel() {
        if (!super.burnFuel()) return false;
        if (boosting()) super.burnFuel();
        return true;
    }

    @Override
    protected void onEvacuated(Player p) { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30 * 20, 0)); }

    @Override
    protected void clientEffects() {
        bankO = bank;
        float lean = isAirborne() ? Mth.clamp(deltaYaw() * 5.0F, -16.0F, 16.0F) : 0.0F;
        bank += (lean - bank) * 0.15F;
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.totallyspies.submarine.client.JetClientFx.tick(this));
    }

    // ---- paint ------------------------------------------------------------------------------------------------
    public int skin() { return Mth.clamp(entityData.get(DATA_SKIN), 0, SKINS - 1); }

    public void setSkin(int skin) { entityData.set(DATA_SKIN, (byte) Mth.clamp(skin, 0, SKINS - 1)); }

    private static int skinFor(ItemStack stack) {
        if (!(stack.getItem() instanceof DyeItem dye)) return -1;
        DyeColor c = dye.getDyeColor();
        return switch (c) {
            case PINK, MAGENTA -> 0;
            case PURPLE -> 1;
            case LIGHT_BLUE, CYAN, BLUE -> 2;
            case RED -> 3;
            case GREEN, LIME -> 4;
            case YELLOW -> 5;
            default -> -1;
        };
    }

    @Override public boolean canUseOnHull(ItemStack held) { return skinFor(held) >= 0; }

    @Override
    public void interactHull(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        int skin = skinFor(held);
        if (skin < 0 || skin == skin() || actionTooSoon(player)) return;
        setSkin(skin);
        if (!player.getAbilities().instabuild) held.shrink(1);
        level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DYE_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_SKIN, (byte) 0);
    }

    // ---- persistence ------------------------------------------------------------------------------------------
    @Override
    public ItemStack createPackedItem() {
        ItemStack stack = super.createPackedItem();
        if (skin() != 0) stack.getOrCreateTagElement(TAG_SUBMARINE_DATA).putInt(TAG_SKIN, skin());
        return stack;
    }

    @Override
    public void loadFromPackedItem(ItemStack stack) {
        super.loadFromPackedItem(stack);
        setSkin(skinOf(stack));
    }

    public static int skinOf(ItemStack stack) {
        CompoundTag data = stack.getTagElement(TAG_SUBMARINE_DATA);
        return data == null ? 0 : Mth.clamp(data.getInt(TAG_SKIN), 0, SKINS - 1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_SKIN, skin());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSkin(tag.getInt(TAG_SKIN));
    }
}
