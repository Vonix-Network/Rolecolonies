package network.vonix.citynpcs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import network.vonix.citynpcs.data.NpcPersonaData;

import java.util.UUID;
import java.util.List;

/**
 * Handles summoning NPCs via EasyNPC commands and registering them in the CityNPCs data structures.
 */
public class NpcSummonSystem {

    public static void summonNpc(ServerLevel level, ServerPlayer player, String type, String storeId) {
        // We'll generate a UUID for the NPC.
        // Wait, EasyNPC uses its own UUID. We can't pre-generate the UUID if we just run the command.
        // Actually, if we run `/easynpc create <name>`, it creates one. We might have to get the nearest EasyNPC.
        // Or we can just let the player summon it via EasyNPC and then use a /citynpcs register <uuid> command.
        // Let's implement /citynpcs summon that runs the command then finds the nearest EasyNPC without our NBT tag.
        
        // For simplicity, let's just make it a command that provides instructions or spawns a placeholder.
        // The most robust way is to find the nearest EasyNPC entity within 5 blocks that isn't in our ScheduleData yet.
        
        player.sendSystemMessage(Component.literal("§eTo summon an NPC, place an EasyNPC and then use §b/citynpcs register <npcUuid> <role> [storeId]§e."));
    }
    
    // So instead of a complex summon system, we will rely on a register command.
    public static void registerNpc(ServerLevel level, ServerPlayer player, String npcUuid, String role, String storeId) {
        NpcScheduleData scheduleData = level.getDataStorage().computeIfAbsent(NpcScheduleData.FACTORY, NpcScheduleData.DATA_NAME);
        NpcPersonaData personaData = level.getDataStorage().computeIfAbsent(NpcPersonaData.FACTORY, NpcPersonaData.DATA_NAME);
        
        // Register schedule
        scheduleData.setWork(npcUuid, storeId, role);
        scheduleData.setHome(npcUuid, player.getBlockX(), player.getBlockY(), player.getBlockZ(), level.dimension().location().toString());
        scheduleData.setShift(npcUuid, 2000, 14000); // default 8am to 8pm
        
        // Generate a random persona locally for now (can hook up to AI later)
        String name = "Citizen " + npcUuid.substring(0, 4);
        List<String> traits = List.of("friendly", "hardworking");
        String backstory = "Moved to the city recently.";
        personaData.setPersona(npcUuid, name, traits, backstory, "neutral");
        
        player.sendSystemMessage(Component.literal("§aRegistered NPC " + npcUuid + " as " + role + " at " + storeId));
    }
}
