package com.totallyspies.submarine.client;

import com.totallyspies.submarine.SubmarineCollision;
import com.totallyspies.submarine.SubmarineConfig;
import com.totallyspies.submarine.SubmarineEntity;
import com.totallyspies.submarine.SubmarineModule;
import com.totallyspies.submarine.SubmarineNetwork;
import com.totallyspies.submarine.SubmarineTracker;
import com.totallyspies.submarine.math.Box;
import com.totallyspies.submarine.math.LocalCollider;
import com.totallyspies.submarine.math.SubFrame;
import com.totallyspies.submarine.math.SubPhysics;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of "walk inside a moving hull":
 *  - END of every client tick: carry the local player by the hull's motion since the frame it was last carried
 *    with, then push it out of any geometry a turn swept into it. Collision during the player's own move uses that
 *    same frame (SubmarineEntity#clientCollisionFrame), so position and collision are always consistent no matter
 *    whether the player or the hull ticks first.
 *  - pilot key state -> server, only on change.
 *  - local-space raycast for clicks on parts; clicks on bare hull do nothing (no mounting).
 *  - dry cabin view: fog, fog colour and FOV are restored while the camera is in a sealed volume.
 */
@Mod.EventBusSubscriber(modid = SubmarineModule.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SubmarineClientEvents {
    private static int lastBits;
    private static int attackCooldown;
    private static SubmarineNetwork.PlaceLocalPacket pendingPlacement;
    private static int pendingAge;

    private SubmarineClientEvents() {}

    public static void schedulePlacement(SubmarineNetwork.PlaceLocalPacket p) { pendingPlacement = p; pendingAge = 0; }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        if (attackCooldown > 0) attackCooldown--;
        for (SubmarineEntity sub : SubmarineTracker.all(mc.level)) {
            SubFrame next = sub.frame();
            SubFrame prev = sub.clientCollisionFrame != null ? sub.clientCollisionFrame : next;
            if (!p.isPassenger() && !p.isSpectator() && p.getBoundingBox().intersects(sub.getBoundingBox().inflate(1.0))) {
                boolean jump = Math.abs(next.x - prev.x) + Math.abs(next.y - prev.y) + Math.abs(next.z - prev.z) > 4.0;
                if (!jump && sub.feetInside(prev, p)) {
                    double[] c = prev.carry(next, p.getX(), p.getY(), p.getZ());
                    // only the current position moves: xo stays, so the carry is interpolated over the frame exactly
                    // like the hull's own render position is
                    p.setPos(c[0], c[1], c[2]);
                    float dyaw = Mth.wrapDegrees(next.yaw - prev.yaw);
                    p.setYRot(p.getYRot() + dyaw);
                }
                AABB bb = p.getBoundingBox();
                Box m = Box.feet(next.localX(p.getX(), p.getZ()), next.localY(bb.minY), next.localZ(p.getX(), p.getZ()),
                        bb.getXsize() / 2, bb.getYsize());
                double[] push = LocalCollider.depenetrate(m, sub.solidBoxes(), p.maxUpStep());
                if (push[0] != 0 || push[1] != 0 || push[2] != 0) {
                    double[] w = next.dirToWorld(push[0], push[2]);
                    p.setPos(p.getX() + w[0], p.getY() + push[1], p.getZ() + w[1]);
                }
            }
            sub.clientCollisionFrame = next;
        }
        applyPendingPlacement(mc, p);
        sendPilotInput(mc, p);
    }

    private static void applyPendingPlacement(Minecraft mc, LocalPlayer p) {
        if (pendingPlacement == null) return;
        if (++pendingAge > 60) { pendingPlacement = null; return; }
        if (p.isPassenger()) return;
        Entity e = mc.level.getEntity(pendingPlacement.entityId());
        if (!(e instanceof SubmarineEntity sub)) return;
        SubFrame f = sub.frame();
        double x = f.worldX(pendingPlacement.lx(), pendingPlacement.lz()), y = f.worldY(pendingPlacement.ly()), z = f.worldZ(pendingPlacement.lx(), pendingPlacement.lz());
        p.setPos(x, y, z);
        p.xo = p.xOld = x; p.yo = p.yOld = y; p.zo = p.zOld = z;
        if (!Float.isNaN(pendingPlacement.localYaw())) { p.setYRot(f.yaw + pendingPlacement.localYaw()); p.yRotO = p.getYRot(); }
        sub.clientCollisionFrame = f;
        pendingPlacement = null;
    }

    private static void sendPilotInput(Minecraft mc, LocalPlayer p) {
        if (p.getVehicle() instanceof SubmarineEntity sub && sub.seatOf(p) == 0) {
            int bits = 0;
            if (mc.options.keyUp.isDown()) bits |= SubPhysics.FORWARD;
            if (mc.options.keyDown.isDown()) bits |= SubPhysics.BACK;
            if (mc.options.keyLeft.isDown()) bits |= SubPhysics.LEFT;
            if (mc.options.keyRight.isDown()) bits |= SubPhysics.RIGHT;
            if (mc.options.keyJump.isDown()) bits |= SubPhysics.UP;
            if (SubmarineKeys.DESCEND.isDown()) bits |= SubPhysics.DOWN;
            if (sub.canBoost() && mc.options.keySprint.isDown()) bits |= SubPhysics.BOOST;
            boolean toggle = false;
            while (SubmarineKeys.HEADLIGHTS.consumeClick()) toggle = true;
            if (bits != lastBits || toggle) {
                SubmarineNetwork.CHANNEL.sendToServer(new SubmarineNetwork.PilotInputPacket(sub.getId(),
                        (byte) (bits | (toggle ? SubPhysics.LIGHTS_TOGGLE : 0))));
                lastBits = bits;
            }
        } else {
            lastBits = 0;
            while (SubmarineKeys.HEADLIGHTS.consumeClick()) { /* drain */ }
        }
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() && !event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || p.isSpectator()) return;
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1.0F);
        SubmarineCollision.Hit h = SubmarineCollision.raycast(mc.level, p, eye, look, p.getBlockReach());
        if (h == null) return;
        double vanilla = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS
                ? Double.MAX_VALUE : mc.hitResult.getLocation().distanceTo(eye);
        if (h.distance() >= vanilla) return;      // a block or entity in front of the hull: vanilla handles it
        event.setCanceled(true);
        event.setSwingHand(false);
        byte part = (byte) (h.part() == null ? -1 : h.part().id());
        if (event.isUseItem()) {
            // right-clicking bare hull does nothing, except repainting a jet with dye
            if (h.part() != null || h.sub().canUseOnHull(p.getMainHandItem())) {
                SubmarineNetwork.CHANNEL.sendToServer(new SubmarineNetwork.PartActionPacket(h.sub().getId(), part, false));
                event.setSwingHand(true);
            }
        } else if (attackCooldown == 0 && p.getVehicle() != h.sub() && !h.sub().feetInside(h.sub().collisionFrameFor(p), p)) {
            SubmarineNetwork.CHANNEL.sendToServer(new SubmarineNetwork.PartActionPacket(h.sub().getId(), part, true));
            event.setSwingHand(true);
            attackCooldown = 8;
        }
    }

    /** No block outline through the hull walls. */
    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 hit = event.getTarget().getLocation();
        double d = hit.distanceTo(eye);
        if (d < 1e-3) return;
        SubmarineCollision.Hit h = SubmarineCollision.raycast(mc.level, mc.player, eye, hit.subtract(eye).scale(1 / d), d);
        if (h != null && h.distance() < d - 0.05) event.setCanceled(true);
    }

    // ---- dry cabin view ---------------------------------------------------------------------------------------
    private static boolean cameraSealed(Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return false;
        if (!camera.isDetached() && mc.player.getVehicle() instanceof SubmarineEntity) return true;
        Vec3 c = camera.getPosition();
        for (SubmarineEntity sub : SubmarineTracker.near(mc.level, new AABB(c, c), 0.5))
            if (sub.pointSealed(c.x, c.y, c.z, sub.collisionFrameFor(mc.player))
                    || sub.pointSealed(c.x, c.y, c.z, sub.frame())) return true;
        return false;
    }

    /** 0..1: how much the camera looks along the lit headlights of the submarine the player is aboard. */
    private static float headlightView(Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return 0.0F;
        for (SubmarineEntity sub : SubmarineTracker.near(mc.level, mc.player.getBoundingBox(), 0.5)) {
            if (!sub.lightsOn()) continue;
            if (mc.player.getVehicle() != sub && !sub.feetInside(sub.collisionFrameFor(mc.player), mc.player)) continue;
            double[] bow = sub.frame().dirToWorld(0, 1);
            float along = (float) (camera.getLookVector().x() * bow[0] + camera.getLookVector().z() * bow[1]);
            float t = Mth.clamp((along - 0.3F) / 0.5F, 0.0F, 1.0F);     // full within ~37 degrees, none past ~73
            return t * t * (3.0F - 2.0F * t);
        }
        return 0.0F;
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.WATER) return;
        boolean sealed = cameraSealed(event.getCamera());
        float beam = headlightView(event.getCamera());
        if (!sealed && beam <= 0.0F) return;
        // Clear air inside; a moderate fog keeps the ocean outside the windows murky rather than crystal clear.
        // Looking along the headlights cuts through it.
        float murkyNear = sealed ? 0.0F : event.getNearPlaneDistance();
        float murkyFar = sealed ? SubmarineConfig.INTERIOR_FOG.get() : event.getFarPlaneDistance();
        event.setNearPlaneDistance(Mth.lerp(beam, murkyNear, Math.max(murkyNear, 16.0F)));
        event.setFarPlaneDistance(Mth.lerp(beam, murkyFar, Math.max(murkyFar, SubmarineConfig.HEADLIGHT_FOG.get())));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera().getFluidInCamera() != FogType.WATER || !cameraSealed(event.getCamera())) return;
        event.setRed(0.05F); event.setGreen(0.17F); event.setBlue(0.32F);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (event.getCamera().getFluidInCamera() != FogType.WATER || !cameraSealed(event.getCamera())) return;
        double underwater = Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get(), 1.0, 0.85714287F);
        event.setFOV(event.getFOV() / underwater);   // undo vanilla's underwater zoom
    }
}
