package network.vonix.cityestates;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = CityEstates.MODID, dist = Dist.CLIENT)
public class CityEstatesClient {
    public CityEstatesClient(net.neoforged.bus.api.IEventBus modEventBus) {
        modEventBus.addListener(this::clientSetup);
    }
    private void clientSetup(FMLClientSetupEvent event) { CityEstates.LOGGER.info("[CityEstates] Client setup complete."); }
}
