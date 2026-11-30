package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * A recognised functional room, as exposed to Myrmid AI. Immutable; replaced whenever the room is re-evaluated.
 *
 * @param id           stable identifier; kept across re-evaluations while the room keeps any of its fixtures
 * @param colony       owning colony id ({@code MyrmidColonyData.Colony#id})
 * @param type         {@link MyrmidRoomType#id()}
 * @param center       walkable floor cell nearest the chamber's centre — a safe navigation target
 * @param fixtures     accessible functional blocks that make up the room (each belongs to exactly one room)
 * @param interactions walkable cells from which Myrmids use those fixtures
 * @param entrances    one walkable cell per doorway/tunnel mouth
 * @param auxiliary    supporting fixtures of other kinds in the same chamber (e.g. a nursery's supply crates)
 * @param min          chamber bounds (inclusive)
 * @param max          chamber bounds (inclusive)
 * @param floor        walkable floor cells in the chamber
 * @param capacity     infrastructure-derived capacity (brood, sleepers, crates, traders, plots, forage)
 * @param chamberKey   packed position identifying the chamber; rooms sharing it share one space
 * @param recognizedAt game time of the last successful evaluation
 */
public record MyrmidRoom(String id, String colony, String type, BlockPos center, List<BlockPos> fixtures,
                         List<BlockPos> interactions, List<BlockPos> entrances, List<BlockPos> auxiliary,
                         BlockPos min, BlockPos max, int floor, int capacity, long chamberKey, long recognizedAt) {
    public static final Codec<MyrmidRoom> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("id").forGetter(MyrmidRoom::id),
        Codec.STRING.fieldOf("colony").forGetter(MyrmidRoom::colony),
        Codec.STRING.fieldOf("type").forGetter(MyrmidRoom::type),
        BlockPos.CODEC.fieldOf("center").forGetter(MyrmidRoom::center),
        BlockPos.CODEC.listOf().fieldOf("fixtures").forGetter(MyrmidRoom::fixtures),
        BlockPos.CODEC.listOf().optionalFieldOf("interactions", List.of()).forGetter(MyrmidRoom::interactions),
        BlockPos.CODEC.listOf().optionalFieldOf("entrances", List.of()).forGetter(MyrmidRoom::entrances),
        BlockPos.CODEC.listOf().optionalFieldOf("auxiliary", List.of()).forGetter(MyrmidRoom::auxiliary),
        BlockPos.CODEC.fieldOf("min").forGetter(MyrmidRoom::min),
        BlockPos.CODEC.fieldOf("max").forGetter(MyrmidRoom::max),
        Codec.INT.fieldOf("floor").forGetter(MyrmidRoom::floor),
        Codec.INT.fieldOf("capacity").forGetter(MyrmidRoom::capacity),
        Codec.LONG.fieldOf("chamber").forGetter(MyrmidRoom::chamberKey),
        Codec.LONG.optionalFieldOf("recognized_at", 0L).forGetter(MyrmidRoom::recognizedAt)
    ).apply(i, MyrmidRoom::new));

    public MyrmidRoom {
        center = center.immutable();
        fixtures = List.copyOf(fixtures);
        interactions = List.copyOf(interactions);
        entrances = List.copyOf(entrances);
        auxiliary = List.copyOf(auxiliary);
    }

    public MyrmidRoomType roomType() { return MyrmidRoomTypes.byId(type); }

    /** Approximate containment (chamber bounding box, two blocks of headroom). */
    public boolean contains(BlockPos pos) {
        return pos.getX() >= min.getX() && pos.getX() <= max.getX() && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ()
            && pos.getY() >= min.getY() - 1 && pos.getY() <= max.getY() + 2;
    }

    public String shortId() { return id.length() > 10 ? id.substring(id.length() - 10) : id; }
}
