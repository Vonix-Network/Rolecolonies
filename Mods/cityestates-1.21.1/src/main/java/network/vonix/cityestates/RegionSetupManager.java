package network.vonix.cityestates;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RegionSetupManager {
    
    private static final Map<UUID, String> setupProperties = new HashMap<>();
    private static final Map<UUID, BlockPos> pos1Map = new HashMap<>();
    private static final Map<UUID, BlockPos> pos2Map = new HashMap<>();

    public static void enterSetupMode(Player player, String propertyId) {
        setupProperties.put(player.getUUID(), propertyId);
        pos1Map.remove(player.getUUID());
        pos2Map.remove(player.getUUID());
        player.sendSystemMessage(Component.literal("§a[CityEstates] Entered setup mode for property: " + propertyId));
        player.sendSystemMessage(Component.literal("§7Left-click with Zoning Tool to set Pos1. Right-click to set Pos2."));
    }

    public static void exitSetupMode(Player player) {
        setupProperties.remove(player.getUUID());
        pos1Map.remove(player.getUUID());
        pos2Map.remove(player.getUUID());
        player.sendSystemMessage(Component.literal("§a[CityEstates] Exited setup mode."));
    }

    public static String getSetupProperty(Player player) {
        return setupProperties.get(player.getUUID());
    }

    public static BlockPos getPos1(Player player) { return pos1Map.get(player.getUUID()); }
    public static BlockPos getPos2(Player player) { return pos2Map.get(player.getUUID()); }
    public static void clearPositions(Player player) {
        pos1Map.remove(player.getUUID());
        pos2Map.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        
        if (setupProperties.containsKey(player.getUUID()) && player.getMainHandItem().getItem() == CityEstates.ZONING_TOOL.get()) {
            event.setCanceled(true); // Prevent breaking block
            pos1Map.put(player.getUUID(), event.getPos());
            player.sendSystemMessage(Component.literal("§d[CityEstates] Pos1 set to: " + event.getPos().toShortString()));
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        if (setupProperties.containsKey(player.getUUID()) && player.getMainHandItem().getItem() == CityEstates.ZONING_TOOL.get()) {
            event.setCanceled(true); // Prevent block interaction/placement
            pos2Map.put(player.getUUID(), event.getPos());
            player.sendSystemMessage(Component.literal("§d[CityEstates] Pos2 set to: " + event.getPos().toShortString()));
        }
    }
}
