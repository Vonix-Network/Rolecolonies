package network.vonix.citynpcs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;

import java.util.UUID;

/**
 * Handles cross-mod navigation for NPCs (EasyNPCs).
 * Attempts to cast to PathfinderMob first, then uses reflection if it's a custom entity class.
 */
public class NpcNavigationHelper {

    public static boolean navigateTo(ServerLevel level, String npcUuid, double x, double y, double z, double speed) {
        Entity entity = findEntityByUuid(level, npcUuid);
        if (entity == null) return false;

        if (entity instanceof PathfinderMob mob) {
            mob.getNavigation().moveTo(x, y, z, speed);
            return true;
        }

        // Reflection fallback for EasyNPC if it doesn't extend PathfinderMob directly
        try {
            Object navigation = entity.getClass().getMethod("getNavigation").invoke(entity);
            if (navigation != null) {
                navigation.getClass().getMethod("moveTo", double.class, double.class, double.class, double.class)
                        .invoke(navigation, x, y, z, speed);
                return true;
            }
        } catch (Exception e) {
            // Log if needed, but fail silently for regular updates
        }
        return false;
    }

    public static void stopNavigation(ServerLevel level, String npcUuid) {
        Entity entity = findEntityByUuid(level, npcUuid);
        if (entity == null) return;

        if (entity instanceof PathfinderMob mob) {
            mob.getNavigation().stop();
            return;
        }

        try {
            Object navigation = entity.getClass().getMethod("getNavigation").invoke(entity);
            if (navigation != null) {
                navigation.getClass().getMethod("stop").invoke(navigation);
            }
        } catch (Exception e) {
            // Ignored
        }
    }

    public static void lookAt(ServerLevel level, String npcUuid, Entity target) {
        Entity entity = findEntityByUuid(level, npcUuid);
        if (entity == null || target == null) return;
        
        if (entity instanceof PathfinderMob mob) {
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return;
        }

        try {
            Object lookControl = entity.getClass().getMethod("getLookControl").invoke(entity);
            if (lookControl != null) {
                lookControl.getClass().getMethod("setLookAt", Entity.class, float.class, float.class)
                        .invoke(lookControl, target, 30.0F, 30.0F);
            }
        } catch (Exception e) {
            // Ignored
        }
    }

    public static double distanceTo(ServerLevel level, String npcUuid, double x, double y, double z) {
        Entity entity = findEntityByUuid(level, npcUuid);
        if (entity == null) return Double.MAX_VALUE;
        return entity.distanceToSqr(x, y, z); // Returns squared distance
    }

    public static Entity findEntityByUuid(ServerLevel level, String uuidStr) {
        try {
            UUID uuid = UUID.fromString(uuidStr);
            return level.getEntity(uuid);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
