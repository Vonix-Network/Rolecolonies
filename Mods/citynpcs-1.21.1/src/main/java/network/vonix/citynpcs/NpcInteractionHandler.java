package network.vonix.citynpcs;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import network.vonix.citynpcs.data.TaskData;

/**
 * Listens for player interactions with Easy NPC entities and intercepts them
 * to open the CityNPCs chat GUI instead of Easy NPC's default dialog.
 *
 * Detection strategy: We check if the interacted entity's class name contains
 * "EasyNpc" or if the entity has a specific tag. This avoids hard-coding
 * class imports and keeps us resilient to Easy NPC version changes.
 * The entity class names to detect are configurable in CityNPCsConfig.
 */
public class NpcInteractionHandler {

    /** Entity class name fragments used to detect Easy NPC entities. */
    private static final String[] EASY_NPC_CLASS_HINTS = {
            "EasyNpc", "EasyNPC", "easynpc"
    };

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        var entity = event.getTarget();
        var player = event.getEntity();

        if (!isEasyNpc(entity)) return;

        if (!player.level().isClientSide) {
            if (!player.getMainHandItem().isEmpty()) {
                ServerLevel serverLevel = (ServerLevel) player.level();
                TaskData taskData = serverLevel.getDataStorage().computeIfAbsent(TaskData.FACTORY, TaskData.DATA_NAME);
                
                String playerUuid = player.getStringUUID();
                var activeTasks = taskData.getActiveTasks(playerUuid);
                
                String itemRegistryName = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString();
                
                for (TaskData.ActiveTask task : activeTasks) {
                    if (task.itemId.equals(itemRegistryName)) {
                        player.getMainHandItem().shrink(1);
                        taskData.recordHandOff(playerUuid, task.storeId, task.itemId, 1);
                        player.sendSystemMessage(Component.literal("[CityNPCs] Handed in 1x " + task.itemId + " for store " + task.storeId + "."));
                        
                        event.setCanceled(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        return;
                    }
                }
            }
        }

        // Cancel the vanilla/Easy NPC interaction
        event.setCanceled(true);

        if (player.level().isClientSide) {
            // Client-side: open the NPC chat screen
            openNpcChatScreen(entity);
        }
    }

    /**
     * Checks if the given entity is an Easy NPC by examining its class hierarchy.
     * Uses class name hints to avoid a hard compile dependency on Easy NPC.
     */
    private static boolean isEasyNpc(net.minecraft.world.entity.Entity entity) {
        Class<?> clazz = entity.getClass();
        while (clazz != null) {
            String name = clazz.getSimpleName();
            for (String hint : EASY_NPC_CLASS_HINTS) {
                if (name.contains(hint)) return true;
            }
            clazz = clazz.getSuperclass();
        }
        return false;
    }

    /**
     * Opens the NPC chat screen on the client side.
     * This method is only called on the logical client.
     * The actual screen class (NpcChatScreen) is implemented in the client-only module.
     *
     * NOTE: This will be wired up properly in Phase 2 when the GUI is built.
     * For now, it sends a test message to demonstrate the hookup works.
     */
    private static void openNpcChatScreen(net.minecraft.world.entity.Entity npcEntity) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
            new network.vonix.citynpcs.client.gui.NpcChatScreen(npcEntity.getUUID(), npcEntity.getName().getString())
        );
        CityNPCs.LOGGER.info("[CityNPCs] Intercepted Easy NPC interaction and opened Chat Screen for: {} ({})",
                npcEntity.getName().getString(), npcEntity.getUUID());
    }
}
