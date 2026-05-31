package network.vonix.citynpcs;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Persistent schedule and commute state for each NPC in the system.
 *
 * Each NPC can have:
 *   - A home position (where they idle off-shift)
 *   - A work store ID and role
 *   - Shift start/end times (in-game day ticks, 0-23999)
 *   - A current behavior state (HOME_IDLE, COMMUTING_TO_WORK, AT_WORK, DELIVERING, etc.)
 *   - A current waypoint index (which waypoint in the work cycle they're at)
 *   - A pizza delivery target (for delivery NPCs)
 *
 * This data is read every 2 seconds by NpcBehaviorSystem to drive pathfinding.
 */
public class NpcScheduleData extends SavedData {

    public static final String DATA_NAME = "citynpcs_schedules";

    public static final Factory<NpcScheduleData> FACTORY = new Factory<>(
            NpcScheduleData::new,
            (tag, registries) -> new NpcScheduleData().load(tag)
    );

    // ---- Behavior State Enum ----

    public enum NpcState {
        HOME_IDLE,           // Off-shift, standing at home position
        COMMUTING_TO_WORK,   // Walking from home to store entrance
        AT_WORK_MOVING,      // Moving between work waypoints
        AT_WORK_DWELLING,    // Waiting at a waypoint (e.g., standing at oven)
        DELIVERING,          // Pizza delivery: walking to player address
        RETURNING_FROM_DELIVERY, // Walking back to store after delivery
        COMMUTING_HOME       // Walking from store to home after shift
    }

    // ---- NPC Schedule Record ----

    public static class NpcSchedule {
        public final String npcUuid;

        // Home position
        public int homeX, homeY, homeZ;
        public String homeDimension; // "minecraft:overworld" etc.
        public boolean hasHome;

        // Work assignment
        public String storeId;       // Which store this NPC works at
        public String role;          // Role: "chef", "cashier", "manager", "waiter", "delivery"
        public boolean hasWork;

        // Shift timing (in-game day time ticks, 0-23999)
        // Default: 0 (dawn) to 13000 (just after sunset) — a full work day
        public long shiftStartTick;  // Default: 1000 (morning)
        public long shiftEndTick;    // Default: 13000 (dusk)

        // Current behavior state
        public NpcState state;
        public int currentWaypointIndex; // Index into the store's waypoint sequence for this role
        public long waypointArrivalGameTime; // Server game time when NPC arrived at current waypoint
        public long waypointDwellTicks;      // How long to stay at this waypoint before moving

        // Pizza delivery target (used when state == DELIVERING)
        public boolean hasDelivery;
        public int deliveryTargetX, deliveryTargetY, deliveryTargetZ;
        public String deliveryOrderId;
        public String deliveryPlayerUuid;
        public String deliveryDimension;

        public NpcSchedule(String npcUuid) {
            this.npcUuid = npcUuid;
            this.state = NpcState.HOME_IDLE;
            this.shiftStartTick = 1000L;
            this.shiftEndTick = 13000L;
            this.currentWaypointIndex = 0;
            this.waypointDwellTicks = 60L; // 3 seconds default
            this.homeDimension = "minecraft:overworld";
            this.deliveryDimension = "minecraft:overworld";
        }

        /** Returns true if the given in-game day time falls within the NPC's shift. */
        public boolean isWorkTime(long dayTime) {
            if (!hasWork) return false;
            long t = dayTime % 24000L;
            return t >= shiftStartTick && t < shiftEndTick;
        }

        /** Returns true if this NPC is currently at or near the store (any AT_WORK state). */
        public boolean isAtWork() {
            return state == NpcState.AT_WORK_MOVING || state == NpcState.AT_WORK_DWELLING;
        }

        /** Assigns a pizza delivery task to this NPC. */
        public void assignDelivery(String orderId, String playerUuid, int x, int y, int z, String dimension) {
            this.hasDelivery = true;
            this.deliveryOrderId = orderId;
            this.deliveryPlayerUuid = playerUuid;
            this.deliveryTargetX = x;
            this.deliveryTargetY = y;
            this.deliveryTargetZ = z;
            this.deliveryDimension = dimension != null ? dimension : "minecraft:overworld";
            this.state = NpcState.DELIVERING;
        }

        /** Clears delivery assignment after it's complete. */
        public void clearDelivery() {
            this.hasDelivery = false;
            this.deliveryOrderId = null;
            this.deliveryPlayerUuid = null;
        }
    }

    // ---- Data Store ----

    /** npcUuid -> NpcSchedule */
    private final Map<String, NpcSchedule> schedules = new HashMap<>();

    // ---- API ----

    /** Returns or creates the schedule for an NPC. */
    public NpcSchedule getOrCreate(String npcUuid) {
        return schedules.computeIfAbsent(npcUuid, NpcSchedule::new);
    }

    /** Returns the schedule for an NPC, or null if none exists. */
    public NpcSchedule get(String npcUuid) {
        return schedules.get(npcUuid);
    }

    /** Returns all registered NPC schedules. */
    public Collection<NpcSchedule> getAllSchedules() {
        return Collections.unmodifiableCollection(schedules.values());
    }

    /**
     * Sets the home position for an NPC and saves.
     */
    public void setHome(String npcUuid, int x, int y, int z, String dimension) {
        NpcSchedule s = getOrCreate(npcUuid);
        s.homeX = x; s.homeY = y; s.homeZ = z;
        s.homeDimension = dimension != null ? dimension : "minecraft:overworld";
        s.hasHome = true;
        setDirty();
    }

    /**
     * Sets the work assignment for an NPC.
     */
    public void setWork(String npcUuid, String storeId, String role) {
        NpcSchedule s = getOrCreate(npcUuid);
        s.storeId = storeId;
        s.role = role;
        s.hasWork = (storeId != null && !storeId.isEmpty());
        setDirty();
    }

    /**
     * Sets the shift times for an NPC.
     * @param startTick In-game day time tick for shift start (0-23999)
     * @param endTick   In-game day time tick for shift end
     */
    public void setShift(String npcUuid, long startTick, long endTick) {
        NpcSchedule s = getOrCreate(npcUuid);
        s.shiftStartTick = startTick;
        s.shiftEndTick = endTick;
        setDirty();
    }

    /**
     * Updates the NPC's state and marks dirty.
     */
    public void setState(String npcUuid, NpcState newState) {
        NpcSchedule s = schedules.get(npcUuid);
        if (s != null) { s.state = newState; setDirty(); }
    }

    /**
     * Finds the delivery NPC for a store (first NPC with role "delivery" at that store
     * that is not currently busy with another delivery).
     */
    public Optional<NpcSchedule> findAvailableDeliveryNpc(String storeId) {
        return schedules.values().stream()
                .filter(s -> storeId.equals(s.storeId)
                        && "delivery".equalsIgnoreCase(s.role)
                        && !s.hasDelivery
                        && s.hasWork)
                .findFirst();
    }

    // ---- NBT Serialization ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        schedules.values().forEach(s -> {
            CompoundTag t = new CompoundTag();
            t.putString("npcUuid", s.npcUuid);
            t.putBoolean("hasHome", s.hasHome);
            if (s.hasHome) {
                t.putInt("homeX", s.homeX);
                t.putInt("homeY", s.homeY);
                t.putInt("homeZ", s.homeZ);
                t.putString("homeDimension", s.homeDimension);
            }
            t.putBoolean("hasWork", s.hasWork);
            if (s.hasWork) {
                t.putString("storeId", s.storeId != null ? s.storeId : "");
                t.putString("role", s.role != null ? s.role : "");
            }
            t.putLong("shiftStartTick", s.shiftStartTick);
            t.putLong("shiftEndTick", s.shiftEndTick);
            t.putString("state", s.state.name());
            t.putInt("waypointIndex", s.currentWaypointIndex);
            t.putLong("waypointArrivalTime", s.waypointArrivalGameTime);
            t.putLong("waypointDwellTicks", s.waypointDwellTicks);
            t.putBoolean("hasDelivery", s.hasDelivery);
            if (s.hasDelivery) {
                t.putString("deliveryOrderId", s.deliveryOrderId != null ? s.deliveryOrderId : "");
                t.putString("deliveryPlayerUuid", s.deliveryPlayerUuid != null ? s.deliveryPlayerUuid : "");
                t.putInt("deliveryX", s.deliveryTargetX);
                t.putInt("deliveryY", s.deliveryTargetY);
                t.putInt("deliveryZ", s.deliveryTargetZ);
                t.putString("deliveryDimension", s.deliveryDimension);
            }
            list.add(t);
        });
        tag.put("Schedules", list);
        return tag;
    }

    private NpcScheduleData load(CompoundTag tag) {
        ListTag list = tag.getList("Schedules", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String uuid = t.getString("npcUuid");
            if (uuid.isEmpty()) continue;
            NpcSchedule s = new NpcSchedule(uuid);
            s.hasHome = t.getBoolean("hasHome");
            if (s.hasHome) {
                s.homeX = t.getInt("homeX");
                s.homeY = t.getInt("homeY");
                s.homeZ = t.getInt("homeZ");
                s.homeDimension = t.getString("homeDimension");
            }
            s.hasWork = t.getBoolean("hasWork");
            if (s.hasWork) {
                s.storeId = t.getString("storeId");
                s.role = t.getString("role");
            }
            s.shiftStartTick = t.getLong("shiftStartTick");
            s.shiftEndTick = t.getLong("shiftEndTick");
            try { s.state = NpcState.valueOf(t.getString("state")); }
            catch (Exception e) { s.state = NpcState.HOME_IDLE; }
            s.currentWaypointIndex = t.getInt("waypointIndex");
            s.waypointArrivalGameTime = t.getLong("waypointArrivalTime");
            s.waypointDwellTicks = t.getLong("waypointDwellTicks");
            s.hasDelivery = t.getBoolean("hasDelivery");
            if (s.hasDelivery) {
                s.deliveryOrderId = t.getString("deliveryOrderId");
                s.deliveryPlayerUuid = t.getString("deliveryPlayerUuid");
                s.deliveryTargetX = t.getInt("deliveryX");
                s.deliveryTargetY = t.getInt("deliveryY");
                s.deliveryTargetZ = t.getInt("deliveryZ");
                s.deliveryDimension = t.getString("deliveryDimension");
            }
            schedules.put(uuid, s);
        }
        return this;
    }
}
