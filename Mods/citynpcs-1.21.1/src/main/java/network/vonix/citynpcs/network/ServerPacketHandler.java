package network.vonix.citynpcs.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import network.vonix.citynpcs.CityNPCs;
import network.vonix.citynpcs.data.TaskData;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

public class ServerPacketHandler {
    
    private static final ConcurrentHashMap<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<>();

    public static void handleNpcTalk(NpcTalkPacket data, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (!player.getUUID().equals(data.playerUuid())) return;
                
                long now = System.currentTimeMillis();
                long last = LAST_REQUEST.getOrDefault(player.getUUID(), 0L);
                if (now - last < 1500) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are talking too fast. Please wait a moment."));
                    return;
                }
                LAST_REQUEST.put(player.getUUID(), now);

                CityNPCs.LOGGER.info("[CityNPCs] Received message from {} for NPC {}: {}", 
                        player.getName().getString(), data.npcUuid(), data.message());
                
                NpcTalkResponsePacket typingPacket = NpcTalkResponsePacket.typing(data.npcUuid(), "NPC");
                context.reply(typingPacket);
                
                net.minecraft.server.level.ServerLevel level = player.serverLevel();
                network.vonix.citynpcs.data.ConversationData convData = level.getDataStorage().computeIfAbsent(
                        network.vonix.citynpcs.data.ConversationData.FACTORY, network.vonix.citynpcs.data.ConversationData.DATA_NAME);
                
                convData.appendMessage(player.getStringUUID(), data.npcUuid().toString(), "user", data.message(), 
                        network.vonix.citynpcs.CityNPCsConfig.MAX_CONVERSATION_HISTORY.getAsInt());
                
                StringBuilder historyJson = new StringBuilder("[");
                var history = convData.getHistory(player.getStringUUID(), data.npcUuid().toString());
                for (int i = 0; i < history.size() - 1; i++) { 
                    var msg = history.get(i);
                    if (i > 0) historyJson.append(",");
                    historyJson.append(String.format("{\"role\":\"%s\",\"content\":\"%s\"}", 
                            msg.role, msg.content.replace("\"", "\\\"").replace("\n", "\\n")));
                }
                historyJson.append("]");

                StringBuilder ctx = new StringBuilder("You are a helpful City Roleplay NPC. Respond naturally in character.\n");
                if (network.vonix.citynpcs.SarosMoneyHelper.isAvailable()) {
                    long cents = network.vonix.citynpcs.SarosMoneyHelper.getBalanceCents(player);
                    if (cents != Long.MAX_VALUE) {
                        ctx.append(String.format("The player talking to you currently has $%.2f.\\n", cents / 100.0));
                    }
                }
                
                String npcRole = convData.getNpcRole(data.npcUuid().toString());
                String npcStoreId = convData.getNpcRoleStore(data.npcUuid().toString());
                if (npcRole != null && npcStoreId != null) {
                    ctx.append("You are a ").append(npcRole).append(" working at store '").append(npcStoreId).append("'.\n");
                }

                if (net.neoforged.fml.ModList.get().isLoaded("cityshops")) {
                    try {
                        Class<?> sdClass = Class.forName("network.vonix.cityshops.ShopData");
                        Object factory = sdClass.getField("FACTORY").get(null);
                        net.minecraft.world.level.saveddata.SavedData sd = level.getDataStorage().computeIfAbsent((net.minecraft.world.level.saveddata.SavedData.Factory) factory, "cityshops_data");
                        java.lang.reflect.Method getStoreIds = sdClass.getMethod("getStoreIds");
                        java.lang.reflect.Method getStoreName = sdClass.getMethod("getStoreName", String.class);
                        java.lang.reflect.Method getItemPool = sdClass.getMethod("getItemPool", String.class);
                        java.lang.reflect.Method getItemPrice = sdClass.getMethod("getItemPrice", String.class, String.class);
                        
                        java.util.Set<String> storeIds = (java.util.Set<String>) getStoreIds.invoke(sd);
                        if (!storeIds.isEmpty()) {
                            if (convData.isManager(data.npcUuid().toString())) {
                                ctx.append("As a manager, you can assign tasks using action 'assign_task(item_id, quantity, reward_per_item_cents)' and process payroll for players with 'process_payroll()'.\n");
                                if (npcStoreId != null) {
                                    java.util.List<String> items = (java.util.List<String>) getItemPool.invoke(sd, npcStoreId);
                                    ctx.append("Your store sells these items:\n");
                                    for (String item : items) {
                                        long price = (long) getItemPrice.invoke(sd, npcStoreId, item);
                                        ctx.append("- ").append(item).append(" ($").append(String.format("%.2f", price / 100.0)).append(")\n");
                                    }
                                }
                            } else {
                                ctx.append("City Stores:\n");
                                for (String sId : storeIds) {
                                    String name = (String) getStoreName.invoke(sd, sId);
                                    java.util.List<String> items = (java.util.List<String>) getItemPool.invoke(sd, sId);
                                    ctx.append("- ").append(name).append(" (Sells ").append(items.size()).append(" items)\n");
                                }
                            }
                        }
                    } catch (Exception e) { CityNPCs.LOGGER.error("ShopData error: {}", e.getMessage()); }
                }

