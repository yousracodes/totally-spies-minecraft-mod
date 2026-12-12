package com.totallyspies.client;

import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.gui.JerryBriefingScreen;
import net.minecraft.client.Minecraft;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openCompowderScreen() {
        Minecraft.getInstance().setScreen(new CompowderScreen());
    }

    public static void openJerryBriefingScreen(int initialTab) {
        Minecraft.getInstance().setScreen(new JerryBriefingScreen(initialTab));
    }
}
