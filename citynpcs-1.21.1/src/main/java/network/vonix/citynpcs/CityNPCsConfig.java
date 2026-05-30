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

    static final ModConfigSpec SPEC = BUILDER.build();
}
