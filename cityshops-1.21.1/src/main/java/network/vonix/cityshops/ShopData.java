package network.vonix.cityshops;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

public class ShopData extends SavedData {
    public static final String DATA_NAME = "cityshops_data";
    public static final Factory<ShopData> FACTORY = new Factory<>(
            ShopData::new,
            (tag, registries) -> new ShopData().load(tag, registries)
    );

    private final Map<String, List<String>> storeItemPools = new HashMap<>();
    private final Map<String, Long> lastRestockDay = new HashMap<>();
    private final Map<String, String> storeNames = new HashMap<>();
    private final Map<String, Map<String, Long>> itemPrices = new HashMap<>();

    // --- Resource Exchange: items the store BUYS from players ---
    /** storeId -> ordered list of item IDs the store buys */
    private final Map<String, List<String>> storeBuyPools = new HashMap<>();
    /** storeId -> itemId -> price per unit in cents that store pays player */
    private final Map<String, Map<String, Long>> buyPrices = new HashMap<>();

    public void createStore(String storeId, String displayName) {
        storeNames.put(storeId, displayName);
        storeItemPools.putIfAbsent(storeId, new ArrayList<>());
        itemPrices.putIfAbsent(storeId, new HashMap<>());
        storeBuyPools.putIfAbsent(storeId, new ArrayList<>());
        buyPrices.putIfAbsent(storeId, new HashMap<>());
        setDirty();
    }

    public boolean storeExists(String storeId) { return storeNames.containsKey(storeId); }
    public Set<String> getStoreIds() { return Collections.unmodifiableSet(storeNames.keySet()); }
    public String getStoreName(String storeId) { return storeNames.getOrDefault(storeId, storeId); }
    public List<String> getItemPool(String storeId) { return Collections.unmodifiableList(storeItemPools.getOrDefault(storeId, List.of())); }

    public void addItemToPool(String storeId, String itemId, long priceInCents) {
        storeItemPools.computeIfAbsent(storeId, k -> new ArrayList<>()).add(itemId);
        itemPrices.computeIfAbsent(storeId, k -> new HashMap<>()).put(itemId, priceInCents);
        setDirty();
    }

    public void removeItemFromPool(String storeId, String itemId) {
        List<String> pool = storeItemPools.get(storeId);
        if (pool != null) pool.remove(itemId);
        Map<String, Long> prices = itemPrices.get(storeId);
        if (prices != null) prices.remove(itemId);
        setDirty();
    }

    public long getItemPrice(String storeId, String itemId) {
        return itemPrices.getOrDefault(storeId, Map.of()).getOrDefault(itemId, 0L);
    }

    public long getLastRestockDay(String storeId) { return lastRestockDay.getOrDefault(storeId, -1L); }

    public void setLastRestockDay(String storeId, long day) {
        lastRestockDay.put(storeId, day);
        setDirty();
    }

    // ---- Resource Exchange Buy Pool API ----

    /**
     * Adds an item to the store's buy pool (items it purchases from players).
     * @param storeId        The store ID.
     * @param itemId         The item resource location (e.g. "minecraft:oak_log").
     * @param pricePerUnit   How much the store pays per unit, in cents.
     */
    public void addItemToBuyPool(String storeId, String itemId, long pricePerUnit) {
        storeBuyPools.computeIfAbsent(storeId, k -> new ArrayList<>()).remove(itemId); // deduplicate
        storeBuyPools.computeIfAbsent(storeId, k -> new ArrayList<>()).add(itemId);
        buyPrices.computeIfAbsent(storeId, k -> new HashMap<>()).put(itemId, pricePerUnit);
        setDirty();
    }

    /** Removes an item from the store's buy pool. */
    public void removeItemFromBuyPool(String storeId, String itemId) {
        List<String> pool = storeBuyPools.get(storeId);
        if (pool != null) pool.remove(itemId);
        Map<String, Long> prices = buyPrices.get(storeId);
        if (prices != null) prices.remove(itemId);
        setDirty();
    }

    /** Returns the list of item IDs this store buys from players. */
    public List<String> getBuyPool(String storeId) {
        return Collections.unmodifiableList(storeBuyPools.getOrDefault(storeId, List.of()));
    }

