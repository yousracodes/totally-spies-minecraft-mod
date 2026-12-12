package com.totallyspies.network;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.ClientCommsData;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompowderCommsGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private CompowderCommsGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void deliversDirectMessageBetweenTwoPlayers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();

        RecordingServerPlayer clover = new RecordingServerPlayer(server, level, "Clover");
        RecordingServerPlayer sam = new RecordingServerPlayer(server, level, "Sam");

        // Verify packet encode/decode round-trip first
        FriendlyByteBuf sendBuf = new FriendlyByteBuf(Unpooled.buffer());
        SendCompowderMessagePacket outbound = new SendCompowderMessagePacket(sam.getUUID(), "  Meet at WOOHP HQ!  ");
        SendCompowderMessagePacket.encode(outbound, sendBuf);
        SendCompowderMessagePacket decodedSend = SendCompowderMessagePacket.decode(sendBuf);
        helper.assertTrue(decodedSend.targetPlayerId().equals(sam.getUUID()), "Decoded target UUID must match Sam");
        helper.assertTrue("  Meet at WOOHP HQ!  ".equals(decodedSend.message()), "Decoded message payload must match");

        // Deliver direct message on server
        CompowderCommsService.DeliveryResult result = CompowderCommsService.deliverDirect(
                clover, sam, decodedSend.message(), false);
        helper.assertTrue(result == CompowderCommsService.DeliveryResult.DELIVERED,
                "Message delivery between two online players must succeed");

        helper.assertTrue(clover.systemMessages.size() == 1, "Sender must receive 1 confirmation message");
        helper.assertTrue("[WOOHP -> Sam] Meet at WOOHP HQ!".equals(clover.systemMessages.get(0)),
                "Unexpected sender echo: " + clover.systemMessages.get(0));

        helper.assertTrue(sam.systemMessages.size() == 1, "Receiver must receive 1 incoming message");
        helper.assertTrue("[WOOHP <- Clover] Meet at WOOHP HQ!".equals(sam.systemMessages.get(0)),
                "Unexpected receiver text: " + sam.systemMessages.get(0));

        // Verify clientbound receive packet encode/decode round-trip
        FriendlyByteBuf recvBuf = new FriendlyByteBuf(Unpooled.buffer());
        ReceiveCompowderMessagePacket inbound = new ReceiveCompowderMessagePacket(
                clover.getUUID(), "Clover", sam.getUUID(), "Sam", "Meet at WOOHP HQ!", true);
        ReceiveCompowderMessagePacket.encode(inbound, recvBuf);
        ReceiveCompowderMessagePacket decodedRecv = ReceiveCompowderMessagePacket.decode(recvBuf);
        helper.assertTrue(decodedRecv.senderId().equals(clover.getUUID())
                        && decodedRecv.targetId().equals(sam.getUUID())
                        && "Clover".equals(decodedRecv.senderName())
                        && "Sam".equals(decodedRecv.targetName())
                        && "Meet at WOOHP HQ!".equals(decodedRecv.message())
                        && decodedRecv.incoming(),
                "ReceiveCompowderMessagePacket round-trip must preserve all fields");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void validatesBlankLongAndOfflineMessages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();

        RecordingServerPlayer clover = new RecordingServerPlayer(server, level, "Clover");
        RecordingServerPlayer alex = new RecordingServerPlayer(server, level, "Alex");

        // 1. Blank / whitespace-only message is rejected
        CompowderCommsService.DeliveryResult emptyRes = CompowderCommsService.deliverDirect(clover, alex, "   ", false);
        helper.assertTrue(emptyRes == CompowderCommsService.DeliveryResult.EMPTY_MESSAGE,
                "Whitespace-only message must be rejected");
        helper.assertTrue(clover.systemMessages.isEmpty() && alex.systemMessages.isEmpty(),
                "Blank message must not send any chat lines");

        // 2. Overlong message is safely truncated to MAX_MESSAGE_LENGTH (160)
        String longText = "A".repeat(220);
        CompowderCommsService.DeliveryResult longRes = CompowderCommsService.deliverDirect(clover, alex, longText, false);
        helper.assertTrue(longRes == CompowderCommsService.DeliveryResult.DELIVERED,
                "Overlong message should be truncated and delivered");
        String expectedTruncated = "[WOOHP <- Clover] " + "A".repeat(SendCompowderMessagePacket.MAX_MESSAGE_LENGTH);
        helper.assertTrue(alex.systemMessages.size() == 1 && expectedTruncated.equals(alex.systemMessages.get(0)),
                "Receiver should get truncated 160-char message");

        // 3. Unknown / offline UUID returns TARGET_OFFLINE and alerts sender
        CompowderCommsService.DeliveryResult offlineRes = CompowderCommsService.sendToPlayerId(
                clover, UUID.randomUUID(), "Are you there?");
        helper.assertTrue(offlineRes == CompowderCommsService.DeliveryResult.TARGET_OFFLINE,
                "Messaging an offline UUID must return TARGET_OFFLINE");
        helper.assertTrue(clover.actionBarMessages.stream().anyMatch(m -> m.contains("offline")),
                "Sender must be notified when target agent is offline");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tracksPerPlayerConversationsAndUnreadBadges(GameTestHelper helper) {
        ClientCommsData.clear();
        UUID cloverId = UUID.randomUUID();
        UUID samId = UUID.randomUUID();
        UUID alexId = UUID.randomUUID();

        ClientCommsData.addMessage(samId, "Sam", cloverId, "Clover", "Ready for mission?", true);
        ClientCommsData.addMessage(cloverId, "Clover", samId, "Sam", "On my way!", false);
        ClientCommsData.addMessage(alexId, "Alex", cloverId, "Clover", "Bringing the jetpack!", true);

        helper.assertTrue(ClientCommsData.getUnreadCount() == 2, "Total unread count must be 2");
        helper.assertTrue(ClientCommsData.getUnreadCountFrom(samId) == 1, "Sam unread count must be 1");
        helper.assertTrue(ClientCommsData.getUnreadCountFrom(alexId) == 1, "Alex unread count must be 1");
        helper.assertTrue(ClientCommsData.getMessagesFor(samId).size() == 2, "Sam conversation must have 2 messages");
        helper.assertTrue(ClientCommsData.getMessagesFor(alexId).size() == 1, "Alex conversation must have 1 message");

        ClientCommsData.markReadFor(samId);
        helper.assertTrue(ClientCommsData.getUnreadCountFrom(samId) == 0, "Sam unread count must clear after reading");
        helper.assertTrue(ClientCommsData.getUnreadCountFrom(alexId) == 1, "Alex unread count must remain 1");
        helper.assertTrue(ClientCommsData.getUnreadCount() == 1, "Total unread count must drop to 1");

        // Verify FIFO cap at MAX_MESSAGES
        for (int i = 0; i < ClientCommsData.MAX_MESSAGES + 10; i++) {
            ClientCommsData.addMessage(samId, "Sam", cloverId, "Clover", "Ping " + i, true);
        }
        helper.assertTrue(ClientCommsData.getMessagesFor(null).size() == ClientCommsData.MAX_MESSAGES,
                "Message history must cap at MAX_MESSAGES");

        ClientCommsData.clear();
        helper.succeed();
    }

    private static final class RecordingServerPlayer extends ServerPlayer {
        private final List<String> systemMessages = new ArrayList<>();
        private final List<String> actionBarMessages = new ArrayList<>();

        private RecordingServerPlayer(MinecraftServer server, ServerLevel level, String name) {
            super(server, level, new GameProfile(UUID.randomUUID(), name));
        }

        @Override
        public void sendSystemMessage(Component message) {
            systemMessages.add(message.getString());
        }

        @Override
        public void sendSystemMessage(Component message, boolean actionBar) {
            if (actionBar) {
                actionBarMessages.add(message.getString());
            } else {
                systemMessages.add(message.getString());
            }
        }

        @Override
        public void displayClientMessage(Component message, boolean actionBar) {
            if (actionBar) {
                actionBarMessages.add(message.getString());
            } else {
                systemMessages.add(message.getString());
            }
        }
    }
}
