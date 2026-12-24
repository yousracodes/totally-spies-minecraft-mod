package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.block.JetpackBackpackBlock;
import com.totallyspies.blockentity.JetpackBackpackBlockEntity;
import com.totallyspies.client.JetpackItemRenderer;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.menu.JetpackMenu;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.WoohpProtectionEvents;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class JetpackItem extends ArmorItem {
    public JetpackItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static ItemStack getWornStack(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive()) {
            return ItemStack.EMPTY;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.JETPACK.get())) {
            return chest;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.JETPACK.get()).orElse(ItemStack.EMPTY);
    }

    public static boolean isWearing(@Nullable LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static void openWornBackpack(ServerPlayer player) {
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty()) {
            return;
        }
        openMenu(player, worn, JetpackMenu.SOURCE_WORN);
    }

    public static void toggleFlightMode(ServerPlayer player) {
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty()) {
            return;
        }
        boolean next = !JetpackData.isFlightModeEnabled(worn);
        JetpackData.setFlightModeEnabled(worn, next);
        player.level().playSound(null, player.blockPosition(),
                next ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                SoundSource.PLAYERS, 0.7F, next ? 1.3F : 0.9F);
        player.displayClientMessage(
                Component.translatable(next
                                ? "message.totallyspies.jetpack.flight_on"
                                : "message.totallyspies.jetpack.flight_off")
                        .withStyle(next ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY),
                true
        );
    }

    private static void openMenu(ServerPlayer player, ItemStack stack, int sourceMode) {
        Component title = stack.hasCustomHoverName()
                ? stack.getHoverName()
                : Component.translatable("container.totallyspies.jetpack");
        MenuProvider provider = new SimpleMenuProvider(
                (id, inventory, p) -> new JetpackMenu(id, inventory, sourceMode),
                title
        );
        NetworkHooks.openScreen(player, provider, buf -> {
            buf.writeBoolean(false);
            buf.writeByte(sourceMode);
        });
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPlaceContext placeContext = new BlockPlaceContext(context);
        BlockPos pos = placeContext.getClickedPos();
        if (!placeContext.canPlace()) {
            return InteractionResult.FAIL;
        }
        BlockState state = ModBlocks.JETPACK_BACKPACK.get()
                .defaultBlockState()
                .setValue(JetpackBackpackBlock.FACING, player.getDirection().getOpposite());

        if (!level.isClientSide) {
            if (!level.setBlock(pos, state, 11)) {
                return InteractionResult.FAIL;
            }
            WoohpProtectionEvents.markPlayerPlaced(level, pos);
            if (level.getBlockEntity(pos) instanceof JetpackBackpackBlockEntity be) {
                be.loadFromItemStack(context.getItemInHand());
            }
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.9F, 1.1F);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            int source = hand == InteractionHand.MAIN_HAND ? JetpackMenu.SOURCE_MAIN_HAND : JetpackMenu.SOURCE_OFF_HAND;
            openMenu(serverPlayer, stack, source);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return 0;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/jetpack_backpack_closed.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(JetpackItemRenderer.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int usedSlots = JetpackData.countStoredItems(stack);
        boolean flight = JetpackData.isFlightModeEnabled(stack);
        int seconds = (JetpackData.getFuelTicks(stack) + 19) / 20;

        tooltip.add(Component.translatable("tooltip.totallyspies.jetpack.storage", usedSlots, JetpackData.STORAGE_SLOTS)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable(
                        flight ? "tooltip.totallyspies.jetpack.flight_on" : "tooltip.totallyspies.jetpack.flight_off")
                .withStyle(flight ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.jetpack.fuel", seconds)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.totallyspies.jetpack.controls")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.jetpack.place")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
