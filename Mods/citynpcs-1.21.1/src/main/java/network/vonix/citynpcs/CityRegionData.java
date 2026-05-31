package network.vonix.citynpcs;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

import java.util.*;

/**
 * Defines named city regions used exclusively for NPC navigation and wandering.
 *
 * IMPORTANT: These regions do NOT protect blocks, restrict players, or alter
 * any player gameplay in any way. They exist solely to tell NPCs where the city
 * boundaries are so they wander realistically and don't leave the urban area.
 *
 * A city can have multiple named zones:
 *   - "downtown"     — commercial district
 *   - "residential"  — housing area
 *   - "market"       — outdoor market
 *   - etc.
 *
 * Commands: /cityregion define|pos1|pos2|list|delete|info
 */
public class CityRegionData extends SavedData {

    public static final String DATA_NAME = "citynpcs_regions";

    public static final Factory<CityRegionData> FACTORY = new Factory<>(
            CityRegionData::new,
            (tag, registries) -> new CityRegionData().load(tag)
    );

    // ---- Region Record ----

    public static class CityRegion {
        public final String name;
        public int minX, minY, minZ;
        public int maxX, maxY, maxZ;
        public String dimension; // e.g. "minecraft:overworld"
        /** Optional human-readable description for context injection into NPC prompts */
        public String description;

        public CityRegion(String name, int minX, int minY, int minZ,
                          int maxX, int maxY, int maxZ, String dimension) {
            this.name = name;
            this.minX = Math.min(minX, maxX);
            this.minY = Math.min(minY, maxY);
            this.minZ = Math.min(minZ, maxZ);
            this.maxX = Math.max(minX, maxX);
            this.maxY = Math.max(minY, maxY);
            this.maxZ = Math.max(minZ, maxZ);
            this.dimension = dimension != null ? dimension : "minecraft:overworld";
            this.description = "";
        }

        /** Returns this region as an axis-aligned bounding box (for distance checks). */
        public AABB toAABB() {
            return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        }

        /** Returns true if the given block coordinate is inside this region. */
        public boolean contains(int x, int y, int z) {
            return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
        }

        /** Returns true if the given block coordinate is inside this region (Y-ignored for horizontal checks). */
        public boolean containsXZ(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        /** Picks a uniformly random XZ position inside this region at the stored minY. */
        public int[] randomPointXZ(Random rng) {
            int x = minX + rng.nextInt(maxX - minX + 1);
            int z = minZ + rng.nextInt(maxZ - minZ + 1);
            return new int[]{ x, minY, z };
        }

        /** Width in blocks (X axis). */
        public int width()  { return maxX - minX + 1; }
        /** Depth in blocks (Z axis). */
        public int depth()  { return maxZ - minZ + 1; }
        /** Height in blocks (Y axis). */
        public int height() { return maxY - minY + 1; }
    }

    // ---- Setup Tool State (per-player, not persisted) ----

    /** Tracks pos1/pos2 selections per player UUID (not saved to disk, session-only). */
    private final Map<String, int[]> playerPos1 = new HashMap<>();
    private final Map<String, int[]> playerPos2 = new HashMap<>();

    // ---- Region Store ----

    /** name -> CityRegion */
    private final Map<String, CityRegion> regions = new LinkedHashMap<>();

    private final Random rng = new Random();

    // ---- Setup Tool API ----

    public void setPos1(String playerUuid, int x, int y, int z) {
        playerPos1.put(playerUuid, new int[]{x, y, z});
    }

    public void setPos2(String playerUuid, int x, int y, int z) {
        playerPos2.put(playerUuid, new int[]{x, y, z});
    }

    /** Returns pos1 for this player, or null. */
    public int[] getPos1(String playerUuid) { return playerPos1.get(playerUuid); }
    /** Returns pos2 for this player, or null. */
    public int[] getPos2(String playerUuid) { return playerPos2.get(playerUuid); }

    public boolean hasBothPositions(String playerUuid) {
        return playerPos1.containsKey(playerUuid) && playerPos2.containsKey(playerUuid);
    }

    // ---- Region Management API ----

