package network.vonix.citynpcs.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Persists all pizza orders and delivery addresses.
 */
public class PizzaOrderData extends SavedData {

    public static final String DATA_NAME = "citynpcs_pizza_orders";

    public static final Factory<PizzaOrderData> FACTORY = new Factory<>(
            PizzaOrderData::new,
            (tag, registries) -> new PizzaOrderData().load(tag)
    );

    public enum PizzaOrderStatus {
        PENDING_CONFIRM,
        CONFIRMED,
        PREPARING,
        OUT_FOR_DELIVERY,
        DELIVERED,
        CANCELLED
    }

    public static class PizzaOrder {
        public String orderId;
        public String playerUuid;
        public String storeId;
        public String itemId;
        public String itemDisplayName;
        public int quantity;
        public long pricePerItemCents;
        public long totalCents;
        public PizzaOrderStatus status;
        public int deliveryX, deliveryY, deliveryZ;
        public String deliveryDimension;
        public String deliveryNpcUuid;
        public long placedEpoch;
        public long confirmedEpoch;
        public long deliveredEpoch;
        
        public PizzaOrder() {}
    }

    public static class DeliveryAddress {
        public int x, y, z;
        public String dimension;
        public DeliveryAddress(int x, int y, int z, String dim) {
            this.x = x; this.y = y; this.z = z; this.dimension = dim;
        }
    }

    private final Map<String, PizzaOrder> orders = new HashMap<>(); // orderId -> Order
    private final Map<String, DeliveryAddress> playerAddresses = new HashMap<>(); // playerUuid -> Address
    private final Map<String, String> pendingConfirmOrders = new HashMap<>(); // playerUuid -> orderId

    public PizzaOrder createOrder(String playerUuid, String storeId, String itemId, String itemName, int quantity, long pricePerItem) {
        PizzaOrder o = new PizzaOrder();
        o.orderId = UUID.randomUUID().toString();
        o.playerUuid = playerUuid;
        o.storeId = storeId;
        o.itemId = itemId;
        o.itemDisplayName = itemName;
        o.quantity = quantity;
        o.pricePerItemCents = pricePerItem;
        o.totalCents = pricePerItem * quantity;
        o.status = PizzaOrderStatus.PENDING_CONFIRM;
        o.placedEpoch = System.currentTimeMillis();
        
        DeliveryAddress addr = getDeliveryAddress(playerUuid);
        if (addr != null) {
            o.deliveryX = addr.x; o.deliveryY = addr.y; o.deliveryZ = addr.z; o.deliveryDimension = addr.dimension;
        } else {
            o.deliveryDimension = "minecraft:overworld";
        }

        orders.put(o.orderId, o);
        pendingConfirmOrders.put(playerUuid, o.orderId);
        setDirty();
        return o;
    }

    public void confirmOrder(String orderId) {
        PizzaOrder o = orders.get(orderId);
        if (o != null && o.status == PizzaOrderStatus.PENDING_CONFIRM) {
            o.status = PizzaOrderStatus.CONFIRMED;
            o.confirmedEpoch = System.currentTimeMillis();
            pendingConfirmOrders.remove(o.playerUuid);
            setDirty();
        }
    }

    public void cancelOrder(String orderId) {
        PizzaOrder o = orders.get(orderId);
        if (o != null) {
            o.status = PizzaOrderStatus.CANCELLED;
            pendingConfirmOrders.remove(o.playerUuid);
            setDirty();
        }
    }

    public void updateStatus(String orderId, PizzaOrderStatus status) {
        PizzaOrder o = orders.get(orderId);
        if (o != null) {
            o.status = status;
            if (status == PizzaOrderStatus.DELIVERED) {
                o.deliveredEpoch = System.currentTimeMillis();
            }
            setDirty();
        }
    }

    public void setDeliveryAddress(String playerUuid, int x, int y, int z, String dim) {
        playerAddresses.put(playerUuid, new DeliveryAddress(x, y, z, dim != null ? dim : "minecraft:overworld"));
        setDirty();
    }

    public DeliveryAddress getDeliveryAddress(String playerUuid) {
        return playerAddresses.get(playerUuid);
    }

    public Optional<PizzaOrder> getPendingConfirmOrder(String playerUuid) {
        String oid = pendingConfirmOrders.get(playerUuid);
        return oid != null ? Optional.ofNullable(orders.get(oid)) : Optional.empty();
    }

    public List<PizzaOrder> getOrdersForPlayer(String playerUuid) {
        return orders.values().stream()
                .filter(o -> o.playerUuid.equals(playerUuid))
                .sorted(Comparator.comparingLong(o -> -o.placedEpoch))
                .collect(Collectors.toList());
    }

    public List<PizzaOrder> getActiveDeliveriesForStore(String storeId) {
        return orders.values().stream()
                .filter(o -> o.storeId.equals(storeId))
                .filter(o -> o.status == PizzaOrderStatus.CONFIRMED || o.status == PizzaOrderStatus.PREPARING)
                .collect(Collectors.toList());
    }

