package network.vonix.cityshops;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CityShopsBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CityShops.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShopDisplayBlockEntity>> SHOP_DISPLAY =
            BLOCK_ENTITY_TYPES.register("shop_display", () ->
                    BlockEntityType.Builder.of(ShopDisplayBlockEntity::new, CityShops.SHOP_DISPLAY_BLOCK.get()).build(null));

    /** Block entity for the resource exchange counter (Carpenter, Blacksmith, etc.) */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResourceExchangeBlockEntity>> RESOURCE_EXCHANGE =
            BLOCK_ENTITY_TYPES.register("resource_exchange", () ->
                    BlockEntityType.Builder.of(ResourceExchangeBlockEntity::new, CityShops.RESOURCE_EXCHANGE_BLOCK.get()).build(null));

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
