package network.vonix.citynpcs.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Persists all active task assignments for employees.
 *
 * A task is assigned by a Manager NPC when a player clocks in.
 * The player crafts items and hands them to the Waiter NPC.
 * Payment is processed by the Manager based on handedIn count.
 */
public class TaskData extends SavedData {

    public static final String DATA_NAME = "citynpcs_tasks";

    public static final Factory<TaskData> FACTORY = new Factory<>(
            TaskData::new,
            (tag, registries) -> new TaskData().load(tag)
    );

    /** Represents a single task assigned to a player. */
    public static class ActiveTask {
        public final String taskId;         // Unique task ID (UUID string)
        public final String playerUuid;
        public final String storeId;
        public final String managerNpcUuid;
        public final String itemId;         // resource location, e.g. "farmersdelight:pizza"
        public final int quantityRequired;
        public int handedIn;                // How many have been delivered to the waiter
        public int paid;                    // How many the manager has already paid for
        public final long rewardPerItemCents; // Saro's Money cents per item
        public final long createdEpoch;
        public boolean completed;           // True if quantityRequired == handedIn
        public int deliveryX, deliveryY, deliveryZ;
        public String deliveryDimension;

        public ActiveTask(String playerUuid, String storeId, String managerNpcUuid,
                          String itemId, int quantityRequired, long rewardPerItemCents) {
            this.taskId = UUID.randomUUID().toString();
            this.playerUuid = playerUuid;
            this.storeId = storeId;
            this.managerNpcUuid = managerNpcUuid;
            this.itemId = itemId;
            this.quantityRequired = quantityRequired;
            this.handedIn = 0;
            this.paid = 0;
            this.rewardPerItemCents = rewardPerItemCents;
            this.createdEpoch = System.currentTimeMillis() / 1000;
            this.completed = false;
        }

        /** Returns how many items are owed but not yet delivered. */
        public int remaining() {
            return quantityRequired - handedIn;
        }

        /** Returns items that have been handed in but not yet paid for. */
        public int unpaidHandedIn() {
            return handedIn - paid;
        }

        /** Total earnings for fully handed-in items. */
        public long totalUnpaidCents() {
            return (long) unpaidHandedIn() * rewardPerItemCents;
        }
    }

    /** playerUuid -> list of active tasks */
    private final Map<String, List<ActiveTask>> playerTasks = new HashMap<>();

    // ---- API ----

    /** Creates a new task and adds it to the player's task list. */
    public ActiveTask createTask(String playerUuid, String storeId, String managerNpcUuid,
                                  String itemId, int quantity, long rewardPerItemCents) {
        ActiveTask task = new ActiveTask(playerUuid, storeId, managerNpcUuid, itemId, quantity, rewardPerItemCents);
        playerTasks.computeIfAbsent(playerUuid, k -> new ArrayList<>()).add(task);
        setDirty();
        return task;
    }

    /** Creates a new task with delivery coordinates and adds it to the player's task list. */
    public ActiveTask createTask(String playerUuid, String storeId, String managerNpcUuid,
                                  String itemId, int quantity, long rewardPerItemCents,
                                  int deliveryX, int deliveryY, int deliveryZ, String deliveryDimension) {
        ActiveTask task = new ActiveTask(playerUuid, storeId, managerNpcUuid, itemId, quantity, rewardPerItemCents);
        task.deliveryX = deliveryX;
        task.deliveryY = deliveryY;
        task.deliveryZ = deliveryZ;
        task.deliveryDimension = deliveryDimension != null ? deliveryDimension : "minecraft:overworld";
        playerTasks.computeIfAbsent(playerUuid, k -> new ArrayList<>()).add(task);
        setDirty();
        return task;
    }

    /** Returns all active (non-completed) tasks for a player. */
    public List<ActiveTask> getActiveTasks(String playerUuid) {
        return playerTasks.getOrDefault(playerUuid, List.of())
                .stream()
                .filter(t -> !t.completed)
                .toList();
    }

    /** Returns all tasks for a player at a specific store. */
    public List<ActiveTask> getTasksForStore(String playerUuid, String storeId) {
        return playerTasks.getOrDefault(playerUuid, List.of())
                .stream()
                .filter(t -> !t.completed && t.storeId.equals(storeId))
                .toList();
    }