    // Call this whenever an order updates to write the tracker JSON.
    // Writing to JSON for FastAPI can be done by a system service, but we'll expose a utility here.
    public String buildPlayerJsonArray(String playerUuid) {
        // Just a simple JSON array string for the AI service
        StringBuilder sb = new StringBuilder("[\n");
        List<PizzaOrder> list = getOrdersForPlayer(playerUuid);
        for (int i = 0; i < list.size(); i++) {
            PizzaOrder o = list.get(i);
            sb.append("  {\n")
              .append("    \"orderId\": \"").append(o.orderId).append("\",\n")
              .append("    \"storeId\": \"").append(o.storeId).append("\",\n")
              .append("    \"itemDisplayName\": \"").append(o.itemDisplayName).append("\",\n")
              .append("    \"quantity\": ").append(o.quantity).append(",\n")
              .append("    \"totalCents\": ").append(o.totalCents).append(",\n")
              .append("    \"status\": \"").append(o.status.name()).append("\",\n")
              .append("    \"placedEpoch\": ").append(o.placedEpoch).append(",\n")
              .append("    \"deliveredEpoch\": ").append(o.deliveredEpoch).append("\n")
              .append("  }");
            if (i < list.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]");
        return sb.toString();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag orderList = new ListTag();
        orders.values().forEach(o -> {
            CompoundTag ot = new CompoundTag();
            ot.putString("orderId", o.orderId);
            ot.putString("playerUuid", o.playerUuid);
            ot.putString("storeId", o.storeId);
            ot.putString("itemId", o.itemId);
            ot.putString("itemDisplayName", o.itemDisplayName != null ? o.itemDisplayName : o.itemId);
            ot.putInt("quantity", o.quantity);
            ot.putLong("pricePerItemCents", o.pricePerItemCents);
            ot.putLong("totalCents", o.totalCents);
            ot.putString("status", o.status.name());
            ot.putInt("deliveryX", o.deliveryX);
            ot.putInt("deliveryY", o.deliveryY);
            ot.putInt("deliveryZ", o.deliveryZ);
            ot.putString("deliveryDimension", o.deliveryDimension != null ? o.deliveryDimension : "minecraft:overworld");
            ot.putString("deliveryNpcUuid", o.deliveryNpcUuid != null ? o.deliveryNpcUuid : "");
            ot.putLong("placedEpoch", o.placedEpoch);
            ot.putLong("confirmedEpoch", o.confirmedEpoch);
            ot.putLong("deliveredEpoch", o.deliveredEpoch);
            orderList.add(ot);
        });
        tag.put("Orders", orderList);

        CompoundTag addrTag = new CompoundTag();
        playerAddresses.forEach((puuid, addr) -> {
            CompoundTag a = new CompoundTag();
            a.putInt("x", addr.x); a.putInt("y", addr.y); a.putInt("z", addr.z);
            a.putString("dim", addr.dimension);
            addrTag.put(puuid, a);
        });
        tag.put("Addresses", addrTag);

        CompoundTag pendingTag = new CompoundTag();
        pendingConfirmOrders.forEach(pendingTag::putString);
        tag.put("PendingConfirm", pendingTag);

        return tag;
    }

    private PizzaOrderData load(CompoundTag tag) {
        ListTag orderList = tag.getList("Orders", Tag.TAG_COMPOUND);
        for (int i = 0; i < orderList.size(); i++) {
            CompoundTag ot = orderList.getCompound(i);
            PizzaOrder o = new PizzaOrder();
            o.orderId = ot.getString("orderId");
            o.playerUuid = ot.getString("playerUuid");
            o.storeId = ot.getString("storeId");
            o.itemId = ot.getString("itemId");
            o.itemDisplayName = ot.getString("itemDisplayName");
            o.quantity = ot.getInt("quantity");
            o.pricePerItemCents = ot.getLong("pricePerItemCents");
            o.totalCents = ot.getLong("totalCents");
            try { o.status = PizzaOrderStatus.valueOf(ot.getString("status")); } catch(Exception e) { o.status = PizzaOrderStatus.CANCELLED; }
            o.deliveryX = ot.getInt("deliveryX");
            o.deliveryY = ot.getInt("deliveryY");
            o.deliveryZ = ot.getInt("deliveryZ");
            o.deliveryDimension = ot.getString("deliveryDimension");
            String dnpc = ot.getString("deliveryNpcUuid");
            o.deliveryNpcUuid = dnpc.isEmpty() ? null : dnpc;
            o.placedEpoch = ot.getLong("placedEpoch");
            o.confirmedEpoch = ot.getLong("confirmedEpoch");
            o.deliveredEpoch = ot.getLong("deliveredEpoch");
            orders.put(o.orderId, o);
        }

        CompoundTag addrTag = tag.getCompound("Addresses");
        for (String puuid : addrTag.getAllKeys()) {
            CompoundTag a = addrTag.getCompound(puuid);
            playerAddresses.put(puuid, new DeliveryAddress(a.getInt("x"), a.getInt("y"), a.getInt("z"), a.getString("dim")));
        }

        CompoundTag pendingTag = tag.getCompound("PendingConfirm");
        for (String puuid : pendingTag.getAllKeys()) {
            pendingConfirmOrders.put(puuid, pendingTag.getString(puuid));
        }

        return this;
    }
}
