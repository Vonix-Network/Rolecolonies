package network.vonix.citynpcs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.List;
import java.util.Random;

/**
 * Tick-based state machine for NPC behavior.
 * Fires every 40 ticks (2s) to avoid lag.
 */
@EventBusSubscriber(modid = CityNPCs.MODID, bus = EventBusSubscriber.Bus.GAME)
public class NpcBehaviorSystem {

    private static int tickCounter = 0;
    private static final Random rng = new Random();

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().location().toString().equals("minecraft:overworld")) return;

        tickCounter++;
        if (tickCounter % 40 != 0) return; // Run every 2 seconds

        NpcScheduleData scheduleData = level.getDataStorage().computeIfAbsent(NpcScheduleData.FACTORY, NpcScheduleData.DATA_NAME);
        CityRegionData regionData = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
        
        java.util.Collection<NpcScheduleData.NpcSchedule> schedules = scheduleData.getAllSchedules();
        long timeOfDay = level.getDayTime() % 24000;

        for (NpcScheduleData.NpcSchedule schedule : schedules) {
            processNpc(level, schedule, timeOfDay, regionData, scheduleData);
        }
    }

    private static void processNpc(ServerLevel level, NpcScheduleData.NpcSchedule s, long timeOfDay, CityRegionData regionData, NpcScheduleData scheduleData) {
        boolean isWorkTime = isWorkTime(s, timeOfDay);

        switch (s.state) {
            case HOME_IDLE:
                if (isWorkTime) {
                    s.state = NpcScheduleData.NpcState.COMMUTING_TO_WORK;
                    scheduleData.setDirty();
                } else {
                    // Wander around home or city
                    wander(level, s, regionData, CityNPCsConfig.NPC_NAV_SPEED_COMMUTE.getAsDouble());
                }
                break;
                
            case COMMUTING_TO_WORK:
                if (!isWorkTime) {
                    s.state = NpcScheduleData.NpcState.COMMUTING_HOME;
                    scheduleData.setDirty();
                    break;
                }
                // Need to get first waypoint of the store via reflection to cityshops
                int[] storeEntrance = getStoreEntranceWaypoint(level, s.storeId, s.role);
                if (storeEntrance != null) {
                    NpcNavigationHelper.navigateTo(level, s.npcUuid, storeEntrance[0], storeEntrance[1], storeEntrance[2], CityNPCsConfig.NPC_NAV_SPEED_COMMUTE.getAsDouble());
                    if (NpcNavigationHelper.distanceTo(level, s.npcUuid, storeEntrance[0], storeEntrance[1], storeEntrance[2]) < (CityNPCsConfig.NPC_ARRIVAL_THRESHOLD.getAsDouble() * CityNPCsConfig.NPC_ARRIVAL_THRESHOLD.getAsDouble())) {
                        s.state = NpcScheduleData.NpcState.AT_WORK_DWELLING;
                        s.currentWaypointIndex = 0;
                        scheduleData.setDirty();
                    }
                } else {
                    // No waypoints defined, just pretend we are at work
                    s.state = NpcScheduleData.NpcState.AT_WORK_DWELLING;
                    scheduleData.setDirty();
                }
                break;

            case AT_WORK_DWELLING:
                if (!isWorkTime) {
                    s.state = NpcScheduleData.NpcState.COMMUTING_HOME;
                    scheduleData.setDirty();
                    break;
                }
                // Occasionally move to a different work waypoint
                if (rng.nextInt(10) == 0) {
                    s.state = NpcScheduleData.NpcState.AT_WORK_MOVING;
                    s.currentWaypointIndex++; // naive cycle
                    scheduleData.setDirty();
                }
                break;

            case AT_WORK_MOVING:
                if (!isWorkTime) {
                    s.state = NpcScheduleData.NpcState.COMMUTING_HOME;
                    scheduleData.setDirty();
                    break;
                }
                int[] nextWp = getStoreWaypoint(level, s.storeId, s.role, s.currentWaypointIndex);
                if (nextWp != null) {
                    NpcNavigationHelper.navigateTo(level, s.npcUuid, nextWp[0], nextWp[1], nextWp[2], CityNPCsConfig.NPC_NAV_SPEED_WORK.getAsDouble());
                    if (NpcNavigationHelper.distanceTo(level, s.npcUuid, nextWp[0], nextWp[1], nextWp[2]) < 4.0) { // squared
                        s.state = NpcScheduleData.NpcState.AT_WORK_DWELLING;
                        scheduleData.setDirty();
                    }
                } else {
                    s.currentWaypointIndex = 0;
                    s.state = NpcScheduleData.NpcState.AT_WORK_DWELLING;
                    scheduleData.setDirty();
                }
                break;

            case COMMUTING_HOME:
                if (isWorkTime) {
                    s.state = NpcScheduleData.NpcState.COMMUTING_TO_WORK;
                    scheduleData.setDirty();
                    break;
                }
                NpcNavigationHelper.navigateTo(level, s.npcUuid, s.homeX, s.homeY, s.homeZ, CityNPCsConfig.NPC_NAV_SPEED_COMMUTE.getAsDouble());
                if (NpcNavigationHelper.distanceTo(level, s.npcUuid, s.homeX, s.homeY, s.homeZ) < 9.0) {
                    s.state = NpcScheduleData.NpcState.HOME_IDLE;
                    scheduleData.setDirty();
                }
                break;

            case DELIVERING:
                NpcNavigationHelper.navigateTo(level, s.npcUuid, s.deliveryTargetX, s.deliveryTargetY, s.deliveryTargetZ, CityNPCsConfig.NPC_NAV_SPEED_DELIVERY.getAsDouble());
                if (NpcNavigationHelper.distanceTo(level, s.npcUuid, s.deliveryTargetX, s.deliveryTargetY, s.deliveryTargetZ) < 9.0) {
                    // Arrived!
                    if (s.deliveryOrderId != null) {
                        PizzaDeliverySystem.onDeliveryArrived(level, s.npcUuid, s.deliveryOrderId);
                    } else {
                        s.state = NpcScheduleData.NpcState.RETURNING_FROM_DELIVERY;
                        scheduleData.setDirty();
                    }
                }
                break;

            case RETURNING_FROM_DELIVERY:
                int[] entrance = getStoreEntranceWaypoint(level, s.storeId, s.role);
                if (entrance != null) {
                    NpcNavigationHelper.navigateTo(level, s.npcUuid, entrance[0], entrance[1], entrance[2], CityNPCsConfig.NPC_NAV_SPEED_COMMUTE.getAsDouble());
                    if (NpcNavigationHelper.distanceTo(level, s.npcUuid, entrance[0], entrance[1], entrance[2]) < 9.0) {
                        s.state = isWorkTime ? NpcScheduleData.NpcState.AT_WORK_DWELLING : NpcScheduleData.NpcState.COMMUTING_HOME;
                        s.deliveryOrderId = null;
                        scheduleData.setDirty();
                    }
                } else {
                    s.state = isWorkTime ? NpcScheduleData.NpcState.AT_WORK_DWELLING : NpcScheduleData.NpcState.COMMUTING_HOME;
                    scheduleData.setDirty();
                }
                break;
        }
    }

    private static boolean isWorkTime(NpcScheduleData.NpcSchedule s, long timeOfDay) {
        if (s.shiftStartTick < s.shiftEndTick) {
            return timeOfDay >= s.shiftStartTick && timeOfDay <= s.shiftEndTick;
        } else {
            // Shift crosses midnight
            return timeOfDay >= s.shiftStartTick || timeOfDay <= s.shiftEndTick;
        }
    }

    private static void wander(ServerLevel level, NpcScheduleData.NpcSchedule s, CityRegionData regionData, double speed) {
        if (rng.nextInt(20) == 0) { // 1 in 20 chance to pick a new wander point every 2s
            int[] pt = regionData.randomWanderPoint();
            if (pt != null) {
                NpcNavigationHelper.navigateTo(level, s.npcUuid, pt[0], pt[1], pt[2], speed);
            } else {
                // Just wander near home
                int x = s.homeX + rng.nextInt(20) - 10;
                int z = s.homeZ + rng.nextInt(20) - 10;
                NpcNavigationHelper.navigateTo(level, s.npcUuid, x, s.homeY, z, speed);
            }
        }
    }

    // --- Reflection Helpers to CityShops StoreWaypointData ---
    
    private static int[] getStoreEntranceWaypoint(ServerLevel level, String storeId, String role) {
        return getStoreWaypoint(level, storeId, role, 0);
    }

    private static int[] getStoreWaypoint(ServerLevel level, String storeId, String role, int index) {
        if (!net.neoforged.fml.ModList.get().isLoaded("cityshops")) return null;
        try {
            Class<?> dataClass = Class.forName("network.vonix.cityshops.StoreWaypointData");
            Object data = level.getDataStorage().computeIfAbsent((net.minecraft.world.level.saveddata.SavedData.Factory) dataClass.getField("FACTORY").get(null), "cityshops_waypoints");
            List<?> waypoints = (List<?>) dataClass.getMethod("getWaypointsForRole", String.class, String.class).invoke(data, storeId, role);
            if (waypoints == null || waypoints.isEmpty()) return null;
            
            Object wp = waypoints.get(index % waypoints.size());
            int x = wp.getClass().getField("x").getInt(wp);
            int y = wp.getClass().getField("y").getInt(wp);
            int z = wp.getClass().getField("z").getInt(wp);
            return new int[]{x, y, z};
        } catch (Exception e) {
            return null;
        }
    }
}
