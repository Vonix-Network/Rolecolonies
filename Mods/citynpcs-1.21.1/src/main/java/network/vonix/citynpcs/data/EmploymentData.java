package network.vonix.citynpcs.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Persists all employment records and active clock-in sessions.
 *
 * Employment records track which players are employed at which stores,
 * what role they fill, and their current clock-in status.
 */
public class EmploymentData extends SavedData {

    public static final String DATA_NAME = "citynpcs_employment";

    public static final Factory<EmploymentData> FACTORY = new Factory<>(
            EmploymentData::new,
            (tag, registries) -> new EmploymentData().load(tag)
    );

    /** Represents one employment relationship: player <-> store. */
    public static class ClockInRecord {
        public final String playerUuid;
        public final String storeId;
        public final String managerNpcUuid;
        public final String jobRole;       // e.g., "chef", "cashier", "delivery"
        public final long clockInEpoch;    // unix timestamp

        public ClockInRecord(String playerUuid, String storeId, String managerNpcUuid, String jobRole, long clockInEpoch) {
            this.playerUuid = playerUuid;
            this.storeId = storeId;
            this.managerNpcUuid = managerNpcUuid;
            this.jobRole = jobRole;
            this.clockInEpoch = clockInEpoch;
        }
    }

    /**
     * Map of playerUuid -> list of active ClockInRecords (one per store).
     * Players can be clocked in at multiple stores if allowMultiEmployment is true.
     */
    private final Map<String, List<ClockInRecord>> activeClockIns = new HashMap<>();

    // ---- API ----

    /**
     * Records a player clocking in at a store.
     * If the player is already clocked in at that store, this is a no-op.
     * @return true if the clock-in was recorded, false if already clocked in there.
     */
    public boolean clockIn(String playerUuid, String storeId, String managerNpcUuid, String jobRole) {
        List<ClockInRecord> records = activeClockIns.computeIfAbsent(playerUuid, k -> new ArrayList<>());
        boolean alreadyIn = records.stream().anyMatch(r -> r.storeId.equals(storeId));
        if (alreadyIn) return false;

        records.add(new ClockInRecord(playerUuid, storeId, managerNpcUuid, jobRole, System.currentTimeMillis() / 1000));
        setDirty();
        return true;
    }

    /**
     * Records a player clocking out of a specific store.
     * @return true if a record was removed, false if they weren't clocked in.
     */
    public boolean clockOut(String playerUuid, String storeId) {
        List<ClockInRecord> records = activeClockIns.get(playerUuid);
        if (records == null) return false;
        boolean removed = records.removeIf(r -> r.storeId.equals(storeId));
        if (removed) setDirty();
        return removed;
    }

    /**
     * Returns all active clock-in records for a player.
     */
    public List<ClockInRecord> getActiveRecords(String playerUuid) {
        return Collections.unmodifiableList(activeClockIns.getOrDefault(playerUuid, List.of()));
    }

    /**
     * Returns the clock-in record for a player at a specific store, if any.
     */
    public Optional<ClockInRecord> getRecord(String playerUuid, String storeId) {
        return activeClockIns.getOrDefault(playerUuid, List.of())
                .stream()
                .filter(r -> r.storeId.equals(storeId))
                .findFirst();
    }

    /**
     * Returns true if the player is currently clocked in at ANY store.
     */
    public boolean isClockedIn(String playerUuid) {
        return !activeClockIns.getOrDefault(playerUuid, List.of()).isEmpty();
    }

    /**
     * Returns true if the player is clocked in at a specific store.
     */
    public boolean isClockedInAt(String playerUuid, String storeId) {
        return getRecord(playerUuid, storeId).isPresent();
    }

    // ---- NBT Serialization ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag clockInsTag = new CompoundTag();
        activeClockIns.forEach((playerUuid, records) -> {
            ListTag recordList = new ListTag();
            records.forEach(r -> {
                CompoundTag rTag = new CompoundTag();
                rTag.putString("playerUuid", r.playerUuid);
                rTag.putString("storeId", r.storeId);
                rTag.putString("managerNpcUuid", r.managerNpcUuid);
                rTag.putString("jobRole", r.jobRole);
                rTag.putLong("clockInEpoch", r.clockInEpoch);
                recordList.add(rTag);
            });
            clockInsTag.put(playerUuid, recordList);
        });
        tag.put("ActiveClockIns", clockInsTag);
        return tag;
    }

    private EmploymentData load(CompoundTag tag) {
        CompoundTag clockInsTag = tag.getCompound("ActiveClockIns");
        for (String playerUuid : clockInsTag.getAllKeys()) {
            ListTag recordList = clockInsTag.getList(playerUuid, Tag.TAG_COMPOUND);
            List<ClockInRecord> records = new ArrayList<>();
            for (int i = 0; i < recordList.size(); i++) {
                CompoundTag rTag = recordList.getCompound(i);
                records.add(new ClockInRecord(
                        rTag.getString("playerUuid"),
                        rTag.getString("storeId"),
                        rTag.getString("managerNpcUuid"),
                        rTag.getString("jobRole"),
                        rTag.getLong("clockInEpoch")
                ));
            }
            activeClockIns.put(playerUuid, records);
        }
        return this;
    }
}
