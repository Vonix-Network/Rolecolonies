package network.vonix.citynpcs.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import network.vonix.citynpcs.network.NpcTalkPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class NpcChatScreen extends Screen {

    private final UUID npcUuid;
    private final String npcName;

    private EditBox inputField;
    private Button sendButton;

    private final List<ChatMessage> chatHistory = new ArrayList<>();
    private boolean isWaitingForReply = false;
    private String currentTypingIndicator = "";
    private int tickCount = 0;

    public NpcChatScreen(UUID npcUuid, String npcName) {
        super(Component.literal("Chat with " + npcName));
        this.npcUuid = npcUuid;
        this.npcName = npcName;
    }

    public UUID getNpcUuid() {
        return npcUuid;
    }

    @Override
    protected void init() {
        super.init();

        int inputWidth = this.width - 80;
        int inputHeight = 20;
        int inputX = 20;
        int inputY = this.height - 30;

        this.inputField = new EditBox(this.font, inputX, inputY, inputWidth, inputHeight, Component.literal("Chat"));
        this.inputField.setMaxLength(512);
        this.inputField.setCanLoseFocus(false);
        this.inputField.setFocused(true);
        this.addRenderableWidget(this.inputField);

        this.sendButton = Button.builder(Component.literal("Send"), button -> this.sendMessage())
                .bounds(inputX + inputWidth + 10, inputY, 40, 20)
                .build();
        this.addRenderableWidget(this.sendButton);

        // Initial greeting
        if (chatHistory.isEmpty()) {
            chatHistory.add(new ChatMessage("System", "You are now chatting with " + npcName + ". Say hello!", true));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.inputField != null) {
            this.inputField.tick();
        }

        if (isWaitingForReply) {
            tickCount++;
            if (tickCount % 10 == 0) {
                int dots = (tickCount / 10) % 4;
                currentTypingIndicator = ".".repeat(dots);
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter or Numpad Enter
            this.sendMessage();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void sendMessage() {
        String text = this.inputField.getValue().trim();
        if (text.isEmpty() || isWaitingForReply) return;

        // Add to local history
        chatHistory.add(new ChatMessage("You", text, false));
        this.inputField.setValue("");

        // Send to server
        UUID playerUuid = this.minecraft.player.getUUID();
        PacketDistributor.sendToServer(new NpcTalkPacket(playerUuid, npcUuid, text));

        isWaitingForReply = true;
        tickCount = 0;
    }

    public void receiveNpcReply(String name, String reply, boolean isTyping) {
        if (isTyping) {
            // Server acknowledged and is processing, keep waiting state active
            isWaitingForReply = true;
            return;
        }

        // Real reply arrived
        isWaitingForReply = false;
        chatHistory.add(new ChatMessage(name, reply, false));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        // Render chat history
        int yOffset = this.height - 60;
        for (int i = chatHistory.size() - 1; i >= 0; i--) {
            ChatMessage msg = chatHistory.get(i);
            String prefix = msg.isSystem ? "[System] " : msg.sender + ": ";
            int color = msg.isSystem ? 0xAAAAAA : (msg.sender.equals("You") ? 0x55FF55 : 0xFFFFFF);

            // Calculate wrapped lines (bottom to top)
            List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(Component.literal(prefix + msg.text), this.width - 40);
            for (int j = lines.size() - 1; j >= 0; j--) {
                guiGraphics.drawString(this.font, lines.get(j), 20, yOffset, color, false);
                yOffset -= 12;
            }
            yOffset -= 4; // Spacing between messages

            if (yOffset < 20) break; // Don't draw off the top of the screen
        }

        // Render typing indicator
        if (isWaitingForReply) {
            guiGraphics.drawString(this.font, npcName + " is typing" + currentTypingIndicator, 20, this.height - 45, 0xAAAAAA, false);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class ChatMessage {
        String sender;
        String text;
        boolean isSystem;

        ChatMessage(String sender, String text, boolean isSystem) {
            this.sender = sender;
            this.text = text;
            this.isSystem = isSystem;
        }
    }
}
