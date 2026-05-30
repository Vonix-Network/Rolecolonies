package network.vonix.cityestates;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CityEstatesConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.LongValue RENT_INTERVAL_SECONDS = BUILDER
            .comment("How many real-world seconds between rent deductions. Default: 604800 (1 week).")
            .defineInRange("rentIntervalSeconds", 604800L, 60L, Long.MAX_VALUE);

    public static final ModConfigSpec.LongValue GRACE_PERIOD_SECONDS = BUILDER
            .comment("Grace period seconds after a failed payment before eviction. Default: 86400 (1 day).")
            .defineInRange("gracePeriodSeconds", 86400L, 0L, Long.MAX_VALUE);

    public static final ModConfigSpec.BooleanValue BROADCAST_EVICTIONS = BUILDER
            .comment("If true, eviction notices are broadcast to all online players.")
            .define("broadcastEvictions", false);

    public static final ModConfigSpec.BooleanValue USE_SAROS_MONEY = BUILDER
            .comment("If true, rent payments deduct from Saro's Money Mod.")
            .define("useSarosMoney", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}
