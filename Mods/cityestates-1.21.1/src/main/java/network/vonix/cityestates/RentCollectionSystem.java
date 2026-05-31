package network.vonix.cityestates;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.UUID;

public class RentCollectionSystem {
    private static int tickCounter = 0;
    private static final int CHECK_INTERVAL_TICKS = 20;

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;
        if (++tickCounter < CHECK_INTERVAL_TICKS) return;
        tickCounter = 0;

        long nowSeconds = System.currentTimeMillis() / 1000;
        long rentInterval = CityEstatesConfig.RENT_INTERVAL_SECONDS.get();
        long gracePeriod = CityEstatesConfig.GRACE_PERIOD_SECONDS.get();
        PropertyData data = serverLevel.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
        MinecraftServer server = serverLevel.getServer();

        // Daily Debt Interest Check
        long lastInterestEpoch = data.getLastInterestEpoch();
        if (lastInterestEpoch == -1) {
            data.setLastInterestEpoch(nowSeconds);
        } else if (nowSeconds - lastInterestEpoch >= 86400) {
            data.applyDailyInterest(0.005);
            data.setLastInterestEpoch(nowSeconds);
            CityEstates.LOGGER.info("[CityEstates] Applied 0.5% daily interest to all unpaid player debts.");
        }

        for (PropertyData.Property prop : data.getAllProperties()) {
            if (prop.isVacant() || prop.tenantUuid == null) continue;
            long secondsSincePayment = nowSeconds - prop.lastPaymentEpoch;

            if (secondsSincePayment >= rentInterval) {
                ServerPlayer tenant = server.getPlayerList().getPlayer(UUID.fromString(prop.tenantUuid));
                if (tenant != null) {
                    boolean paid = !CityEstatesConfig.USE_SAROS_MONEY.getAsBoolean() || SarosMoneyHelper.tryDeductFunds(tenant, prop.rentPerPeriodCents);
                    if (paid) {
                        data.setLastPaymentTime(prop.propertyId, nowSeconds);
                        tenant.sendSystemMessage(Component.literal(String.format("[City Estates] Rent of $%.2f collected for %s.", prop.rentPerPeriodCents / 100.0, prop.displayName)));
                    } else if (prop.status == PropertyData.LeaseStatus.OCCUPIED) {
                        data.enterGracePeriod(prop.propertyId);
                        tenant.sendSystemMessage(Component.literal("[City Estates] WARNING: Could not collect rent for " + prop.displayName + ". Grace period started."));
                    }
                } else if (prop.status == PropertyData.LeaseStatus.OCCUPIED) {
                    data.enterGracePeriod(prop.propertyId);
                }
            }

            if (prop.status == PropertyData.LeaseStatus.GRACE_PERIOD && prop.gracePeriodStartEpoch > 0) {
                if (nowSeconds - prop.gracePeriodStartEpoch >= gracePeriod) {
                    ServerPlayer tenant = server.getPlayerList().getPlayer(UUID.fromString(prop.tenantUuid));
                    boolean paid = tenant != null && (!CityEstatesConfig.USE_SAROS_MONEY.getAsBoolean() || SarosMoneyHelper.tryDeductFunds(tenant, prop.rentPerPeriodCents));
                    if (!paid) {
                        CityEstates.LOGGER.info("[CityEstates] Evicting {} from {}", prop.tenantUuid, prop.propertyId);
                        if (tenant != null) tenant.sendSystemMessage(Component.literal("[City Estates] Evicted from " + prop.displayName + " for non-payment."));
                        if (CityEstatesConfig.BROADCAST_EVICTIONS.getAsBoolean())
                            server.getPlayerList().broadcastSystemMessage(Component.literal("[City Estates] A tenant was evicted from " + prop.displayName + "."), false);
                        data.evictTenant(prop.propertyId);
                    } else {
                        data.setLastPaymentTime(prop.propertyId, nowSeconds);
                    }
                }
            }
        }
    }
}
