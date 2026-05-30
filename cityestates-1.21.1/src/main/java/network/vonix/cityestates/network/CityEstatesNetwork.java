package network.vonix.cityestates.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import network.vonix.cityestates.CityEstates;

@EventBusSubscriber(modid = CityEstates.MODID, bus = EventBusSubscriber.Bus.MOD)
public class CityEstatesNetwork {

    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(CityEstates.MODID).versioned("1.0.0");

        registrar.playToClient(
                OpenLeaseScreenPacket.TYPE,
                OpenLeaseScreenPacket.STREAM_CODEC,
                ClientPacketHandler::handleOpenLeaseScreen
        );

        registrar.playToServer(
                SignLeasePacket.TYPE,
                SignLeasePacket.STREAM_CODEC,
                ServerPacketHandler::handleSignLease
        );
    }
}
