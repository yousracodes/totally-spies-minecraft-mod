package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.LaserBoltEntity;
import com.totallyspies.item.CashmereDeflectorShieldItem;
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
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownTrident;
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
public final class CashmereDeflectorShieldGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private CashmereDeflectorShieldGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void equipsInChestSlotUsesTextureAndCraftsFromBlueWoolAndShield(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        ItemStack shield = new ItemStack(ModItems.CASHMERE_DEFLECTOR_SHIELD.get());
        helper.assertTrue(Mob.getEquipmentSlotForItem(shield) == EquipmentSlot.CHEST,
                "Cashmere Deflector Shield must equip in the chestplate slot");
        helper.assertTrue(shield.getItem() instanceof CashmereDeflectorShieldItem item
                        && (TotallySpies.MOD_ID + ":textures/item/cashmere_deflector_shield.png")
                        .equals(item.getArmorTexture(shield, player, EquipmentSlot.CHEST, null)),
                "Armor texture must point to the supplied cashmere_deflector_shield texture");

        player.setItemInHand(InteractionHand.MAIN_HAND, shield);
        shield.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(CashmereDeflectorShieldEvents.isWearingShield(player),
                "Right-click must equip Cashmere Deflector Shield in chest slot");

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
        grid.setItem(1, new ItemStack(Items.BLUE_WOOL));
        grid.setItem(3, new ItemStack(Items.BLUE_WOOL));
        grid.setItem(4, new ItemStack(Items.SHIELD));
        grid.setItem(5, new ItemStack(Items.BLUE_WOOL));
        grid.setItem(6, new ItemStack(Items.BLUE_WOOL));
        grid.setItem(8, new ItemStack(Items.BLUE_WOOL));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.CASHMERE_DEFLECTOR_SHIELD.get()),
                "Cloak recipe with blue wool and shield must craft Cashmere Deflector Shield");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reflectsArrowTowardAttackerAndProtectsWearer(GameTestHelper helper) {
        buildFloor(helper);
        Skeleton attacker = helper.spawn(EntityType.SKELETON, new BlockPos(1, 2, 4));
        attacker.setNoAi(true);
        Villager wearer = spawnWearer(helper, new BlockPos(6, 2, 4));
        float wearerStartHealth = wearer.getHealth();
        float attackerStartHealth = attacker.getHealth();

        Arrow arrow = new Arrow(helper.getLevel(), attacker);
        Vec3 launch = wearer.getBoundingBox().getCenter().subtract(arrow.position()).normalize().scale(1.6D);
        arrow.setDeltaMovement(launch);
        helper.getLevel().addFreshEntity(arrow);

        for (int tick = 0; tick < 20; tick++) {
            arrow.tick();
        }

        helper.assertTrue(wearer.getHealth() == wearerStartHealth,
                "Wearer must take no damage from a reflected arrow");
        helper.assertTrue(wearer.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 1,
                "Reflecting an arrow must consume 1 durability");
        helper.assertTrue(arrow.getOwner() == wearer,
                "Reflected arrow owner must update to the wearer");
        helper.assertTrue(attacker.getHealth() < attackerStartHealth,
                "Reflected arrow must fly back and damage the attacker");

        arrow.discard();
        wearer.discard();
        attacker.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reflectsTridentTowardAttacker(GameTestHelper helper) {
        buildFloor(helper);
        Drowned attacker = helper.spawn(EntityType.DROWNED, new BlockPos(1, 2, 4));
        attacker.setNoAi(true);
        Villager wearer = spawnWearer(helper, new BlockPos(6, 2, 4));
        float wearerStartHealth = wearer.getHealth();
        float attackerStartHealth = attacker.getHealth();

        ThrownTrident trident = new ThrownTrident(helper.getLevel(), attacker, new ItemStack(Items.TRIDENT));
        Vec3 launch = wearer.getBoundingBox().getCenter().subtract(trident.position()).normalize().scale(1.8D);
        trident.setDeltaMovement(launch);
        helper.getLevel().addFreshEntity(trident);

        for (int tick = 0; tick < 20; tick++) {
            trident.tick();
        }

        helper.assertTrue(wearer.getHealth() == wearerStartHealth,
                "Wearer must take no damage from a reflected trident");
        helper.assertTrue(trident.getOwner() == wearer,
                "Reflected trident owner must update to the wearer");
        helper.assertTrue(attacker.getHealth() < attackerStartHealth,
                "Reflected trident must fly back and damage the attacker");

        trident.discard();
        wearer.discard();
        attacker.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reflectsFireballAndLaserBoltTowardAttackers(GameTestHelper helper) {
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
            fireball.tick();
            if (!fireball.isAlive()) {
                break;
            }
        }

        helper.assertTrue(wearer.getHealth() == wearerStartHealth,
                "Wearer must take no damage from a reflected fireball");
        helper.assertTrue(fireball.getOwner() == wearer,
                "Reflected fireball owner must update to the wearer");
        helper.assertTrue(fireball.xPower < 0.0D,
                "Reflected fireball acceleration must invert toward the attacker");
        fireball.discard();

        Skeleton laserAttacker = helper.spawn(EntityType.SKELETON, new BlockPos(1, 2, 2));
        laserAttacker.setNoAi(true);
        float laserAttackerStartHealth = laserAttacker.getHealth();
        Villager laserWearer = spawnWearer(helper, new BlockPos(6, 2, 2));
        float laserWearerStartHealth = laserWearer.getHealth();

        LaserBoltEntity bolt = new LaserBoltEntity(helper.getLevel(), laserAttacker);
        Vec3 toLaserWearer = laserWearer.getBoundingBox().getCenter().subtract(bolt.position()).normalize().scale(1.6D);
        bolt.setDeltaMovement(toLaserWearer);
        helper.getLevel().addFreshEntity(bolt);

        for (int tick = 0; tick < 20; tick++) {
            bolt.tick();
            if (!bolt.isAlive()) {
                break;
            }
        }

        helper.assertTrue(laserWearer.getHealth() == laserWearerStartHealth,
                "Wearer must take no damage from a reflected laser bolt");
        helper.assertTrue(laserAttacker.getHealth() < laserAttackerStartHealth,
                "Reflected laser bolt must travel back and hit the attacker");

        bolt.discard();
        laserWearer.discard();
        laserAttacker.discard();
        wearer.discard();
        blaze.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void deflectsOwnerlessArrowAwayFromWearer(GameTestHelper helper) {
        buildFloor(helper);
        Villager wearer = spawnWearer(helper, new BlockPos(5, 2, 4));
        float startHealth = wearer.getHealth();

        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        Vec3 startPos = helper.absoluteVec(new Vec3(1.5D, 2.8D, 4.5D));
        arrow.setPos(startPos.x, startPos.y, startPos.z);
        Vec3 incoming = wearer.getBoundingBox().getCenter().subtract(startPos).normalize().scale(1.5D);
        arrow.setDeltaMovement(incoming);
        helper.getLevel().addFreshEntity(arrow);

        for (int tick = 0; tick < 10; tick++) {
            arrow.tick();
        }

        helper.assertTrue(wearer.getHealth() == startHealth,
                "Wearer must take no damage from an ownerless arrow");
        helper.assertTrue(arrow.getOwner() == wearer,
                "Deflected ownerless arrow must transfer ownership to wearer");
        helper.assertTrue(arrow.getDeltaMovement().dot(incoming) < 0.0D,
                "Ownerless arrow must bounce back in the opposite direction");

        arrow.discard();
        wearer.discard();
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
        wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CASHMERE_DEFLECTOR_SHIELD.get()));
        return wearer;
    }

    private static Player survivalPlayer(GameTestHelper helper) {
        return new Player(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 4)), 0.0F,
                new GameProfile(UUID.randomUUID(), "cashmere-shield-test")) {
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
