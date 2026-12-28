package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.SecondSkinItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SecondSkinGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private SecondSkinGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void equipsInChestSlotAndCrafts(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        ItemStack stack = new ItemStack(ModItems.SECOND_SKIN.get());

        helper.assertTrue(Mob.getEquipmentSlotForItem(stack) == EquipmentSlot.CHEST,
                "Second Skin must equip in the chestplate slot");

        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(SecondSkinItem.isWearing(player),
                "Right-click must equip Second Skin in the chestplate slot");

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
        grid.setItem(0, new ItemStack(Items.PINK_STAINED_GLASS_PANE));
        grid.setItem(2, new ItemStack(Items.PINK_STAINED_GLASS_PANE));
        grid.setItem(3, new ItemStack(Items.SLIME_BALL));
        grid.setItem(4, new ItemStack(Items.LEATHER_CHESTPLATE));
        grid.setItem(5, new ItemStack(Items.SLIME_BALL));
        grid.setItem(6, new ItemStack(Items.SLIME_BALL));
        grid.setItem(8, new ItemStack(Items.SLIME_BALL));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.SECOND_SKIN.get()),
                "Crafting recipe must produce Second Skin");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void blocksPoisonAndAcidDamageWhileAllowingOtherDamage(GameTestHelper helper) {
        Player player = survivalPlayer(helper);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SECOND_SKIN.get()));

        boolean appliedPoison = player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
        helper.assertFalse(appliedPoison || player.hasEffect(MobEffects.POISON),
                "Second Skin must block Poison effect application");

        float healthBeforeAcid = player.getHealth();
        boolean acidHurt = player.hurt(helper.getLevel().damageSources().dragonBreath(), 4.0F);
        helper.assertFalse(acidHurt, "Second Skin must cancel Dragon's Breath acid damage");
        helper.assertTrue(player.getHealth() == healthBeforeAcid,
                "Player health must remain unchanged after blocked acid damage");

        boolean otherHurt = player.hurt(helper.getLevel().damageSources().cactus(), 2.0F);
        helper.assertTrue(otherHurt, "Second Skin must not block unrelated damage types");

        helper.succeed();
    }

    private static Player survivalPlayer(GameTestHelper helper) {
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
        Player player = new Player(helper.getLevel(), BlockPos.containing(pos), 0.0F,
                new GameProfile(UUID.randomUUID(), "SecondSkinTester")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }
}
