package network.vonix.citynpcs;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.lang.reflect.Method;

/**
 * Reflection-based integration with Saro's Money Mod.
 *
 * Confirmed API (de.sarocesch.sarosmoneymod.data.BalanceManager):
 *   getPlayerBalance(ServerPlayer) -> double
 *   updatePlayerBalance(ServerPlayer, double) -> void
 *   addMoneyToPlayer(MinecraftServer, String, double) -> void  [String = UUID]
 *   getBalance(String) -> double  [String = UUID]
 *   setBalance(String, double) -> void  [String = UUID]
 *
 * Internal values are stored in cents (long). All calls to Saro's Money
 * convert: cents / 100.0 -> double, and balance * 100 -> long cents.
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
            CityNPCs.LOGGER.info("[CityNPCs] Saro's Money (BalanceManager) found. Economy features enabled.");
        } catch (ClassNotFoundException e) {
            CityNPCs.LOGGER.warn("[CityNPCs] Saro's Money not found. Economy features disabled.");
        }
    }

    /** Returns the player's balance in cents. Returns Long.MAX_VALUE if API unavailable (treat as infinitely rich). */
    public static long getBalanceCents(ServerPlayer player) {
        init();
        if (!available) return Long.MAX_VALUE;
        try {
            Method m = balanceManagerClass.getMethod("getPlayerBalance", ServerPlayer.class);
            double balance = (double) m.invoke(null, player);
            return (long) (balance * 100);
        } catch (Exception e) {
            CityNPCs.LOGGER.error("[CityNPCs] getBalanceCents error: {}", e.getMessage());
            return Long.MAX_VALUE;
        }
    }

    /**
     * Attempts to deduct amountInCents from the player.
     * @return true if successful (had enough funds), false if insufficient.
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
            CityNPCs.LOGGER.error("[CityNPCs] tryDeductFunds error: {}", e.getMessage());
            return true; // Fail open
        }
    }

    /** Adds amountInCents to the player's balance. */
    public static void addFunds(ServerPlayer player, long amountInCents) {
        init();
        if (!available) return;
        try {
            Method addMoney = balanceManagerClass.getMethod("addMoneyToPlayer",
                    net.minecraft.server.MinecraftServer.class, String.class, double.class);
            addMoney.invoke(null, player.server, player.getStringUUID(), amountInCents / 100.0);
        } catch (Exception e) {
            CityNPCs.LOGGER.error("[CityNPCs] addFunds error: {}", e.getMessage());
        }
    }

    /** Returns true if Saro's Money is available and working. */
    public static boolean isAvailable() {
        init();
        return available;
    }
}
