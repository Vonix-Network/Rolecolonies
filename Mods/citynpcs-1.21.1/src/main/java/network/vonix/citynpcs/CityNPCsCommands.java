package network.vonix.citynpcs;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import network.vonix.citynpcs.data.ConversationData;
import network.vonix.citynpcs.data.EmploymentData;
import network.vonix.citynpcs.data.TaskData;
import network.vonix.citynpcs.data.NpcPersonaData;
import network.vonix.citynpcs.data.PizzaOrderData;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public class CityNPCsCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("citynpcs")
                .then(Commands.literal("testai")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("prompt", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String prompt = StringArgumentType.getString(ctx, "prompt");
                            ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Sending test prompt to AI relay..."), false);
                            CompletableFuture.supplyAsync(() -> callAiRelay(prompt))
                                    .thenAccept(reply -> {
                                        ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs AI Reply] " + reply), false);
                                    });
                            return 1;
                        })))
                .then(Commands.literal("clockin")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayer();
                            if (player == null) { ctx.getSource().sendFailure(Component.literal("Only players can clock in.")); return 0; }
                            String storeId = StringArgumentType.getString(ctx, "storeId");
                            ServerLevel level = ctx.getSource().getLevel();
                            EmploymentData data = level.getDataStorage().computeIfAbsent(EmploymentData.FACTORY, EmploymentData.DATA_NAME);
                            boolean success = data.clockIn(player.getStringUUID(), storeId, "manual", "employee");
                            if (success) {
                                ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Clocked in at store: " + storeId), false);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("You are already clocked in at " + storeId + "."));
                            }
                            return success ? 1 : 0;
                        })))
                .then(Commands.literal("clockout")
                    .then(Commands.argument("storeId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayer();
                            if (player == null) { ctx.getSource().sendFailure(Component.literal("Only players can clock out.")); return 0; }
                            String storeId = StringArgumentType.getString(ctx, "storeId");
                            ServerLevel level = ctx.getSource().getLevel();
                            EmploymentData data = level.getDataStorage().computeIfAbsent(EmploymentData.FACTORY, EmploymentData.DATA_NAME);
                            boolean success = data.clockOut(player.getStringUUID(), storeId);
                            if (success) {
                                ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Clocked out of: " + storeId), false);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("You were not clocked in at " + storeId + "."));
                            }
                            return success ? 1 : 0;
                        })))
                .then(Commands.literal("status")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayer();
                        if (player == null) return 0;
                        ServerLevel level = ctx.getSource().getLevel();
                        EmploymentData empData = level.getDataStorage().computeIfAbsent(EmploymentData.FACTORY, EmploymentData.DATA_NAME);
                        var records = empData.getActiveRecords(player.getStringUUID());
                        if (records.isEmpty()) {
                            ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] You are not currently clocked in anywhere."), false);
                        } else {
                            StringBuilder sb = new StringBuilder("[CityNPCs] Active employment:");
                            records.forEach(r -> sb.append("\n  - Store: ").append(r.storeId).append(" | Role: ").append(r.jobRole));
                            ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        }
                        return 1;
                    }))
                .then(Commands.literal("tasks")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayer();
                        if (player == null) return 0;
                        ServerLevel level = ctx.getSource().getLevel();
                        TaskData taskData = level.getDataStorage().computeIfAbsent(TaskData.FACTORY, TaskData.DATA_NAME);
                        var tasks = taskData.getActiveTasks(player.getStringUUID());
                        if (tasks.isEmpty()) {
                            ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] You have no active tasks."), false);
                        } else {
                            StringBuilder sb = new StringBuilder("[CityNPCs] Active tasks:");
                            tasks.forEach(t -> sb.append("\n  - [").append(t.storeId).append("] ")
                                    .append(t.itemId).append(" | ").append(t.handedIn).append("/").append(t.quantityRequired)
                                    .append(" | Unpaid: ").append(t.unpaidHandedIn()));
                            ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        }
                        return 1;
                    }))
                .then(Commands.literal("clearhistory")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayer();
                            if (player == null) return 0;
                            String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                            ServerLevel level = ctx.getSource().getLevel();
                            ConversationData convData = level.getDataStorage().computeIfAbsent(ConversationData.FACTORY, ConversationData.DATA_NAME);
                            convData.clearHistory(player.getStringUUID(), npcUuid);
                            ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Cleared conversation history with NPC " + npcUuid), true);
                            return 1;
                        })))
                .then(Commands.literal("sethotel")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .then(Commands.argument("hotelId", StringArgumentType.word())
                            .executes(ctx -> {
                                String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                                String hotelId = StringArgumentType.getString(ctx, "hotelId");
                                ServerLevel level = ctx.getSource().getLevel();
                                ConversationData convData = level.getDataStorage().computeIfAbsent(ConversationData.FACTORY, ConversationData.DATA_NAME);
                                convData.setHotel(npcUuid, hotelId);
                                ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Assigned NPC " + npcUuid + " to hotel: " + hotelId), true);
                                return 1;
                            }))))
                .then(Commands.literal("setrole")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .then(Commands.argument("role", StringArgumentType.word())
                            .then(Commands.argument("storeId", StringArgumentType.word())
                                .executes(ctx -> {
                                    String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                                    String role = StringArgumentType.getString(ctx, "role");
                                    String storeId = StringArgumentType.getString(ctx, "storeId");
                                    ServerLevel level = ctx.getSource().getLevel();
                                    ConversationData convData = level.getDataStorage().computeIfAbsent(ConversationData.FACTORY, ConversationData.DATA_NAME);
                                    convData.setNpcRole(npcUuid, role, storeId);
                                    ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Assigned NPC " + npcUuid + " role " + role + " at " + storeId), true);
                                    return 1;
                                })))))
                .then(Commands.literal("sethome")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .executes(ctx -> {
                            String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                            ServerLevel level = ctx.getSource().getLevel();
                            Entity npc = NpcNavigationHelper.findEntityByUuid(level, npcUuid);
                            if (npc != null) {
                                NpcScheduleData data = level.getDataStorage().computeIfAbsent(NpcScheduleData.FACTORY, NpcScheduleData.DATA_NAME);
                                data.setHome(npcUuid, npc.getBlockX(), npc.getBlockY(), npc.getBlockZ(), level.dimension().location().toString());
                                ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Set home for " + npcUuid + " at " + npc.getBlockX() + ", " + npc.getBlockY() + ", " + npc.getBlockZ()), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("NPC not found loaded in level."));
                            }
                            return 1;
                        })))
                .then(Commands.literal("setschedule")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .then(Commands.argument("startTick", IntegerArgumentType.integer())
                            .then(Commands.argument("endTick", IntegerArgumentType.integer())
                                .executes(ctx -> {
                                    String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                                    int start = IntegerArgumentType.getInteger(ctx, "startTick");
                                    int end = IntegerArgumentType.getInteger(ctx, "endTick");
                                    ServerLevel level = ctx.getSource().getLevel();
                                    NpcScheduleData data = level.getDataStorage().computeIfAbsent(NpcScheduleData.FACTORY, NpcScheduleData.DATA_NAME);
                                    data.setShift(npcUuid, start, end);
                                    ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Set schedule for " + npcUuid + " to " + start + "-" + end), true);
                                    return 1;
                                })))))
                .then(Commands.literal("setpersona")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .then(Commands.argument("trait", StringArgumentType.word())
                            .executes(ctx -> {
                                String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                                String trait = StringArgumentType.getString(ctx, "trait");
                                ServerLevel level = ctx.getSource().getLevel();
                                NpcPersonaData data = level.getDataStorage().computeIfAbsent(NpcPersonaData.FACTORY, NpcPersonaData.DATA_NAME);
                                data.addTrait(npcUuid, trait);
                                ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Added trait " + trait + " to " + npcUuid), true);
                                return 1;
                            }))))
                .then(Commands.literal("setmood")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .then(Commands.argument("mood", StringArgumentType.word())
                            .executes(ctx -> {
                                String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                                String mood = StringArgumentType.getString(ctx, "mood");
                                ServerLevel level = ctx.getSource().getLevel();
                                NpcPersonaData data = level.getDataStorage().computeIfAbsent(NpcPersonaData.FACTORY, NpcPersonaData.DATA_NAME);
                                data.setMood(npcUuid, mood);
                                ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Set mood for " + npcUuid + " to " + mood), true);
                                return 1;
                            }))))
                .then(Commands.literal("summon")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("type", StringArgumentType.word())
                        .then(Commands.argument("storeId", StringArgumentType.word())
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String type = StringArgumentType.getString(ctx, "type");
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                ServerLevel level = ctx.getSource().getLevel();
                                NpcSummonSystem.summonNpc(level, player, type, storeId);
                                return 1;
                            }))))
                .then(Commands.literal("register")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .then(Commands.argument("role", StringArgumentType.word())
                            .then(Commands.argument("storeId", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                                    String role = StringArgumentType.getString(ctx, "role");
                                    String storeId = StringArgumentType.getString(ctx, "storeId");
                                    ServerLevel level = ctx.getSource().getLevel();
                                    NpcSummonSystem.registerNpc(level, player, npcUuid, role, storeId);
                                    return 1;
                                })))))
        );

        event.getDispatcher().register(
            Commands.literal("pizzaorder")
                .then(Commands.literal("setaddress")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel level = ctx.getSource().getLevel();
                        PizzaOrderData data = level.getDataStorage().computeIfAbsent(PizzaOrderData.FACTORY, PizzaOrderData.DATA_NAME);
                        data.setDeliveryAddress(player.getStringUUID(), player.getBlockX(), player.getBlockY(), player.getBlockZ(), level.dimension().location().toString());
                        player.sendSystemMessage(Component.literal("§aDelivery address set to your current location."));
                        return 1;
                    }))
                .then(Commands.argument("storeId", StringArgumentType.word())
                    .then(Commands.argument("itemId", StringArgumentType.word())
                        .then(Commands.argument("qty", IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String storeId = StringArgumentType.getString(ctx, "storeId");
                                String itemId = StringArgumentType.getString(ctx, "itemId");
                                int qty = IntegerArgumentType.getInteger(ctx, "qty");
                                ServerLevel level = ctx.getSource().getLevel();
                                
                                PizzaOrderData data = level.getDataStorage().computeIfAbsent(PizzaOrderData.FACTORY, PizzaOrderData.DATA_NAME);
                                long pricePerItem = 1000; // default 10.00
                                if (net.neoforged.fml.ModList.get().isLoaded("cityshops")) {
                                    try {
                                        Class<?> sdClass = Class.forName("network.vonix.cityshops.ShopData");
                                        Object factory = sdClass.getField("FACTORY").get(null);
                                        net.minecraft.world.level.saveddata.SavedData sd = level.getDataStorage().computeIfAbsent((net.minecraft.world.level.saveddata.SavedData.Factory) factory, "cityshops_data");
                                        pricePerItem = (long) sdClass.getMethod("getItemPrice", String.class, String.class).invoke(sd, storeId, itemId);
                                    } catch (Exception e) {}
                                }
                                
                                PizzaOrderData.PizzaOrder order = data.createOrder(player.getStringUUID(), storeId, itemId, itemId, qty, pricePerItem);
                                
                                Component msg = Component.literal("§eYou ordered " + qty + "x " + itemId + " for $" + String.format("%.2f", order.totalCents / 100.0) + "\n")
                                    .append(Component.literal("§a[CONFIRM]").setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pizzaorder confirm")).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to confirm")))))
                                    .append(Component.literal(" "))
                                    .append(Component.literal("§c[CANCEL]").setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pizzaorder cancel")).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to cancel")))));
                                player.sendSystemMessage(msg);
                                return 1;
                            }))))
                .then(Commands.literal("confirm")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel level = ctx.getSource().getLevel();
                        PizzaOrderData data = level.getDataStorage().computeIfAbsent(PizzaOrderData.FACTORY, PizzaOrderData.DATA_NAME);
                        var opt = data.getPendingConfirmOrder(player.getStringUUID());
                        if (opt.isPresent()) {
                            PizzaOrderData.PizzaOrder o = opt.get();
                            if (SarosMoneyHelper.tryDeductFunds(player, o.totalCents)) {
                                PizzaDeliverySystem.onOrderConfirmed(level, player, o.orderId);
                            } else {
                                player.sendSystemMessage(Component.literal("§cInsufficient funds. Cost: $" + String.format("%.2f", o.totalCents / 100.0)));
                            }
                        } else {
                            player.sendSystemMessage(Component.literal("§cNo pending order."));
                        }
                        return 1;
                    }))
                .then(Commands.literal("cancel")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel level = ctx.getSource().getLevel();
                        PizzaOrderData data = level.getDataStorage().computeIfAbsent(PizzaOrderData.FACTORY, PizzaOrderData.DATA_NAME);
                        var opt = data.getPendingConfirmOrder(player.getStringUUID());
                        if (opt.isPresent()) {
                            data.cancelOrder(opt.get().orderId);
                            player.sendSystemMessage(Component.literal("§aOrder cancelled."));
                        } else {
                            player.sendSystemMessage(Component.literal("§cNo pending order."));
                        }
                        return 1;
                    }))
                .then(Commands.literal("status")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel level = ctx.getSource().getLevel();
                        PizzaOrderData data = level.getDataStorage().computeIfAbsent(PizzaOrderData.FACTORY, PizzaOrderData.DATA_NAME);
                        var orders = data.getOrdersForPlayer(player.getStringUUID());
                        if (orders.isEmpty()) {
                            player.sendSystemMessage(Component.literal("§eYou have no orders."));
                        } else {
                            PizzaOrderData.PizzaOrder last = orders.get(0);
                            player.sendSystemMessage(Component.literal("§eLatest order: " + last.itemDisplayName + " | Status: " + last.status.name()));
                        }
                        return 1;
                    }))
        );

        event.getDispatcher().register(
            Commands.literal("pizzaaccount")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    String url;
                    if (CityNPCsConfig.API_MODE.get() == CityNPCsConfig.ApiMode.AIO) {
                        url = CityNPCsConfig.WEB_SERVICE_URL.get() + "/pizza?token=" + player.getStringUUID();
                    } else {
                        String host = CityNPCsConfig.PIZZA_WEB_HOST.get();
                        int port = CityNPCsConfig.PIZZA_WEB_PORT.get();
                        url = "http://" + host + ":" + port + "/pizza-tracker?token=" + player.getStringUUID();
                    }
                    Component msg = Component.literal("§b[Pizza Account] Click here to open your Pizza Tracker")
                            .setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Open Tracker"))));
                    player.sendSystemMessage(msg);
                    return 1;
                })
        );

        event.getDispatcher().register(
            Commands.literal("roleplaylogin")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    // Generate a 6-character alphanumeric PIN
                    String pin = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
                    String url = CityNPCsConfig.WEB_SERVICE_URL.get() + "/api/auth/link";
                    
                    String body = String.format("{\"pin\":\"%s\", \"player_uuid\":\"%s\", \"player_name\":\"%s\"}",
                            pin, player.getStringUUID(), player.getName().getString().replace("\"", ""));
                            
                    CompletableFuture.runAsync(() -> {
                        try {
                            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
                            HttpRequest request = HttpRequest.newBuilder()
                                    .uri(URI.create(url))
                                    .header("Content-Type", "application/json")
                                    .timeout(Duration.ofSeconds(5))
                                    .POST(HttpRequest.BodyPublishers.ofString(body))
                                    .build();
                            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                            if (response.statusCode() == 200) {
                                String loginUrl = CityNPCsConfig.WEB_SERVICE_URL.get() + "/login";
                                Component msg = Component.literal("§a[City Auth] Your temporary login PIN is: §e§l" + pin + "§r\n")
                                        .append(Component.literal("§bClick here to open the login page.")
                                            .setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, loginUrl))
                                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Open Login Page")))));
                                player.sendSystemMessage(msg);
                            } else {
                                player.sendSystemMessage(Component.literal("§c[City Auth] Web service failed to register PIN. Server returned HTTP " + response.statusCode()));
                            }
                        } catch (Exception e) {
                            player.sendSystemMessage(Component.literal("§c[City Auth] Failed to contact web service. Is it running?"));
                        }
                    });
                    
                    return 1;
                })
        );
    }

    private static String callAiRelay(String prompt) {
        String url = CityNPCsConfig.WEB_SERVICE_URL.get();
        String apiKey = CityNPCsConfig.API_KEY.get();
        int timeout = CityNPCsConfig.REQUEST_TIMEOUT_SECONDS.getAsInt();

        String body = String.format("""
                {
                  "player_uuid": "test",
                  "npc_uuid": "test",
                  "npc_role": "shopkeeper",
                  "store_uuid": "test",
                  "message": "%s",
                  "history": [],
                  "system_prompt": "You are a helpful City Roleplay NPC. Respond briefly."
                }
                """, prompt.replace("\"", "\\\""));

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(timeout))
                    .build();

            String chatPath = CityNPCsConfig.API_MODE.get() == CityNPCsConfig.ApiMode.AIO ? "/api/chat" : "/chat";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url + chatPath))
                    .header("Content-Type", "application/json")
                    .header("X-API-Key", apiKey)
                    .timeout(Duration.ofSeconds(timeout))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                String responseBody = response.body();
                JsonObject jsonObj = JsonParser.parseString(responseBody).getAsJsonObject();
                if (jsonObj.has("reply") && !jsonObj.get("reply").isJsonNull()) {
                    return jsonObj.get("reply").getAsString();
                }
                return "Connected to web service but could not parse reply.";
            } else {
                return "Web service returned HTTP " + response.statusCode();
            }
        } catch (java.net.ConnectException e) {
            return "Could not connect to web service at " + url + ". Is it running?";
        } catch (Exception e) {
            CityNPCs.LOGGER.error("[CityNPCs] AI relay call failed: {}", e.getMessage());
            return "Error calling AI relay: " + e.getMessage();
        }
    }
}
