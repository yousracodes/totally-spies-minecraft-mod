package com.totallyspies.movement;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.GogoBootFigureSkateItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GogoBootFigureSkateGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    @GameTest(template = TEMPLATE)
    public static void allThreeColorVariantsEquipWithDistinctArmorTextures(GameTestHelper helper) {
        verifyVariant(helper, ModItems.GOGO_BOOT_FIGURE_SKATE.get(), "green");
        verifyVariant(helper, ModItems.YELLOW_GOGO_BOOT_FIGURE_SKATE.get(), "yellow");
        verifyVariant(helper, ModItems.RED_GOGO_BOOT_FIGURE_SKATE.get(), "red");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void skatesAccelerateToExtremeSpeedOnIceOnly(GameTestHelper helper) {
        Player stonePlayer = survivalPlayer(helper, Blocks.STONE);
        stonePlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.GOGO_BOOT_FIGURE_SKATE.get()));
        helper.assertTrue(!GogoBootFigureSkateEvents.canSkate(stonePlayer),
                "Skates must not activate skating boost on stone");

        Player icePlayer = survivalPlayer(helper, Blocks.PACKED_ICE);
        icePlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.YELLOW_GOGO_BOOT_FIGURE_SKATE.get()));
        icePlayer.setYRot(0.0F);
        icePlayer.setSprinting(true);
        helper.assertTrue(GogoBootFigureSkateEvents.canSkate(icePlayer),
                "Skates must activate when worn on ice");

        for (int tick = 0; tick < 8; tick++) {
            GogoBootFigureSkateEvents.applySkatingStep(icePlayer, 1.0F, 0.0F);
        }
        double speed = Math.hypot(icePlayer.getDeltaMovement().x, icePlayer.getDeltaMovement().z);
        helper.assertTrue(speed >= GogoBootFigureSkateEvents.SPRINT_SKATE_SPEED - 0.02D,
                "Expected extreme sprint skating speed, got " + speed);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rapidTurnsCarveSharplyWithoutLosingSpeed(GameTestHelper helper) {
        Player player = survivalPlayer(helper, Blocks.BLUE_ICE);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.RED_GOGO_BOOT_FIGURE_SKATE.get()));
        player.setSprinting(true);

        // Build full speed heading South (+Z, yaw 0)
        player.setYRot(0.0F);
        for (int tick = 0; tick < 8; tick++) {
            GogoBootFigureSkateEvents.applySkatingStep(player, 1.0F, 0.0F);
        }
        double beforeTurnSpeed = Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);

        // Immediately carve 90 degrees West (-X, yaw 90)
        player.setYRot(90.0F);
        boolean carved = GogoBootFigureSkateEvents.applySkatingStep(player, 1.0F, 0.0F);
        Vec3 after = player.getDeltaMovement();
        double afterTurnSpeed = Math.hypot(after.x, after.z);

        helper.assertTrue(carved, "A 90-degree turn at skating speed must register as a rapid carve");
        helper.assertTrue(after.x < -0.7D && Math.abs(after.z) < 0.25D,
                "Rapid carve must redirect velocity sharply along the new heading, got " + after);
        helper.assertTrue(afterTurnSpeed >= beforeTurnSpeed * 0.90D,
                "Rapid carve must preserve skating speed, got " + afterTurnSpeed + " vs " + beforeTurnSpeed);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sneakPerformsHockeyStop(GameTestHelper helper) {
        Player player = survivalPlayer(helper, Blocks.ICE);
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.GOGO_BOOT_FIGURE_SKATE.get()));
        player.setDeltaMovement(0.0D, 0.0D, 1.0D);
        player.setShiftKeyDown(true);

        GogoBootFigureSkateEvents.applySkatingStep(player, 1.0F, 0.0F);
        double afterStopSpeed = Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);
        helper.assertTrue(afterStopSpeed < 0.60D,
                "Sneaking on ice must rapidly brake velocity, got " + afterStopSpeed);
        helper.succeed();
    }

    private static void verifyVariant(GameTestHelper helper, Item item, String color) {
        Player player = survivalPlayer(helper, Blocks.ICE);
        ItemStack stack = new ItemStack(item);
        helper.assertTrue(Mob.getEquipmentSlotForItem(stack) == EquipmentSlot.FEET,
                color + " Gogo Boot Figure Skate must use the feet slot");
        helper.assertTrue(item instanceof GogoBootFigureSkateItem skate
                        && color.equals(skate.getColorVariant()),
                "Item must expose color variant " + color);
        String texture = item.getArmorTexture(stack, player, EquipmentSlot.FEET, null);
        String expectedTexture = TotallySpies.MOD_ID + ":textures/entity/" + color + "_gogo_boot_figure_skate.png";
        helper.assertTrue(expectedTexture.equals(texture),
                "Expected armor texture " + expectedTexture + " but got " + texture);

        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(GogoBootFigureSkateEvents.isWearingSkates(player),
                "Right-click must equip " + color + " Gogo Boot Figure Skate");
    }

    private static Player survivalPlayer(GameTestHelper helper, Block floorBlock) {
        for (int x = 3; x <= 5; x++) {
            for (int z = 3; z <= 5; z++) {
                helper.setBlock(x, 1, z, floorBlock);
            }
        }
        Player player = new Player(helper.getLevel(), BlockPos.ZERO, 0.0F,
                new GameProfile(UUID.randomUUID(), "gogo-skate-test")) {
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
}
