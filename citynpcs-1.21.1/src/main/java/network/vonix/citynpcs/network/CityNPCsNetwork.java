package network.vonix.citynpcs.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import network.vonix.citynpcs.CityNPCs;

@EventBusSubscriber(modid = CityNPCs.MODID, bus = EventBusSubscriber.Bus.MOD)
public class CityNPCsNetwork {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");

        // Client -> Server
        registrar.playBidirectional(
                NpcTalkPacket.TYPE,
                NpcTalkPacket.STREAM_CODEC,
                new net.neoforged.neoforge.network.handling.DirectionalPayloadHandler<>(
                        ClientPacketHandler::handleNpcTalkResponse, // technically impossible, it's C2S only
                        ServerPacketHandler::handleNpcTalk
                )
        );

        // Server -> Client
        registrar.playBidirectional(
                NpcTalkResponsePacket.TYPE,
                NpcTalkResponsePacket.STREAM_CODEC,
                new net.neoforged.neoforge.network.handling.DirectionalPayloadHandler<>(
                        ClientPacketHandler::handleNpcTalkResponse,
                        ServerPacketHandler::handleNpcTalk // impossible, it's S2C only
                )
        );
    }
}
