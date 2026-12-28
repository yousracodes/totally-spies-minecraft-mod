package com.totallyspies.mission;

import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.entity.AntigravityMotorcycleEntity;
import com.totallyspies.entity.HoverboardEntity;
import com.totallyspies.item.BinocularsItem;
import com.totallyspies.item.GogoBootFigureSkateItem;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.item.TrackingDeviceItem;
import com.totallyspies.item.XRayGlassesItem;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.submarine.JetEntity;
import com.totallyspies.submarine.SubmarineEntity;
import com.totallyspies.world.ModDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class MissionEvents {
    private static final String TRAINING_TAG = "woohp_training_sim";
    private static final long GADGET_USE_COOLDOWN_TICKS = 10L;
    private static final long RECON_SCAN_COOLDOWN_TICKS = 60L;

    private static final Map<UUID, Long> LAST_GADGET_TICK = new HashMap<>();
    private static final Map<UUID, Long> LAST_RECON_TICK = new HashMap<>();
    private static final Map<UUID, TravelSample> LAST_TRAVEL_SAMPLE = new HashMap<>();

    private record TravelSample(ResourceLocation dimension, Vec3 pos, double remainder) {
    }

    private MissionEvents() {
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }

        ServerPlayer player = resolveKiller(event.getSource(), victim);
        if (player == null) {
            return;
        }

        ResourceLocation killedEntityId = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
        if (killedEntityId == null) {
            return;
        }

        String entityIdStr = killedEntityId.toString();
        boolean isHostile = victim instanceof Enemy;
        boolean hasTrainingTag = victim.getTags().contains(TRAINING_TAG);
        boolean isHostileInWoohp = victim.level().dimension().equals(ModDimensions.WOOHP_LEVEL) && isHostile;
        boolean isTrainingBot = hasTrainingTag || isHostileInWoohp;

        AgentDataHelper.get(player).ifPresent(agentData -> {
            if (hasTrainingTag) {
                agentData.addXp(15);
                agentData.addSpyCredits(10);
                player.displayClientMessage(Component.literal("Holo-Bot neutralized! (+15 XP, +10 Credits)").withStyle(ChatFormatting.AQUA), true);
                AgentDataSync.sync(player, agentData);
            }
            MissionService.recordKill(player, agentData, entityIdStr, isHostile, isTrainingBot);
        });
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            handleGadgetInteract(player, event.getItemStack(), false);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            handleGadgetInteract(player, event.getItemStack(), true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            handleGadgetInteract(player, event.getItemStack(), true);
        }
    }

    private static void handleGadgetInteract(ServerPlayer player, ItemStack stack, boolean targeted) {
        if (stack.isEmpty()) {
            return;
        }
        ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemKey == null || !TotallySpies.MOD_ID.equals(itemKey.getNamespace())) {
            return;
        }

        long now = player.level().getGameTime();
        Long last = LAST_GADGET_TICK.get(player.getUUID());
        if (last != null && (now - last) < GADGET_USE_COOLDOWN_TICKS) {
            return;
        }
        LAST_GADGET_TICK.put(player.getUUID(), now);

        String itemId = itemKey.toString();
        AgentDataHelper.get(player).ifPresent(data -> {
            MissionService.recordGadgetUse(player, data, itemId);
            if (targeted && stack.getItem() instanceof TrackingDeviceItem) {
                MissionService.recordSurveillance(player, data, "tracker");
            }
        });
    }

    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItem().getItem();
        if (stack.isEmpty()) {
            return;
        }
        ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemKey == null) {
            return;
        }
        String itemId = itemKey.toString();
        int count = stack.getCount();
        AgentDataHelper.get(player).ifPresent(data ->
                MissionService.recordItemCollected(player, data, itemId, count)
        );
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if ((player.tickCount % 10) != 0) {
            return;
        }

        AgentDataHelper.get(player).ifPresent(data -> {
            MissionService.flushPendingProgressSync(player, data);
            if (!data.hasActiveMission() || data.getMissionState().isComplete()) {
                LAST_TRAVEL_SAMPLE.remove(player.getUUID());
                return;
            }
            Mission mission = MissionRegistry.get(data.getActiveMissionId()).orElse(null);
            if (mission == null) {
                return;
            }

            ObjectiveType type = mission.objective().type();
            if (type == ObjectiveType.TRAVEL_VEHICLE) {
                tickVehicleTravel(player, data, mission.objective().targetId());
            } else {
                LAST_TRAVEL_SAMPLE.remove(player.getUUID());
            }

            if (type == ObjectiveType.SURVEILLANCE) {
                tickSurveillance(player, data);
            }
        });
    }

    private static void tickVehicleTravel(ServerPlayer player, com.totallyspies.capability.AgentData data, String requiredVehicle) {
        String activeVehicle = detectActiveVehicle(player);
        if (!requiredVehicle.equals(activeVehicle)) {
            LAST_TRAVEL_SAMPLE.remove(player.getUUID());
            return;
        }

        ResourceLocation dim = player.level().dimension().location();
        Vec3 currentPos = player.position();
        TravelSample prev = LAST_TRAVEL_SAMPLE.get(player.getUUID());
        if (prev == null || !prev.dimension.equals(dim)) {
            LAST_TRAVEL_SAMPLE.put(player.getUUID(), new TravelSample(dim, currentPos, 0.0D));
            return;
        }

        double dist = currentPos.distanceTo(prev.pos);
        // Ignore teleports / massive jumps
        if (dist > 50.0D) {
            LAST_TRAVEL_SAMPLE.put(player.getUUID(), new TravelSample(dim, currentPos, 0.0D));
            return;
        }

        double total = prev.remainder + dist;
        int wholeBlocks = (int) Math.floor(total);
        double remainder = total - wholeBlocks;
        LAST_TRAVEL_SAMPLE.put(player.getUUID(), new TravelSample(dim, currentPos, remainder));

        if (wholeBlocks > 0) {
            MissionService.recordVehicleTravel(player, data, activeVehicle, wholeBlocks);
        }
    }

    private static String detectActiveVehicle(ServerPlayer player) {
        Entity vehicle = player.getVehicle();
        if (vehicle instanceof HoverboardEntity) {
            return "hoverboard";
        }
        if (vehicle instanceof AntigravityMotorcycleEntity) {
            return "motorcycle";
        }
        if (vehicle instanceof JetEntity) {   // a kind of SubmarineEntity, but it must not count for submarine missions
            return "jet";
        }
        if (vehicle instanceof SubmarineEntity) {
            return "submarine";
        }
        if (!player.onGround() && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof JetpackItem) {
            return "jetpack";
        }
        if (player.onGround() && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof GogoBootFigureSkateItem) {
            return "skates";
        }
        return "";
    }

    private static void tickSurveillance(ServerPlayer player, com.totallyspies.capability.AgentData data) {
        boolean usingBinoculars = player.isUsingItem() && player.getUseItem().getItem() instanceof BinocularsItem;
        boolean usingXRay = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof XRayGlassesItem
                || player.getMainHandItem().getItem() instanceof XRayGlassesItem
                || player.getOffhandItem().getItem() instanceof XRayGlassesItem;
        if (!usingBinoculars && !usingXRay) {
            return;
        }

        long now = player.level().getGameTime();
        Long last = LAST_RECON_TICK.get(player.getUUID());
        if (last != null && (now - last) < RECON_SCAN_COOLDOWN_TICKS) {
            return;
        }

        // Check if player is looking toward any living mob within 36 blocks
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        AABB searchBox = player.getBoundingBox().inflate(36.0D);
        List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            Vec3 toTarget = target.getEyePosition().subtract(eye).normalize();
            if (look.dot(toTarget) >= 0.90D) {
                LAST_RECON_TICK.put(player.getUUID(), now);
                MissionService.recordSurveillance(player, data, usingBinoculars ? "binoculars" : "xray");
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST_GADGET_TICK.remove(id);
        LAST_RECON_TICK.remove(id);
        LAST_TRAVEL_SAMPLE.remove(id);
        MissionService.clearProgressSync(id);
    }

    private static ServerPlayer resolveKiller(DamageSource source, LivingEntity victim) {
        if (source != null) {
            Entity attacker = source.getEntity();
            if (attacker instanceof ServerPlayer sp) {
                return sp;
            }
            if (attacker instanceof OwnableEntity ownable && ownable.getOwner() instanceof ServerPlayer sp) {
                return sp;
            }
            Entity direct = source.getDirectEntity();
            if (direct instanceof ServerPlayer sp) {
                return sp;
            }
            if (direct instanceof Projectile projectile && projectile.getOwner() instanceof ServerPlayer sp) {
                return sp;
            }
            if (direct instanceof OwnableEntity ownable && ownable.getOwner() instanceof ServerPlayer sp) {
                return sp;
            }
        }
        LivingEntity credit = victim.getKillCredit();
        if (credit instanceof ServerPlayer sp) {
            return sp;
        }
        LivingEntity lastHurtBy = victim.getLastHurtByMob();
        if (lastHurtBy instanceof ServerPlayer sp) {
            return sp;
        }
        return null;
    }
}
