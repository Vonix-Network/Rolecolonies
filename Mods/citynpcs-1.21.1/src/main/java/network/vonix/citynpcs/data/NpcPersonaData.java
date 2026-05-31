package network.vonix.citynpcs.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Stores personality traits, backstory, relationships, and mood for each NPC.
 * Injected into the AI prompt to give NPCs unique character.
 */
public class NpcPersonaData extends SavedData {

    public static final String DATA_NAME = "citynpcs_personas";

    public static final Factory<NpcPersonaData> FACTORY = new Factory<>(
            NpcPersonaData::new,
            (tag, registries) -> new NpcPersonaData().load(tag)
    );

    public static class NpcPersona {
        public String npcUuid;
        public String name;
        public List<String> traits = new ArrayList<>();
        public String backstory = "";
        public String currentMood = "neutral";
        public long lastMoodUpdateEpoch = 0;
        public Map<String, String> relationships = new HashMap<>(); // otherNpcUuid -> opinion string

        public NpcPersona(String npcUuid) {
            this.npcUuid = npcUuid;
        }

        public String buildPersonaSystemPrompt() {
            StringBuilder sb = new StringBuilder();
            if (name != null && !name.isEmpty()) sb.append("Your name is ").append(name).append(". ");
            if (!traits.isEmpty()) {
                sb.append("Your personality traits: ").append(String.join(", ", traits)).append(". ");
            }
            if (!backstory.isEmpty()) {
                sb.append("Background: ").append(backstory).append(" ");
            }
            sb.append("Your current mood is ").append(currentMood).append(". ");
            return sb.toString().trim();
        }
    }

    private final Map<String, NpcPersona> personas = new HashMap<>();

    public NpcPersona getOrCreate(String npcUuid) {
        return personas.computeIfAbsent(npcUuid, NpcPersona::new);
    }

    public NpcPersona get(String npcUuid) {
        return personas.get(npcUuid);
    }

    public void setPersona(String npcUuid, String name, List<String> traits, String backstory, String mood) {
        NpcPersona p = getOrCreate(npcUuid);
        if (name != null) p.name = name;
        if (traits != null) p.traits = new ArrayList<>(traits);
        if (backstory != null) p.backstory = backstory;
        if (mood != null) p.currentMood = mood;
        setDirty();
    }

    public void setMood(String npcUuid, String mood) {
        NpcPersona p = getOrCreate(npcUuid);
        p.currentMood = mood;
        p.lastMoodUpdateEpoch = System.currentTimeMillis();
        setDirty();
    }

    public void addTrait(String npcUuid, String trait) {
        NpcPersona p = getOrCreate(npcUuid);
        if (!p.traits.contains(trait)) {
            p.traits.add(trait);
            setDirty();
        }
    }

    public Collection<NpcPersona> getAllPersonas() {
        return Collections.unmodifiableCollection(personas.values());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        personas.values().forEach(p -> {
            CompoundTag pt = new CompoundTag();
            pt.putString("npcUuid", p.npcUuid);
            if (p.name != null) pt.putString("name", p.name);
            
            ListTag traitsList = new ListTag();
            p.traits.forEach(trait -> {
                CompoundTag stringTag = new CompoundTag();
                stringTag.putString("v", trait); // NBT string tags in lists can be tricky, easier to wrap in compound if doing manually or just StringTag
                traitsList.add(net.minecraft.nbt.StringTag.valueOf(trait));
            });
            pt.put("traits", traitsList);
            
            pt.putString("backstory", p.backstory);
            pt.putString("currentMood", p.currentMood);
            pt.putLong("lastMoodUpdateEpoch", p.lastMoodUpdateEpoch);
            
            CompoundTag rels = new CompoundTag();
            p.relationships.forEach(rels::putString);
            pt.put("relationships", rels);
            
            list.add(pt);
        });
        tag.put("Personas", list);
        return tag;
    }

    private NpcPersonaData load(CompoundTag tag) {
        ListTag list = tag.getList("Personas", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag pt = list.getCompound(i);
            String uuid = pt.getString("npcUuid");
            NpcPersona p = new NpcPersona(uuid);
            if (pt.contains("name")) p.name = pt.getString("name");
            
            if (pt.contains("traits", Tag.TAG_LIST)) {
                ListTag traitsList = pt.getList("traits", Tag.TAG_STRING);
                for (int j = 0; j < traitsList.size(); j++) {
                    p.traits.add(traitsList.getString(j));
                }
            }
            
            p.backstory = pt.getString("backstory");
            p.currentMood = pt.getString("currentMood");
            p.lastMoodUpdateEpoch = pt.getLong("lastMoodUpdateEpoch");
            
            if (pt.contains("relationships", Tag.TAG_COMPOUND)) {
                CompoundTag rels = pt.getCompound("relationships");
                for (String key : rels.getAllKeys()) {
                    p.relationships.put(key, rels.getString(key));
                }
            }
            
            personas.put(uuid, p);
        }
        return this;
    }
}