    /**
     * Returns the price per unit (in cents) that this store pays for an item.
     * Returns 0 if the item is not in the buy pool.
     */
    public long getBuyPrice(String storeId, String itemId) {
        return buyPrices.getOrDefault(storeId, Map.of()).getOrDefault(itemId, 0L);
    }

    /** Returns true if the store buys this item from players. */
    public boolean buysItem(String storeId, String itemId) {
        return getBuyPrice(storeId, itemId) > 0;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag namesTag = new CompoundTag();
        storeNames.forEach(namesTag::putString);
        tag.put("StoreNames", namesTag);

        CompoundTag poolsTag = new CompoundTag();
        storeItemPools.forEach((id, pool) -> {
            ListTag poolList = new ListTag();
            pool.forEach(item -> poolList.add(StringTag.valueOf(item)));
            poolsTag.put(id, poolList);
        });
        tag.put("ItemPools", poolsTag);

        CompoundTag pricesTag = new CompoundTag();
        itemPrices.forEach((id, prices) -> {
            CompoundTag storePrices = new CompoundTag();
            prices.forEach(storePrices::putLong);
            pricesTag.put(id, storePrices);
        });
        tag.put("ItemPrices", pricesTag);

        CompoundTag restockTag = new CompoundTag();
        lastRestockDay.forEach(restockTag::putLong);
        tag.put("LastRestockDay", restockTag);

        // Save buy pools
        CompoundTag buyPoolsTag = new CompoundTag();
        storeBuyPools.forEach((id, pool) -> {
            ListTag poolList = new ListTag();
            pool.forEach(item -> poolList.add(StringTag.valueOf(item)));
            buyPoolsTag.put(id, poolList);
        });
        tag.put("BuyPools", buyPoolsTag);

        // Save buy prices
        CompoundTag buyPricesTag = new CompoundTag();
        buyPrices.forEach((id, prices) -> {
            CompoundTag storePrices = new CompoundTag();
            prices.forEach(storePrices::putLong);
            buyPricesTag.put(id, storePrices);
        });
        tag.put("BuyPrices", buyPricesTag);

        return tag;
    }

    private ShopData load(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag namesTag = tag.getCompound("StoreNames");
        for (String key : namesTag.getAllKeys()) storeNames.put(key, namesTag.getString(key));

        CompoundTag poolsTag = tag.getCompound("ItemPools");
        for (String id : poolsTag.getAllKeys()) {
            ListTag poolList = poolsTag.getList(id, Tag.TAG_STRING);
            List<String> pool = new ArrayList<>();
            for (int i = 0; i < poolList.size(); i++) pool.add(poolList.getString(i));
            storeItemPools.put(id, pool);
        }

        CompoundTag pricesTag = tag.getCompound("ItemPrices");
        for (String id : pricesTag.getAllKeys()) {
            CompoundTag storePrices = pricesTag.getCompound(id);
            Map<String, Long> priceMap = new HashMap<>();
            for (String itemId : storePrices.getAllKeys()) priceMap.put(itemId, storePrices.getLong(itemId));
            itemPrices.put(id, priceMap);
        }

        CompoundTag restockTag = tag.getCompound("LastRestockDay");
        for (String key : restockTag.getAllKeys()) lastRestockDay.put(key, restockTag.getLong(key));

        // Load buy pools
        CompoundTag buyPoolsTag = tag.getCompound("BuyPools");
        for (String id : buyPoolsTag.getAllKeys()) {
            ListTag poolList = buyPoolsTag.getList(id, Tag.TAG_STRING);
            List<String> pool = new ArrayList<>();
            for (int i = 0; i < poolList.size(); i++) pool.add(poolList.getString(i));
            storeBuyPools.put(id, pool);
        }

        // Load buy prices
        CompoundTag buyPricesTag = tag.getCompound("BuyPrices");
        for (String id : buyPricesTag.getAllKeys()) {
            CompoundTag storePrices = buyPricesTag.getCompound(id);
            Map<String, Long> priceMap = new HashMap<>();
            for (String itemId : storePrices.getAllKeys()) priceMap.put(itemId, storePrices.getLong(itemId));
            buyPrices.put(id, priceMap);
        }

        return this;
    }
}
