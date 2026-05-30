package network.vonix.cityshops;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = CityShops.MODID, dist = Dist.CLIENT)
public class CityShopsClient {
    public CityShopsClient(net.neoforged.bus.api.IEventBus modEventBus) {
        modEventBus.addListener(this::clientSetup);
    }
    private void clientSetup(FMLClientSetupEvent event) {
        CityShops.LOGGER.info("[CityShops] Client setup complete.");
    }
}
