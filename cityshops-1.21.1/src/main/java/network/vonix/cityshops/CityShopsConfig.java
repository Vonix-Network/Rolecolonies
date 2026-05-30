package network.vonix.cityshops;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CityShopsConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue RESTOCK_TICK = BUILDER
            .comment("The in-game day-time tick at which daily restock fires (0 = midnight, 6000 = noon, max 24000).")
            .defineInRange("restockTick", 0, 0, 24000);

    public static final ModConfigSpec.IntValue MAX_STOCK_ITEMS = BUILDER
            .comment("Maximum number of unique items to stock per store during a daily restock.")
            .defineInRange("maxStockItems", 8, 1, 64);

    public static final ModConfigSpec.BooleanValue USE_SAROS_MONEY = BUILDER
            .comment("If true, purchases from shop display blocks will deduct currency from Saro's Money Mod.")
            .define("useSarosMoney", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}
