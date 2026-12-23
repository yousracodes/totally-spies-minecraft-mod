package com.totallyspies.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.totallyspies.TotallySpies;
import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.item.BananaClipBoomerangItem;
import com.totallyspies.item.CatFightGloveItem;
import com.totallyspies.item.DynamiteExplodingDiamondEarringsItem;
import com.totallyspies.item.FauxSnakeskinParachutePurseItem;
import com.totallyspies.item.GemstoneCuttingRingItem;
import com.totallyspies.item.EjectabeaBraceletItem;
import com.totallyspies.item.TitaniumSpiderWebItem;
import com.totallyspies.item.GrapplingHookItem;
import com.totallyspies.item.HologramProjectingMoodRingItem;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.item.JetpackData;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.item.lasergadget.ButterflyLaserEmittingPendantItem;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.UseWheelGadgetPacket;
import com.totallyspies.registry.ModItems;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the Totally Spies Gadget Wheel (default Tab to choose an active worn gadget)
 * and the Use Active Gadget keybind (default C to fire/toggle/open the selected gadget),
 * plus a compact HUD badge showing which gadget is currently armed on C.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class GadgetWheelClientEvents {
    public static final KeyMapping KEY_GADGET_WHEEL = new KeyMapping(
            "key.totallyspies.gadget_wheel",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_TAB,
            "key.categories.totallyspies"
    );

    public static final KeyMapping KEY_USE_ACTIVE_GADGET = new KeyMapping(
            "key.totallyspies.use_active_gadget",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "key.categories.totallyspies"
    );

    public enum GadgetId {
        GRAPPLING_HOOK,
        HOLOGRAM_RING,
        EJECTABEA_BRACELET,
        TITANIUM_SPIDER_WEB,
        IRON_FIST,
        JETPACK_FLIGHT,
        JETPACK_BACKPACK,
        CAT_FIGHT_GLOVE,
        BANANA_CLIP_BOOMERANG,
        DYNAMITE_EXPLODING_DIAMOND_EARRINGS,
        BUTTERFLY_LASER_EMITTING_PENDANT,
        FAUX_SNAKESKIN_PARACHUTE_PURSE,
        GEMSTONE_CUTTING_RING,
        COMPOWDER
    }

    public record WheelEntry(
            GadgetId id,
            ItemStack icon,
            @Nullable Item cooldownItem,
            Component label,
            Component actionHint,
            int accentRgb
    ) {
    }

    @Nullable
    private static GadgetId selectedGadget;
    private static int selectBannerTicks;
    private static boolean holdingGrappleAim;
    private static boolean holdingPendantLaser;
    private static int pendantLaserTickCounter;
    private static boolean holdingGemLaser;
    private static int gemLaserTickCounter;
    @Nullable
    private static WheelEntry cachedActiveEntry;
    private static int activeEntryRefreshCooldown;

    private GadgetWheelClientEvents() {
    }

    public static boolean isHoldingGrappleAim() {
        return holdingGrappleAim;
    }

    public static boolean isHoldingPendantLaser() {
        return holdingPendantLaser;
    }

    public static boolean isHoldingGemLaser() {
        return holdingGemLaser;
    }

    private static boolean isKeyHeld(Minecraft mc, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        long window = mc.getWindow().getWindow();
        if (key.getType() == InputConstants.Type.KEYSYM) {
            return InputConstants.isKeyDown(window, key.getValue());
        }
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return false;
    }

    @Nullable
    public static GadgetId getSelectedGadget() {
        return selectedGadget;
    }

    public static void selectGadget(Minecraft mc, WheelEntry entry) {
        selectedGadget = entry.id();
        cachedActiveEntry = entry;
        activeEntryRefreshCooldown = 5;
        selectBannerTicks = 45;
        if (mc.player != null && mc.level != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 0.45F, 1.35F, false);
        }
    }

    public static List<WheelEntry> getAvailableGadgets(Player player) {
        List<WheelEntry> entries = new ArrayList<>();

        if (GrapplingHookItem.hasBeltAvailable(player)) {
            ItemStack icon = GrapplingHookItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.GRAPPLING_HOOK.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.GRAPPLING_HOOK,
                    icon,
                    ModItems.GRAPPLING_HOOK.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.grappling_hook"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.fire_grapple"),
                    0x58B4FF
            ));
        }

        if (HologramProjectingMoodRingItem.hasRingAvailable(player)) {
            ItemStack icon = HologramProjectingMoodRingItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.HOLOGRAM_RING,
                    icon,
                    ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.mood_ring"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.project_hologram"),
                    0x5AE6FF
            ));
        }

        if (EjectabeaBraceletItem.hasBraceletAvailable(player)) {
            ItemStack icon = EjectabeaBraceletItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.EJECTABEA_BRACELET.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.EJECTABEA_BRACELET,
                    icon,
                    ModItems.EJECTABEA_BRACELET.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.ejectabea_bracelet"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.release_marbles"),
                    0xFF4D6D
            ));
        }

        if (TitaniumSpiderWebItem.hasBraceletAvailable(player)) {
            ItemStack icon = TitaniumSpiderWebItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.TITANIUM_SPIDER_WEB.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.TITANIUM_SPIDER_WEB,
                    icon,
                    ModItems.TITANIUM_SPIDER_WEB.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.titanium_spider_web"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.fire_web"),
                    0xD67BFF
            ));
        }

        if (IronFistItem.hasFistAvailable(player)) {
            ItemStack icon = IronFistItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.IRON_FIST.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.IRON_FIST,
                    icon,
                    ModItems.IRON_FIST.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.iron_fist"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.launch_punch"),
                    0xFF9E44
            ));
        }

        ItemStack wornJetpack = JetpackItem.getWornStack(player);
        if (!wornJetpack.isEmpty()) {
            boolean flightOn = JetpackData.isFlightModeEnabled(wornJetpack);
            entries.add(new WheelEntry(
                    GadgetId.JETPACK_FLIGHT,
                    wornJetpack,
                    ModItems.JETPACK.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.jetpack_flight"),
                    Component.translatable(flightOn
                            ? "gui.totallyspies.gadget_wheel.action.flight_disable"
                            : "gui.totallyspies.gadget_wheel.action.flight_enable"),
                    0xFF66CC
            ));
            entries.add(new WheelEntry(
                    GadgetId.JETPACK_BACKPACK,
                    wornJetpack,
                    null,
                    Component.translatable("gui.totallyspies.gadget_wheel.jetpack_bag"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.open_bag"),
                    0xD966FF
            ));
        }

        ItemStack catGlove = CatFightGloveItem.findAvailableStack(player);
        if (!catGlove.isEmpty()) {
            boolean extended = CatFightGloveItem.areClawsExtended(catGlove);
            entries.add(new WheelEntry(
                    GadgetId.CAT_FIGHT_GLOVE,
                    catGlove,
                    null,
                    Component.translatable("gui.totallyspies.gadget_wheel.cat_fight_glove"),
                    Component.translatable(extended
                            ? "gui.totallyspies.gadget_wheel.action.retract_claws"
                            : "gui.totallyspies.gadget_wheel.action.extend_claws"),
                    0xC678FF
            ));
        }

        if (BananaClipBoomerangItem.hasBoomerangAvailable(player)) {
            ItemStack icon = BananaClipBoomerangItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.BANANA_CLIP_BOOMERANG.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.BANANA_CLIP_BOOMERANG,
                    icon,
                    ModItems.BANANA_CLIP_BOOMERANG.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.banana_clip_boomerang"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.throw_boomerang"),
                    0xFFE034
            ));
        }

        if (DynamiteExplodingDiamondEarringsItem.hasEarringsAvailable(player)) {
            ItemStack icon = DynamiteExplodingDiamondEarringsItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.DYNAMITE_EXPLODING_DIAMOND_EARRINGS,
                    icon,
                    ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.dynamite_exploding_diamond_earrings"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.throw_earring"),
                    0x4CE4FF
            ));
        }

        if (ButterflyLaserEmittingPendantItem.hasPendantAvailable(player)) {
            ItemStack icon = ButterflyLaserEmittingPendantItem.getWornStack(player);
            if (icon.isEmpty()) {
                icon = new ItemStack(ModItems.BUTTERFLY_LASER_EMITTING_PENDANT.get());
            }
            entries.add(new WheelEntry(
                    GadgetId.BUTTERFLY_LASER_EMITTING_PENDANT,
                    icon,
                    ModItems.BUTTERFLY_LASER_EMITTING_PENDANT.get(),
                    Component.translatable("gui.totallyspies.gadget_wheel.butterfly_laser_emitting_pendant"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.fire_laser"),
                    0xFF3333
            ));
        }

        ItemStack gemRing = GemstoneCuttingRingItem.getWornStack(player);
        if (!gemRing.isEmpty()) {
            entries.add(new WheelEntry(
                    GadgetId.GEMSTONE_CUTTING_RING,
                    gemRing,
                    null,
                    Component.translatable("gui.totallyspies.gadget_wheel.gemstone_cutting_ring"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.laser_cut"),
                    0xA855F7
            ));
        }

        ItemStack parachutePurse = FauxSnakeskinParachutePurseItem.getWornStack(player);
        if (!parachutePurse.isEmpty()) {
            boolean open = FauxSnakeskinParachutePurseItem.isDeployed(parachutePurse);
            entries.add(new WheelEntry(
                    GadgetId.FAUX_SNAKESKIN_PARACHUTE_PURSE,
                    parachutePurse,
                    null,
                    Component.translatable("gui.totallyspies.gadget_wheel.parachute_purse"),
                    Component.translatable(open
                            ? "gui.totallyspies.gadget_wheel.action.close_parachute"
                            : "gui.totallyspies.gadget_wheel.action.open_parachute"),
                    0x8FC63F
            ));
        }

        if (WoohpTeleportService.hasCompowder(player)) {
            entries.add(new WheelEntry(
                    GadgetId.COMPOWDER,
                    new ItemStack(ModItems.COMPOWDER.get()),
                    null,
                    Component.translatable("gui.totallyspies.gadget_wheel.compowder"),
                    Component.translatable("gui.totallyspies.gadget_wheel.action.open_compowder"),
                    0xFF5CA8
            ));
        }

        return entries;
    }

    @Nullable
    public static WheelEntry resolveActiveEntry(Player player) {
        List<WheelEntry> available = getAvailableGadgets(player);
        if (available.isEmpty()) {
            return null;
        }
        if (selectedGadget != null) {
            for (WheelEntry entry : available) {
                if (entry.id() == selectedGadget) {
                    return entry;
                }
            }
        }
        // Default to the first available worn/equipped gadget if none selected yet
        return available.get(0);
    }

    private static void triggerEntry(Minecraft mc, Player player, WheelEntry entry) {
        switch (entry.id()) {
            case GRAPPLING_HOOK -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.GRAPPLING_HOOK));
            case HOLOGRAM_RING -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.HOLOGRAM_RING));
            case EJECTABEA_BRACELET -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.EJECTABEA_BRACELET));
            case TITANIUM_SPIDER_WEB -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.TITANIUM_SPIDER_WEB));
            case IRON_FIST -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.IRON_FIST));
            case JETPACK_FLIGHT -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.JETPACK_FLIGHT));
            case JETPACK_BACKPACK -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.JETPACK_BACKPACK));
            case CAT_FIGHT_GLOVE -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.CAT_FIGHT_GLOVE));
            case BANANA_CLIP_BOOMERANG -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.BANANA_CLIP_BOOMERANG));
            case DYNAMITE_EXPLODING_DIAMOND_EARRINGS -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.DYNAMITE_EXPLODING_DIAMOND_EARRINGS));
            case BUTTERFLY_LASER_EMITTING_PENDANT -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.BUTTERFLY_LASER_EMITTING_PENDANT));
            case FAUX_SNAKESKIN_PARACHUTE_PURSE -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.FAUX_SNAKESKIN_PARACHUTE_PURSE));
            case GEMSTONE_CUTTING_RING -> ModNetworking.CHANNEL.sendToServer(
                    new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.GEMSTONE_CUTTING_RING));
            case COMPOWDER -> {
                if (mc.level != null) {
                    mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.55F, 1.45F, false);
                }
                ModNetworking.CHANNEL.sendToServer(
                        new CompowderActionPacket(CompowderActionPacket.Action.OPEN_SYNC));
                mc.setScreen(new CompowderScreen());
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (selectBannerTicks > 0) {
            selectBannerTicks--;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            holdingGrappleAim = false;
            holdingPendantLaser = false;
            pendantLaserTickCounter = 0;
            holdingGemLaser = false;
            gemLaserTickCounter = 0;
            cachedActiveEntry = null;
            activeEntryRefreshCooldown = 0;
            return;
        }

        // Cache active wheel entry every 5 ticks so per-frame HUD never scans inventory/Curios or allocates Components
        if (activeEntryRefreshCooldown <= 0) {
            cachedActiveEntry = resolveActiveEntry(mc.player);
            activeEntryRefreshCooldown = 5;
        } else {
            activeEntryRefreshCooldown--;
        }

        // If the player is holding C to aim the Grappling Hook Belt, launch when they release C
        if (holdingGrappleAim) {
            if (mc.screen != null || !mc.player.isAlive() || mc.player.isSpectator()
                    || !GrapplingHookItem.hasBeltAvailable(mc.player)) {
                holdingGrappleAim = false;
            } else if (!isKeyHeld(mc, KEY_USE_ACTIVE_GADGET)) {
                holdingGrappleAim = false;
                if (!mc.player.getCooldowns().isOnCooldown(ModItems.GRAPPLING_HOOK.get())) {
                    ModNetworking.CHANNEL.sendToServer(
                            new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.GRAPPLING_HOOK));
                }
            }
        }

        if (holdingPendantLaser) {
            if (mc.screen != null || !mc.player.isAlive() || mc.player.isSpectator()
                    || !ButterflyLaserEmittingPendantItem.hasPendantAvailable(mc.player)
                    || !isKeyHeld(mc, KEY_USE_ACTIVE_GADGET)) {
                holdingPendantLaser = false;
                pendantLaserTickCounter = 0;
            } else {
                pendantLaserTickCounter++;
                if (pendantLaserTickCounter % 4 == 0) {
                    ModNetworking.CHANNEL.sendToServer(
                            new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.BUTTERFLY_LASER_EMITTING_PENDANT));
                }
            }
        }

        if (holdingGemLaser) {
            if (mc.screen != null || !mc.player.isAlive() || mc.player.isSpectator()
                    || !GemstoneCuttingRingItem.isWearing(mc.player)
                    || !isKeyHeld(mc, KEY_USE_ACTIVE_GADGET)) {
                holdingGemLaser = false;
                gemLaserTickCounter = 0;
            } else {
                gemLaserTickCounter++;
                if (gemLaserTickCounter % 2 == 0) {
                    ModNetworking.CHANNEL.sendToServer(
                            new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.GEMSTONE_CUTTING_RING));
                }
            }
        }

        if (mc.screen != null) {
            return;
        }
        while (KEY_GADGET_WHEEL.consumeClick()) {
            holdingGrappleAim = false;
            holdingPendantLaser = false;
            pendantLaserTickCounter = 0;
            holdingGemLaser = false;
            gemLaserTickCounter = 0;
            mc.setScreen(new GadgetWheelScreen());
        }
        while (KEY_USE_ACTIVE_GADGET.consumeClick()) {
            WheelEntry active = resolveActiveEntry(mc.player);
            cachedActiveEntry = active;
            activeEntryRefreshCooldown = 5;
            if (active != null) {
                selectedGadget = active.id();
                if (active.id() == GadgetId.GRAPPLING_HOOK) {
                    if (!mc.player.getCooldowns().isOnCooldown(ModItems.GRAPPLING_HOOK.get())) {
                        holdingGrappleAim = true;
                    }
                } else if (active.id() == GadgetId.BUTTERFLY_LASER_EMITTING_PENDANT) {
                    holdingPendantLaser = true;
                    pendantLaserTickCounter = 0;
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.45F, 1.8F, false);
                    ModNetworking.CHANNEL.sendToServer(
                            new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.BUTTERFLY_LASER_EMITTING_PENDANT));
                } else if (active.id() == GadgetId.GEMSTONE_CUTTING_RING) {
                    if (!holdingGemLaser) {
                        holdingGemLaser = true;
                        gemLaserTickCounter = 0;
                        mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F, 1.9F, false);
                        ModNetworking.CHANNEL.sendToServer(
                                new UseWheelGadgetPacket(UseWheelGadgetPacket.GadgetAction.GEMSTONE_CUTTING_RING));
                    }
                } else {
                    triggerEntry(mc, mc.player, active);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderHud(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        WheelEntry active = cachedActiveEntry;
        if (active == null) {
            return;
        }

        GuiGraphics gui = event.getGuiGraphics();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        // Compact WOOHP active-gadget slot just to the right of the hotbar
        int boxSize = 22;
        int x = sw / 2 + 98;
        int y = sh - 22;

        int border = 0xCC000000 | active.accentRgb();
        gui.fill(x - 1, y - 1, x + boxSize + 1, y + boxSize + 1, border);
        gui.fill(x, y, x + boxSize, y + boxSize, 0xC4160E28);

        gui.renderItem(active.icon(), x + 3, y + 3);

        // Cooldown bar across the bottom of the slot
        if (active.cooldownItem() != null) {
            float cd = player.getCooldowns().getCooldownPercent(active.cooldownItem(), event.getPartialTick());
            if (cd > 0.0F) {
                int barW = Math.round((boxSize - 2) * cd);
                gui.fill(x + 1, y + boxSize - 3, x + boxSize - 1, y + boxSize - 1, 0xAA000000);
                gui.fill(x + 1, y + boxSize - 3, x + 1 + barW, y + boxSize - 1, 0xFF5CE1FF);
            }
        }

        // Tiny keybind badge in top-right corner of the slot (e.g. "C")
        String keyText = KEY_USE_ACTIVE_GADGET.getTranslatedKeyMessage().getString().toUpperCase();
        if (keyText.length() > 3) {
            keyText = keyText.substring(0, 3);
        }
        gui.drawString(mc.font, keyText, x + boxSize - mc.font.width(keyText) - 1, y + 1, 0xFFFFFFFF, true);

        // Briefly show the selected gadget name above the slot when switched
        if (selectBannerTicks > 0) {
            String name = active.label().getString();
            gui.drawString(mc.font, name, x, y - 11, 0xFF000000 | active.accentRgb(), true);
        }
    }
}
