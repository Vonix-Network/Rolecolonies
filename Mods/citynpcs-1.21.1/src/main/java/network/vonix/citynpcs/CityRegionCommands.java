package network.vonix.citynpcs;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class CityRegionCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("cityregion")
                .requires(src -> src.hasPermission(2))

                .then(Commands.literal("pos1")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel level = ctx.getSource().getLevel();
                        CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                        data.setPos1(player.getStringUUID(), player.getBlockX(), player.getBlockY(), player.getBlockZ());
                        player.sendSystemMessage(Component.literal("§aPos1 set to " + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ()));
                        return 1;
                    }))

                .then(Commands.literal("pos2")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel level = ctx.getSource().getLevel();
                        CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                        data.setPos2(player.getStringUUID(), player.getBlockX(), player.getBlockY(), player.getBlockZ());
                        player.sendSystemMessage(Component.literal("§aPos2 set to " + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ()));
                        return 1;
                    }))

                .then(Commands.literal("define")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            ServerLevel level = ctx.getSource().getLevel();
                            CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                            
                            if (data.defineRegion(player.getStringUUID(), name, level.dimension().location().toString())) {
                                player.sendSystemMessage(Component.literal("§aRegion '" + name + "' defined successfully."));
                            } else {
                                player.sendSystemMessage(Component.literal("§cFailed. Make sure you set pos1 and pos2 first."));
                            }
                            return 1;
                        })))

                .then(Commands.literal("delete")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            ServerLevel level = ctx.getSource().getLevel();
                            CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                            if (data.deleteRegion(name)) {
                                ctx.getSource().sendSuccess(() -> Component.literal("§aRegion '" + name + "' deleted."), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("Region not found."));
                            }
                            return 1;
                        })))

                .then(Commands.literal("list")
                    .executes(ctx -> {
                        ServerLevel level = ctx.getSource().getLevel();
                        CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                        var regions = data.getAllRegions();
                        if (regions.isEmpty()) {
                            ctx.getSource().sendSuccess(() -> Component.literal("No regions defined."), false);
                            return 1;
                        }
                        StringBuilder sb = new StringBuilder("§eRegions:");
                        regions.forEach(r -> sb.append("\n- §b").append(r.name).append("§f (").append(r.width()).append("x").append(r.height()).append("x").append(r.depth()).append(")"));
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        return 1;
                    }))

                .then(Commands.literal("info")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            ServerLevel level = ctx.getSource().getLevel();
                            CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                            var opt = data.getRegion(name);
                            if (opt.isPresent()) {
                                var r = opt.get();
                                ctx.getSource().sendSuccess(() -> Component.literal("§eRegion: §b" + r.name + "\n§eDimension: §f" + r.dimension + "\n§eDescription: §f" + r.description), false);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("Region not found."));
                            }
                            return 1;
                        })))

                .then(Commands.literal("describe")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String name = StringArgumentType.getString(ctx, "name");
                                String text = StringArgumentType.getString(ctx, "text");
                                ServerLevel level = ctx.getSource().getLevel();
                                CityRegionData data = level.getDataStorage().computeIfAbsent(CityRegionData.FACTORY, CityRegionData.DATA_NAME);
                                data.setDescription(name, text);
                                ctx.getSource().sendSuccess(() -> Component.literal("§aDescription updated for region '" + name + "'"), true);
                                return 1;
                            }))))
        );
    }
}
