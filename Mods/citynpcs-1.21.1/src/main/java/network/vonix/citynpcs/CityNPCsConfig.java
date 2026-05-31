package network.vonix.citynpcs;

import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Configuration for CityNPCs.
 * Edit citynpcs-common.toml in the config folder to change these values.
 */
public class CityNPCsConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // ---- AI Web Service ----

    public enum ApiMode {
        STANDALONE, AIO
    }

    public static final ModConfigSpec.EnumValue<ApiMode> API_MODE = BUILDER
            .comment("Web service architecture mode. STANDALONE: separate Python AI (/chat) and React dashboard (PIZZA_WEB_HOST). AIO: monolithic Next.js app (/api/chat and /pizza).")
            .defineEnum("apiMode", ApiMode.AIO);

    /** Base URL of the CityNPCs AI relay web service. */
    public static final ModConfigSpec.ConfigValue<String> WEB_SERVICE_URL = BUILDER
            .comment("Base URL of the CityNPCs AI relay web service (e.g., http://localhost:8000 or https://your-vps.example.com).")
            .define("webServiceUrl", "http://localhost:8000");

    /** Shared API key for authenticating with the web service. */
    public static final ModConfigSpec.ConfigValue<String> API_KEY = BUILDER
            .comment("API key for authenticating requests to the CityNPCs web service. Must match the key configured on the backend.")
            .define("apiKey", "change-me-in-config");

    /** HTTP request timeout in seconds. */
    public static final ModConfigSpec.IntValue REQUEST_TIMEOUT_SECONDS = BUILDER
            .comment("Maximum seconds to wait for a response from the AI web service before using a fallback reply.")
            .defineInRange("requestTimeoutSeconds", 10, 1, 60);

    // ---- Conversation History ----

    /** Maximum number of message turns to keep per NPC-player pair. */
    public static final ModConfigSpec.IntValue MAX_CONVERSATION_HISTORY = BUILDER
            .comment("Maximum number of conversation turns (one turn = one player message + one NPC reply) stored per NPC-player pair. Older turns are pruned.")
            .defineInRange("maxConversationHistory", 20, 1, 100);

    // ---- Employment ----

    /** Whether players can be employed at multiple stores simultaneously. */
    public static final ModConfigSpec.BooleanValue ALLOW_MULTI_EMPLOYMENT = BUILDER
            .comment("If true, players can be clocked in at multiple stores at the same time.")
            .define("allowMultiEmployment", true);

    // ---- Economy ----

    /** Whether to use Saro's Money for payroll and customer transactions. */
    public static final ModConfigSpec.BooleanValue USE_SAROS_MONEY = BUILDER
            .comment("If true, employee payroll and customer purchases use Saro's Money. If false, the mod functions without economy features.")
            .define("useSarosMoney", true);

    // ---- Pizza Delivery ----

    public static final ModConfigSpec.IntValue PIZZA_DELIVERY_DELAY_SECONDS = BUILDER
            .comment("Delay in seconds before a confirmed pizza order is ready for delivery.")
            .defineInRange("pizzaDeliveryDelaySeconds", 180, 0, 3600);

    public static final ModConfigSpec.ConfigValue<String> PIZZA_WEB_HOST = BUILDER
            .comment("Hostname for the pizza tracker web app (e.g., localhost or your IP).")
            .define("pizzaWebHost", "localhost");

    public static final ModConfigSpec.IntValue PIZZA_WEB_PORT = BUILDER
            .comment("Port for the pizza tracker web app.")
            .defineInRange("pizzaWebPort", 8000, 1, 65535);

    // ---- NPC Navigation ----

    public static final ModConfigSpec.DoubleValue NPC_ARRIVAL_THRESHOLD = BUILDER
            .comment("Distance (in blocks) at which an NPC is considered to have arrived at their destination.")
            .defineInRange("npcArrivalThreshold", 2.5, 0.5, 10.0);

    public static final ModConfigSpec.IntValue NPC_WANDER_DWELL_TICKS_MIN = BUILDER
            .comment("Minimum ticks an NPC will wait before wandering again.")
            .defineInRange("npcWanderDwellTicksMin", 200, 20, 12000);

    public static final ModConfigSpec.IntValue NPC_WANDER_DWELL_TICKS_MAX = BUILDER
            .comment("Maximum ticks an NPC will wait before wandering again.")
            .defineInRange("npcWanderDwellTicksMax", 1200, 20, 12000);

    public static final ModConfigSpec.DoubleValue NPC_NAV_SPEED_COMMUTE = BUILDER
            .comment("NPC movement speed modifier while commuting.")
            .defineInRange("npcNavSpeedCommute", 0.7, 0.1, 2.0);

    public static final ModConfigSpec.DoubleValue NPC_NAV_SPEED_WORK = BUILDER
            .comment("NPC movement speed modifier while moving between tasks at work.")
            .defineInRange("npcNavSpeedWork", 0.5, 0.1, 2.0);

    public static final ModConfigSpec.DoubleValue NPC_NAV_SPEED_DELIVERY = BUILDER
            .comment("NPC movement speed modifier while delivering items.")
            .defineInRange("npcNavSpeedDelivery", 0.8, 0.1, 2.0);

    static final ModConfigSpec SPEC = BUILDER.build();
}
