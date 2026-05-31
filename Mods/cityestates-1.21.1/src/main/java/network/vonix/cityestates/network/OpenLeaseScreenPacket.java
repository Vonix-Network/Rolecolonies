package network.vonix.cityestates.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import network.vonix.cityestates.CityEstates;

public record OpenLeaseScreenPacket(String propertyId, String displayName, String description, long rentPerPeriodCents) implements CustomPacketPayload {

    public static final Type<OpenLeaseScreenPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CityEstates.MODID, "open_lease_screen"));

    public static final StreamCodec<FriendlyByteBuf, OpenLeaseScreenPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OpenLeaseScreenPacket::propertyId,
            ByteBufCodecs.STRING_UTF8, OpenLeaseScreenPacket::displayName,
            ByteBufCodecs.STRING_UTF8, OpenLeaseScreenPacket::description,
            ByteBufCodecs.VAR_LONG, OpenLeaseScreenPacket::rentPerPeriodCents,
            OpenLeaseScreenPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
