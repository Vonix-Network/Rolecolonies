package network.vonix.citynpcs.network;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import network.vonix.citynpcs.client.gui.NpcChatScreen;

public class ClientPacketHandler {
    public static void handleNpcTalkResponse(NpcTalkResponsePacket data, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof NpcChatScreen chatScreen) {
                // Only process the reply if we are still talking to the same NPC
                if (chatScreen.getNpcUuid().equals(data.npcUuid())) {
                    chatScreen.receiveNpcReply(data.npcName(), data.reply(), data.isTyping());
                }
            }
        });
    }
}
