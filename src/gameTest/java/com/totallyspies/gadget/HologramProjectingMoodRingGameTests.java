package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.HologramCloneEntity;
import com.totallyspies.item.HologramProjectingMoodRingItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HologramProjectingMoodRingGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";
    private static final TagKey<Item> CURIOS_RING_TAG =
            TagKey.create(Registries.ITEM, new ResourceLocation("curios", "ring"));

    private HologramProjectingMoodRingGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void placesHologramRedirectsAggroAndStaysStationary(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        ItemStack ring = new ItemStack(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get());
        helper.assertTrue(ring.getMaxDamage() == 64, "Hologram Projecting Mood Ring must have 64 durability");
        player.setItemInHand(InteractionHand.MAIN_HAND, ring);

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 4));
        zombie.setTarget(player);
        helper.assertTrue(zombie.getTarget() == player, "Zombie should initially target the player");

        BlockPos clickBlock = helper.absolutePos(new BlockPos(3, 1, 4));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(clickBlock), Direction.UP, clickBlock, false);
        UseOnContext useOnContext = new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, ring, hit);
        InteractionResult result = ring.useOn(useOnContext);
        helper.assertTrue(result.consumesAction(), "Right-clicking a block with Mood Ring must place a hologram");
        helper.assertTrue(ring.getDamageValue() == 1, "Placing hologram in survival must consume 1 durability");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get()),
                "Placing hologram must start item cooldown");
        helper.assertTrue(HologramProjectingMoodRingItem.COOLDOWN_TICKS <= 100,
                "Survival cooldown should stay responsive (<= 5 seconds)");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<HologramCloneEntity> clones = helper.getLevel().getEntitiesOfClass(HologramCloneEntity.class, search);
        helper.assertTrue(clones.size() == 1, "Placing Mood Ring must spawn exactly one HologramCloneEntity");

        HologramCloneEntity clone = clones.get(0);
        helper.assertTrue(clone.isOwnedBy(player), "Spawned hologram must belong to the placing player");
        helper.assertTrue(zombie.getTarget() == clone,
                "Nearby zombie attacking the player must immediately redirect onto the hologram clone");

        // Second hostile mob attempting to target the player must also be redirected by LivingChangeTargetEvent
        Skeleton skeleton = helper.spawn(EntityType.SKELETON, new BlockPos(6, 2, 4));
        skeleton.setTarget(player);
        helper.assertTrue(skeleton.getTarget() == clone,
                "Hostile mob trying to lock onto the owner while hologram is active must redirect to hologram");

        // Verify hologram remains stationary under push/knockback/ticks
        Vec3 placedPos = clone.position();
        clone.knockback(2.0D, 1.0D, 0.0D);
        clone.push(1.0D, 0.5D, 1.0D);
        for (int i = 0; i < 10; i++) {
            clone.tick();
        }
        helper.assertTrue(clone.position().distanceToSqr(placedPos) < 0.0001D,
                "Hologram clone must remain completely stationary");

        // Verify owner cannot hurt their own clone, while enemy attacks damage it
        float startHp = clone.getHealth();
        clone.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F);
        helper.assertTrue(clone.getHealth() == startHp, "Owner's attacks must not damage their own hologram");

        clone.hurt(helper.getLevel().damageSources().mobAttack(zombie), 4.0F);
        helper.assertTrue(clone.getHealth() < startHp, "Enemy mob attacks must damage the hologram");

        // Owner sneak-right-click dismisses hologram early
        player.setShiftKeyDown(true);
        InteractionResult dismiss = clone.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(dismiss.consumesAction() && clone.isRemoved(),
                "Owner sneak-right-clicking their hologram must dismiss it cleanly");

        zombie.discard();
        skeleton.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void equipsInRingTagAndChestFallbackProjectsAndCrafts(GameTestHelper helper) {
        buildFloor(helper);
        ItemStack ring = new ItemStack(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get());
        helper.assertTrue(ring.is(CURIOS_RING_TAG),
                "Hologram Projecting Mood Ring must be tagged in curios:ring for the Curios ring slot");

        // Verify sneak-right-click equips ring in vanilla chest fallback slot
        Player player = survivalPlayer(helper, new BlockPos(2, 2, 4));
        player.setItemInHand(InteractionHand.MAIN_HAND, ring);
        player.setShiftKeyDown(true);
        InteractionResultHolder<ItemStack> equipResult = ring.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(equipResult.getResult().consumesAction(), "Sneak-right-click must equip ring");
        helper.assertTrue(HologramProjectingMoodRingItem.isWearing(player),
                "Player must be recognized as wearing the Mood Ring");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get()),
                "Vanilla fallback must place ring in chest slot");
        player.setShiftKeyDown(false);

        // Verify worn ring can project hologram (e.g. via keybind packet) and consumes 1 durability
        helper.assertTrue(HologramProjectingMoodRingItem.tryProjectFromPlayer(player),
                "Worn Mood Ring must project a hologram clone when triggered");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 1,
                "Projecting from worn Mood Ring must consume 1 durability");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<HologramCloneEntity> clones = helper.getLevel().getEntitiesOfClass(HologramCloneEntity.class, search);
        helper.assertTrue(clones.size() == 1, "Projecting from worn ring must spawn one hologram");

        HologramCloneEntity clone = clones.get(0);
        for (int i = 0; i < HologramCloneEntity.DEFAULT_LIFETIME_TICKS + 2; i++) {
            if (!clone.isRemoved()) {
                clone.tick();
            }
        }
        helper.assertTrue(clone.isRemoved(), "Hologram clone must automatically dissolve after its lifetime expires");

        // Verify crafting recipe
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
        grid.setItem(0, new ItemStack(Items.LAPIS_LAZULI));
        grid.setItem(1, new ItemStack(Items.GLASS_PANE));
        grid.setItem(2, new ItemStack(Items.LAPIS_LAZULI));
        grid.setItem(3, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(4, new ItemStack(Items.GLOWSTONE_DUST));
        grid.setItem(5, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(7, new ItemStack(Items.GOLD_INGOT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get()),
                "Lapis, glass pane, gold ingots, and glowstone dust must craft the Hologram Projecting Mood Ring");

        helper.succeed();
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x <= 10; x++) {
            for (int z = 0; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static Player survivalPlayer(GameTestHelper helper, BlockPos pos) {
        Player player = new Player(helper.getLevel(), helper.absolutePos(pos), 0.0F,
                new GameProfile(UUID.randomUUID(), "mood-ring-test")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Vec3 centered = helper.absoluteVec(new Vec3(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D));
        player.setPos(centered.x, centered.y, centered.z);
        return player;
    }
}
