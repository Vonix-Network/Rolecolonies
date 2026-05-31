package network.vonix.cityestates;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

public class PropertyProtectionSystem {

    private static boolean canModify(Player player, BlockPos pos) {
        if (player.level().isClientSide) return true;
        if (player.hasPermissions(2)) return true; // Admins can bypass

        ServerLevel level = (ServerLevel) player.level();
        PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);

        boolean insideAnyRegion = false;
        for (PropertyData.Property p : data.getAllProperties()) {
            for (PropertyData.RegionBox region : p.regions) {
                if (region.contains(pos)) {
                    insideAnyRegion = true;
                    // If the player is the tenant of THIS property, they can modify it.
                    if (player.getStringUUID().equals(p.tenantUuid)) {
                        return true;
                    }
                }
            }
        }

        // If it's inside a region and they aren't the tenant, deny access.
        // If it's not inside any region, allow access.
        return !insideAnyRegion;
    }

    private static void sendWarning(Player player) {
        player.displayClientMessage(Component.literal("§cYou do not have permission to modify this rented property!"), true);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!canModify(event.getPlayer(), event.getPos())) {
            event.setCanceled(true);
            sendWarning(event.getPlayer());
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (!canModify(player, event.getPos())) {
                event.setCanceled(true);
                sendWarning(player);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        // Only block interaction if they are clicking a block inside the region
        if (!canModify(event.getEntity(), event.getPos())) {
            event.setCanceled(true);
            sendWarning(event.getEntity());
        }
    }
}
