package network.vonix.cityshops;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds the store ID for this exchange counter.
 * The buy list and prices are stored in ShopData (server SavedData),
 * so they persist across restarts and don't need to be per-block.
 *
 * Right-click: shows what this store buys and at what price.
 * The actual sell transaction is handled via /cityshops sell or /cityshops sellall.
 */
public class ResourceExchangeBlockEntity extends BlockEntity {

    private String storeId = "";

    public ResourceExchangeBlockEntity(BlockPos pos, BlockState blockState) {
        super(CityShopsBlockEntities.RESOURCE_EXCHANGE.get(), pos, blockState);
    }

    public String getStoreId() { return storeId; }
    public void setStoreId(String storeId) { this.storeId = storeId; setChanged(); }

    /**
     * Called when a player right-clicks the exchange block.
     * Prints the store's buy list to the player's chat.
     */
    public void showBuyList(Player player) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (storeId.isEmpty()) {
            player.sendSystemMessage(Component.literal("[Exchange] This counter is not linked to a store. (Admin: /cityshops linkexchange <storeId>)"));
            return;
        }

        ShopData data = serverLevel.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
        if (!data.storeExists(storeId)) {
            player.sendSystemMessage(Component.literal("[Exchange] Store '" + storeId + "' not found."));
            return;
        }

        List<String> buyList = data.getBuyPool(storeId);
        if (buyList.isEmpty()) {
            player.sendSystemMessage(Component.literal("=== " + data.getStoreName(storeId) + " — Resource Exchange ==="));
            player.sendSystemMessage(Component.literal("We're not buying anything today."));
            return;
        }

        StringBuilder sb = new StringBuilder("=== " + data.getStoreName(storeId) + " — We Buy: ===");
        buyList.forEach(itemId -> {
            long price = data.getBuyPrice(storeId, itemId);
            sb.append("\n  ").append(itemId).append(String.format(" → $%.2f/ea", price / 100.0));
        });
        sb.append("\n\nUse: /cityshops sell ").append(storeId).append(" <itemId> [qty]");
        sb.append("\nOr:  /cityshops sellall ").append(storeId).append("  (sell all matching items at once)");

        player.sendSystemMessage(Component.literal(sb.toString()));
    }

    /**
     * Sells items from the player's inventory to this store.
     * Called server-side from ShopAdminCommands after validation.
     *
     * @param player  The selling player.
     * @param itemId  The resource location of the item to sell (e.g. "minecraft:oak_log").
     * @param qty     How many to sell (-1 = sell all the player has).
     * @return The total amount paid out in cents.
     */
    public long processSale(Player player, String itemId, int qty) {
        if (!(level instanceof ServerLevel serverLevel)) return 0;

        ShopData data = serverLevel.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
        long pricePerUnit = data.getBuyPrice(storeId, itemId);
        if (pricePerUnit <= 0) {
            player.sendSystemMessage(Component.literal("[Exchange] We don't buy " + itemId + "."));
            return 0;
        }

        // Find and remove items from inventory
        net.minecraft.resources.ResourceLocation rl;
        try {
            rl = net.minecraft.resources.ResourceLocation.parse(itemId);
        } catch (Exception e) {
            player.sendSystemMessage(Component.literal("[Exchange] Invalid item ID: " + itemId));
            return 0;
        }

        var targetItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
        if (targetItem == null || targetItem == net.minecraft.world.item.Items.AIR) {
            player.sendSystemMessage(Component.literal("[Exchange] Unknown item: " + itemId));
            return 0;
        }

        Inventory inv = player.getInventory();
        int totalFound = 0;

        // Count how many the player has
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == targetItem) {
                totalFound += stack.getCount();
            }
        }

        if (totalFound == 0) {
            player.sendSystemMessage(Component.literal("[Exchange] You don't have any " + itemId + "."));
            return 0;
        }

        int toSell = (qty < 0) ? totalFound : Math.min(qty, totalFound);

        // Remove items from inventory
        int remaining = toSell;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == targetItem) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
                if (stack.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
            }
        }

        long totalPayout = (long) toSell * pricePerUnit;

        // Pay the player
        if (CityShopsConfig.USE_SAROS_MONEY.getAsBoolean()) {
            SarosMoneyHelper.addFunds(player, totalPayout);
        }

        double displayPayout = totalPayout / 100.0;
        player.sendSystemMessage(Component.literal(
                String.format("[Exchange] Sold %d x %s for $%.2f!", toSell, itemId, displayPayout)));

        CityShops.LOGGER.info("[CityShops] {} sold {} x {} for {} cents at store {}",
                player.getName().getString(), toSell, itemId, totalPayout, storeId);

        return totalPayout;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("StoreId", storeId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        storeId = tag.getString("StoreId");
    }
}
