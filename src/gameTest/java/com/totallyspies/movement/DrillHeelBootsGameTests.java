package com.totallyspies.movement;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DrillHeelBootsGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private DrillHeelBootsGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void drillsStoneAtIronSpeedAndCollectsIt(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.STONE);
        ServerPlayer player = serverPlayer(helper);
        Vec3 position = helper.absoluteVec(new Vec3(4.5D, 2.0D, 4.5D));
        player.setPos(position.x, position.y, position.z);
        player.setOnGround(true);
        player.setShiftKeyDown(true);
        ItemStack boots = new ItemStack(ModItems.DRILL_HEEL_BOOTS.get());
        player.setItemSlot(EquipmentSlot.FEET, boots);

        helper.assertTrue(boots.getMaxDamage() == Tiers.IRON.getUses(),
                "Drill Heel Boots must have iron-pickaxe durability");
        for (int tick = 0; tick < 7; tick++) {
            DrillHeelBootsEvents.tick(player);
        }
        helper.assertBlockPresent(Blocks.STONE, new net.minecraft.core.BlockPos(4, 1, 4));
        DrillHeelBootsEvents.tick(player);

        helper.assertBlockNotPresent(Blocks.STONE, new net.minecraft.core.BlockPos(4, 1, 4));
        helper.assertTrue(player.getInventory().contains(new ItemStack(Items.COBBLESTONE)),
                "Stone drop must be collected into the wearer's inventory");
        helper.assertTrue(boots.getDamageValue() == 1, "One drilled block must consume one durability");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void usesIronHarvestLevel(GameTestHelper helper) {
        helper.assertTrue(DrillHeelBootsEvents.canHarvest(Blocks.DIAMOND_ORE.defaultBlockState()),
                "An iron-tier drill must harvest diamond ore");
        helper.assertTrue(!DrillHeelBootsEvents.canHarvest(Blocks.OBSIDIAN.defaultBlockState()),
                "An iron-tier drill must not harvest obsidian");
        helper.succeed();
    }

    private static ServerPlayer serverPlayer(GameTestHelper helper) {
        // GameTestHelper's networked mock uses a Connection with no channel,
        // which Forge cannot initialize. Drilling is server-only, so an
        // unnetworked ServerPlayer is the more faithful fixture here.
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "drill-boots-test")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }
}