    /**
     * Records item hand-off to a waiter. Adds to handedIn count.
     * @param playerUuid The employee.
     * @param storeId    The store the waiter belongs to.
     * @param itemId     The item resource location being handed in.
     * @param quantity   How many are being handed in.
     * @return The number of items that were actually accepted (may be less than quantity if task is full).
     */
    public int recordHandOff(String playerUuid, String storeId, String itemId, int quantity) {
        List<ActiveTask> tasks = playerTasks.getOrDefault(playerUuid, List.of());
        for (ActiveTask task : tasks) {
            if (!task.completed && task.storeId.equals(storeId) && task.itemId.equals(itemId)) {
                int canAccept = task.remaining();
                int accepted = Math.min(canAccept, quantity);
                task.handedIn += accepted;
                if (task.handedIn >= task.quantityRequired) {
                    task.completed = true;
                }
                setDirty();
                return accepted;
            }
        }
        return 0; // No matching active task
    }

    /**
     * Marks unpaid handed-in items as paid. Called by the manager during payroll.
     * @return The total cents paid out.
     */
    public long processPayment(String playerUuid, String storeId) {
        List<ActiveTask> tasks = playerTasks.getOrDefault(playerUuid, List.of());
        long totalPaid = 0;
        for (ActiveTask task : tasks) {
            if (task.storeId.equals(storeId) && task.unpaidHandedIn() > 0) {
                long payment = task.totalUnpaidCents();
                task.paid = task.handedIn;
                totalPaid += payment;
            }
        }
        if (totalPaid > 0) setDirty();
        return totalPaid;
    }

    /** Removes all completed and fully-paid tasks for a player at a store. */
    public void pruneCompletedTasks(String playerUuid, String storeId) {
        List<ActiveTask> tasks = playerTasks.get(playerUuid);
        if (tasks == null) return;
        tasks.removeIf(t -> t.storeId.equals(storeId) && t.completed && t.unpaidHandedIn() == 0);
        setDirty();
    }

    // ---- NBT Serialization ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag allTasks = new CompoundTag();
        playerTasks.forEach((playerUuid, tasks) -> {
            ListTag taskList = new ListTag();
            tasks.forEach(t -> {
                CompoundTag tTag = new CompoundTag();
                tTag.putString("taskId", t.taskId);
                tTag.putString("playerUuid", t.playerUuid);
                tTag.putString("storeId", t.storeId);
                tTag.putString("managerNpcUuid", t.managerNpcUuid);
                tTag.putString("itemId", t.itemId);
                tTag.putInt("quantityRequired", t.quantityRequired);
                tTag.putInt("handedIn", t.handedIn);
                tTag.putInt("paid", t.paid);
                tTag.putLong("rewardPerItemCents", t.rewardPerItemCents);
                tTag.putLong("createdEpoch", t.createdEpoch);
                tTag.putBoolean("completed", t.completed);
                tTag.putInt("deliveryX", t.deliveryX);
                tTag.putInt("deliveryY", t.deliveryY);
                tTag.putInt("deliveryZ", t.deliveryZ);
                tTag.putString("deliveryDimension", t.deliveryDimension != null ? t.deliveryDimension : "minecraft:overworld");
                taskList.add(tTag);
            });
            allTasks.put(playerUuid, taskList);
        });
        tag.put("Tasks", allTasks);
        return tag;
    }

    private TaskData load(CompoundTag tag) {
        CompoundTag allTasks = tag.getCompound("Tasks");
        for (String playerUuid : allTasks.getAllKeys()) {
            ListTag taskList = allTasks.getList(playerUuid, Tag.TAG_COMPOUND);
            List<ActiveTask> tasks = new ArrayList<>();
            for (int i = 0; i < taskList.size(); i++) {
                CompoundTag tTag = taskList.getCompound(i);
                ActiveTask t = new ActiveTask(
                        tTag.getString("playerUuid"),
                        tTag.getString("storeId"),
                        tTag.getString("managerNpcUuid"),
                        tTag.getString("itemId"),
                        tTag.getInt("quantityRequired"),
                        tTag.getLong("rewardPerItemCents")
                );
                // Restore mutable fields
                t.handedIn = tTag.getInt("handedIn");
                t.paid = tTag.getInt("paid");
                t.completed = tTag.getBoolean("completed");
                t.deliveryX = tTag.getInt("deliveryX");
                t.deliveryY = tTag.getInt("deliveryY");
                t.deliveryZ = tTag.getInt("deliveryZ");
                t.deliveryDimension = tTag.getString("deliveryDimension");
                tasks.add(t);
            }
            playerTasks.put(playerUuid, tasks);
        }
        return this;
    }
}
