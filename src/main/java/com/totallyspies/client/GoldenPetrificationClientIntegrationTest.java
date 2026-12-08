package com.totallyspies.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.totallyspies.TotallySpies;
import com.totallyspies.effect.GoldenPetrificationState;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.item.ImmobilizingStunTanLotionItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Opt-in, real-client smoke test used with -PgoldenPetrificationTest. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GoldenPetrificationClientIntegrationTest {
    private static final boolean ENABLED = Boolean.getBoolean("totallyspies.goldenPetrificationTest");
    private static final int MIN_GOLDEN_PIXELS = 250;
    private static boolean spawnQueued;
    private static boolean renderPathPassed;
    private static boolean pixelsVerified;
    private static boolean expirationVerified;
    private static boolean failed;
    private static int ticks;
    private static int renderPassedTick = Integer.MAX_VALUE;
    private static volatile long petrifiedAtServerTick = -1L;
    private static volatile int testEntityId = -1;
    private static volatile ItemStack previousMainHand = ItemStack.EMPTY;

    private GoldenPetrificationClientIntegrationTest() {
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END || failed) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        if (minecraft.screen != null) {
            minecraft.setScreen(null);
        }

        if (!spawnQueued) {
            spawnQueued = true;
            UUID playerId = minecraft.player.getUUID();
            minecraft.player.setXRot(8.0F);
            minecraft.getSingleplayerServer().execute(() -> spawnAndPetrifyTestCow(minecraft, playerId));
        }

        Entity testEntity = testEntityId < 0 ? null : minecraft.level.getEntity(testEntityId);
        if (!pixelsVerified && testEntity != null) {
            lookAt(minecraft, testEntity);
        }

        if (!renderPathPassed && testEntity != null
                && GoldenPetrificationRenderer.wasRenderedWithGold(testEntityId)) {
            renderPathPassed = true;
            renderPassedTick = ticks;
            TotallySpies.LOGGER.info("GOLDEN_PETRIFICATION_INTEGRATION render path passed: {}",
                    GoldenPetrificationRenderer.integrationStatus());
        }

        if (renderPathPassed && !pixelsVerified && ticks >= renderPassedTick + 10) {
            pixelsVerified = true;
            verifyRenderedGoldenPixels(minecraft);
            if (failed) {
                cleanupAndStop(minecraft);
                return;
            }
        }

        if (!pixelsVerified && ticks > 200) {
            boolean hasEffect = testEntity instanceof LivingEntity living
                    && living.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get());
            boolean syncedState = testEntity instanceof GoldenPetrificationState state
                    && state.totallyspies$isGoldenPetrified();
            failAndStop(minecraft, "timeout waiting for golden render: entity=" + testEntityId
                    + ", clientEffect=" + hasEffect + ", syncedState=" + syncedState + ", "
                    + GoldenPetrificationRenderer.integrationStatus());
            return;
        }

        if (pixelsVerified && !expirationVerified && petrifiedAtServerTick >= 0) {
            long elapsedServerTicks = minecraft.level.getGameTime() - petrifiedAtServerTick;
            boolean syncedStillActive = testEntity instanceof GoldenPetrificationState state
                    && state.totallyspies$isGoldenPetrified();
            if (!syncedStillActive && elapsedServerTicks >= ImmobilizingStunTanLotionItem.PETRIFICATION_TICKS) {
                expirationVerified = true;
                TotallySpies.LOGGER.info(
                        "GOLDEN_PETRIFICATION_INTEGRATION PASS: golden statue rendered and expired after {} server ticks",
                        elapsedServerTicks);
                cleanupAndStop(minecraft);
            } else if (elapsedServerTicks > ImmobilizingStunTanLotionItem.PETRIFICATION_TICKS + 40) {
                failAndStop(minecraft, "petrification did not expire after 10 seconds: elapsedServerTicks="
                        + elapsedServerTicks + ", synced=" + syncedStillActive);
            }
        }
    }

    private static void verifyRenderedGoldenPixels(Minecraft minecraft) {
        Screenshot.grab(minecraft.gameDirectory, "golden_petrification_integration.png",
                minecraft.getMainRenderTarget(),
                message -> TotallySpies.LOGGER.info("GOLDEN_PETRIFICATION_INTEGRATION saved screenshot: {}",
                        message.getString()));

        try (NativeImage image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            int width = image.getWidth();
            int height = image.getHeight();
            int xStart = (width * 3) / 8;
            int xEnd = (width * 5) / 8;
            int yStart = (height * 3) / 8;
            int yEnd = (height * 5) / 8;

            int goldenPixels = 0;
            int whitePixels = 0;
            long goldRedSum = 0;
            long goldGreenSum = 0;
            long goldBlueSum = 0;

            for (int y = yStart; y < yEnd; y++) {
                for (int x = xStart; x < xEnd; x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    int r = FastColor.ABGR32.red(abgr);
                    int g = FastColor.ABGR32.green(abgr);
                    int b = FastColor.ABGR32.blue(abgr);

                    if (r > g + 15 && g > b + 15 && r >= 80) {
                        goldenPixels++;
                        goldRedSum += r;
                        goldGreenSum += g;
                        goldBlueSum += b;
                    } else if (r >= 235 && g >= 235 && b >= 235) {
                        whitePixels++;
                    }
                }
            }

            String avgGold = goldenPixels > 0
                    ? "(" + (goldRedSum / goldenPixels) + "," + (goldGreenSum / goldenPixels) + ","
                    + (goldBlueSum / goldenPixels) + ")"
                    : "(none)";
            TotallySpies.LOGGER.info(
                    "GOLDEN_PETRIFICATION_INTEGRATION pixels: golden={}, white={}, avgGoldRGB={}",
                    goldenPixels, whitePixels, avgGold);

            if (goldenPixels < MIN_GOLDEN_PIXELS || whitePixels > goldenPixels / 4) {
                failAndStop(minecraft, "rendered entity is not golden (golden=" + goldenPixels
                        + ", white=" + whitePixels + ", avgGoldRGB=" + avgGold + ")");
            }
        }
    }

    private static void failAndStop(Minecraft minecraft, String reason) {
        failed = true;
        TotallySpies.LOGGER.error("GOLDEN_PETRIFICATION_INTEGRATION FAIL: {}", reason);
        cleanupAndStop(minecraft);
    }

    private static void cleanupAndStop(Minecraft minecraft) {
        UUID playerId = minecraft.player != null ? minecraft.player.getUUID() : null;
        minecraft.getSingleplayerServer().execute(() -> {
            Entity entity = minecraft.getSingleplayerServer().overworld().getEntity(testEntityId);
            if (entity != null && entity.getTags().contains("totallyspies_golden_test")) {
                entity.discard();
            }
            if (playerId != null) {
                ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayer(playerId);
                if (player != null) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, previousMainHand);
                    player.getCooldowns().removeCooldown(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get());
                }
            }
        });
        minecraft.stop();
    }

    private static void lookAt(Minecraft minecraft, Entity target) {
        Vec3 delta = target.getBoundingBox().getCenter().subtract(minecraft.player.getEyePosition());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        minecraft.player.setYRot(yaw);
        minecraft.player.setXRot(pitch);
        minecraft.player.yHeadRot = yaw;
        minecraft.player.yBodyRot = yaw;
    }

    private static void spawnAndPetrifyTestCow(Minecraft minecraft, UUID playerId) {
        ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayer(playerId);
        if (player == null) {
            return;
        }
        Cow cow = EntityType.COW.create(player.serverLevel());
        if (cow == null) {
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z).normalize();
        Vec3 position = player.position().add(horizontal.scale(3.0D));
        cow.moveTo(position.x, position.y, position.z, player.getYRot() + 180.0F, 0.0F);
        cow.setInvulnerable(true);
        cow.addTag("totallyspies_golden_test");
        player.serverLevel().addFreshEntity(cow);

        previousMainHand = player.getMainHandItem().copy();
        player.getCooldowns().removeCooldown(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get()));
        InteractionResult result = player.interactOn(cow, InteractionHand.MAIN_HAND);
        MobEffectInstance effect = cow.getEffect(ModEffects.GOLDEN_PETRIFICATION.get());

        petrifiedAtServerTick = player.serverLevel().getGameTime();
        testEntityId = cow.getId();
        TotallySpies.LOGGER.info(
                "GOLDEN_PETRIFICATION_INTEGRATION spawned cow {}, interaction={}, duration={}, serverEffect={}",
                testEntityId, result, effect != null ? effect.getDuration() : -1,
                cow.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get()));
    }
}
