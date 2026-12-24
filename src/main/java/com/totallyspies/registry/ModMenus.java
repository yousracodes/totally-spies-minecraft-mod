package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.menu.AntigravityMotorcycleMenu;
import com.totallyspies.menu.HoverboardMenu;
import com.totallyspies.menu.JetpackMenu;
import com.totallyspies.menu.WoohpCraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, TotallySpies.MOD_ID);
    public static final RegistryObject<MenuType<HoverboardMenu>> HOVERBOARD = MENUS.register(
            "hoverboard", () -> IForgeMenuType.create(HoverboardMenu::new));
    public static final RegistryObject<MenuType<AntigravityMotorcycleMenu>> ANTIGRAVITY_MOTORCYCLE = MENUS.register(
            "antigravity_motorcycle", () -> IForgeMenuType.create(AntigravityMotorcycleMenu::new));
    public static final RegistryObject<MenuType<JetpackMenu>> JETPACK = MENUS.register(
            "jetpack", () -> IForgeMenuType.create(JetpackMenu::new));
    public static final RegistryObject<MenuType<WoohpCraftingMenu>> WOOHP_CRAFTING = MENUS.register(
            "woohp_crafting", () -> IForgeMenuType.create(WoohpCraftingMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
