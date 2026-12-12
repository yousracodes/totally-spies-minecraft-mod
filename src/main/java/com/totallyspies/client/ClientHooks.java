package com.totallyspies.client;

import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.gui.JerryBriefingScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openCompowderScreen() {
        Minecraft.getInstance().setScreen(new CompowderScreen());
    }

    public static void openCompowderScreen(BlockPos compowderPos) {
        Minecraft.getInstance().setScreen(new CompowderScreen(compowderPos));
    }

    public static void openJerryBriefingScreen(int initialTab) {
        Minecraft.getInstance().setScreen(new JerryBriefingScreen(initialTab));
    }
}
