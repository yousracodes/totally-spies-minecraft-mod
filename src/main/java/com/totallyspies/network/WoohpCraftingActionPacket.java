package com.totallyspies.network;

import com.totallyspies.menu.WoohpCraftingMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Client-to-server packet for WOOHP Crafting Table actions:
 * AUTO_FILL (populate 3x3 grid from inventory), CLEAR (return grid items),
 * and PREVIEW (project selected blueprint hologram on top of the table).
 */
public final class WoohpCraftingActionPacket {
    public static final byte ACTION_AUTO_FILL = 0;
    public static final byte ACTION_CLEAR = 1;
    public static final byte ACTION_PREVIEW = 2;

    private final byte action;
    @Nullable
    private final ResourceLocation recipeId;

    public WoohpCraftingActionPacket(byte action, @Nullable ResourceLocation recipeId) {
        this.action = action;
        this.recipeId = recipeId;
    }

    public static void encode(WoohpCraftingActionPacket packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.action);
        buf.writeBoolean(packet.recipeId != null);
        if (packet.recipeId != null) {
            buf.writeResourceLocation(packet.recipeId);
        }
    }

    public static WoohpCraftingActionPacket decode(FriendlyByteBuf buf) {
        byte action = buf.readByte();
        ResourceLocation recipeId = buf.readBoolean() ? buf.readResourceLocation() : null;
        return new WoohpCraftingActionPacket(action, recipeId);
    }

    public static void handle(WoohpCraftingActionPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || !(player.containerMenu instanceof WoohpCraftingMenu menu)) {
                return;
            }
            if (packet.action == ACTION_CLEAR) {
                menu.clearGrid();
            } else if (packet.action == ACTION_AUTO_FILL && packet.recipeId != null) {
                menu.autoFillRecipe(packet.recipeId);
            } else if (packet.action == ACTION_PREVIEW && packet.recipeId != null) {
                menu.updateTablePreview(packet.recipeId);
            }
        });
        ctx.setPacketHandled(true);
    }
}
