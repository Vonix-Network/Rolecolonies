package network.vonix.citynpcs;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import network.vonix.citynpcs.data.ConversationData;
import network.vonix.citynpcs.data.EmploymentData;
import network.vonix.citynpcs.data.TaskData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * All admin and player commands for CityNPCs.
 *
 * Commands:
 *   /citynpcs testai <prompt>         — Test the AI relay (op only)
 *   /citynpcs clockin <storeId>       — Manual clock-in fallback
 *   /citynpcs clockout <storeId>      — Manual clock-out fallback
 *   /citynpcs status                  — Show player's current employment status
 *   /citynpcs tasks                   — Show player's active tasks
 *   /citynpcs clearhistory <npcUuid>  — Clear conversation history with an NPC (op only)
 */
public class CityNPCsCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("citynpcs")

                // /citynpcs testai <prompt>  — Tests the web service relay
                .then(Commands.literal("testai")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("prompt", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String prompt = StringArgumentType.getString(ctx, "prompt");
                            ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Sending test prompt to AI relay..."), false);

                            CompletableFuture.supplyAsync(() -> callAiRelay(prompt))
                                    .thenAccept(reply -> {
                                        ctx.getSource().sendSuccess(() ->
                                                Component.literal("[CityNPCs AI Reply] " + reply), false);
                                    });
                            return 1;
                        })))

                // /citynpcs clockin <storeId>  — Fallback manual clock-in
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

                // /citynpcs clockout <storeId>  — Fallback manual clock-out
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

                // /citynpcs status  — Shows current employment status
                .then(Commands.literal("status")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayer();
                        if (player == null) { ctx.getSource().sendFailure(Component.literal("Only players can check status.")); return 0; }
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

                // /citynpcs tasks  — Shows active tasks
                .then(Commands.literal("tasks")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayer();
                        if (player == null) { ctx.getSource().sendFailure(Component.literal("Only players can view tasks.")); return 0; }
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

                // /citynpcs clearhistory <npcUuid>  — Admin: clear conversation history
                .then(Commands.literal("clearhistory")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("npcUuid", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayer();
                            if (player == null) { ctx.getSource().sendFailure(Component.literal("Only players can clear history.")); return 0; }
                            String npcUuid = StringArgumentType.getString(ctx, "npcUuid");
                            ServerLevel level = ctx.getSource().getLevel();
                            ConversationData convData = level.getDataStorage().computeIfAbsent(ConversationData.FACTORY, ConversationData.DATA_NAME);
                            convData.clearHistory(player.getStringUUID(), npcUuid);
                            ctx.getSource().sendSuccess(() -> Component.literal("[CityNPCs] Cleared conversation history with NPC " + npcUuid), true);
                            return 1;
                        })))
                        
                // /citynpcs sethotel <npcUuid> <hotelId> — Admin: assign NPC to a hotel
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
        );
    }

    /**
     * Sends a test prompt to the AI relay web service and returns the reply.
     * Uses Java 11+ HttpClient in a blocking call (only used from the async CompletableFuture above).
     */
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

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url + "/chat"))
                    .header("Content-Type", "application/json")
                    .header("X-API-Key", apiKey)
                    .timeout(Duration.ofSeconds(timeout))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                // Simple JSON extraction — Phase 7 will use a proper JSON library
                String responseBody = response.body();
                int replyStart = responseBody.indexOf("\"reply\"");
                if (replyStart >= 0) {
                    int valueStart = responseBody.indexOf("\"", replyStart + 8) + 1;
                    int valueEnd = responseBody.indexOf("\"", valueStart);
                    if (valueStart > 0 && valueEnd > valueStart) {
                        return responseBody.substring(valueStart, valueEnd);
                    }
                }
                return "Connected to web service but could not parse reply. Raw: " + responseBody.substring(0, Math.min(200, responseBody.length()));
            } else {
                return "Web service returned HTTP " + response.statusCode() + ": " + response.body().substring(0, Math.min(100, response.body().length()));
            }
        } catch (java.net.ConnectException e) {
            return "Could not connect to web service at " + url + ". Is it running?";
        } catch (Exception e) {
            CityNPCs.LOGGER.error("[CityNPCs] AI relay call failed: {}", e.getMessage());
            return "Error calling AI relay: " + e.getMessage();
        }
    }
}