                if (net.neoforged.fml.ModList.get().isLoaded("cityestates")) {
                    try {
                        String npcHotelId = convData.getHotel(data.npcUuid().toString());
                        Class<?> pdClass = Class.forName("network.vonix.cityestates.PropertyData");
                        Object factory = pdClass.getField("FACTORY").get(null);
                        net.minecraft.world.level.saveddata.SavedData pd = level.getDataStorage().computeIfAbsent((net.minecraft.world.level.saveddata.SavedData.Factory) factory, "cityestates_data");
                        java.lang.reflect.Method getAllProps = pdClass.getMethod("getAllProperties");
                        java.util.Collection<?> props = (java.util.Collection<?>) getAllProps.invoke(pd);
                        
                        if (npcHotelId != null) {
                            ctx.append("You are the receptionist for hotel '").append(npcHotelId).append("'. ");
                            ctx.append("Available actions you can trigger to help the player: rent_property(property_id), checkout_property(property_id), pay_debt(amount).\n");
                            StringBuilder vRooms = new StringBuilder();
                            StringBuilder rRooms = new StringBuilder();
                            for (Object p : props) {
                                String hId = (String) p.getClass().getField("hotelId").get(p);
                                if (npcHotelId.equals(hId)) {
                                    String pId = (String) p.getClass().getField("propertyId").get(p);
                                    long rent = (long) p.getClass().getField("rentPerPeriodCents").get(p);
                                    if ((boolean) p.getClass().getMethod("isVacant").invoke(p)) {
                                        vRooms.append(pId).append(" ($").append(String.format("%.2f", rent / 100.0)).append("/day), ");
                                    } else {
                                        String tUuid = (String) p.getClass().getField("tenantUuid").get(p);
                                        if (player.getStringUUID().equals(tUuid)) {
                                            rRooms.append(pId).append(" ($").append(String.format("%.2f", rent / 100.0)).append("/day), ");
                                        }
                                    }
                                }
                            }
                            if (vRooms.length() > 0) ctx.append("Vacant rooms: ").append(vRooms.substring(0, vRooms.length() - 2)).append("\n");
                            if (rRooms.length() > 0) ctx.append("Rooms currently rented by this player: ").append(rRooms.substring(0, rRooms.length() - 2)).append("\n");
                            
                            java.lang.reflect.Method getDebt = pdClass.getMethod("getPlayerDebt", String.class);
                            long debt = (long) getDebt.invoke(pd, player.getStringUUID());
                            if (debt > 0) ctx.append("This player owes $").append(String.format("%.2f", debt / 100.0)).append(" in debt to the hotel. They must pay it off.\n");
                            
                        } else {
                            int vac = 0; StringBuilder vList = new StringBuilder();
                            for (Object p : props) {
                                if ((boolean) p.getClass().getMethod("isVacant").invoke(p)) {
                                    vac++;
                                    vList.append(p.getClass().getField("displayName").get(p)).append(" ($")
                                         .append(String.format("%.2f", (long) p.getClass().getField("rentPerPeriodCents").get(p) / 100.0)).append("), ");
                                }
                            }
                            if (vac > 0) ctx.append("Available Real Estate: ").append(vList.substring(0, vList.length() - 2)).append("\n");
                        }
                    } catch (Exception e) { CityNPCs.LOGGER.error("PropertyData error: {}", e.getMessage()); }
                }

                String finalCtx = ctx.toString();
                if (finalCtx.length() > 1800) {
                    finalCtx = finalCtx.substring(0, 1800) + "..."; // Cap at 1800 chars
                }
                final String finalContextString = finalCtx;

