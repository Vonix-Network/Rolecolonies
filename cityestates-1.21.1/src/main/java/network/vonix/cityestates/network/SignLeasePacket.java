package network.vonix.cityestates.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import network.vonix.cityestates.CityEstates;

public record SignLeasePacket(String propertyId) implements CustomPacketPayload {

    public static final Type<SignLeasePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CityEstates.MODID, "sign_lease"));

    public static final StreamCodec<FriendlyByteBuf, SignLeasePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SignLeasePacket::propertyId,
            SignLeasePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
