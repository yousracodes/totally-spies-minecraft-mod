package com.totallyspies.spy;

import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import javax.imageio.ImageIO;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CustomOutfitGameTests {
    private CustomOutfitGameTests() {
    }

    @GameTest(template = "trampoline_boots_test")
    public static void importedOutfitPictureIsSavedWithThePlayer(GameTestHelper helper) {
        byte[] png = png(64);
        AgentData worn = new AgentData();
        worn.setActiveOutfit(imported("mine"), png);

        AgentData reloaded = new AgentData();
        reloaded.load(worn.save());
        helper.assertTrue(Arrays.equals(png, reloaded.getActiveCustomPng()),
                "The imported outfit picture must survive leaving and rejoining");

        AgentData copy = new AgentData();
        copy.copyFrom(worn);
        helper.assertTrue(Arrays.equals(png, copy.getActiveCustomPng()), "The picture must be copied on respawn");

        worn.setActiveOutfit(imported("other"), png(32));
        helper.assertTrue(worn.getActiveCustomPng().length == 0,
                "A rejected picture must not fall back to the picture of a different outfit");

        copy.setActiveOutfit(SpyOutfit.EMPTY, new byte[0]);
        helper.assertTrue(copy.getActiveCustomPng().length == 0 && !copy.save().contains("ActiveCustomPng"),
                "Taking the outfit off must drop the picture");
        helper.succeed();
    }

    private static SpyOutfit imported(String id) {
        return new SpyOutfit(SpySuit.NONE, OutfitOuterwear.NONE, OutfitHeadwear.NONE, OutfitColor.DEFAULT,
                true, id, CustomOutfitSlot.OUTER);
    }

    private static byte[] png(int size) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB), "png", out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }
}
