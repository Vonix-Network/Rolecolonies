package network.vonix.cityshops;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class ShopAdminCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("cityshops")
                .requires(src -> src.hasPermission(2))

                .then(Commands.literal("createstore")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("displayName", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                String displayName = StringArgumentType.getString(ctx, "displayName");
                                ServerLevel level = ctx.getSource().getLevel();
                                ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                                if (data.storeExists(storeId)) { ctx.getSource().sendFailure(Component.literal("Store '" + storeId + "' already exists.")); return 0; }
                                data.createStore(storeId, displayName);
                                ctx.getSource().sendSuccess(() -> Component.literal("Created store: " + displayName + " (" + storeId + ")"), true);
                                return 1;
                            }))))

                .then(Commands.literal("additem")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("itemId", StringArgumentType.word())
                            .then(Commands.argument("priceInCents", LongArgumentType.longArg(0))
                                .executes(ctx -> {
                                    String storeId = StringArgumentType.getString(ctx, "storeId");
                                    String itemId = StringArgumentType.getString(ctx, "itemId");
                                    long price = LongArgumentType.getLong(ctx, "priceInCents");
                                    ServerLevel level = ctx.getSource().getLevel();
                                    ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                                    if (!data.storeExists(storeId)) { ctx.getSource().sendFailure(Component.literal("Store '" + storeId + "' not found.")); return 0; }
                                    data.addItemToPool(storeId, itemId, price);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Added " + itemId + " to " + storeId + " for $" + (price / 100.0)), true);
                                    return 1;
                                })))))

                .then(Commands.literal("removeitem")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("itemId", StringArgumentType.word())
                            .executes(ctx -> {
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                String itemId = StringArgumentType.getString(ctx, "itemId");
                                ServerLevel level = ctx.getSource().getLevel();
                                ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                                data.removeItemFromPool(storeId, itemId);
                                ctx.getSource().sendSuccess(() -> Component.literal("Removed " + itemId + " from " + storeId), true);
                                return 1;
                            }))))

                .then(Commands.literal("restock")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .executes(ctx -> {
                            String storeId = StringArgumentType.getString(ctx, "storeId");
                            ServerLevel level = ctx.getSource().getLevel();
                            ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                            if (!data.storeExists(storeId)) { ctx.getSource().sendFailure(Component.literal("Store '" + storeId + "' not found.")); return 0; }
                            data.setLastRestockDay(storeId, -1L);
                            ctx.getSource().sendSuccess(() -> Component.literal("Restock queued for " + storeId + "."), true);
                            return 1;
                        })))

                .then(Commands.literal("info")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .executes(ctx -> {
                            String storeId = StringArgumentType.getString(ctx, "storeId");
                            ServerLevel level = ctx.getSource().getLevel();
                            ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                            if (!data.storeExists(storeId)) { ctx.getSource().sendFailure(Component.literal("Store '" + storeId + "' not found.")); return 0; }
                            StringBuilder sb = new StringBuilder("=== ").append(data.getStoreName(storeId)).append(" ===");
                            sb.append("\nPool: ").append(data.getItemPool(storeId).size()).append(" items");
                            sb.append("\nLast restock day: ").append(data.getLastRestockDay(storeId));
                            data.getItemPool(storeId).forEach(item -> sb.append("\n  - ").append(item).append(" ($").append(data.getItemPrice(storeId, item) / 100.0).append(")"));
                            ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                            return 1;
                        })))

                .then(Commands.literal("addbuying")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("itemId", StringArgumentType.word())
                            .then(Commands.argument("priceInCents", LongArgumentType.longArg(0))
                                .executes(ctx -> {
                                    String storeId = StringArgumentType.getString(ctx, "storeId");
                                    String itemId = StringArgumentType.getString(ctx, "itemId");
                                    long price = LongArgumentType.getLong(ctx, "priceInCents");
                                    ServerLevel level = ctx.getSource().getLevel();
                                    ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                                    if (!data.storeExists(storeId)) { ctx.getSource().sendFailure(Component.literal("Store '" + storeId + "' not found.")); return 0; }
                                    data.addItemToBuyPool(storeId, itemId, price);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Store " + storeId + " is now buying " + itemId + " for $" + (price / 100.0)), true);
                                    return 1;
                                })))))

                .then(Commands.literal("removebuying")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("itemId", StringArgumentType.word())
                            .executes(ctx -> {
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                String itemId = StringArgumentType.getString(ctx, "itemId");
                                ServerLevel level = ctx.getSource().getLevel();
                                ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                                data.removeItemFromBuyPool(storeId, itemId);
                                ctx.getSource().sendSuccess(() -> Component.literal("Store " + storeId + " stopped buying " + itemId), true);
                                return 1;
                            }))))

                .then(Commands.literal("sell")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("itemId", StringArgumentType.word())
                            .then(Commands.argument("quantity", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    String storeId = StringArgumentType.getString(ctx, "storeId");
                                    String itemId = StringArgumentType.getString(ctx, "itemId");
                                    int quantity = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "quantity");
                                    net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    
                                    // Normally you'd click a block, but the command allows doing it from anywhere if they know the store ID.
                                    // To make it use the block entity's logic, we can just create a temporary one or reimplement the logic here.
                                    // Let's reimplement it here since the command might be used without a block.
                                    ServerLevel level = ctx.getSource().getLevel();
                                    ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                                    long pricePerUnit = data.getBuyPrice(storeId, itemId);
                                    if (pricePerUnit <= 0) {
                                        player.sendSystemMessage(Component.literal("[Exchange] We don't buy " + itemId + "."));
                                        return 0;
                                    }
                            
                                    net.minecraft.resources.ResourceLocation rl;
                                    try { rl = net.minecraft.resources.ResourceLocation.parse(itemId); }
                                    catch (Exception e) { player.sendSystemMessage(Component.literal("Invalid item ID.")); return 0; }
                                    
                                    var targetItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
                                    if (targetItem == null || targetItem == net.minecraft.world.item.Items.AIR) {
                                        player.sendSystemMessage(Component.literal("Unknown item.")); return 0;
                                    }
                            
                                    net.minecraft.world.entity.player.Inventory inv = player.getInventory();
                                    int totalFound = 0;
                                    for (int i = 0; i < inv.getContainerSize(); i++) {
                                        net.minecraft.world.item.ItemStack stack = inv.getItem(i);
                                        if (!stack.isEmpty() && stack.getItem() == targetItem) {
                                            totalFound += stack.getCount();
                                        }
                                    }
                            
                                    if (totalFound == 0) {
                                        player.sendSystemMessage(Component.literal("You don't have any " + itemId + ".")); return 0;
                                    }
                            
                                    int toSell = Math.min(quantity, totalFound);
                                    int remaining = toSell;
                                    for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                                        net.minecraft.world.item.ItemStack stack = inv.getItem(i);
                                        if (!stack.isEmpty() && stack.getItem() == targetItem) {
                                            int take = Math.min(remaining, stack.getCount());
                                            stack.shrink(take);
                                            remaining -= take;
                                            if (stack.isEmpty()) inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
                                        }
                                    }
                            
                                    long totalPayout = (long) toSell * pricePerUnit;
                                    if (CityShopsConfig.USE_SAROS_MONEY.getAsBoolean()) {
                                        SarosMoneyHelper.addFunds(player, totalPayout);
                                    }
                                    player.sendSystemMessage(Component.literal(String.format("Sold %d x %s for $%.2f!", toSell, itemId, totalPayout / 100.0)));
                                    return 1;
                                })))))

                .then(Commands.literal("sellall")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .executes(ctx -> {
                            String storeId = StringArgumentType.getString(ctx, "storeId");
                            net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ServerLevel level = ctx.getSource().getLevel();
                            ShopData data = level.getDataStorage().computeIfAbsent(ShopData.FACTORY, ShopData.DATA_NAME);
                            
                            java.util.List<String> buyList = data.getBuyPool(storeId);
                            if (buyList.isEmpty()) {
                                player.sendSystemMessage(Component.literal("This store is not buying anything."));
                                return 0;
                            }
                            
                            long totalPayout = 0;
                            int totalItemsSold = 0;
                            net.minecraft.world.entity.player.Inventory inv = player.getInventory();
                            
                            for (String itemId : buyList) {
                                long pricePerUnit = data.getBuyPrice(storeId, itemId);
                                if (pricePerUnit <= 0) continue;
                                
                                net.minecraft.resources.ResourceLocation rl;
                                try { rl = net.minecraft.resources.ResourceLocation.parse(itemId); } catch (Exception e) { continue; }
                                var targetItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
                                if (targetItem == null || targetItem == net.minecraft.world.item.Items.AIR) continue;
                                
                                int toSell = 0;
                                for (int i = 0; i < inv.getContainerSize(); i++) {
                                    net.minecraft.world.item.ItemStack stack = inv.getItem(i);
                                    if (!stack.isEmpty() && stack.getItem() == targetItem) {
                                        toSell += stack.getCount();
                                        stack.setCount(0);
                                        inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
                                    }
                                }
                                
                                if (toSell > 0) {
                                    totalItemsSold += toSell;
                                    totalPayout += toSell * pricePerUnit;
                                    player.sendSystemMessage(Component.literal(String.format("Sold %d x %s for $%.2f", toSell, itemId, (toSell * pricePerUnit) / 100.0)));
                                }
                            }
                            
                            if (totalItemsSold == 0) {
                                player.sendSystemMessage(Component.literal("You have no items that this store buys."));
                            } else {
                                if (CityShopsConfig.USE_SAROS_MONEY.getAsBoolean()) {
                                    SarosMoneyHelper.addFunds(player, totalPayout);
                                }
                                player.sendSystemMessage(Component.literal(String.format("Total sale: $%.2f", totalPayout / 100.0)));
                            }
                            return 1;
                        })))

                .then(Commands.literal("addwaypoint")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("type", StringArgumentType.word())
                            .then(Commands.argument("x", com.mojang.brigadier.arguments.IntegerArgumentType.integer())
                                .then(Commands.argument("y", com.mojang.brigadier.arguments.IntegerArgumentType.integer())
                                    .then(Commands.argument("z", com.mojang.brigadier.arguments.IntegerArgumentType.integer())
                                        .executes(ctx -> {
                                            String storeId = StringArgumentType.getString(ctx, "storeId");
                                            String type = StringArgumentType.getString(ctx, "type");
                                            int x = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "x");
                                            int y = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "y");
                                            int z = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "z");
                                            ServerLevel level = ctx.getSource().getLevel();
                                            StoreWaypointData data = level.getDataStorage().computeIfAbsent(StoreWaypointData.FACTORY, StoreWaypointData.DATA_NAME);
                                            data.addWaypoint(storeId, type, x, y, z, level.dimension().location().toString());
                                            ctx.getSource().sendSuccess(() -> Component.literal("Added " + type + " waypoint to " + storeId + " at " + x + ", " + y + ", " + z), true);
                                            return 1;
                                        })))))))

                .then(Commands.literal("setwaypoint")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("type", StringArgumentType.word())
                            .executes(ctx -> {
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                String type = StringArgumentType.getString(ctx, "type");
                                net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
                                ServerLevel level = ctx.getSource().getLevel();
                                StoreWaypointData data = level.getDataStorage().computeIfAbsent(StoreWaypointData.FACTORY, StoreWaypointData.DATA_NAME);
                                int x = player.getBlockX();
                                int y = player.getBlockY();
                                int z = player.getBlockZ();
                                data.addWaypoint(storeId, type, x, y, z, level.dimension().location().toString());
                                ctx.getSource().sendSuccess(() -> Component.literal("Set " + type + " waypoint for " + storeId + " at current position (" + x + ", " + y + ", " + z + ")"), true);
                                return 1;
                            }))))

                .then(Commands.literal("removewaypoint")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .then(Commands.argument("type", StringArgumentType.word())
                            .executes(ctx -> {
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                String type = StringArgumentType.getString(ctx, "type");
                                ServerLevel level = ctx.getSource().getLevel();
                                StoreWaypointData data = level.getDataStorage().computeIfAbsent(StoreWaypointData.FACTORY, StoreWaypointData.DATA_NAME);
                                data.removeWaypoint(storeId, type);
                                ctx.getSource().sendSuccess(() -> Component.literal("Removed all " + type + " waypoints from " + storeId), true);
                                return 1;
                            }))))

                .then(Commands.literal("listwaypoints")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .executes(ctx -> {
                            String storeId = StringArgumentType.getString(ctx, "storeId");
                            ServerLevel level = ctx.getSource().getLevel();
                            StoreWaypointData data = level.getDataStorage().computeIfAbsent(StoreWaypointData.FACTORY, StoreWaypointData.DATA_NAME);
                            java.util.List<StoreWaypointData.Waypoint> list = data.getWaypoints(storeId);
                            if (list.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.literal("No waypoints for " + storeId), false);
                                return 1;
                            }
                            StringBuilder sb = new StringBuilder("Waypoints for ").append(storeId).append(":");
                            for (StoreWaypointData.Waypoint w : list) {
                                sb.append("\n- ").append(w.type).append(" at ").append(w.x).append(", ").append(w.y).append(", ").append(w.z).append(" (").append(w.dimension).append(")");
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                            return 1;
                        })))
        );
    }
}
