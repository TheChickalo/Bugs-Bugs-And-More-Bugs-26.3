package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork;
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
 * /myrmid show                   analyse the functional block nearest you and visualise the chamber: boundary
 *                                (white sparks), entrances (end rods), standing places (green) and fixtures nobody
 *                                can reach (angry villager clouds)
 * /myrmid template list          list architectural templates
 * /myrmid template place &lt;name&gt; [0|90|180|270] [auto|umber|red_clay|ochre|ash]
 *                                carve a template centred on you (floor one block below your feet); the culture
 *                                defaults to the one a colony founded here would have, e.g.
 *                                /myrmid template place nursery_standard 0 umber
 * /myrmid settlement list        list the baked example settlements
 * /myrmid settlement place &lt;auto|culture&gt; &lt;small|established|large&gt;
 *                                carve a whole settlement with its entrance at your feet; it extends south and down.
 *                                Its Scentstone is activated, so the colony and its rooms are registered at once.
 * /myrmid culture                show which architectural culture this position maps to
 * /myrmid network                 show the colony's Scentnode network: anchor, every node with its state and
 *                                (dis)connection, and which nearby rooms are currently in/out of territory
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
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(templateSuggestions(), builder))
                        .executes(ctx -> place(ctx, 0, "auto"))
                        .then(Commands.argument("rotation", IntegerArgumentType.integer(0, 270))
                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("0", "90", "180", "270"), builder))
                            .executes(ctx -> place(ctx, IntegerArgumentType.getInteger(ctx, "rotation") / 90, "auto"))
                            .then(Commands.argument("culture", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(cultures(), builder))
                                .executes(ctx -> place(ctx, IntegerArgumentType.getInteger(ctx, "rotation") / 90,
                                    StringArgumentType.getString(ctx, "culture"))))))))
                .then(Commands.literal("settlement")
                    .then(Commands.literal("list").executes(ctx -> {
                        ctx.getSource().sendSuccess(() -> Component.literal("Settlements: "
                            + String.join(", ", MyrmidSettlements.names())), false);
                        return 1;
                    }))
                    .then(Commands.literal("place").then(Commands.argument("culture", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(cultures(), builder))
                        .then(Commands.argument("size", StringArgumentType.word())
                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(MyrmidSettlements.SIZES, builder))
                            .executes(MyrmidRoomCommands::placeSettlement)))))
                .then(Commands.literal("show").executes(MyrmidRoomCommands::show))
                .then(Commands.literal("network").executes(MyrmidRoomCommands::network))
                .then(Commands.literal("culture").executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    String culture = MyrmidArchitecture.forPosition(source.getLevel(), BlockPos.containing(source.getPosition()));
                    source.sendSuccess(() -> Component.literal("A colony founded here would build in the "
                        + MyrmidArchitecture.profiles().get(culture).name() + " style (" + culture + ")."), false);
                    return 1;
                }))));
    }

    private static List<String> cultures() {
        List<String> out = new ArrayList<>(List.of("auto"));
        out.addAll(MyrmidArchitecture.IDS);
        return out;
    }

    private static List<String> templateSuggestions() {
        List<String> out = new ArrayList<>(MyrmidRoomTemplates.baseNames());
        out.addAll(MyrmidRoomTemplates.names());
        return out;
    }

    private static boolean allowed(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player == null || player.isCreative();
    }

    private static MyrmidColonyData.Colony colonyAt(CommandSourceStack source) {
        return MyrmidColonyData.get(source.getLevel()).owner(source.getLevel(), BlockPos.containing(source.getPosition()));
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
        MyrmidColonyData data = MyrmidColonyData.get(source.getLevel());
        data.rooms().rescan(source.getLevel(), data, colony);
        source.sendSuccess(() -> Component.literal("Rescanning colony " + colony.id().substring(0, 8)
            + " (about 20 seconds while a worker or the Scentstone is active)."), false);
        return 1;
    }

    private static int place(CommandContext<CommandSourceStack> ctx, int quarterTurns, String cultureArg) {
        CommandSourceStack source = ctx.getSource();
        BlockPos feet = BlockPos.containing(source.getPosition());
        Optional<String> culture = MyrmidArchitecture.resolve(cultureArg, source.getLevel(), feet);
        if (culture.isEmpty()) {
            source.sendFailure(Component.literal("Unknown culture " + cultureArg + " (auto, " + String.join(", ", MyrmidArchitecture.IDS) + ")"));
            return 0;
        }
        String name = MyrmidRoomTemplates.withCulture(StringArgumentType.getString(ctx, "name"), culture.get());
        var template = MyrmidRoomTemplates.get(name);
        if (template.isEmpty()) {
            source.sendFailure(Component.literal("Unknown template " + name));
            return 0;
        }
        int n = MyrmidRoomTemplates.place(source.getLevel(), template.get(), feet, quarterTurns);
        source.sendSuccess(() -> Component.literal("Placed " + name + " (" + n + " blocks). Rooms are recognised"
            + " within a few seconds if a colony owns this area."), true);
        return 1;
    }

    private static int placeSettlement(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        BlockPos feet = BlockPos.containing(source.getPosition());
        String cultureArg = StringArgumentType.getString(ctx, "culture"), size = StringArgumentType.getString(ctx, "size");
        Optional<String> culture = MyrmidArchitecture.resolve(cultureArg, source.getLevel(), feet);
        if (culture.isEmpty() || !MyrmidSettlements.SIZES.contains(size)) {
            source.sendFailure(Component.literal("Usage: /myrmid settlement place <auto|" + String.join("|", MyrmidArchitecture.IDS)
                + "> <" + String.join("|", MyrmidSettlements.SIZES) + ">"));
            return 0;
        }
        var placed = MyrmidSettlements.place(source.getLevel(), culture.get(), size, feet);
        if (placed.isEmpty()) {
            source.sendFailure(Component.literal("No baked settlement " + culture.get() + "_" + size));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Placed " + culture.get() + " " + size + " settlement ("
            + placed.get().blocks() + " blocks, " + placed.get().scentstones() + " Scentstone activated). Rooms are"
            + " recognised over the next seconds; use /myrmid rooms inside it."), true);
        return 1;
    }

    /**
     * Debug visualisation of a colony's physical network: the founding anchor, every registered Scentnode
     * (grouped by state), and which of the colony's recognised rooms currently fall outside territory coverage
     * (e.g. because the only node connecting them was destroyed) - the live-world analogue of settlement.py's
     * "uncovered" report at generation time.
     */
    private static int network(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        MyrmidColonyData data = MyrmidColonyData.get(level);
        MyrmidColonyData.Colony colony = colonyAt(source);
        if (colony == null) {
            source.sendFailure(Component.literal("No Myrmid colony's network (Scentstone + connected Scentnodes) reaches this position."));
            return 0;
        }
        MyrmidNetwork network = MyrmidNetwork.get(level);
        List<BlockPos> nodes = network.nodesOf(colony.id());
        List<BlockPos> active = new ArrayList<>(), isolated = new ArrayList<>();
        for (BlockPos p : nodes) {
            MyrmidColonyBlocks.NodeState st = network.stateOf(p);
            (st == MyrmidColonyBlocks.NodeState.ACTIVE ? active : isolated).add(p);
        }
        source.sendSuccess(() -> Component.literal("Colony " + colony.id().substring(0, 8) + " network: anchor "
            + colony.anchor().toShortString() + " | " + active.size() + " connected node(s), " + isolated.size()
            + " isolated/abandoned"), false);
        MyrmidRoomDebug.show(level, List.of(colony.anchor()), ParticleTypes.SOUL_FIRE_FLAME, 1);
        MyrmidRoomDebug.show(level, active, ParticleTypes.HAPPY_VILLAGER, 1);
        MyrmidRoomDebug.show(level, isolated, ParticleTypes.ANGRY_VILLAGER, 1);
        List<MyrmidRoom> uncoveredRooms = new ArrayList<>();
        for (MyrmidRoom r : data.rooms().rooms(level, colony.id())) {
            if (!data.ownsFixture(level, colony, r.center())) uncoveredRooms.add(r);
        }
        if (uncoveredRooms.isEmpty()) {
            source.sendSuccess(() -> Component.literal("Every recognised room is currently within territory."), false);
        } else {
            source.sendSuccess(() -> Component.literal(uncoveredRooms.size()
                + " room(s) now OUTSIDE territory (their connecting node may have been destroyed):"), false);
            for (MyrmidRoom r : uncoveredRooms) {
                source.sendSuccess(() -> Component.literal(" - " + r.roomType().displayName() + " " + r.shortId()
                    + " @ " + r.center().toShortString()), false);
            }
            MyrmidRoomDebug.show(level, uncoveredRooms.stream().map(MyrmidRoom::center).toList(), ParticleTypes.SMOKE, 1);
        }
        return 1;
    }

    /** Debug visualisation of the chamber around the nearest functional block. */
    private static int show(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos at = BlockPos.containing(source.getPosition());
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, -4, -8), at.offset(8, 4, 8))) {
            if (MyrmidRoomTypes.of(level.getBlockState(p)) == null) continue;
            double d = p.distSqr(at);
            if (d < bd) { bd = d; best = p.immutable(); }
        }
        if (best == null) {
            source.sendFailure(Component.literal("No Myrmid functional block within 8 blocks."));
            return 0;
        }
        MyrmidChamberAnalyzer.Result r = new MyrmidChamberAnalyzer(level).analyze(best);
        MyrmidRoomDebug.visualize(level, r);
        BlockPos fixture = best;
        String rooms = r.rooms().isEmpty() ? "no room (" + MyrmidRoomDebug.explain(r.status()) + ")"
            : String.join(", ", r.rooms().stream().map(f -> f.type().displayName() + " x" + f.fixtures().size()
                + " cap " + f.capacity()).toList());
        source.sendSuccess(() -> Component.literal("Chamber at " + fixture.toShortString() + ": " + r.status()
            + " | cells " + r.cells() + " | boundary " + r.boundary().size() + " | entrances "
            + (r.rooms().isEmpty() ? 0 : r.rooms().getFirst().entrances().size()) + " | inaccessible fixtures "
            + r.inaccessible().size() + " | " + rooms), false);
        return 1;
    }
}
