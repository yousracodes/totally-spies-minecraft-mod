package com.totallyspies.submarine;

import com.totallyspies.submarine.math.Box;
import com.totallyspies.submarine.math.ObbTerrain;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side rules: logout/rejoin inside a hull, no building or mining through the hull, no mob spawns inside. */
public final class SubmarineServerEvents {
    private record Pending(SubmarineOccupancyData.Entry entry, long expiresAt) {}
    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    // ---- logout / login ---------------------------------------------------------------------------------------
    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PENDING.remove(player.getUUID());
        SubmarineEntity sub = null;
        if (player.getVehicle() instanceof SubmarineEntity s) {
            sub = s;
            // Stand up first. Vanilla would otherwise save the whole vehicle into this player's file and remove it
            // from the world ("RootVehicle"), taking every other occupant's floor with it.
            player.stopRiding();
        } else {
            for (SubmarineEntity s : SubmarineTracker.near(player.level(), player.getBoundingBox(), 0.5))
                if (SubmarineEntity.feetInside(s.frame(), player)) { sub = s; break; }
        }
        if (sub == null) return;
        SubFrame f = sub.frame();
        SubmarineOccupancyData.get(player.server).put(player.getUUID(), new SubmarineOccupancyData.Entry(sub.getUUID(),
                player.level().dimension().location().toString(),
                f.localX(player.getX(), player.getZ()), f.localY(player.getY()), f.localZ(player.getX(), player.getZ()),
                Mth.wrapDegrees(player.getYRot() - f.yaw)));
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        SubmarineOccupancyData.Entry e = SubmarineOccupancyData.get(player.server).take(player.getUUID());
        if (e == null) return;
        // Air for the moment between joining and the hull's chunk finishing loading.
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, true, false, false));
        Entity found = player.serverLevel().getEntity(e.sub());
        if (found instanceof SubmarineEntity sub) place(player, sub, e);
        else PENDING.put(player.getUUID(), new Pending(e, player.serverLevel().getGameTime() + 400));
    }

    /** Called by each hull every second: places players who logged in before the hull's chunk was loaded. */
    static void placePendingOccupants(SubmarineEntity sub) {
        if (PENDING.isEmpty() || !(sub.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        PENDING.entrySet().removeIf(en -> en.getValue().expiresAt() < now);
        for (Map.Entry<UUID, Pending> en : PENDING.entrySet()) {
            if (!en.getValue().entry().sub().equals(sub.getUUID())) continue;
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(en.getKey());
            if (p != null && p.level() == level) { place(p, sub, en.getValue().entry()); PENDING.remove(en.getKey()); }
        }
    }

    private static void place(ServerPlayer player, SubmarineEntity sub, SubmarineOccupancyData.Entry e) {
        SubFrame f = sub.frame();
        float yaw = f.yaw + e.localYaw();
        player.teleportTo((ServerLevel) sub.level(), f.worldX(e.lx(), e.lz()), f.worldY(e.ly()), f.worldZ(e.lx(), e.lz()), yaw, player.getXRot());
        SubmarineNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SubmarineNetwork.PlaceLocalPacket(sub.getId(), (float) e.lx(), (float) e.ly(), (float) e.lz(), e.localYaw()));
    }

    // ---- no interacting with blocks through the hull ----------------------------------------------------------
    private static boolean hullInTheWay(Player player, Vec3 target) {
        Vec3 eye = player.getEyePosition();
        Vec3 d = target.subtract(eye);
        double dist = d.length();
        if (dist < 1.0E-4) return false;
        SubmarineCollision.Hit h = SubmarineCollision.raycast(player.level(), player, eye, d.scale(1 / dist), dist);
        return h != null && h.distance() < dist - 0.05;
    }

    private static Vec3 closestPoint(Player player, BlockPos pos) {
        Vec3 eye = player.getEyePosition();
        return new Vec3(Mth.clamp(eye.x, pos.getX(), pos.getX() + 1), Mth.clamp(eye.y, pos.getY(), pos.getY() + 1), Mth.clamp(eye.z, pos.getZ(), pos.getZ() + 1));
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (hullInTheWay(event.getEntity(), event.getHitVec().getLocation())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (hullInTheWay(event.getEntity(), closestPoint(event.getEntity(), event.getPos()))) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (hullInTheWay(event.getPlayer(), closestPoint(event.getPlayer(), event.getPos()))) event.setCanceled(true);
    }

    /** Blocks placed inside a hull's volume would be left behind as world blocks the hull then collides with. */
    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && insideAnyHull(level, event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getLevel() instanceof Level level && insideAnyHull(level, BlockPos.containing(event.getX(), event.getY(), event.getZ())))
            event.setSpawnCancelled(true);
    }

    /** Safeguard: if a fast projectile hits an occupant inside a submarine before the hull ticks, deflect it to the hull. */
    @SubscribeEvent
    public void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Entity victim = hit.getEntity();
        SubmarineEntity sub = containingSubmarine(victim);
        if (sub == null) return;
        Projectile proj = event.getProjectile();
        Entity owner = proj.getOwner();
        // If the shooter is also inside the same submarine, allow friendly/internal shots
        if (owner != null && containingSubmarine(owner) == sub) return;
        event.setCanceled(true);
        sub.level().playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 0.7F, 1.1F);
        sub.hurt(proj.damageSources().generic(), 1.0F);
        proj.discard();
    }

    /** Safeguard: redirect attacks from outside a submarine onto the hull instead of damaging occupants through the walls. */
    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        SubmarineEntity sub = containingSubmarine(victim);
        if (sub == null) return;
        Entity direct = event.getSource().getDirectEntity();
        Entity attacker = event.getSource().getEntity();
        if (attacker == null && direct == null) return;
        if (attacker != null && containingSubmarine(attacker) == sub) return;
        if (direct instanceof Projectile proj) {
            event.setCanceled(true);
            sub.level().playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 0.7F, 1.1F);
            sub.hurt(event.getSource(), Math.min(event.getAmount(), 2.0F));
            proj.discard();
        } else if (attacker != null) {
            Vec3 from = attacker.getEyePosition();
            Vec3 to = victim.getEyePosition();
            Vec3 d = to.subtract(from);
            double dist = d.length();
            if (dist > 1.0E-4) {
                SubmarineCollision.Hit h = SubmarineCollision.raycast(victim.level(), attacker, from, d.scale(1.0 / dist), dist);
                if (h != null && h.sub() == sub && h.distance() < dist - 0.05) {
                    event.setCanceled(true);
                    sub.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 0.7F, 1.0F);
                    sub.hurt(event.getSource(), Math.min(event.getAmount(), 2.0F));
                }
            }
        }
    }

    private static SubmarineEntity containingSubmarine(Entity e) {
        if (e.getVehicle() instanceof SubmarineEntity sub) return sub;
        for (SubmarineEntity sub : SubmarineTracker.near(e.level(), e.getBoundingBox(), 0.5)) {
            if (SubmarineEntity.feetInside(sub.frame(), e)) return sub;
        }
        return null;
    }

    private static boolean insideAnyHull(Level level, BlockPos pos) {
        AABB cell = new AABB(pos);
        Box b = new Box(pos.getX() + 0.05, pos.getY() + 0.05, pos.getZ() + 0.05, pos.getX() + 0.95, pos.getY() + 0.95, pos.getZ() + 0.95);
        for (SubmarineEntity s : SubmarineTracker.near(level, cell, 0)) {
            SubFrame f = s.frame();
            if (ObbTerrain.anyHit(SubmarineEntity.terrainBoxes(), f, List.of(b), 0)) return true;
        }
        return false;
    }
}
