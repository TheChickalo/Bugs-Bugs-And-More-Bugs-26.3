package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidRooms;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Development commands. Restricted to the server console and creative-mode players.
 * <pre>
 * /myrmid rooms                  list the rooms of the colony owning your position (particles at centres/entrances)
 * /myrmid rescan                 force a fresh full recognition pass for that colony
 * /myrmid template list          list architectural templates
 * /myrmid template place &lt;name&gt; [0|90|180|270]  carve a template centred on you (floor one block below your feet)
 * </pre>
 */
public final class MyrmidRoomCommands {
    private MyrmidRoomCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
            Commands.literal("myrmid")
                .requires(MyrmidRoomCommands::allowed)
                .then(Commands.literal("rooms").executes(MyrmidRoomCommands::rooms))
                .then(Commands.literal("rescan").executes(MyrmidRoomCommands::rescan))
                .then(Commands.literal("template")
                    .then(Commands.literal("list").executes(ctx -> {
                        ctx.getSource().sendSuccess(() -> Component.literal("Templates: "
                            + String.join(", ", MyrmidRoomTemplates.names())), false);
                        return 1;
                    }))
                    .then(Commands.literal("place").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(MyrmidRoomTemplates.names(), builder))
                        .executes(ctx -> place(ctx, 0))
                        .then(Commands.argument("rotation", IntegerArgumentType.integer(0, 270))
                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("0", "90", "180", "270"), builder))
                            .executes(ctx -> place(ctx, IntegerArgumentType.getInteger(ctx, "rotation") / 90))))))));
    }

    private static boolean allowed(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player == null || player.isCreative();
    }

    private static MyrmidColonyData.Colony colonyAt(CommandSourceStack source) {
        return MyrmidColonyData.get(source.getLevel()).owner(BlockPos.containing(source.getPosition()));
    }

    private static int rooms(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        MyrmidColonyData data = MyrmidColonyData.get(level);
        MyrmidColonyData.Colony colony = colonyAt(source);
        if (colony == null) {
            source.sendFailure(Component.literal("No Myrmid colony owns this position."));
            return 0;
        }
        List<MyrmidRoom> rooms = data.rooms().rooms(level, colony.id());
        source.sendSuccess(() -> Component.literal("Colony " + colony.id().substring(0, 8) + ": "
            + data.rooms().summary(level, colony.id())), false);
        for (MyrmidRoom r : rooms) {
            int occupancy = MyrmidRooms.occupancy(level, r);
            source.sendSuccess(() -> Component.literal(" - " + r.roomType().displayName() + " " + r.shortId()
                + " @ " + r.center().toShortString() + " | capacity " + r.capacity() + " | occupancy " + occupancy
                + " | fixtures " + r.fixtures().size() + " | entrances " + r.entrances().size()
                + " | floor " + r.floor()), false);
            MyrmidRoomDebug.show(level, List.of(r.center()), ParticleTypes.HAPPY_VILLAGER, 1);
            MyrmidRoomDebug.show(level, r.entrances(), ParticleTypes.END_ROD, 8);
        }
        return rooms.size();
    }

    private static int rescan(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        MyrmidColonyData.Colony colony = colonyAt(source);
        if (colony == null) {
            source.sendFailure(Component.literal("No Myrmid colony owns this position."));
            return 0;
        }
        MyrmidColonyData.get(source.getLevel()).rooms().rescan(colony.id());
        source.sendSuccess(() -> Component.literal("Rescanning colony " + colony.id().substring(0, 8)
            + " (about 20 seconds while a worker or the Scentstone is active)."), false);
        return 1;
    }

    private static int place(CommandContext<CommandSourceStack> ctx, int quarterTurns) {
        CommandSourceStack source = ctx.getSource();
        String name = StringArgumentType.getString(ctx, "name");
        var template = MyrmidRoomTemplates.get(name);
        if (template.isEmpty()) {
            source.sendFailure(Component.literal("Unknown template " + name));
            return 0;
        }
        int n = MyrmidRoomTemplates.place(source.getLevel(), template.get(), BlockPos.containing(source.getPosition()), quarterTurns);
        source.sendSuccess(() -> Component.literal("Placed " + name + " (" + n + " blocks). Rooms are recognised"
            + " within a few seconds if a colony owns this area."), true);
        return 1;
    }
}
