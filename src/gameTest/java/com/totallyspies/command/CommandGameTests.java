package com.totallyspies.command;

import com.mojang.brigadier.tree.CommandNode;
import com.totallyspies.TotallySpies;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CommandGameTests {
    private CommandGameTests() {
    }

    @GameTest(template = "trampoline_boots_test")
    public static void xpCommandIsForOperatorsOnly(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandNode<CommandSourceStack> root = server.getCommands().getDispatcher().getRoot().getChild(TotallySpies.MOD_ID);
        CommandNode<CommandSourceStack> xp = root.getChild("xp");
        CommandSourceStack source = server.createCommandSourceStack();
        CommandSourceStack regularPlayer = source.withPermission(0);

        helper.assertFalse(xp.canUse(regularPlayer), "Regular players must not be able to give themselves Agent XP");
        helper.assertTrue(xp.canUse(source.withPermission(2)), "Operators must be able to give Agent XP");
        helper.assertTrue(root.canUse(regularPlayer) && root.getChild("woohp").canUse(regularPlayer),
                "Regular players must keep the WOOHP teleport command");
        helper.succeed();
    }
}
