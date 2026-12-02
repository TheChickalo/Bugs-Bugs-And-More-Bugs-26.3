package net.chickalo.bugsbugsandmorebugs.portal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Per-dimension registry of lit Elsewhere portals, keyed by their base (bottom-centre frame) block.
 *
 * <p>Records exist so that portal pairs stay consistent ("this portal leads to that one") and so the
 * destination search never has to scan chunks: it reads this in-memory list and only loads the chunk
 * of the candidate it is about to verify.
 *
 * <p>A record's {@code link} is a base position in the <em>paired</em> dimension, which is implied by
 * where the record lives: records in Elsewhere link to the Overworld; records anywhere else link to
 * Elsewhere. Block state in the world remains the source of truth; a record whose portal is found to
 * be broken is discarded on sight.
 */
public final class ElsewherePortalData extends SavedData {
    private static final Codec<Direction.Axis> AXIS_CODEC = Codec.STRING.xmap(
            s -> "z".equals(s) ? Direction.Axis.Z : Direction.Axis.X,
            a -> a == Direction.Axis.Z ? "z" : "x");

    public record PortalRecord(BlockPos base, Direction.Axis axis, int size, Optional<BlockPos> link) {
        static final Codec<PortalRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("base").forGetter(PortalRecord::base),
                AXIS_CODEC.fieldOf("axis").forGetter(PortalRecord::axis),
                Codec.INT.fieldOf("size").forGetter(PortalRecord::size),
                BlockPos.CODEC.optionalFieldOf("link").forGetter(PortalRecord::link)
        ).apply(i, PortalRecord::new));

        public PortalRecord {
            base = base.immutable();
            link = link.map(BlockPos::immutable);
        }

        public ElsewherePortalShape shape() {
            return new ElsewherePortalShape(base, axis, size);
        }

        public PortalRecord withLink(BlockPos target) {
            return new PortalRecord(base, axis, size, Optional.ofNullable(target));
        }
    }

    private static final Codec<ElsewherePortalData> CODEC = PortalRecord.CODEC.listOf()
            .xmap(ElsewherePortalData::new, data -> new ArrayList<>(data.portals.values()));

    // DataFixTypes must be non-null: the 26.3 load path runs DataFixTypes.update unconditionally.
    private static final SavedDataType<ElsewherePortalData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "elsewhere_portals"),
            ElsewherePortalData::new, CODEC, DataFixTypes.SAVED_DATA_MAP_DATA);

    private final Map<BlockPos, PortalRecord> portals = new LinkedHashMap<>();

    public ElsewherePortalData() {}

    private ElsewherePortalData(List<PortalRecord> saved) {
        for (PortalRecord r : saved) {
            if (r.shape().isValidSize()) portals.putIfAbsent(r.base(), r);
        }
    }

    public static ElsewherePortalData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<PortalRecord> byBase(BlockPos base) {
        return Optional.ofNullable(portals.get(base));
    }

    /** Every record whose plane (frame included) contains {@code pos}. Normally zero or one. */
    public List<PortalRecord> containing(BlockPos pos) {
        List<PortalRecord> out = new ArrayList<>(1);
        for (PortalRecord r : portals.values()) {
            if (r.shape().contains(pos)) out.add(r);
        }
        return out;
    }

    /** Records within {@code radius} blocks horizontally of {@code centre}, nearest first. */
    public List<PortalRecord> near(BlockPos centre, int radius) {
        long r2 = (long) radius * radius;
        List<PortalRecord> out = new ArrayList<>();
        for (PortalRecord r : portals.values()) {
            long dx = r.base().getX() - centre.getX();
            long dz = r.base().getZ() - centre.getZ();
            if (dx * dx + dz * dz <= r2) out.add(r);
        }
        out.sort(Comparator.comparingDouble(r -> r.base().distSqr(centre)));
        return out;
    }

    public void put(PortalRecord record) {
        portals.put(record.base(), record);
        setDirty();
    }

    public void remove(BlockPos base) {
        if (portals.remove(base) != null) setDirty();
    }

    public void setLink(BlockPos base, BlockPos target) {
        PortalRecord r = portals.get(base);
        if (r != null && !r.link().equals(Optional.ofNullable(target))) {
            portals.put(base, r.withLink(target));
            setDirty();
        }
    }
}
