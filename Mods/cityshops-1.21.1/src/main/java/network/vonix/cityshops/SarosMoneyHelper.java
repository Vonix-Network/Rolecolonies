package network.vonix.cityshops;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import java.lang.reflect.Method;

/**
 * Reflection-based integration with Saro's Money Mod.
 *
 * Confirmed API (de.sarocesch.sarosmoneymod.data.BalanceManager):
 *   getPlayerBalance(ServerPlayer) -> double
 *   updatePlayerBalance(ServerPlayer, double) -> void
 *   addMoneyToPlayer(MinecraftServer, String, double) -> void
 */
public class SarosMoneyHelper {

    private static final String API_CLASS = "de.sarocesch.sarosmoneymod.data.BalanceManager";
    private static Class<?> balanceManagerClass = null;
    private static boolean initialized = false;
    private static boolean available = false;

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            balanceManagerClass = Class.forName(API_CLASS);
            available = true;
            CityShops.LOGGER.info("[CityShops] Saro's Money (BalanceManager) found.");
        } catch (ClassNotFoundException e) {
            CityShops.LOGGER.warn("[CityShops] Saro's Money not found. Economy features disabled.");
        }
    }

    /**
     * Attempts to deduct amountInCents from a player.
     * Player must be a ServerPlayer at runtime (always true on server).
     * @return true if successful or API unavailable (fail open).
     */
    public static boolean tryDeductFunds(Player player, long amountInCents) {
        init();
        if (!available) return true;
        if (!(player instanceof ServerPlayer sp)) return true;
        try {
            Method getBalance = balanceManagerClass.getMethod("getPlayerBalance", ServerPlayer.class);
            Method updateBalance = balanceManagerClass.getMethod("updatePlayerBalance", ServerPlayer.class, double.class);
            double current = (double) getBalance.invoke(null, sp);
            double cost = amountInCents / 100.0;
            if (current < cost) return false;
            updateBalance.invoke(null, sp, current - cost);
            return true;
        } catch (Exception e) {
            CityShops.LOGGER.error("[CityShops] tryDeductFunds error: {}", e.getMessage());
            return true;
        }
    }

    /** Adds amountInCents to a player's balance (used for resource exchange payouts and refunds). */
    public static void addFunds(Player player, long amountInCents) {
        init();
        if (!available) return;
        if (!(player instanceof ServerPlayer sp)) return;
        try {
            Method addMoney = balanceManagerClass.getMethod("addMoneyToPlayer",
                    net.minecraft.server.MinecraftServer.class, String.class, double.class);
            addMoney.invoke(null, sp.server, sp.getStringUUID(), amountInCents / 100.0);
        } catch (Exception e) {
            CityShops.LOGGER.error("[CityShops] addFunds error: {}", e.getMessage());
        }
    }

    public static boolean isAvailable() { init(); return available; }
}
