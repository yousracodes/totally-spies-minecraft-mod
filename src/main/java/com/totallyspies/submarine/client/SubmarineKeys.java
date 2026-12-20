package com.totallyspies.submarine.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** W/S/A/D and Space reuse the vanilla movement keys; Shift (vanilla dismount) leaves the chair. */
public final class SubmarineKeys {
    public static final String CATEGORY = "key.categories.totallyspies";
    public static final KeyMapping DESCEND = new KeyMapping("key.totallyspies.submarine_descend", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, CATEGORY);
    public static final KeyMapping HEADLIGHTS = new KeyMapping("key.totallyspies.submarine_headlights", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);

    private SubmarineKeys() {}
}
