package network.vonix.citynpcs.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent from Client → Server when the player submits a message in the NPC chat GUI.
 *
 * Fields:
 * - playerUuid: The player who is talking (validated server-side against actual sender)
 * - npcUuid:    The UUID of the Easy NPC entity being talked to
 * - message:    The player's chat message
 */
public record NpcTalkPacket(UUID playerUuid, UUID npcUuid, String message) implements CustomPacketPayload {

    public static final Type<NpcTalkPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("citynpcs", "npc_talk")
    );

    public static final StreamCodec<FriendlyByteBuf, NpcTalkPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.playerUuid());
                buf.writeUUID(packet.npcUuid());
                buf.writeUtf(packet.message(), 512); // Max 512 chars per message
            },
            buf -> new NpcTalkPacket(
                    buf.readUUID(),
                    buf.readUUID(),
                    buf.readUtf(512)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
