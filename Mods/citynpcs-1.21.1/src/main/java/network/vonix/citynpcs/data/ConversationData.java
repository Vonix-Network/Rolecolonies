package network.vonix.citynpcs.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Stores per-NPC per-player conversation history on the server.
 * Key format: "playerUUID:npcUUID"
 *
 * Also stores NPC-level metadata:
 *   - Hotel assignment (for receptionist NPCs)
 *   - Role assignment (manager, waiter, chef, delivery, receptionist, cashier)
 *   - Store ID (for store-assigned NPCs)
 */
public class ConversationData extends SavedData {

    public static final String DATA_NAME = "citynpcs_conversations";

    public static final Factory<ConversationData> FACTORY = new Factory<>(
            ConversationData::new,
            (tag, registries) -> new ConversationData().load(tag)
    );

    public static class Message {
        public final String role;   // "user" or "assistant"
        public final String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    /** key = "playerUUID:npcUUID", value = ordered list of messages */
    private final Map<String, List<Message>> conversations = new HashMap<>();

    /** key = npcUUID, value = hotelId (for receptionist NPCs) */
    private final Map<String, String> npcHotels = new HashMap<>();

    /**
     * key = npcUUID, value = role string.
     * Valid roles: "manager", "waiter", "chef", "delivery", "receptionist", "cashier"
     */
    private final Map<String, String> npcRoleType = new HashMap<>();

    /**
     * key = npcUUID, value = storeId the NPC is assigned to.
     * Used in conjunction with npcRoleType for store NPCs.
     */
    private final Map<String, String> npcRoleStore = new HashMap<>();

    // ---- Hotel API (legacy, preserved for /citynpcs sethotel) ----

    public void setHotel(String npcUuid, String hotelId) {
        if (hotelId == null || hotelId.isEmpty()) npcHotels.remove(npcUuid);
        else npcHotels.put(npcUuid, hotelId);
        setDirty();
    }

    public String getHotel(String npcUuid) {
        return npcHotels.get(npcUuid);
    }

    // ---- Role API ----

    /**
     * Assigns a role and optional store to an NPC.
     * @param npcUuid  The NPC's UUID string.
     * @param role     The role name (e.g. "manager", "waiter", "chef"). Null/empty to clear.
     * @param storeId  The store this NPC belongs to. Null/empty for no store.
     */
    public void setNpcRole(String npcUuid, String role, String storeId) {
        if (role == null || role.isEmpty()) {
            npcRoleType.remove(npcUuid);
            npcRoleStore.remove(npcUuid);
        } else {
            npcRoleType.put(npcUuid, role.toLowerCase(java.util.Locale.ROOT));
            if (storeId != null && !storeId.isEmpty()) {
                npcRoleStore.put(npcUuid, storeId);
            } else {
                npcRoleStore.remove(npcUuid);
            }
        }
        setDirty();
    }

    /** Returns the role for this NPC, or null if unassigned. */
    public String getNpcRole(String npcUuid) {
        return npcRoleType.get(npcUuid);
    }

    /** Returns the storeId this NPC is assigned to, or null. */
    public String getNpcRoleStore(String npcUuid) {
        return npcRoleStore.get(npcUuid);
    }

    /** Returns true if this NPC has any role assignment. */
    public boolean hasRole(String npcUuid) {
        return npcRoleType.containsKey(npcUuid);
    }

    /** Returns true if this NPC is a store manager. */
    public boolean isManager(String npcUuid) {
        return "manager".equals(npcRoleType.get(npcUuid));
    }

    // ---- Conversation API ----

    private static String key(String playerUuid, String npcUuid) {
        return playerUuid + ":" + npcUuid;
    }

    /** Returns the conversation history for a specific player-NPC pair. */
    public List<Message> getHistory(String playerUuid, String npcUuid) {
        return Collections.unmodifiableList(
                conversations.getOrDefault(key(playerUuid, npcUuid), List.of()));
    }

    /** Appends a message to the history, pruning old turns if over the cap. */
    public void appendMessage(String playerUuid, String npcUuid, String role, String content, int maxTurns) {
        String k = key(playerUuid, npcUuid);
        List<Message> history = conversations.computeIfAbsent(k, ignored -> new ArrayList<>());
        history.add(new Message(role, content));

        int maxMessages = maxTurns * 2;
        while (history.size() > maxMessages) {
            history.remove(0);
        }
        setDirty();
    }

    /** Clears conversation history for a player-NPC pair. */
    public void clearHistory(String playerUuid, String npcUuid) {
        conversations.remove(key(playerUuid, npcUuid));
        setDirty();
    }

    // ---- NBT Serialization ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        // Conversations
        CompoundTag allConversations = new CompoundTag();
        conversations.forEach((key, messages) -> {
            ListTag messageList = new ListTag();
            messages.forEach(msg -> {
                CompoundTag msgTag = new CompoundTag();
                msgTag.putString("role", msg.role);
                msgTag.putString("content", msg.content);
                messageList.add(msgTag);
            });
            allConversations.put(key, messageList);
        });
        tag.put("Conversations", allConversations);

        // Hotels
        CompoundTag hotelsTag = new CompoundTag();
        npcHotels.forEach(hotelsTag::putString);
        tag.put("NpcHotels", hotelsTag);

        // Roles
        CompoundTag rolesTag = new CompoundTag();
        npcRoleType.forEach(rolesTag::putString);
        tag.put("NpcRoleType", rolesTag);

        CompoundTag roleStoresTag = new CompoundTag();
        npcRoleStore.forEach(roleStoresTag::putString);
        tag.put("NpcRoleStore", roleStoresTag);

        return tag;
    }

    private ConversationData load(CompoundTag tag) {
        // Conversations
        CompoundTag allConversations = tag.getCompound("Conversations");
        for (String key : allConversations.getAllKeys()) {
            ListTag messageList = allConversations.getList(key, Tag.TAG_COMPOUND);
            List<Message> messages = new ArrayList<>();
            for (int i = 0; i < messageList.size(); i++) {
                CompoundTag msgTag = messageList.getCompound(i);
                messages.add(new Message(msgTag.getString("role"), msgTag.getString("content")));
            }
            conversations.put(key, messages);
        }

        // Hotels
        if (tag.contains("NpcHotels", Tag.TAG_COMPOUND)) {
            CompoundTag hotelsTag = tag.getCompound("NpcHotels");
            for (String key : hotelsTag.getAllKeys()) {
                npcHotels.put(key, hotelsTag.getString(key));
            }
        }

        // Roles
        if (tag.contains("NpcRoleType", Tag.TAG_COMPOUND)) {
            CompoundTag rolesTag = tag.getCompound("NpcRoleType");
            for (String key : rolesTag.getAllKeys()) {
                npcRoleType.put(key, rolesTag.getString(key));
            }
        }
        if (tag.contains("NpcRoleStore", Tag.TAG_COMPOUND)) {
            CompoundTag roleStoresTag = tag.getCompound("NpcRoleStore");
            for (String key : roleStoresTag.getAllKeys()) {
                npcRoleStore.put(key, roleStoresTag.getString(key));
            }
        }

        return this;
    }
}
