package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import java.util.List;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidRooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Player-facing verification: sneak + empty-hand use on any Myrmid functional block, and the /myrmid command. */
public final class MyrmidRoomDebug {
    private MyrmidRoomDebug() {}

    /** Called from Myrmid functional blocks when placed or removed. */
    public static void changed(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) MyrmidRooms.fixtureChanged(server, pos);
    }

    public static String explain(MyrmidChamberAnalyzer.Status status) {
        return switch (status) {
            case OK, COMPACT -> "chamber found, but this function is below its threshold here (pastures also need a reachable honeydew trough)";
            case CORRIDOR -> "it stands in a passage, not a chamber (rooms need open floor at least 4 blocks across)";
            case UNBOUNDED -> "the chamber opens into a huge space; narrow its openings to 3 blocks or less";
            case INACCESSIBLE -> "no Myrmid can reach it (needs a walkable cell beside or on it with headroom)";
            case DEFERRED -> "part of the chamber is in an unloaded chunk";
            case NOT_A_FIXTURE -> "not a functional block";
        };
    }

    /** Sneak + empty hand on a functional block: evaluates its chamber now and shows the result. */
    public static void inspect(ServerLevel level, BlockPos pos, Player player) {
        MyrmidColonyData data = MyrmidColonyData.get(level);
        MyrmidColonyData.Colony colony = data.owner(pos);
        if (colony == null) {
            player.sendOverlayMessage(Component.literal("No Myrmid colony within " + MyrmidColonyData.HOME_RADIUS
                + " blocks owns this block (place a Scentstone nearby)."));
            return;
        }
        MyrmidChamberAnalyzer.Result result = new MyrmidChamberAnalyzer(level).analyze(pos);
        MyrmidRooms.fixtureChanged(level, pos); // also refresh the persisted record
        MyrmidChamberAnalyzer.Found mine = result.rooms().stream().filter(f -> f.fixtures().contains(pos)
            || f.auxiliary().contains(pos)).findFirst().orElse(null);
        if (mine == null) {
            boolean unreachable = result.inaccessible().contains(pos);
            player.sendOverlayMessage(Component.literal("Not part of a room: " + (unreachable
                ? "no Myrmid can stand next to it inside the chamber (clear one side, with headroom)" : explain(result.status()))));
            visualize(level, result);
            return;
        }
        boolean auxiliary = !mine.fixtures().contains(pos);
        String others = result.rooms().size() > 1 ? " | shares chamber with " + (result.rooms().size() - 1) + " other function(s)" : "";
        player.sendOverlayMessage(Component.literal((auxiliary ? "Supports " : "") + mine.type().displayName()
            + " | fixtures " + mine.fixtures().size() + " | capacity " + mine.capacity()
            + " | floor " + mine.floor() + " | entrances " + mine.entrances().size()
            + (mine.auxiliary().isEmpty() ? "" : " | auxiliary " + mine.auxiliary().size()) + others));
        show(level, mine.interactions(), ParticleTypes.HAPPY_VILLAGER, 64);
        show(level, mine.entrances(), ParticleTypes.END_ROD, 16);
        show(level, result.boundary(), ParticleTypes.ELECTRIC_SPARK, 200);
        show(level, result.inaccessible(), ParticleTypes.ANGRY_VILLAGER, 32);
        show(level, List.of(mine.center()), ParticleTypes.END_ROD, 1);
    }

    /** Boundary (sparks), entrances (end rods), standing places (green) and unreachable fixtures (angry clouds). */
    public static void visualize(ServerLevel level, MyrmidChamberAnalyzer.Result r) {
        show(level, r.boundary(), ParticleTypes.ELECTRIC_SPARK, 400);
        show(level, r.inaccessible(), ParticleTypes.ANGRY_VILLAGER, 64);
        for (MyrmidChamberAnalyzer.Found f : r.rooms()) {
            show(level, f.entrances(), ParticleTypes.END_ROD, 16);
            show(level, f.interactions(), ParticleTypes.HAPPY_VILLAGER, 128);
        }
    }

    public static void show(ServerLevel level, List<BlockPos> positions, SimpleParticleType type, int limit) {
        int n = 0;
        for (BlockPos p : positions) {
            if (n++ >= limit) break;
            level.sendParticles(type, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 3, 0.15, 0.2, 0.15, 0.0);
        }
    }
}
