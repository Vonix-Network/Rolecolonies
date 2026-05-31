package network.vonix.cityestates;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

public class PropertyData extends SavedData {
    public static final String DATA_NAME = "cityestates_data";
    public static final Factory<PropertyData> FACTORY = new Factory<>(
            PropertyData::new,
            (tag, registries) -> new PropertyData().load(tag, registries)
    );

    public enum LeaseStatus { AVAILABLE, OCCUPIED, GRACE_PERIOD }

    public static class RegionBox {
        public int minX, minY, minZ, maxX, maxY, maxZ;
        public RegionBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = Math.min(minX, maxX); this.minY = Math.min(minY, maxY); this.minZ = Math.min(minZ, maxZ);
            this.maxX = Math.max(minX, maxX); this.maxY = Math.max(minY, maxY); this.maxZ = Math.max(minZ, maxZ);
        }
        public boolean contains(net.minecraft.core.BlockPos pos) {
            return pos.getX() >= minX && pos.getX() <= maxX &&
                   pos.getY() >= minY && pos.getY() <= maxY &&
                   pos.getZ() >= minZ && pos.getZ() <= maxZ;
        }
    }

    public static class Property {
        public String propertyId, displayName, description, tenantUuid, hotelId;
        public long rentPerPeriodCents, leaseStartEpoch, lastPaymentEpoch, gracePeriodStartEpoch;
        public LeaseStatus status;
        public final List<RegionBox> regions = new ArrayList<>();

        public Property(String propertyId, String displayName, String description, long rentPerPeriodCents) {
            this.propertyId = propertyId; this.displayName = displayName;
            this.description = description; this.rentPerPeriodCents = rentPerPeriodCents;
            this.tenantUuid = null; this.hotelId = null; this.status = LeaseStatus.AVAILABLE;
            this.leaseStartEpoch = -1; this.lastPaymentEpoch = -1; this.gracePeriodStartEpoch = -1;
        }

        public boolean isVacant() { return status == LeaseStatus.AVAILABLE; }
    }

    private final Map<String, Property> properties = new HashMap<>();
    private final Map<String, Long> playerDebtCents = new HashMap<>();
    private long lastInterestEpoch = -1;

    public long getLastInterestEpoch() { return lastInterestEpoch; }
    public void setLastInterestEpoch(long epoch) { this.lastInterestEpoch = epoch; setDirty(); }

    public void applyDailyInterest(double rate) {
        for (Map.Entry<String, Long> entry : playerDebtCents.entrySet()) {
            if (entry.getValue() > 0) {
                long newDebt = Math.round(entry.getValue() * (1.0 + rate));
                entry.setValue(newDebt);
            }
        }
        setDirty();
    }

    public void createProperty(String id, String name, String desc, long rentCents) {
        properties.put(id, new Property(id, name, desc, rentCents)); setDirty();
    }

    public boolean propertyExists(String id) { return properties.containsKey(id); }
    public Optional<Property> getProperty(String id) { return Optional.ofNullable(properties.get(id)); }
    public Collection<Property> getAllProperties() { return Collections.unmodifiableCollection(properties.values()); }

    public void setHotelId(String propertyId, String hotelId) {
        Property prop = properties.get(propertyId);
        if (prop != null) { prop.hotelId = hotelId; setDirty(); }
    }

    public long getPlayerDebt(String playerUuid) { return playerDebtCents.getOrDefault(playerUuid, 0L); }
    
    public void addPlayerDebt(String playerUuid, long cents) {
        playerDebtCents.put(playerUuid, getPlayerDebt(playerUuid) + cents);
        setDirty();
    }
    
    public void setPlayerDebt(String playerUuid, long cents) {
        if (cents <= 0) playerDebtCents.remove(playerUuid);
        else playerDebtCents.put(playerUuid, cents);
        setDirty();
    }
    
    public Map<String, Long> getAllPlayerDebts() {
        return Collections.unmodifiableMap(playerDebtCents);
    }

    public boolean signLease(String id, String playerUuid) {
        Property prop = properties.get(id);
        if (prop == null || !prop.isVacant()) return false;
        prop.tenantUuid = playerUuid; prop.status = LeaseStatus.OCCUPIED;
        prop.leaseStartEpoch = prop.lastPaymentEpoch = System.currentTimeMillis() / 1000;
        prop.gracePeriodStartEpoch = -1; setDirty(); return true;
    }

    public void evictTenant(String id) {
        Property prop = properties.get(id);
        if (prop == null) return;
        prop.tenantUuid = null; prop.status = LeaseStatus.AVAILABLE;
        prop.leaseStartEpoch = prop.lastPaymentEpoch = prop.gracePeriodStartEpoch = -1; setDirty();
    }

    public void setLastPaymentTime(String id, long epoch) {
        Property prop = properties.get(id);
        if (prop == null) return;
        prop.lastPaymentEpoch = epoch; prop.status = LeaseStatus.OCCUPIED; prop.gracePeriodStartEpoch = -1; setDirty();
    }

    public void enterGracePeriod(String id) {
        Property prop = properties.get(id);
        if (prop == null) return;
        prop.status = LeaseStatus.GRACE_PERIOD; prop.gracePeriodStartEpoch = System.currentTimeMillis() / 1000; setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Property p : properties.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("propertyId", p.propertyId); t.putString("displayName", p.displayName);
            t.putString("description", p.description); t.putLong("rentPerPeriodCents", p.rentPerPeriodCents);
            t.putString("tenantUuid", p.tenantUuid != null ? p.tenantUuid : "");
            t.putString("hotelId", p.hotelId != null ? p.hotelId : "");
            t.putString("status", p.status.name()); t.putLong("leaseStartEpoch", p.leaseStartEpoch);
            t.putLong("lastPaymentEpoch", p.lastPaymentEpoch); t.putLong("gracePeriodStartEpoch", p.gracePeriodStartEpoch);
            
            ListTag regionsTag = new ListTag();
            for (RegionBox r : p.regions) {
                CompoundTag rt = new CompoundTag();
                rt.putInt("minX", r.minX); rt.putInt("minY", r.minY); rt.putInt("minZ", r.minZ);
                rt.putInt("maxX", r.maxX); rt.putInt("maxY", r.maxY); rt.putInt("maxZ", r.maxZ);
                regionsTag.add(rt);
            }
            t.put("regions", regionsTag);
            
            list.add(t);
        }
        tag.put("Properties", list);
        
        CompoundTag debtTag = new CompoundTag();
        playerDebtCents.forEach(debtTag::putLong);
        tag.put("PlayerDebts", debtTag);
        tag.putLong("LastInterestEpoch", lastInterestEpoch);
        
        return tag;
    }

    private PropertyData load(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = tag.getList("Properties", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            Property p = new Property(t.getString("propertyId"), t.getString("displayName"), t.getString("description"), t.getLong("rentPerPeriodCents"));
            String tu = t.getString("tenantUuid"); p.tenantUuid = tu.isEmpty() ? null : tu;
            String hu = t.getString("hotelId"); p.hotelId = hu.isEmpty() ? null : hu;
            p.status = LeaseStatus.valueOf(t.getString("status"));
            p.leaseStartEpoch = t.getLong("leaseStartEpoch"); p.lastPaymentEpoch = t.getLong("lastPaymentEpoch");
            p.gracePeriodStartEpoch = t.getLong("gracePeriodStartEpoch");
            
            if (t.contains("regions", net.minecraft.nbt.Tag.TAG_LIST)) {
                ListTag regionsTag = t.getList("regions", net.minecraft.nbt.Tag.TAG_COMPOUND);
                for (int j = 0; j < regionsTag.size(); j++) {
                    CompoundTag rt = regionsTag.getCompound(j);
                    p.regions.add(new RegionBox(rt.getInt("minX"), rt.getInt("minY"), rt.getInt("minZ"),
                                                rt.getInt("maxX"), rt.getInt("maxY"), rt.getInt("maxZ")));
                }
            }
            
            properties.put(p.propertyId, p);
        }
        
        if (tag.contains("PlayerDebts", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag debtTag = tag.getCompound("PlayerDebts");
            for (String key : debtTag.getAllKeys()) {
                playerDebtCents.put(key, debtTag.getLong(key));
            }
        }
        
        lastInterestEpoch = tag.getLong("LastInterestEpoch");
        
        return this;
    }
}
