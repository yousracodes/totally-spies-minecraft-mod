package com.totallyspies.movement;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrampolineBootsGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    @GameTest(template = TEMPLATE)
    public static void rightClickEquipsFeetSlot(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        ItemStack boots = new ItemStack(ModItems.TRAMPOLINE_BOOTS.get());
        helper.assertTrue(Mob.getEquipmentSlotForItem(boots) == EquipmentSlot.FEET, "Trampoline Boots must use the feet slot");
        player.setItemInHand(InteractionHand.MAIN_HAND, boots);
        boots.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(TrampolineBootsEvents.isWearingBoots(player), "Right-click must equip Trampoline Boots");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void jumpsTenBlocksAndLandsSafely(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        equip(player);
        float health = player.getHealth();
        double height = jumpAndLand(helper, player);
        helper.assertTrue(height >= 9.95D && height <= 10.05D, "Expected ~10 blocks using real travel physics, got " + height);
        helper.assertTrue(player.getHealth() == health, "The boosted jump must land without fall damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void holdingBootsDoesNotBoostOrProtect(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TRAMPOLINE_BOOTS.get()));
        double height = jumpAndLand(helper, player);
        helper.assertTrue(height > 1.0D && height < 1.4D, "Boots in a hand must leave the normal jump height unchanged");
        float health = player.getHealth();
        player.causeFallDamage(10.0F, 1.0F, player.damageSources().fall());
        helper.assertTrue(player.getHealth() < health, "Boots in a hand must not prevent fall damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fallProtectionEndsWhenBootsAreRemoved(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        equip(player);
        float health = player.getHealth();
        player.causeFallDamage(100.0F, 1.0F, player.damageSources().fall());
        helper.assertTrue(player.getHealth() == health, "Boots must absorb even a fall much higher than their jump");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.causeFallDamage(10.0F, 1.0F, player.damageSources().fall());
        helper.assertTrue(player.getHealth() < health, "Removing the boots must immediately restore fall damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherDamageStillApplies(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        equip(player);
        float health = player.getHealth();
        player.hurt(player.damageSources().generic(), 2.0F);
        helper.assertTrue(player.getHealth() < health, "Trampoline Boots must not grant general invulnerability");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void preservesSprintMomentumAndStrongerJumps(GameTestHelper helper) {
        Player baseline = survivalPlayer(helper);
        baseline.setYRot(35.0F);
        baseline.setSprinting(true);
        baseline.setDeltaMovement(0.1D, 0.0D, 0.15D);
        baseline.jumpFromGround();

        Player wearer = survivalPlayer(helper);
        equip(wearer);
        wearer.setYRot(35.0F);
        wearer.setSprinting(true);
        wearer.setDeltaMovement(0.1D, 0.0D, 0.15D);
        wearer.jumpFromGround();
        Vec3 original = baseline.getDeltaMovement();
        Vec3 boosted = wearer.getDeltaMovement();
        helper.assertTrue(Math.abs(original.x - boosted.x) < 1.0E-6D && Math.abs(original.z - boosted.z) < 1.0E-6D,
                "Boots must preserve sprint momentum");

        baseline.addEffect(new MobEffectInstance(MobEffects.JUMP, 100, 10));
        wearer.addEffect(new MobEffectInstance(MobEffects.JUMP, 100, 10));
        baseline.jumpFromGround();
        wearer.jumpFromGround();
        helper.assertTrue(Math.abs(baseline.getDeltaMovement().y - wearer.getDeltaMovement().y) < 1.0E-6D,
                "Boots must preserve a stronger jump boost");
        helper.succeed();
    }

    private static void equip(Player player) {
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.TRAMPOLINE_BOOTS.get()));
    }

    private static Player survivalPlayer(GameTestHelper helper) {
        for (int x = 3; x <= 5; x++) {
            for (int z = 3; z <= 5; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
        Player player = new Player(helper.getLevel(), BlockPos.ZERO, 0.0F,
                new GameProfile(UUID.randomUUID(), "trampoline-test")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }

            @Override
            public boolean isLocalPlayer() {
                return true;
            }
        };
        Vec3 position = helper.absoluteVec(new Vec3(4.5D, 2.0D, 4.5D));
        player.setPos(position.x, position.y, position.z);
        player.setOnGround(true);
        return player;
    }

    private static double jumpAndLand(GameTestHelper helper, Player player) {
        double startY = player.getY();
        double peak = startY;
        player.jumpFromGround();
        for (int tick = 0; tick < 80; tick++) {
            player.travel(Vec3.ZERO);
            peak = Math.max(peak, player.getY());
            if (player.onGround()) {
                return peak - startY;
            }
        }
        helper.fail("Player never landed after the jump");
        return 0.0D;
    }
}
