package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.AllWeatherUmbrellaItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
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
public final class AllWeatherUmbrellaGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private AllWeatherUmbrellaGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void craftsAndTogglesBarrierState(GameTestHelper helper) {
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
        grid.setItem(0, new ItemStack(Items.PINK_STAINED_GLASS));
        grid.setItem(1, new ItemStack(Items.AMETHYST_SHARD));
        grid.setItem(2, new ItemStack(Items.PINK_STAINED_GLASS));
        grid.setItem(3, new ItemStack(Items.PINK_DYE));
        grid.setItem(4, new ItemStack(Items.REDSTONE));
        grid.setItem(5, new ItemStack(Items.PINK_DYE));
        grid.setItem(7, new ItemStack(Items.IRON_INGOT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.ALL_WEATHER_UMBRELLA.get()),
                "Shaped recipe must craft All-Weather Umbrella");

        Player player = survivalPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, crafted);
        helper.assertFalse(AllWeatherUmbrellaItem.isBarrierActive(player),
                "Umbrella barrier must start inactive");

        crafted.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(AllWeatherUmbrellaItem.isBarrierActive(player),
                "Right-click must activate the pink spherical barrier");

        crafted.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(AllWeatherUmbrellaItem.isBarrierActive(player),
                "Second right-click must retract the barrier");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void protectsHolderAndNearbyAllyFromElementalDamage(GameTestHelper helper) {
        buildFloor(helper);
        Villager holder = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 2, 4));
        holder.setNoAi(true);
        ItemStack umbrella = new ItemStack(ModItems.ALL_WEATHER_UMBRELLA.get());
        AllWeatherUmbrellaItem.setActive(umbrella, true, helper.getLevel().getGameTime());
        holder.setItemInHand(InteractionHand.MAIN_HAND, umbrella);

        Villager ally = helper.spawn(EntityType.VILLAGER, new BlockPos(5, 2, 4));
        ally.setNoAi(true);

        float holderHp = holder.getHealth();
        float allyHp = ally.getHealth();

        holder.hurt(helper.getLevel().damageSources().onFire(), 4.0F);
        holder.hurt(helper.getLevel().damageSources().lightningBolt(), 5.0F);
        holder.hurt(helper.getLevel().damageSources().fall(), 6.0F);
        ally.hurt(helper.getLevel().damageSources().lava(), 4.0F);
        ally.hurt(helper.getLevel().damageSources().freeze(), 3.0F);

        helper.assertTrue(holder.getHealth() == holderHp,
                "Holder must take zero elemental damage while barrier is active");
        helper.assertTrue(ally.getHealth() == allyHp,
                "Nearby ally inside the pink sphere must also be protected from elemental damage");
        helper.assertTrue(umbrella.getDamageValue() > 0,
                "Blocking elemental damage must consume umbrella durability");

        ally.discard();
        holder.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void deflectsIncomingArrowAtBarrierPerimeter(GameTestHelper helper) {
        buildFloor(helper);
        Skeleton attacker = helper.spawn(EntityType.SKELETON, new BlockPos(1, 2, 4));
        attacker.setNoAi(true);

        Villager holder = helper.spawn(EntityType.VILLAGER, new BlockPos(6, 2, 4));
        holder.setNoAi(true);
        ItemStack umbrella = new ItemStack(ModItems.ALL_WEATHER_UMBRELLA.get());
        AllWeatherUmbrellaItem.setActive(umbrella, true, helper.getLevel().getGameTime());
        holder.setItemInHand(InteractionHand.MAIN_HAND, umbrella);
        float holderHp = holder.getHealth();

        Arrow arrow = new Arrow(helper.getLevel(), attacker);
        Vec3 incoming = holder.getBoundingBox().getCenter().subtract(arrow.position()).normalize().scale(1.5D);
        arrow.setDeltaMovement(incoming);
        helper.getLevel().addFreshEntity(arrow);

        for (int tick = 0; tick < 15; tick++) {
            arrow.tick();
            holder.tick();
        }

        helper.assertTrue(holder.getHealth() == holderHp,
                "Barrier must protect holder from incoming arrows");
        helper.assertTrue(arrow.getOwner() == holder,
                "Deflected arrow must transfer ownership to barrier holder");
        helper.assertTrue(arrow.getDeltaMovement().dot(incoming) < 0.0D,
                "Deflected arrow must bounce away from the pink sphere");

        arrow.discard();
        holder.discard();
        attacker.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void energyPulseRepelsNearbyHostiles(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper);
        ItemStack umbrella = new ItemStack(ModItems.ALL_WEATHER_UMBRELLA.get());
        AllWeatherUmbrellaItem.setActive(umbrella, true, helper.getLevel().getGameTime());
        player.setItemInHand(InteractionHand.MAIN_HAND, umbrella);

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        zombie.setNoAi(true);

        AllWeatherUmbrellaEvents.triggerEnergyPulse(player, umbrella, InteractionHand.MAIN_HAND);

        helper.assertTrue(zombie.getDeltaMovement().x > 0.3D,
                "Energy Pulse must blast nearby hostile mobs away from the umbrella");
        helper.assertTrue(umbrella.getDamageValue() == 4,
                "Energy Pulse must consume 4 durability");

        zombie.discard();
        helper.succeed();
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static Player survivalPlayer(GameTestHelper helper) {
        return new Player(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 4)), 0.0F,
                new GameProfile(UUID.randomUUID(), "umbrella-test")) {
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
