package network.vonix.cityshops;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CityShops.MODID)
public class CityShops {

    public static final String MODID = "cityshops";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<Block> SHOP_DISPLAY_BLOCK = BLOCKS.register("shop_display",
            () -> new ShopDisplayBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .noOcclusion()
                    .noCollission()));
    public static final DeferredItem<BlockItem> SHOP_DISPLAY_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("shop_display", SHOP_DISPLAY_BLOCK);

    /** Placed at Carpenter shops, Blacksmiths, Gem Exchanges, etc. Players sell raw materials here. */
    public static final DeferredBlock<Block> RESOURCE_EXCHANGE_BLOCK = BLOCKS.register("resource_exchange",
            () -> new ResourceExchangeBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> RESOURCE_EXCHANGE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("resource_exchange", RESOURCE_EXCHANGE_BLOCK);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CITY_SHOPS_TAB = CREATIVE_MODE_TABS.register("city_shops_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cityshops"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> SHOP_DISPLAY_BLOCK_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(SHOP_DISPLAY_BLOCK_ITEM.get());
                output.accept(RESOURCE_EXCHANGE_BLOCK_ITEM.get());
            }).build());

    public CityShops(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        CityShopsBlockEntities.register(modEventBus);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(DailyRestockSystem.class);
        NeoForge.EVENT_BUS.register(ShopAdminCommands.class);
        modContainer.registerConfig(ModConfig.Type.COMMON, CityShopsConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("[CityShops] Common setup complete.");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("[CityShops] Server starting.");
    }
}
