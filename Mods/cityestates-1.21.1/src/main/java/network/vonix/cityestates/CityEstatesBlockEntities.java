package network.vonix.cityestates;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CityEstatesBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CityEstates.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RentSignBlockEntity>> RENT_SIGN =
            BLOCK_ENTITY_TYPES.register("rent_sign", () ->
                    BlockEntityType.Builder.of(RentSignBlockEntity::new, CityEstates.RENT_SIGN_BLOCK.get()).build(null));

    public static void register(IEventBus modEventBus) { BLOCK_ENTITY_TYPES.register(modEventBus); }
}
