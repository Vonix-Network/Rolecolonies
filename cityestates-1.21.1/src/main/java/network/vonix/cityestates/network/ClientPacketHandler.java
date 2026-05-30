package network.vonix.cityestates.network;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import network.vonix.cityestates.client.gui.LeaseScreen;

public class ClientPacketHandler {

    public static void handleOpenLeaseScreen(final OpenLeaseScreenPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft.getInstance().setScreen(new LeaseScreen(
                    packet.propertyId(),
                    packet.displayName(),
                    packet.description(),
                    packet.rentPerPeriodCents()
            ));
        });
    }
}
