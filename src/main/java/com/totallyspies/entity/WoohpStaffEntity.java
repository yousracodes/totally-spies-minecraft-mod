package com.totallyspies.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Ambient non-hostile WOOHP Headquarters Staff NPC (Security Agent, Lab Scientist, or Intel Analyst).
 * Extends PathfinderMob (instead of Villager) to avoid heavy Brain/POI AI overhead and keep HQ TPS locked at 20.
 */
public class WoohpStaffEntity extends PathfinderMob {
    public static final int ROLE_AGENT = 0;
    public static final int ROLE_SCIENTIST = 1;
    public static final int ROLE_ANALYST = 2;

    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(WoohpStaffEntity.class, EntityDataSerializers.INT);

    private static final String[][] ROLE_DIALOGUE = {
            // ROLE_AGENT
            {
                    "WOOHP Agent: \"Perimeter secure! All pneumatic tubes running at peak pressure.\"",
                    "WOOHP Agent: \"Welcome back to HQ. Jerry is reviewing briefings on Floor 2.\"",
                    "WOOHP Agent: \"Try the floor suction chute in the lobby—fastest way up to Jerry!\"",
                    "WOOHP Agent: \"Laser grids in the Holodeck are live. Watch your step!\""
            },
            // ROLE_SCIENTIST
            {
                    "Lab Scientist: \"We just tuned the Laser Lipstick optics—hand it to G.L.A.D.I.S. if it needs a recharge!\"",
                    "Lab Scientist: \"Careful with the Freeze Spray prototypes on the west counter.\"",
                    "Lab Scientist: \"Our new Suction Boots climbing wall is ready in the SE Vehicle Bay!\"",
                    "Lab Scientist: \"The 3D display cases can showcase any gadget or villain trophy you place inside.\""
            },
            // ROLE_ANALYST
            {
                    "Intel Analyst: \"Click the 3D Holo-Globe to cycle live villain hotspots around the world.\"",
                    "Intel Analyst: \"Satellite telemetry is green. Beverly Hills looks quiet... for now.\"",
                    "Intel Analyst: \"Jerry's Earl Grey is freshly brewed at the tea station if you need a boost.\"",
                    "Intel Analyst: \"All WOOHP global relays synced—ready to deploy on your signal, Agent!\""
            }
    };

    private BlockPos homePos = BlockPos.ZERO;
    private int patrolRadius = 3;

    public WoohpStaffEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ROLE, ROLE_AGENT);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PatrolHomeGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    public int getStaffRole() {
        return this.entityData.get(DATA_ROLE);
    }

    public void setStaffRole(int role) {
        int clamped = Math.floorMod(role, 3);
        this.entityData.set(DATA_ROLE, clamped);
    }

    public void configureStation(int role, BlockPos home, int radius, String title) {
        setStaffRole(role);
        this.homePos = home.immutable();
        this.patrolRadius = Math.max(0, Math.min(radius, 8));
        if (title != null && !title.isEmpty()) {
            setCustomName(Component.literal(title));
            setCustomNameVisible(true);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("StaffRole", getStaffRole());
        tag.putInt("PatrolRadius", patrolRadius);
        tag.putInt("HomeX", homePos.getX());
        tag.putInt("HomeY", homePos.getY());
        tag.putInt("HomeZ", homePos.getZ());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStaffRole(tag.getInt("StaffRole"));
        patrolRadius = tag.contains("PatrolRadius") ? tag.getInt("PatrolRadius") : 3;
        if (tag.contains("HomeX")) {
            homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int role = getStaffRole();
        String[] lines = ROLE_DIALOGUE[role];
        String line = lines[random.nextInt(lines.length)];
        ChatFormatting color = switch (role) {
            case ROLE_SCIENTIST -> ChatFormatting.GREEN;
            case ROLE_ANALYST -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.AQUA;
        };
        level().playSound(null, blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.5F, 1.15F);
        player.displayClientMessage(Component.literal(line).withStyle(color), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /**
     * Ultra-lightweight tethered patrol goal: picks a new nearby point every 6-12 seconds, zero POI scans.
     */
    private static final class PatrolHomeGoal extends Goal {
        private final WoohpStaffEntity mob;
        private int nextMoveTick;
        private double targetX;
        private double targetY;
        private double targetZ;

        private PatrolHomeGoal(WoohpStaffEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.patrolRadius <= 0 || mob.homePos.equals(BlockPos.ZERO)) {
                return false;
            }
            if (mob.tickCount < nextMoveTick) {
                return false;
            }
            nextMoveTick = mob.tickCount + 120 + mob.getRandom().nextInt(120);
            int r = mob.patrolRadius;
            int dx = mob.getRandom().nextInt(r * 2 + 1) - r;
            int dz = mob.getRandom().nextInt(r * 2 + 1) - r;
            BlockPos dest = mob.homePos.offset(dx, 0, dz);
            if (!mob.level().getBlockState(dest).isAir() || !mob.level().getBlockState(dest.above()).isAir()) {
                return false;
            }
            if (mob.level().getBlockState(dest.below()).isAir()) {
                return false;
            }
            targetX = dest.getX() + 0.5D;
            targetY = dest.getY();
            targetZ = dest.getZ() + 0.5D;
            return Vec3.atBottomCenterOf(dest).distanceToSqr(mob.position()) > 1.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(targetX, targetY, targetZ, 0.85D);
        }
    }
}