                // Fire async HTTP request
                java.util.concurrent.CompletableFuture.runAsync(() -> {
                    String url = network.vonix.citynpcs.CityNPCsConfig.WEB_SERVICE_URL.get();
                    String apiKey = network.vonix.citynpcs.CityNPCsConfig.API_KEY.get();
                    int timeout = network.vonix.citynpcs.CityNPCsConfig.REQUEST_TIMEOUT_SECONDS.getAsInt();

                    String body = String.format("""
                            {
                              "player_uuid": "%s",
                              "npc_uuid": "%s",
                              "npc_role": "npc",
                              "store_uuid": "",
                              "message": "%s",
                              "history": %s,
                              "system_prompt": "%s"
                            }
                            """, 
                            player.getStringUUID(), 
                            data.npcUuid().toString(), 
                            data.message().replace("\"", "\\\"").replace("\n", "\\n"),
                            historyJson.toString(),
                            finalContextString.replace("\"", "\\\"").replace("\n", "\\n"));

                    String replyText = "Error calling AI relay.";
                    boolean clearBuffer = false;
                    try {
                        java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                                .connectTimeout(java.time.Duration.ofSeconds(timeout))
                                .build();

                        String chatPath = network.vonix.citynpcs.CityNPCsConfig.API_MODE.get() == network.vonix.citynpcs.CityNPCsConfig.ApiMode.AIO ? "/api/chat" : "/chat";
                        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                                .uri(java.net.URI.create(url + chatPath))
                                .header("Content-Type", "application/json")
                                .header("X-API-Key", apiKey)
                                .timeout(java.time.Duration.ofSeconds(timeout))
                                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                                .build();

                        java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());

                        if (response.statusCode() == 200) {
                            String responseBody = response.body();
                            
                            JsonObject jsonObj = JsonParser.parseString(responseBody).getAsJsonObject();
                            
                            if (jsonObj.has("clear_buffer") && jsonObj.get("clear_buffer").getAsBoolean()) {
                                clearBuffer = true;
                            }
                            
                            String action = jsonObj.has("action") && !jsonObj.get("action").isJsonNull() ? jsonObj.get("action").getAsString() : null;
                            String actionTarget = jsonObj.has("action_target") && !jsonObj.get("action_target").isJsonNull() ? jsonObj.get("action_target").getAsString() : null;
                            long actionAmount = jsonObj.has("action_amount") && !jsonObj.get("action_amount").isJsonNull() ? jsonObj.get("action_amount").getAsLong() : 0;
                            
                            if (jsonObj.has("reply") && !jsonObj.get("reply").isJsonNull()) {
                                replyText = jsonObj.get("reply").getAsString();
                            } else {
                                replyText = "Could not parse reply from server.";
                            }
                            
                            // Execute AI Actions
                            if (action != null) {
                                // Task/Payroll Actions
                                if (action.equals("assign_task") && actionTarget != null) {
                                    String itemId = actionTarget;
                                    long reward = actionAmount > 0 ? actionAmount : 1000; // default $10
                                    int quantity = 1;
                                    if (jsonObj.has("action_quantity") && !jsonObj.get("action_quantity").isJsonNull()) {
                                        quantity = jsonObj.get("action_quantity").getAsInt();
                                    }
                                    
                                    final String storeIdFinal = npcStoreId;
                                    final int qtyFinal = quantity;
                                    final long rewFinal = reward;
                                    level.getServer().execute(() -> {
                                        TaskData taskData = level.getDataStorage().computeIfAbsent(TaskData.FACTORY, TaskData.DATA_NAME);
                                        taskData.createTask(player.getStringUUID(), storeIdFinal, data.npcUuid().toString(), itemId, qtyFinal, rewFinal);
                                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[Employment] You have been assigned a new task: " + qtyFinal + "x " + itemId));
                                    });
                                } 
                                else if (action.equals("process_payroll")) {
                                    final String storeIdFinal = npcStoreId;
                                    level.getServer().execute(() -> {
                                        TaskData taskData = level.getDataStorage().computeIfAbsent(TaskData.FACTORY, TaskData.DATA_NAME);
                                        long paidOut = taskData.processPayment(player.getStringUUID(), storeIdFinal);
                                        if (paidOut > 0) {
                                            network.vonix.citynpcs.SarosMoneyHelper.addFunds(player, paidOut);
                                            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[Employment] Payroll processed. You received $" + String.format("%.2f", paidOut / 100.0) + " for completed tasks."));
                                        } else {
                                            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§e[Employment] No pending payments."));
                                        }
                                        taskData.pruneCompletedTasks(player.getStringUUID(), storeIdFinal);
                                    });
                                }
                                
                                // Hotel Actions
                                else if (net.neoforged.fml.ModList.get().isLoaded("cityestates")) {
                                    try {
                                        Class<?> pdClass = Class.forName("network.vonix.cityestates.PropertyData");
                                        Object factory = pdClass.getField("FACTORY").get(null);
                                        net.minecraft.world.level.saveddata.SavedData pd = level.getDataStorage().computeIfAbsent((net.minecraft.world.level.saveddata.SavedData.Factory) factory, "cityestates_data");
                                        
                                        if (action.equals("rent_property") && actionTarget != null) {
                                            java.lang.reflect.Method signLease = pdClass.getMethod("signLease", String.class, String.class);
                                            boolean success = (boolean) signLease.invoke(pd, actionTarget, player.getStringUUID());
                                            if (success) player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[Hotel] You have been checked into room: " + actionTarget));
                                            else player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c[Hotel] Failed to check in. Room may be occupied."));
                                        } 
                                        else if (action.equals("checkout_property") && actionTarget != null) {
                                            java.util.Optional<?> optProp = (java.util.Optional<?>) pdClass.getMethod("getProperty", String.class).invoke(pd, actionTarget);
                                            if (optProp.isPresent()) {
                                                Object prop = optProp.get();
                                                long startEpoch = (long) prop.getClass().getField("leaseStartEpoch").get(prop);
                                                long rent = (long) prop.getClass().getField("rentPerPeriodCents").get(prop);
                                                long currentTimeSecs = System.currentTimeMillis() / 1000;
                                                long days = Math.max(1, (currentTimeSecs - startEpoch) / 86400);
                                                long totalCost = days * rent;
                                                
                                                boolean paid = network.vonix.citynpcs.SarosMoneyHelper.tryDeductFunds(player, totalCost);
                                                if (paid) {
                                                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[Hotel] Checked out of " + actionTarget + ". Paid $" + String.format("%.2f", totalCost/100.0) + " for " + days + " days."));
                                                } else {
                                                    pdClass.getMethod("addPlayerDebt", String.class, long.class).invoke(pd, player.getStringUUID(), totalCost);
                                                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c[Hotel] Checked out of " + actionTarget + ". Insufficient funds. Added $" + String.format("%.2f", totalCost/100.0) + " to your debt ledger."));
                                                }
                                                pdClass.getMethod("evictTenant", String.class).invoke(pd, actionTarget);
                                            }
                                        }
                                        else if (action.equals("pay_debt") && actionAmount > 0) {
                                            long currentDebt = (long) pdClass.getMethod("getPlayerDebt", String.class).invoke(pd, player.getStringUUID());
                                            if (currentDebt <= 0) {
                                                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[Hotel] You do not have any debt."));
                                            } else {
                                                long toPay = Math.min(actionAmount, currentDebt);
                                                if (network.vonix.citynpcs.SarosMoneyHelper.tryDeductFunds(player, toPay)) {
                                                    pdClass.getMethod("setPlayerDebt", String.class, long.class).invoke(pd, player.getStringUUID(), currentDebt - toPay);
                                                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[Hotel] Paid $" + String.format("%.2f", toPay/100.0) + " towards your debt."));
                                                } else {
                                                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c[Hotel] You do not have enough money to make that payment."));
                                                }
                                            }
                                        }
                                    } catch (Exception e) { CityNPCs.LOGGER.error("Action execution failed: " + e.getMessage()); }
                                }
                            }
                        } else {
                            replyText = "Web service returned HTTP " + response.statusCode();
                        }
                    } catch (java.net.ConnectException e) {
                        replyText = "Could not connect to AI web service. Is it running?";
                    } catch (Exception e) {
                        CityNPCs.LOGGER.error("[CityNPCs] AI relay call failed: {}", e.getMessage());
                    }

                    final String finalReply = replyText;
                    final boolean finalClear = clearBuffer;
                    
                    level.getServer().execute(() -> {
                        if (finalClear) {
                            convData.clearHistory(player.getStringUUID(), data.npcUuid().toString());
                        } else {
                            convData.appendMessage(player.getStringUUID(), data.npcUuid().toString(), "assistant", finalReply, 
                                    network.vonix.citynpcs.CityNPCsConfig.MAX_CONVERSATION_HISTORY.getAsInt());
                        }
                        
                        NpcTalkResponsePacket realReplyPacket = new NpcTalkResponsePacket(data.npcUuid(), "NPC", finalReply, false);
                        player.connection.send(realReplyPacket);
                    });
                });
            }
        });
    }
}
