package network.vonix.cityestates.network;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import network.vonix.cityestates.PropertyData;
import network.vonix.cityestates.SarosMoneyHelper;

public class ServerPacketHandler {

    public static void handleSignLease(final SignLeasePacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerLevel serverLevel = player.serverLevel();
                PropertyData data = serverLevel.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                
                data.getProperty(packet.propertyId()).ifPresentOrElse(prop -> {
                    if (prop.isVacant()) {
                        if (SarosMoneyHelper.tryDeductFunds(player, prop.rentPerPeriodCents)) {
                            boolean success = data.signLease(packet.propertyId(), player.getStringUUID());
                            if (success) {
                                player.sendSystemMessage(Component.literal("Successfully signed the lease for " + prop.displayName + "!"));
                            } else {
                                player.sendSystemMessage(Component.literal("Failed to sign the lease. It may have just been taken."));
                            }
                        } else {
                            player.sendSystemMessage(Component.literal("Insufficient funds to sign the lease."));
                        }
                    } else {
                        player.sendSystemMessage(Component.literal(prop.displayName + " is currently occupied."));
                    }
                }, () -> {
                    player.sendSystemMessage(Component.literal("Property '" + packet.propertyId() + "' not found."));
                });
            }
        });
    }
}
