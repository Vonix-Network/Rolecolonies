package network.vonix.cityestates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class RentSignBlockEntity extends BlockEntity {
    private String propertyId = "";

    public RentSignBlockEntity(BlockPos pos, BlockState blockState) {
        super(CityEstatesBlockEntities.RENT_SIGN.get(), pos, blockState);
    }

    public String getPropertyId() { return propertyId; }
    public void setPropertyId(String propertyId) { this.propertyId = propertyId; setChanged(); }

    public void handlePlayerInteraction(Player player) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (propertyId.isEmpty()) {
            player.sendSystemMessage(Component.literal("[For Rent] This sign is not linked to a property. (Admin: /cityestates linksign <id>)"));
            return;
        }
        PropertyData data = serverLevel.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
        data.getProperty(propertyId).ifPresentOrElse(prop -> {
            if (prop.isVacant()) {
                if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                        serverPlayer, 
                        new network.vonix.cityestates.network.OpenLeaseScreenPacket(
                            prop.propertyId, prop.displayName, prop.description, prop.rentPerPeriodCents
                        )
                    );
                }

            } else if (prop.tenantUuid != null && prop.tenantUuid.equals(player.getStringUUID())) {
                player.sendSystemMessage(Component.literal("Your property: " + prop.displayName + " | Status: " + prop.status.name()));
            } else {
                player.sendSystemMessage(Component.literal(prop.displayName + " is currently occupied."));
            }
        }, () -> player.sendSystemMessage(Component.literal("Property '" + propertyId + "' not found.")));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries); tag.putString("PropertyId", propertyId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries); propertyId = tag.getString("PropertyId");
    }
}
