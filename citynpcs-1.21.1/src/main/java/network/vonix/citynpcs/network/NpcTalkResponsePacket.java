package network.vonix.citynpcs.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent from Server → Client to deliver the NPC's AI-generated reply.
 *
 * Fields:
 * - npcUuid:   The NPC who replied (so the GUI knows which NPC it came from)
 * - npcName:   Display name for the NPC header in the chat GUI
 * - reply:     The AI-generated response text
 * - isTyping:  If true, displays a "typing..." indicator instead of a real reply
 *              (used to signal the server is waiting on the web service)
 */
public record NpcTalkResponsePacket(UUID npcUuid, String npcName, String reply, boolean isTyping) implements CustomPacketPayload {

    public static final Type<NpcTalkResponsePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("citynpcs", "npc_talk_response")
    );

    public static final StreamCodec<FriendlyByteBuf, NpcTalkResponsePacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.npcUuid());
                buf.writeUtf(packet.npcName(), 64);
                buf.writeUtf(packet.reply(), 2048); // AI replies can be longer
                buf.writeBoolean(packet.isTyping());
            },
            buf -> new NpcTalkResponsePacket(
                    buf.readUUID(),
                    buf.readUtf(64),
                    buf.readUtf(2048),
                    buf.readBoolean()
            )
    );

    /** Factory method for the "typing..." indicator packet. */
    public static NpcTalkResponsePacket typing(UUID npcUuid, String npcName) {
        return new NpcTalkResponsePacket(npcUuid, npcName, "...", true);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
