package network.vonix.cityestates;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class EstateAdminCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("cityestates")

                .then(Commands.literal("createproperty")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("rentCents", LongArgumentType.longArg(0))
                            .then(Commands.argument("displayName", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String id = StringArgumentType.getString(ctx, "id");
                                    long rent = LongArgumentType.getLong(ctx, "rentCents");
                                    String name = StringArgumentType.getString(ctx, "displayName");
                                    ServerLevel level = ctx.getSource().getLevel();
                                    PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                                    if (data.propertyExists(id)) { ctx.getSource().sendFailure(Component.literal("Property '" + id + "' exists.")); return 0; }
                                    data.createProperty(id, name, "A City Estates property.", rent);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Created: " + name + " ($" + (rent/100.0) + "/period)"), true);
                                    return 1;
                                })))))

                .then(Commands.literal("describe")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("description", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String id = StringArgumentType.getString(ctx, "id");
                                String desc = StringArgumentType.getString(ctx, "description");
                                ServerLevel level = ctx.getSource().getLevel();
                                PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                                data.getProperty(id).ifPresent(p -> { p.description = desc; data.setDirty(); });
                                ctx.getSource().sendSuccess(() -> Component.literal("Description updated."), true);
                                return 1;
                            }))))

                .then(Commands.literal("evict")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "id");
                            ServerLevel level = ctx.getSource().getLevel();
                            PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                            if (!data.propertyExists(id)) { ctx.getSource().sendFailure(Component.literal("Not found.")); return 0; }
                            data.evictTenant(id);
                            ctx.getSource().sendSuccess(() -> Component.literal("Evicted tenant from '" + id + "'."), true);
                            return 1;
                        })))

                .then(Commands.literal("rent")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> {
                            if (ctx.getSource().getPlayer() == null) { ctx.getSource().sendFailure(Component.literal("Only players can rent.")); return 0; }
                            String id = StringArgumentType.getString(ctx, "id");
                            String playerUuid = ctx.getSource().getPlayer().getStringUUID();
                            ServerLevel level = ctx.getSource().getLevel();
                            PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                            if (!data.propertyExists(id)) { ctx.getSource().sendFailure(Component.literal("Not found.")); return 0; }
                            boolean signed = data.signLease(id, playerUuid);
                            if (signed) {
                                data.getProperty(id).ifPresent(p -> ctx.getSource().sendSuccess(() -> Component.literal("Lease signed for " + p.displayName + "!"), false));
                            } else {
                                ctx.getSource().sendFailure(Component.literal("Could not sign lease - property may be occupied."));
                            }
                            return signed ? 1 : 0;
                        })))

                .then(Commands.literal("list")
                    .executes(ctx -> {
                        ServerLevel level = ctx.getSource().getLevel();
                        PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                        StringBuilder sb = new StringBuilder("=== City Estates ===");
                        data.getAllProperties().forEach(p -> sb.append("\n[").append(p.status.name()).append("] ").append(p.displayName).append(" ($").append(p.rentPerPeriodCents / 100.0).append("/period)"));
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        return 1;
                    }))

                .then(Commands.literal("info")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "id");
                            ServerLevel level = ctx.getSource().getLevel();
                            PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                            data.getProperty(id).ifPresentOrElse(p -> {
                                StringBuilder sb = new StringBuilder("=== " + p.displayName + " ===");
                                sb.append("\nStatus: ").append(p.status).append("\nRent: $").append(p.rentPerPeriodCents / 100.0).append("/period");
                                sb.append("\nTenant: ").append(p.tenantUuid != null ? p.tenantUuid : "None");
                                sb.append("\nDesc: ").append(p.description);
                                sb.append("\nRegions: ").append(p.regions.size()).append(" bounding boxes defined.");
                                ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                            }, () -> ctx.getSource().sendFailure(Component.literal("Not found.")));
                            return 1;
                        })))
                        
                .then(Commands.literal("setup")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> {
                            if (ctx.getSource().getPlayer() == null) return 0;
                            String id = StringArgumentType.getString(ctx, "id");
                            ServerLevel level = ctx.getSource().getLevel();
                            PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                            if (!data.propertyExists(id)) { ctx.getSource().sendFailure(Component.literal("Property not found.")); return 0; }
                            RegionSetupManager.enterSetupMode(ctx.getSource().getPlayer(), id);
                            return 1;
                        })))
                        
                .then(Commands.literal("addregion")
                    .requires(src -> src.hasPermission(2))
                    .executes(ctx -> {
                        if (ctx.getSource().getPlayer() == null) return 0;
                        net.minecraft.world.entity.player.Player player = ctx.getSource().getPlayer();
                        String id = RegionSetupManager.getSetupProperty(player);
                        if (id == null) { player.sendSystemMessage(Component.literal("§cYou are not in setup mode.")); return 0; }
                        net.minecraft.core.BlockPos p1 = RegionSetupManager.getPos1(player);
                        net.minecraft.core.BlockPos p2 = RegionSetupManager.getPos2(player);
                        if (p1 == null || p2 == null) { player.sendSystemMessage(Component.literal("§cYou must set Pos1 (Left-click) and Pos2 (Right-click) with the Zoning Tool first!")); return 0; }
                        
                        ServerLevel level = ctx.getSource().getLevel();
                        PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                        data.getProperty(id).ifPresent(p -> {
                            p.regions.add(new PropertyData.RegionBox(p1.getX(), p1.getY(), p1.getZ(), p2.getX(), p2.getY(), p2.getZ()));
                            data.setDirty();
                            player.sendSystemMessage(Component.literal("§a[CityEstates] Added bounding box to property '" + id + "'. (Total boxes: " + p.regions.size() + ")"));
                        });
                        RegionSetupManager.clearPositions(player);
                        return 1;
                    }))
                    
                .then(Commands.literal("finishsetup")
                    .requires(src -> src.hasPermission(2))
                    .executes(ctx -> {
                        if (ctx.getSource().getPlayer() == null) return 0;
                        RegionSetupManager.exitSetupMode(ctx.getSource().getPlayer());
                        return 1;
                    }))
                    
                .then(Commands.literal("sethotel")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("propertyId", StringArgumentType.word())
                        .then(Commands.argument("hotelId", StringArgumentType.word())
                            .executes(ctx -> {
                                String propId = StringArgumentType.getString(ctx, "propertyId");
                                String hotelId = StringArgumentType.getString(ctx, "hotelId");
                                ServerLevel level = ctx.getSource().getLevel();
                                PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                                if (!data.propertyExists(propId)) { ctx.getSource().sendFailure(Component.literal("Property not found.")); return 0; }
                                data.setHotelId(propId, hotelId);
                                ctx.getSource().sendSuccess(() -> Component.literal("Set hotel for " + propId + " to " + hotelId), true);
                                return 1;
                            }))))
                            
                .then(Commands.literal("viewdebt")
                    .executes(ctx -> {
                        if (ctx.getSource().getPlayer() == null) return 0;
                        ServerLevel level = ctx.getSource().getLevel();
                        PropertyData data = level.getDataStorage().computeIfAbsent(PropertyData.FACTORY, PropertyData.DATA_NAME);
                        long debt = data.getPlayerDebt(ctx.getSource().getPlayer().getStringUUID());
                        if (debt > 0) {
                            ctx.getSource().sendSuccess(() -> Component.literal("§cYou owe $" + (debt / 100.0) + " in unpaid hotel debts/rent."), false);
                        } else {
                            ctx.getSource().sendSuccess(() -> Component.literal("§aYou have no outstanding debts!"), false);
                        }
                        return 1;
                    }))
        );
    }
}