    /**
     * Defines a named region from the player's current pos1/pos2 selection.
     * @return true if successful, false if pos1/pos2 not set.
     */
    public boolean defineRegion(String playerUuid, String regionName, String dimension) {
        int[] p1 = playerPos1.get(playerUuid);
        int[] p2 = playerPos2.get(playerUuid);
        if (p1 == null || p2 == null) return false;
        regions.put(regionName.toLowerCase(Locale.ROOT),
                new CityRegion(regionName.toLowerCase(Locale.ROOT),
                        p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], dimension));
        playerPos1.remove(playerUuid);
        playerPos2.remove(playerUuid);
        setDirty();
        return true;
    }

    /**
     * Defines a region directly from coordinates.
     */
    public void defineRegion(String name, int x1, int y1, int z1,
                             int x2, int y2, int z2, String dimension) {
        regions.put(name.toLowerCase(Locale.ROOT),
                new CityRegion(name.toLowerCase(Locale.ROOT), x1, y1, z1, x2, y2, z2, dimension));
        setDirty();
    }

    public boolean deleteRegion(String name) {
        boolean removed = regions.remove(name.toLowerCase(Locale.ROOT)) != null;
        if (removed) setDirty();
        return removed;
    }

    public Optional<CityRegion> getRegion(String name) {
        return Optional.ofNullable(regions.get(name.toLowerCase(Locale.ROOT)));
    }

    public Collection<CityRegion> getAllRegions() {
        return Collections.unmodifiableCollection(regions.values());
    }

    public boolean hasAnyRegion() { return !regions.isEmpty(); }

    /** Returns true if this coordinate is inside ANY registered region. */
    public boolean isInAnyRegion(int x, int y, int z) {
        return regions.values().stream().anyMatch(r -> r.contains(x, y, z));
    }

    /**
     * Returns a random XZ point inside a random region (uniform across all regions).
     * Returns null if no regions are defined.
     */
    public int[] randomWanderPoint() {
        if (regions.isEmpty()) return null;
        List<CityRegion> list = new ArrayList<>(regions.values());
        CityRegion chosen = list.get(rng.nextInt(list.size()));
        return chosen.randomPointXZ(rng);
    }

    /**
     * Returns a random wander point within a specific named region.
     * Returns null if the region doesn't exist.
     */
    public int[] randomWanderPointIn(String regionName) {
        CityRegion r = regions.get(regionName.toLowerCase(Locale.ROOT));
        if (r == null) return null;
        return r.randomPointXZ(rng);
    }

    /**
     * Builds a context string describing the city's zones, injected into NPC AI prompts.
     * e.g. "The city has these zones: downtown (commercial), residential (housing)."
     */
    public String buildCityContextString() {
        if (regions.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("City zones: ");
        List<CityRegion> list = new ArrayList<>(regions.values());
        for (int i = 0; i < list.size(); i++) {
            CityRegion r = list.get(i);
            sb.append(r.name);
            if (!r.description.isEmpty()) sb.append(" (").append(r.description).append(")");
            if (i < list.size() - 1) sb.append(", ");
        }
        sb.append(".");
        return sb.toString();
    }

    public void setDescription(String regionName, String description) {
        CityRegion r = regions.get(regionName.toLowerCase(Locale.ROOT));
        if (r != null) { r.description = description; setDirty(); }
    }

    // ---- NBT Serialization ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        regions.values().forEach(r -> {
            CompoundTag t = new CompoundTag();
            t.putString("name", r.name);
            t.putInt("minX", r.minX); t.putInt("minY", r.minY); t.putInt("minZ", r.minZ);
            t.putInt("maxX", r.maxX); t.putInt("maxY", r.maxY); t.putInt("maxZ", r.maxZ);
            t.putString("dimension", r.dimension);
            t.putString("description", r.description != null ? r.description : "");
            list.add(t);
        });
        tag.put("Regions", list);
        return tag;
    }

    private CityRegionData load(CompoundTag tag) {
        ListTag list = tag.getList("Regions", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String name = t.getString("name");
            if (name.isEmpty()) continue;
            CityRegion r = new CityRegion(name,
                    t.getInt("minX"), t.getInt("minY"), t.getInt("minZ"),
                    t.getInt("maxX"), t.getInt("maxY"), t.getInt("maxZ"),
                    t.getString("dimension"));
            r.description = t.getString("description");
            regions.put(name, r);
        }
        return this;
    }
}
