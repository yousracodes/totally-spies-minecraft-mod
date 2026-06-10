package com.totallyspies.client;

import com.totallyspies.gui.CompowderScreen;
import net.minecraft.client.Minecraft;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openCompowderScreen() {
        Minecraft.getInstance().setScreen(new CompowderScreen());
    }
}
