package network.vonix.cityestates;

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

@Mod(CityEstates.MODID)
public class CityEstates {
    public static final String MODID = "cityestates";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<Block> RENT_SIGN_BLOCK = BLOCKS.register("rent_sign",
            () -> new RentSignBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().noOcclusion().strength(0.5f)));
    public static final DeferredItem<BlockItem> RENT_SIGN_ITEM = ITEMS.registerSimpleBlockItem("rent_sign", RENT_SIGN_BLOCK);

    public static final DeferredItem<net.minecraft.world.item.Item> ZONING_TOOL = ITEMS.register("zoning_tool",
            () -> new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CITY_ESTATES_TAB = CREATIVE_MODE_TABS.register("city_estates_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cityestates"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> RENT_SIGN_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(RENT_SIGN_ITEM.get());
                output.accept(ZONING_TOOL.get());
            }).build());

    public CityEstates(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        CityEstatesBlockEntities.register(modEventBus);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(RentCollectionSystem.class);
        NeoForge.EVENT_BUS.register(EstateAdminCommands.class);
        NeoForge.EVENT_BUS.register(RegionSetupManager.class);
        NeoForge.EVENT_BUS.register(PropertyProtectionSystem.class);
        modContainer.registerConfig(ModConfig.Type.COMMON, CityEstatesConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) { LOGGER.info("[CityEstates] Common setup complete."); }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) { LOGGER.info("[CityEstates] Server starting."); }
}
