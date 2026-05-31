package network.vonix.cityshops;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ShopDisplayBlockEntity extends BlockEntity {
    private ItemStack displayedItem = ItemStack.EMPTY;
    private long priceInCents = 0;
    private String storeId = "";

    public ShopDisplayBlockEntity(BlockPos pos, BlockState blockState) {
        super(CityShopsBlockEntities.SHOP_DISPLAY.get(), pos, blockState);
    }

    public ItemStack getDisplayedItem() { return displayedItem; }
    public void setDisplayedItem(ItemStack item) { this.displayedItem = item.copy(); setChanged(); }
    public long getPriceInCents() { return priceInCents; }
    public void setPrice(long priceInCents) { this.priceInCents = priceInCents; setChanged(); }
    public String getStoreId() { return storeId; }
    public void setStoreId(String storeId) { this.storeId = storeId; setChanged(); }

    public void attemptPurchase(Player player) {
        if (displayedItem.isEmpty()) {
            player.sendSystemMessage(Component.literal("This display is currently empty."));
            return;
        }
        boolean canAfford = true;
        if (CityShopsConfig.USE_SAROS_MONEY.getAsBoolean() && priceInCents > 0) {
            canAfford = SarosMoneyHelper.tryDeductFunds(player, priceInCents);
        }
        if (!canAfford) {
            player.sendSystemMessage(Component.literal(String.format("You need $%.2f to buy this.", priceInCents / 100.0)));
            return;
        }
        ItemStack sold = displayedItem.copy();
        if (player.getInventory().add(sold)) {
            setDisplayedItem(ItemStack.EMPTY);
            player.sendSystemMessage(Component.literal(String.format("Purchased for $%.2f!", priceInCents / 100.0)));
        } else {
            if (CityShopsConfig.USE_SAROS_MONEY.getAsBoolean() && priceInCents > 0) SarosMoneyHelper.addFunds(player, priceInCents);
            player.sendSystemMessage(Component.literal("Your inventory is full!"));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!displayedItem.isEmpty()) tag.put("DisplayedItem", displayedItem.save(registries));
        tag.putLong("PriceInCents", priceInCents);
        tag.putString("StoreId", storeId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        displayedItem = tag.contains("DisplayedItem") ? ItemStack.parse(registries, tag.getCompound("DisplayedItem")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        priceInCents = tag.getLong("PriceInCents");
        storeId = tag.getString("StoreId");
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof net.minecraft.server.level.ServerLevel) {
            DailyRestockSystem.registerDisplay(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        DailyRestockSystem.unregisterDisplay(this);
    }
}
