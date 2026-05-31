package network.vonix.citynpcs;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * CityNPCs - AI-driven NPC employment system for City Roleplay servers.
 *
 * This mod hooks into Easy NPC entities and replaces the default dialog with
 * an AI-powered chat GUI backed by a configurable LLM web service relay.
 * It also provides a full clock-in/clock-out employment system with task
 * assignment, item hand-offs, and Saro's Money payroll integration.
 */
@Mod(CityNPCs.MODID)
public class CityNPCs {

    public static final String MODID = "citynpcs";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CityNPCs(IEventBus modEventBus, ModContainer modContainer) {
        // Register lifecycle listeners
        modEventBus.addListener(this::commonSetup);

        // Register NeoForge event bus listeners
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(NpcInteractionHandler.class);
        NeoForge.EVENT_BUS.register(CityNPCsCommands.class);
        NeoForge.EVENT_BUS.register(CityRegionCommands.class);

        // Register config
        modContainer.registerConfig(ModConfig.Type.COMMON, CityNPCsConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("[CityNPCs] Common setup complete. Web service URL: {}", CityNPCsConfig.WEB_SERVICE_URL.get());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("[CityNPCs] Server starting. AI relay configured at: {}", CityNPCsConfig.WEB_SERVICE_URL.get());
    }
}
