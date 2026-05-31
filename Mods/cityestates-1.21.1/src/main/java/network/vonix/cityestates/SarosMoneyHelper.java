package network.vonix.cityestates;

import net.minecraft.server.level.ServerPlayer;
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
            CityEstates.LOGGER.info("[CityEstates] Saro's Money (BalanceManager) found. Rent collection enabled.");
        } catch (ClassNotFoundException e) {
            CityEstates.LOGGER.warn("[CityEstates] Saro's Money not found. Rent collection disabled.");
        }
    }

    /**
     * Attempts to deduct rent from the player.
     * @return true if payment succeeded, false if insufficient funds.
     */
    public static boolean tryDeductFunds(ServerPlayer player, long amountInCents) {
        init();
        if (!available) return true;
        try {
            Method getBalance = balanceManagerClass.getMethod("getPlayerBalance", ServerPlayer.class);
            Method updateBalance = balanceManagerClass.getMethod("updatePlayerBalance", ServerPlayer.class, double.class);
            double current = (double) getBalance.invoke(null, player);
            double cost = amountInCents / 100.0;
            if (current < cost) return false;
            updateBalance.invoke(null, player, current - cost);
            return true;
        } catch (Exception e) {
            CityEstates.LOGGER.error("[CityEstates] tryDeductFunds error: {}", e.getMessage());
            return true; // Fail open
        }
    }

    /** Returns a player's balance in cents. */
    public static long getBalanceCents(ServerPlayer player) {
        init();
        if (!available) return Long.MAX_VALUE;
        try {
            Method getBalance = balanceManagerClass.getMethod("getPlayerBalance", ServerPlayer.class);
            double balance = (double) getBalance.invoke(null, player);
            return (long)(balance * 100);
        } catch (Exception e) {
            CityEstates.LOGGER.error("[CityEstates] getBalanceCents error: {}", e.getMessage());
            return Long.MAX_VALUE;
        }
    }

    public static boolean isAvailable() { init(); return available; }
}
