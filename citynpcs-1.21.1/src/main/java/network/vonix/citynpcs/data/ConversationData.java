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
 * History is a list of alternating user/assistant messages.
 * Capped at CityNPCsConfig.MAX_CONVERSATION_HISTORY turns.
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
    
    /** key = "npcUUID", value = "hotelId" */
    private final Map<String, String> npcHotels = new HashMap<>();

    // ---- API ----
    
    public void setHotel(String npcUuid, String hotelId) {
        if (hotelId == null || hotelId.isEmpty()) npcHotels.remove(npcUuid);
        else npcHotels.put(npcUuid, hotelId);
        setDirty();
    }
    
    public String getHotel(String npcUuid) {
        return npcHotels.get(npcUuid);
    }

    private static String key(String playerUuid, String npcUuid) {
        return playerUuid + ":" + npcUuid;
    }

    /**
     * Returns the conversation history for a specific player-NPC pair.
     * Returns an empty list if no history exists.
     */
    public List<Message> getHistory(String playerUuid, String npcUuid) {
        return Collections.unmodifiableList(
                conversations.getOrDefault(key(playerUuid, npcUuid), List.of()));
    }

    /**
     * Appends a message to the history, pruning old turns if over the cap.
     */
    public void appendMessage(String playerUuid, String npcUuid, String role, String content, int maxTurns) {
        String k = key(playerUuid, npcUuid);
        List<Message> history = conversations.computeIfAbsent(k, ignored -> new ArrayList<>());
        history.add(new Message(role, content));

        // Prune: each "turn" is 2 messages (user + assistant). Max messages = maxTurns * 2.
        int maxMessages = maxTurns * 2;
        while (history.size() > maxMessages) {
            history.remove(0);
        }
        setDirty();
    }

    /**
     * Clears conversation history for a player-NPC pair.
     */
    public void clearHistory(String playerUuid, String npcUuid) {
        conversations.remove(key(playerUuid, npcUuid));
        setDirty();
    }

    // ---- NBT Serialization ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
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
        
        CompoundTag hotelsTag = new CompoundTag();
        npcHotels.forEach(hotelsTag::putString);
        tag.put("NpcHotels", hotelsTag);
        
        return tag;
    }

    private ConversationData load(CompoundTag tag) {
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
        
        if (tag.contains("NpcHotels", Tag.TAG_COMPOUND)) {
            CompoundTag hotelsTag = tag.getCompound("NpcHotels");
            for (String key : hotelsTag.getAllKeys()) {
                npcHotels.put(key, hotelsTag.getString(key));
            }
        }
        
        return this;
    }
}
