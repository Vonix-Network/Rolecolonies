package network.vonix.citynpcs;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only initialization for CityNPCs.
 * Phase 2 will register the NpcChatScreen and any client-side renderers here.
 */
@Mod(value = CityNPCs.MODID, dist = Dist.CLIENT)
public class CityNPCsClient {

    public CityNPCsClient(net.neoforged.bus.api.IEventBus modEventBus) {
        modEventBus.addListener(this::clientSetup);
    }

    private void clientSetup(FMLClientSetupEvent event) {
        CityNPCs.LOGGER.info("[CityNPCs] Client setup complete.");
        // Phase 2: Register NpcChatScreen, key bindings, and packet handlers
    }
}
