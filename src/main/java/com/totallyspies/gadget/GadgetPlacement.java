package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.GadgetDisplayBlock;
import com.totallyspies.blockentity.GadgetDisplayBlockEntity;
import com.totallyspies.entity.HairbrushGrappleEntity;
import com.totallyspies.item.AllWeatherUmbrellaItem;
import com.totallyspies.item.HairbrushItem;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

/**
 * Sneak + right-click the top of a block to set a 3D gadget down as a {@link GadgetDisplayBlock}.
 * Gadgets with their own block or vehicle entity (jetpack, compowder, hoverboard...) handle placement themselves.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class GadgetPlacement {
    // Item model bounds in pixels (min x/y/z, size x/y/z), then the longest side once placed
    private static final Map<String, Pose> POSES = Map.ofEntries(
            Map.entry("all_weather_umbrella", lying(6.1F, -1.2F, 6.0F, 5.5F, 23.7F, 3.9F, 16.0F)),
            Map.entry("turbo_shovel", lying(3.0F, -3.5F, 6.5F, 10.0F, 25.0F, 3.1F, 16.0F)),
            Map.entry("hairbrush", lying(4.0F, 0.0F, 5.0F, 9.0F, 16.0F, 4.5F, 11.0F)),
            Map.entry("anti_gravity_propulsion_ring", facingSouth(1.3F, 0.5F, 5.8F, 13.4F, 13.7F, 4.4F, 6.0F)),
            Map.entry("flashlight_ring", facingSouth(2.0F, 0.5F, 5.5F, 12.0F, 13.3F, 5.0F, 6.0F)),
            Map.entry("gemstone_cutting_ring", facingSouth(2.0F, 0.5F, 5.2F, 12.0F, 14.9F, 5.6F, 6.0F)),
            Map.entry("hologram_projecting_mood_ring", facingSouth(2.0F, 0.5F, 5.5F, 12.0F, 12.7F, 5.0F, 6.0F)),
            Map.entry("butterfly_laser_emitting_pendant", facingSouth(1.5F, 4.2F, 6.2F, 13.0F, 7.6F, 3.6F, 8.0F)),
            Map.entry("faux_snakeskin_parachute_purse", facingSouth(2.0F, 2.0F, 4.5F, 12.0F, 12.0F, 6.3F, 12.0F)),
            Map.entry("binoculars", facingNorth(1.3F, 5.5F, 3.8F, 13.4F, 5.9F, 8.4F, 9.0F)),
            Map.entry("giant_soap_bubble_balloon", facingNorth(2.5F, 1.2F, 4.7F, 12.5F, 14.0F, 6.6F, 12.0F)),
            Map.entry("hair_dryer", facingNorth(0.2F, 0.2F, 4.3F, 15.2F, 12.4F, 7.4F, 11.0F)),
            Map.entry("headband_illuminator", facingNorth(1.2F, 7.4F, 0.4F, 13.6F, 4.0F, 14.4F, 10.0F)),
            Map.entry("gogo_boot_figure_skate", facingNorth(5.2F, 0.3F, -0.3F, 5.6F, 13.9F, 15.6F, 13.0F)),
            Map.entry("red_gogo_boot_figure_skate", facingNorth(5.2F, 0.3F, -0.3F, 5.6F, 13.9F, 15.6F, 13.0F)),
            Map.entry("yellow_gogo_boot_figure_skate", facingNorth(5.2F, 0.3F, -0.3F, 5.6F, 13.9F, 15.6F, 13.0F)),
            // These two are drawn by code, so the bounds include the transforms in their item renderers
            Map.entry("upwati", facingNorth(1.9F, 1.6F, 2.8F, 12.2F, 11.9F, 12.1F, 13.0F)),
            Map.entry("x_ray_glasses", facingNorth(2.5F, 6.5F, 1.6F, 11.0F, 3.7F, 8.8F, 9.0F))
    );

    private GadgetPlacement() {
    }

    /** How a gadget's item model is scaled and turned when it rests in the world. */
    public record Pose(float minX, float minY, float minZ, float sizeX, float sizeY, float sizeZ,
                       float scale, boolean lying, boolean frontIsNorth) {
        public float width() {
            return sizeX * scale;
        }

        public float height() {
            return (lying ? sizeZ : sizeY) * scale;
        }

        public float depth() {
            return (lying ? sizeY : sizeZ) * scale;
        }
    }

    private static Pose pose(float x, float y, float z, float sx, float sy, float sz, float longest,
                             boolean lying, boolean north) {
        return new Pose(x, y, z, sx, sy, sz, longest / Math.max(sx, Math.max(sy, sz)), lying, north);
    }

    private static Pose lying(float x, float y, float z, float sx, float sy, float sz, float longest) {
        return pose(x, y, z, sx, sy, sz, longest, true, false);
    }

    private static Pose facingSouth(float x, float y, float z, float sx, float sy, float sz, float longest) {
        return pose(x, y, z, sx, sy, sz, longest, false, false);
    }

    private static Pose facingNorth(float x, float y, float z, float sx, float sy, float sz, float longest) {
        return pose(x, y, z, sx, sy, sz, longest, false, true);
    }

    public static Set<String> placeableIds() {
        return POSES.keySet();
    }

    @Nullable
    public static Pose poseFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && TotallySpies.MOD_ID.equals(id.getNamespace()) ? POSES.get(id.getPath()) : null;
    }

    // Low priority so handlers that block the click (e.g. a vehicle hull in the way) win
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isShiftKeyDown() || player.isSpectator() || poseFor(stack) == null || isBusy(player, stack)) {
            return;
        }
        if (place(player, stack, event.getPos(), event.getFace())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    /** Gadgets whose sneak-click currently means something else: energy pulse, or letting go of the hook. */
    private static boolean isBusy(Player player, ItemStack stack) {
        return stack.getItem() instanceof AllWeatherUmbrellaItem && AllWeatherUmbrellaItem.isActive(stack)
                || stack.getItem() instanceof HairbrushItem && HairbrushGrappleEntity.getActiveHook(player) != null;
    }

    private static boolean place(Player player, ItemStack stack, BlockPos clicked, @Nullable Direction face) {
        Level level = player.level();
        BlockPos pos = clicked;
        if (!level.getBlockState(clicked).canBeReplaced()) {
            // Only the top face places, so sneak actions still work against walls and in the air
            if (face != Direction.UP) {
                return false;
            }
            pos = clicked.above();
        }
        BlockState state = ModBlocks.GADGET_DISPLAY.get().defaultBlockState()
                .setValue(GadgetDisplayBlock.FACING, player.getDirection().getOpposite());
        if (!level.isInWorldBounds(pos) || !level.getBlockState(pos).canBeReplaced()
                || !player.mayUseItemAt(pos, Direction.UP, stack)
                || !level.isUnobstructed(state, pos, CollisionContext.of(player))) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }
        if (!level.setBlock(pos, state, Block.UPDATE_ALL)
                || !(level.getBlockEntity(pos) instanceof GadgetDisplayBlockEntity display)) {
            return false;
        }
        display.setGadget(stack.copyWithCount(1));
        WoohpProtectionEvents.markPlayerPlaced(level, pos);
        level.playSound(null, pos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }
}
