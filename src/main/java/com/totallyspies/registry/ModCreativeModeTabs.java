package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TotallySpies.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TOTALLY_SPIES_TAB = CREATIVE_MODE_TABS.register(
            "totally_spies",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(Items.SPYGLASS))
                    .title(Component.translatable("creativetab.totallyspies.totally_spies"))
                    .displayItems((parameters, output) -> {
                    })
                    .build()
    );

    private ModCreativeModeTabs() {
    }

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
