package network.vonix.citynpcs.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import network.vonix.citynpcs.CityNPCs;

@EventBusSubscriber(modid = CityNPCs.MODID)
public class CityNPCsNetwork {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");

        // Client -> Server
        registrar.playToServer(
                NpcTalkPacket.TYPE,
                NpcTalkPacket.STREAM_CODEC,
                ServerPacketHandler::handleNpcTalk
        );

        // Server -> Client
        registrar.playToClient(
                NpcTalkResponsePacket.TYPE,
                NpcTalkResponsePacket.STREAM_CODEC,
                ClientPacketHandler::handleNpcTalkResponse
        );
    }
}
