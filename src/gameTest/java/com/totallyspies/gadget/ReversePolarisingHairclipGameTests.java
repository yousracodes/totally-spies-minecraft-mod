package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.ReversePolarisingHairclipItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReversePolarisingHairclipGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private ReversePolarisingHairclipGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void equipsInHeadSlotAndCraftsCorrectly(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        ItemStack clip = new ItemStack(ModItems.REVERSE_POLARISING_HAIRCLIP.get());
        helper.assertTrue(Mob.getEquipmentSlotForItem(clip) == EquipmentSlot.HEAD,
                "Reverse Polarising Hairclip must equip in the helmet/head slot");

        player.setItemInHand(InteractionHand.MAIN_HAND, clip);
        clip.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ReversePolarisingHairclipItem.isWearing(player),
                "Right-click must equip Reverse Polarising Hairclip");

        AbstractContainerMenu dummyMenu = new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player p, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player p) {
                return true;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(dummyMenu, 3, 3);
        grid.setItem(0, new ItemStack(Items.AMETHYST_SHARD));
        grid.setItem(2, new ItemStack(Items.AMETHYST_SHARD));
        grid.setItem(3, new ItemStack(Items.MAGENTA_DYE));
        grid.setItem(4, new ItemStack(Items.REDSTONE));
        grid.setItem(5, new ItemStack(Items.IRON_INGOT));
        grid.setItem(7, new ItemStack(Items.IRON_INGOT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.REVERSE_POLARISING_HAIRCLIP.get()),
                "Crafting recipe must produce Reverse Polarising Hairclip");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reversesIncomingArrowAndProtectsWearer(GameTestHelper helper) {
        buildFloor(helper);
        Skeleton attacker = helper.spawn(EntityType.SKELETON, new BlockPos(1, 2, 4));
        attacker.setNoAi(true);
        Villager wearer = spawnWearer(helper, new BlockPos(6, 2, 4));
        float wearerStartHealth = wearer.getHealth();

        Arrow arrow = new Arrow(helper.getLevel(), attacker);
        Vec3 launch = wearer.getBoundingBox().getCenter().subtract(arrow.position()).normalize().scale(1.6D);
        arrow.setDeltaMovement(launch);
        helper.getLevel().addFreshEntity(arrow);

        for (int tick = 0; tick < 12; tick++) {
            wearer.tick();
            arrow.tick();
        }

        helper.assertTrue(wearer.getHealth() == wearerStartHealth,
                "Wearer must take no damage from a reversed arrow");
        helper.assertTrue(arrow.getOwner() == wearer,
                "Reversed arrow owner must update to the wearer");
        helper.assertTrue(arrow.getDeltaMovement().dot(launch) < 0.0D,
                "Incoming arrow velocity must reverse direction");
        helper.assertTrue(wearer.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1,
                "Reversing a projectile must consume 1 durability");

        arrow.discard();
        wearer.discard();
        attacker.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reversesIncomingFireball(GameTestHelper helper) {
        buildFloor(helper);
        Blaze blaze = helper.spawn(EntityType.BLAZE, new BlockPos(1, 2, 4));
        blaze.setNoAi(true);
        Villager wearer = spawnWearer(helper, new BlockPos(6, 2, 4));
        float wearerStartHealth = wearer.getHealth();

        Vec3 toWearer = wearer.getBoundingBox().getCenter().subtract(blaze.getBoundingBox().getCenter()).normalize();
        SmallFireball fireball = new SmallFireball(helper.getLevel(), blaze, toWearer.x, toWearer.y, toWearer.z);
        fireball.setPos(blaze.getX() + toWearer.x * 0.8D, blaze.getEyeY() - 0.1D, blaze.getZ() + toWearer.z * 0.8D);
        fireball.setDeltaMovement(toWearer.scale(1.3D));
        helper.getLevel().addFreshEntity(fireball);

        for (int tick = 0; tick < 12; tick++) {
            wearer.tick();
            fireball.tick();
            if (!fireball.isAlive()) {
                break;
            }
        }

        helper.assertTrue(wearer.getHealth() == wearerStartHealth,
                "Wearer must take no damage from a reversed fireball");
        helper.assertTrue(fireball.getOwner() == wearer,
                "Reversed fireball owner must update to the wearer");
        helper.assertTrue(fireball.xPower < 0.0D,
                "Reversed fireball acceleration must invert direction");

        fireball.discard();
        wearer.discard();
        blaze.discard();
        helper.succeed();
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static Villager spawnWearer(GameTestHelper helper, BlockPos pos) {
        Villager wearer = helper.spawn(EntityType.VILLAGER, pos);
        wearer.setNoAi(true);
        wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.REVERSE_POLARISING_HAIRCLIP.get()));
        return wearer;
    }

    private static Player survivalPlayer(GameTestHelper helper) {
        return new Player(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 4)), 0.0F,
                new GameProfile(UUID.randomUUID(), "reverse-polarising-hairclip-test")) {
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
