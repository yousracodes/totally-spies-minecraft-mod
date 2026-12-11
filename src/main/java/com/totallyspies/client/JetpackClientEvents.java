package com.totallyspies.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.JetpackData;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.movement.JetpackFlightHandler;
import com.totallyspies.network.JetpackActionPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.Input;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class JetpackClientEvents {
    public static final KeyMapping KEY_OPEN_BACKPACK = new KeyMapping(
            "key.totallyspies.open_jetpack_backpack",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_E,
            "key.categories.totallyspies"
    );

    public static final KeyMapping KEY_TOGGLE_FLIGHT = new KeyMapping(
            "key.totallyspies.toggle_jetpack_flight",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.totallyspies"
    );

    private static final Map<Integer, Float> FLIGHT_PITCH_ANGLES = new ConcurrentHashMap<>();
    private static final Map<Integer, Float> FLIGHT_POSE_FACTORS = new ConcurrentHashMap<>();

    private static boolean lastThrustSent;
    private static boolean bypassInventoryIntercept;

    private JetpackClientEvents() {
    }

    public static void openVanillaInventoryBypass() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.closeContainer();
            bypassInventoryIntercept = true;
            mc.setScreen(new InventoryScreen(mc.player));
        }
    }

    public static boolean isVisuallyFlying(Player player) {
        if (player == null || !player.isAlive() || player.isPassenger() || player.isSwimming() || player.isFallFlying()) {
            return false;
        }
        int id = player.getId();
        boolean flightMode = ClientJetpackState.isFlightMode(id);
        if (!flightMode) {
            return false;
        }
        return ClientJetpackState.isThrusting(id) || !player.onGround();
    }

    public static float getFlightPoseFactor(Player player) {
        return FLIGHT_POSE_FACTORS.getOrDefault(player.getId(), 0.0F);
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof InventoryScreen)) {
            return;
        }
        if (bypassInventoryIntercept) {
            bypassInventoryIntercept = false;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !JetpackItem.isWearing(mc.player)) {
            return;
        }
        if (KEY_OPEN_BACKPACK.getKey().equals(mc.options.keyInventory.getKey()) && !Screen.hasShiftDown()) {
            event.setCanceled(true);
            ModNetworking.CHANNEL.sendToServer(
                    new JetpackActionPacket(JetpackActionPacket.ACTION_OPEN_BACKPACK, true));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        // Spawn lightweight client-side jet fire & smoke particles (zero server particle packet spam!)
        if (!mc.isPaused()) {
            for (Player player : mc.level.players()) {
                if (ClientJetpackState.isThrusting(player.getId())) {
                    spawnClientThrusterParticles(mc.level, player);
                }
            }
        }

        if (mc.screen != null) {
            return;
        }
        while (KEY_OPEN_BACKPACK.consumeClick()) {
            if (JetpackItem.isWearing(mc.player)) {
                ModNetworking.CHANNEL.sendToServer(
                        new JetpackActionPacket(JetpackActionPacket.ACTION_OPEN_BACKPACK, true));
            }
        }
        while (KEY_TOGGLE_FLIGHT.consumeClick()) {
            if (JetpackItem.isWearing(mc.player)) {
                ModNetworking.CHANNEL.sendToServer(
                        new JetpackActionPacket(JetpackActionPacket.ACTION_TOGGLE_FLIGHT, true));
            }
        }
    }

    private static void spawnClientThrusterParticles(Level level, Player player) {
        float yawRad = player.yBodyRot * ((float) Math.PI / 180.0F);
        double backX = Math.sin(yawRad);
        double backZ = -Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        double baseX = player.getX() + backX * 0.52D;
        double baseY = player.getY() + (player.isCrouching() ? 0.65D : 0.80D);
        double baseZ = player.getZ() + backZ * 0.52D;

        // Center engine jet flame
        level.addParticle(ParticleTypes.FLAME, baseX, baseY - 0.14D, baseZ,
                backX * 0.04D, -0.14D, backZ * 0.04D);

        // Twin angled side thruster flames (alternating each tick for crisp look & low GPU overdraw)
        double side = (player.tickCount & 1) == 0 ? 0.28D : -0.28D;
        level.addParticle(ParticleTypes.FLAME,
                baseX + rightX * side, baseY - 0.05D, baseZ + rightZ * side,
                backX * 0.03D + rightX * side * 0.04D, -0.11D, backZ * 0.03D + rightZ * side * 0.04D);

        if ((player.tickCount & 1) == 0) {
            level.addParticle(ParticleTypes.SMOKE, baseX, baseY - 0.24D, baseZ,
                    backX * 0.02D, -0.06D, backZ * 0.02D);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        ItemStack worn = JetpackItem.getWornStack(player);
        boolean inGame = mc.screen == null;
        boolean flightEnabled = !worn.isEmpty() && JetpackData.isFlightModeEnabled(worn);

        Input input = event.getInput();
        float forward = inGame ? input.forwardImpulse : 0.0F;
        float strafe = inGame ? input.leftImpulse : 0.0F;
        boolean jumping = inGame && input.jumping;
        boolean sprinting = inGame && mc.options.keySprint.isDown();

        if (flightEnabled) {
            JetpackFlightHandler.applyClientFlightMotion(player, forward, strafe, jumping, sprinting);
        }

        boolean shouldThrust = flightEnabled && jumping;
        if (shouldThrust != lastThrustSent) {
            lastThrustSent = shouldThrust;
            ModNetworking.CHANNEL.sendToServer(
                    new JetpackActionPacket(JetpackActionPacket.ACTION_THRUST_INPUT, shouldThrust));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();

        Player player = event.getEntity();
        int id = player.getId();
        boolean flying = isVisuallyFlying(player);
        if (!flying && !FLIGHT_POSE_FACTORS.containsKey(id)) {
            return;
        }

        float currentFactor = FLIGHT_POSE_FACTORS.getOrDefault(id, 0.0F);
        float targetFactor = flying ? 1.0F : 0.0F;
        float nextFactor = Mth.lerp(0.18F, currentFactor, targetFactor);
        if (nextFactor < 0.005F && targetFactor == 0.0F) {
            FLIGHT_POSE_FACTORS.remove(id);
            FLIGHT_PITCH_ANGLES.remove(id);
            return;
        }
        FLIGHT_POSE_FACTORS.put(id, nextFactor);

        Vec3 delta = player.getDeltaMovement();
        float horizSpeed = (float) Math.hypot(delta.x, delta.z);
        float targetAngle = flying ? Mth.clamp(32.0F + horizSpeed * 65.0F, 32.0F, 68.0F) : 0.0F;
        float currentAngle = FLIGHT_PITCH_ANGLES.getOrDefault(id, 0.0F);
        float pitchAngle = Mth.lerp(0.16F, currentAngle, targetAngle);
        FLIGHT_PITCH_ANGLES.put(id, pitchAngle);

        if (pitchAngle > 0.25F) {
            float bodyYaw = Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot);
            pose.translate(0.0D, 0.92D, 0.0D);
            pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
            pose.mulPose(Axis.XP.rotationDegrees(pitchAngle));
            pose.mulPose(Axis.YP.rotationDegrees(bodyYaw));
            pose.translate(0.0D, -0.92D, 0.0D);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        event.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        lastThrustSent = false;
        bypassInventoryIntercept = false;
        FLIGHT_PITCH_ANGLES.clear();
        FLIGHT_POSE_FACTORS.clear();
        ClientJetpackState.clear();
    }
}
