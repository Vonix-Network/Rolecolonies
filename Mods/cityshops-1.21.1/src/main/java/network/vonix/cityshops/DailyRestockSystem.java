package network.vonix.cityshops;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.*;

public class DailyRestockSystem {
    private static final Map<ResourceLocation, Long> lastTriggeredDay = new HashMap<>();

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;

        long dayTime = serverLevel.getDayTime();
        long currentDay = dayTime / 24000;
        long currentTick = dayTime % 24000;
        int restockTick = CityShopsConfig.RESTOCK_TICK.getAsInt();

        ResourceLocation levelId = serverLevel.dimension().location();
        long lastDay = lastTriggeredDay.getOrDefault(levelId, -1L);

        if (currentDay > lastDay && currentTick >= restockTick) {
            lastTriggeredDay.put(levelId, currentDay);
            runRestock(serverLevel);
        }
    }

    private static void runRestock(ServerLevel level) {
        ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
        if (data.getStoreIds().isEmpty()) return;

        CityShops.LOGGER.info("[CityShops] Running daily restock for {} stores.", data.getStoreIds().size());
        Random random = new Random();
        int maxItems = CityShopsConfig.MAX_STOCK_ITEMS.getAsInt();

        for (String storeId : data.getStoreIds()) {
            List<String> pool = new ArrayList<>(data.getItemPool(storeId));
            if (pool.isEmpty()) continue;
            Collections.shuffle(pool, random);
            List<String> todaysStock = pool.subList(0, Math.min(maxItems, pool.size()));
            List<ShopDisplayBlockEntity> storeDisplays = findStoreDisplays(level, storeId);
            if (storeDisplays.isEmpty()) continue;

            for (int i = 0; i < storeDisplays.size(); i++) {
                ShopDisplayBlockEntity display = storeDisplays.get(i);
                if (i < todaysStock.size()) {
                    String itemId = todaysStock.get(i);
                    ItemStack newStack = createItemStack(itemId);
                    if (!newStack.isEmpty()) {
                        display.setDisplayedItem(newStack);
                        display.setPrice(data.getItemPrice(storeId, itemId));
                    } else {
                        display.setDisplayedItem(ItemStack.EMPTY);
                    }
                } else {
                    display.setDisplayedItem(ItemStack.EMPTY);
                }
            }
            data.setLastRestockDay(storeId, level.getDayTime() / 24000);
            CityShops.LOGGER.info("[CityShops] Restocked store '{}' with {} items.", storeId, todaysStock.size());
        }
    }

    private static final Set<ShopDisplayBlockEntity> LOADED_DISPLAYS = Collections.newSetFromMap(new WeakHashMap<>());

    public static void registerDisplay(ShopDisplayBlockEntity display) { LOADED_DISPLAYS.add(display); }
    public static void unregisterDisplay(ShopDisplayBlockEntity display) { LOADED_DISPLAYS.remove(display); }

    private static List<ShopDisplayBlockEntity> findStoreDisplays(ServerLevel level, String storeId) {
        List<ShopDisplayBlockEntity> result = new ArrayList<>();
        for (ShopDisplayBlockEntity display : LOADED_DISPLAYS) {
            if (display.getLevel() == level && storeId.equals(display.getStoreId()) && !display.isRemoved()) {
                result.add(display);
            }
        }
        return result;
    }

    private static ItemStack createItemStack(String itemId) {
        try {
            ResourceLocation rl = ResourceLocation.parse(itemId);
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
            if (item != null && item != net.minecraft.world.item.Items.AIR) return new ItemStack(item);
        } catch (Exception e) {
            CityShops.LOGGER.warn("[CityShops] Could not create ItemStack for '{}': {}", itemId, e.getMessage());
        }
        return ItemStack.EMPTY;
    }
}
