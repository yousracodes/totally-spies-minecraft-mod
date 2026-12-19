package com.totallyspies.client;

import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.gui.DressingPodScreen;
import com.totallyspies.gui.JerryBriefingScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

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

    public static void openDressingPodScreen(BlockPos controllerPos, Direction facing) {
        Minecraft.getInstance().setScreen(new DressingPodScreen(controllerPos, facing));
    }
}
