package com.totallyspies.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SetSpySuitPacket;
import com.totallyspies.spy.SpySuit;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class CompowderScreen extends Screen {
    private static final Component TITLE = Component.literal("COMPowder OS v2.4");
    private static final ResourceLocation COMPOWDER_TEXTURE = new ResourceLocation("totallyspies", "textures/gui/compowder.png");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int TEXTURE_SIZE = 2000;
    private static final int TEXT_MAIN = 0xFFFFFFFF;
    private static final int TEXT_SOFT = 0xFFE9D7FF;
    private static final int TEXT_GREEN = 0xFF9DFF9D;
    private static final int TEXT_WARNING = 0xFFFFD56A;
    private static final int TEXT_DARK = 0xFF4B2600;

    private int guiLeft;
    private int guiTop;
    private int guiSize;
    private SpySuit selectedSpySuit = SpySuit.RED;

    private App selectedApp = App.HOME;

    public CompowderScreen() {
        super(TITLE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        calculateLayout();

        renderTexture(graphics);
        renderStatusBar(graphics);
        renderSelectedApp(graphics);
        renderLowerControls(graphics, mouseX, mouseY);
    }

    private void calculateLayout() {
        guiSize = Math.min(width - 16, height - 16);
        guiLeft = (width - guiSize) / 2;
        guiTop = (height - guiSize) / 2;
    }

    private void renderTexture(GuiGraphics graphics) {
        graphics.blit(COMPOWDER_TEXTURE, guiLeft, guiTop, guiSize, guiSize, 0.0F, 0.0F, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    private void renderStatusBar(GuiGraphics graphics) {
        int barLeft = x(520);
        int barTop = y(845);
        int barRight = x(1480);
        int barBottom = y(900);
        graphics.fill(barLeft, barTop, barRight, barBottom, 0x9906105A);

        drawScaledString(graphics, "WOOHP", x(548), y(864), TEXT_GREEN, 0.68F, true);

        String time = LocalTime.now().format(TIME_FORMAT);
        String battery = time + "  82%";
        drawScaledString(graphics, battery, x(1450) - scaledTextWidth(battery, 0.68F), y(864), TEXT_SOFT, 0.68F, true);
    }

    private void renderLowerControls(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < App.MAIN_APPS.length; i++) {
            App app = App.MAIN_APPS[i];
            TextureArea area = app.buttonArea;
            boolean active = selectedApp == app;
            boolean hovered = area.contains(this, mouseX, mouseY);
            if (active || hovered) {
                area.fill(this, graphics, active ? 0x55FFFFFF : 0x33FFFFFF);
            }
            drawCenteredScaledString(graphics, app.buttonLabel, area.centerX(this), area.y(this) + scaled(42), TEXT_DARK, 0.62F, true);
        }

        drawOrbControl(graphics, mouseX, mouseY);

        TextureArea context = TextureArea.CONTEXT;
        drawCenteredScaledString(graphics, selectedApp.contextTitle.getString(), context.centerX(this), context.y(this) + scaled(24), 0xFF10395A, 0.72F, false);
        drawCenteredScaledString(graphics, selectedApp.contextText.getString(), context.centerX(this), context.y(this) + scaled(52), 0xFF194D66, 0.62F, false);
    }

    private void drawAuxControl(GuiGraphics graphics, int mouseX, int mouseY, App app, String label) {
        TextureArea area = app.buttonArea;
        boolean active = selectedApp == app;
        boolean hovered = area.contains(this, mouseX, mouseY);
        if (active || hovered) {
            area.fill(this, graphics, active ? 0x66FFFFFF : 0x33FFFFFF);
        }
        drawCenteredScaledString(graphics, label, area.centerX(this), area.y(this) + area.height(this) + scaled(16), TEXT_SOFT, 0.62F, true);
    }

    private void drawOrbControl(GuiGraphics graphics, int mouseX, int mouseY) {
        TextureArea area = App.WOOHP_TELEPORT.buttonArea;
        boolean hovered = area.contains(this, mouseX, mouseY);
        if (hovered) {
            area.fill(this, graphics, 0x33FFFFFF);
        }
        drawCenteredScaledString(graphics, "WOOHP", x(575), y(1702), TEXT_SOFT, 0.58F, true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            App clickedApp = getClickedApp(mouseX, mouseY);
            if (clickedApp != null) {
                if (clickedApp == App.WOOHP_TELEPORT) {
                    teleportToWoohp();
                    return true;
                }
                selectedApp = clickedApp;
                return true;
            }
            if (selectedApp == App.SPY_SUIT) {
                if (TextureArea.SPY_SUIT_LEFT_ARROW.contains(this, mouseX, mouseY)) {
                    changeSpySuit(selectedSpySuit.previousForGui());
                    return true;
                }
                if (TextureArea.SPY_SUIT_RIGHT_ARROW.contains(this, mouseX, mouseY)) {
                    changeSpySuit(selectedSpySuit.nextForGui());
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private App getClickedApp(double mouseX, double mouseY) {
        for (App app : App.values()) {
            if (app.buttonArea != null && app.buttonArea.contains(this, mouseX, mouseY)) {
                return app;
            }
        }
        return null;
    }

    private void teleportToWoohp() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand("totallyspies woohp");
            onClose();
        }
    }

    private void changeSpySuit(SpySuit spySuit) {
        selectedSpySuit = spySuit;
        ModNetworking.CHANNEL.sendToServer(new SetSpySuitPacket(selectedSpySuit.getId()));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ClientSpySuitData.set(player.getUUID(), selectedSpySuit);
        }
    }

    private int x(int textureX) {
        return guiLeft + textureX * guiSize / TEXTURE_SIZE;
    }

    private int y(int textureY) {
        return guiTop + textureY * guiSize / TEXTURE_SIZE;
    }

    private int scaled(int textureLength) {
        return textureLength * guiSize / TEXTURE_SIZE;
    }

    private int scaledTextWidth(String text, float scale) {
        return Math.round(font.width(text) * scale);
    }

    private void drawScaledString(GuiGraphics graphics, String text, int drawX, int drawY, int color, float scale, boolean shadow) {
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, Math.round(drawX / scale), Math.round(drawY / scale), color, shadow);
        graphics.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics graphics, String text, int centerX, int drawY, int color, float scale, boolean shadow) {
        drawScaledString(graphics, text, centerX - scaledTextWidth(text, scale) / 2, drawY, color, scale, shadow);
    }

    private void renderSelectedApp(GuiGraphics graphics) {
        if (selectedApp == App.SPY_SUIT) {
            renderSpySuitApp(graphics);
            return;
        }

        int contentLeft = x(560);
        int contentTop = y(330);
        int titleColor = selectedApp == App.SPY_SUIT ? TEXT_WARNING : TEXT_GREEN;

        graphics.fill(x(540), y(320), x(1460), y(760), 0x66000630);
        drawScaledString(graphics, selectedApp.screenTitle, contentLeft, contentTop, titleColor, 0.9F, true);
        for (int i = 0; i < selectedApp.lines.length; i++) {
            drawScaledString(graphics, selectedApp.lines[i], contentLeft, contentTop + scaled(54 + i * 44), TEXT_MAIN, 0.75F, true);
        }

        if (selectedApp == App.HOME) {
            drawScaledString(graphics, "> Booting...", contentLeft, contentTop + scaled(54), TEXT_GREEN, 0.75F, true);
            drawScaledString(graphics, "> Connecting to WOOHP...", contentLeft, contentTop + scaled(98), TEXT_GREEN, 0.75F, true);
            drawScaledString(graphics, "> Checking Spy License...", contentLeft, contentTop + scaled(142), TEXT_GREEN, 0.75F, true);
            drawScaledString(graphics, "> Ready.", contentLeft, contentTop + scaled(186), TEXT_GREEN, 0.75F, true);
        }
    }

    private void renderSpySuitApp(GuiGraphics graphics) {
        int contentLeft = x(560);
        int contentTop = y(330);
        graphics.fill(x(540), y(320), x(1460), y(805), 0x66000630);
        drawScaledString(graphics, "SPY SUIT", contentLeft, contentTop, TEXT_WARNING, 0.9F, true);
        drawCenteredScaledString(graphics, "<", TextureArea.SPY_SUIT_LEFT_ARROW.centerX(this), TextureArea.SPY_SUIT_LEFT_ARROW.y(this) + scaled(40), TEXT_SOFT, 1.4F, true);
        drawCenteredScaledString(graphics, ">", TextureArea.SPY_SUIT_RIGHT_ARROW.centerX(this), TextureArea.SPY_SUIT_RIGHT_ARROW.y(this) + scaled(40), TEXT_SOFT, 1.4F, true);

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ClientSpySuitData.setPreviewSuit(selectedSpySuit);
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x(1000), y(740), scaled(235), x(1000) - this.width / 2.0F, y(560) - this.height / 2.0F, player);
            ClientSpySuitData.clearPreviewSuit();
        }

        drawCenteredScaledString(graphics, selectedSpySuit.getDisplayName(), x(1000), y(790), TEXT_MAIN, 0.78F, true);
        drawCenteredScaledString(graphics, "Arrows equip preview suit", x(1000), y(820), TEXT_SOFT, 0.62F, true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private enum App {
        HOME(
                "COMPowder OS",
                new String[0],
                "SYSTEM ONLINE",
                "Select an app from the keypad.",
                new TextureArea(570, 1320, 200, 150)
        ),
        MISSIONS(
                "MISSIONS",
                new String[]{"MISSION #012", "THE CRYSTAL CAPER", "Progress: [######....] 60%", "[ABANDON]        [TRACK]"},
                "MISSION CONTROL",
                "Track objectives and rewards.",
                new TextureArea(765, 1320, 155, 150)
        ),
        STYLE(
                "STYLE CENTER",
                new String[]{"Wardrobe access", "Outfit collections", "Fashion categories", "[OPEN STYLE]"},
                "STYLE CENTER",
                "Wardrobe and fashion.",
                new TextureArea(915, 1320, 160, 150)
        ),
        PROFILE(
                "AGENT PROFILE",
                new String[]{"Agent: PLAYER", "Rank: FIELD AGENT", "XP: 1450 / 2000", "Credits: 2400"},
                "PROFILE DATA",
                "Rank, XP, credits, stats.",
                new TextureArea(1075, 1320, 160, 150)
        ),
        SPY_SUIT(
                "SPY SUIT",
                new String[]{"Suit: NONE", "Status: INACTIVE", "Abilities: LOCKED", "[ACTIVATE SUIT]"},
                "SPY SUIT",
                "Mission outfit system.",
                new TextureArea(1235, 1320, 195, 150)
        ),
        WOOHP_TELEPORT(
                "WOOHP TELEPORT",
                new String[]{"Teleporting to WOOHP..."},
                "WOOHP TELEPORT",
                "Green orb sends you to WOOHP.",
                new TextureArea(405, 1540, 330, 330)
        );

        private static final App[] MAIN_APPS = {HOME, MISSIONS, STYLE, PROFILE, SPY_SUIT};

        private final String buttonLabel;
        private final String screenTitle;
        private final String[] lines;
        private final Component contextTitle;
        private final Component contextText;
        private final TextureArea buttonArea;

        App(String screenTitle, String[] lines, String contextTitle, String contextText, TextureArea buttonArea) {
            this.buttonLabel = switch (this) {
                case HOME -> "HOME";
                case MISSIONS -> "MIS";
                case STYLE -> "STYLE";
                case PROFILE -> "PROF";
                case SPY_SUIT -> "SUIT";
                case WOOHP_TELEPORT -> "WOOHP";
            };
            this.screenTitle = screenTitle;
            this.lines = lines;
            this.contextTitle = Component.literal(contextTitle);
            this.contextText = Component.literal(contextText);
            this.buttonArea = buttonArea;
        }
    }

    private static class TextureArea {
        private static final TextureArea CONTEXT = new TextureArea(700, 1520, 720, 100);
        private static final TextureArea SPY_SUIT_LEFT_ARROW = new TextureArea(635, 520, 120, 170);
        private static final TextureArea SPY_SUIT_RIGHT_ARROW = new TextureArea(1245, 520, 120, 170);

        private final int textureX;
        private final int textureY;
        private final int textureWidth;
        private final int textureHeight;

        private TextureArea(int textureX, int textureY, int textureWidth, int textureHeight) {
            this.textureX = textureX;
            this.textureY = textureY;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
        }

        private int x(CompowderScreen screen) {
            return screen.x(textureX);
        }

        private int y(CompowderScreen screen) {
            return screen.y(textureY);
        }

        private int width(CompowderScreen screen) {
            return screen.scaled(textureWidth);
        }

        private int height(CompowderScreen screen) {
            return screen.scaled(textureHeight);
        }

        private int centerX(CompowderScreen screen) {
            return x(screen) + width(screen) / 2;
        }

        private boolean contains(CompowderScreen screen, double mouseX, double mouseY) {
            return mouseX >= x(screen) && mouseX < x(screen) + width(screen) && mouseY >= y(screen) && mouseY < y(screen) + height(screen);
        }

        private void fill(CompowderScreen screen, GuiGraphics graphics, int color) {
            graphics.fill(x(screen), y(screen), x(screen) + width(screen), y(screen) + height(screen), color);
        }
    }
}
