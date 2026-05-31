package network.vonix.cityshops;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Stores waypoints for NPC navigation per store.
 * Waypoint types include: oven, register, storage, entrance, idle_1, idle_2, idle_3, counter
 */
public class StoreWaypointData extends SavedData {

    public static final String DATA_NAME = "cityshops_waypoints";

    public static final Factory<StoreWaypointData> FACTORY = new Factory<>(
            StoreWaypointData::new,
            (tag, registries) -> new StoreWaypointData().load(tag)
    );

    public static class Waypoint {
        public String type;
        public int x, y, z;
        public String dimension;

        public Waypoint(String type, int x, int y, int z, String dimension) {
            this.type = type.toLowerCase(Locale.ROOT);
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension != null ? dimension : "minecraft:overworld";
        }
    }

    // storeId -> list of waypoints
    private final Map<String, List<Waypoint>> storeWaypoints = new HashMap<>();

    public void addWaypoint(String storeId, String type, int x, int y, int z, String dimension) {
        storeWaypoints.computeIfAbsent(storeId, k -> new ArrayList<>())
                      .add(new Waypoint(type, x, y, z, dimension));
        setDirty();
    }

    public void removeWaypoint(String storeId, String type) {
        List<Waypoint> list = storeWaypoints.get(storeId);
        if (list != null) {
            list.removeIf(w -> w.type.equalsIgnoreCase(type));
            setDirty();
        }
    }

    public List<Waypoint> getWaypoints(String storeId) {
        return storeWaypoints.getOrDefault(storeId, List.of());
    }

    public List<Waypoint> getWaypointsByType(String storeId, String type) {
        return getWaypoints(storeId).stream()
                .filter(w -> w.type.equalsIgnoreCase(type))
                .collect(Collectors.toList());
    }

    public List<Waypoint> getWaypointsForRole(String storeId, String role) {
        List<Waypoint> all = getWaypoints(storeId);
        List<String> typesToMatch = new ArrayList<>();
        switch (role.toLowerCase(Locale.ROOT)) {
            case "chef": typesToMatch.addAll(List.of("oven", "storage")); break;
            case "cashier": typesToMatch.addAll(List.of("register", "idle_1")); break;
            case "manager": typesToMatch.addAll(List.of("register", "idle_1", "idle_2")); break;
            case "waiter": typesToMatch.addAll(List.of("entrance", "idle_1", "idle_2")); break;
            case "delivery": typesToMatch.add("entrance"); break;
            default: typesToMatch.add("entrance"); break;
        }
        return all.stream()
                .filter(w -> typesToMatch.contains(w.type))
                .collect(Collectors.toList());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag storesTag = new CompoundTag();
        storeWaypoints.forEach((storeId, waypoints) -> {
            ListTag list = new ListTag();
            waypoints.forEach(w -> {
                CompoundTag wt = new CompoundTag();
                wt.putString("type", w.type);
                wt.putInt("x", w.x);
                wt.putInt("y", w.y);
                wt.putInt("z", w.z);
                wt.putString("dimension", w.dimension);
                list.add(wt);
            });
            storesTag.put(storeId, list);
        });
        tag.put("Stores", storesTag);
        return tag;
    }

    private StoreWaypointData load(CompoundTag tag) {
        CompoundTag storesTag = tag.getCompound("Stores");
        for (String storeId : storesTag.getAllKeys()) {
            ListTag list = storesTag.getList(storeId, Tag.TAG_COMPOUND);
            List<Waypoint> waypoints = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                CompoundTag wt = list.getCompound(i);
                waypoints.add(new Waypoint(
                        wt.getString("type"),
                        wt.getInt("x"),
                        wt.getInt("y"),
                        wt.getInt("z"),
                        wt.getString("dimension")
                ));
            }
            storeWaypoints.put(storeId, waypoints);
        }
        return this;
    }
}
