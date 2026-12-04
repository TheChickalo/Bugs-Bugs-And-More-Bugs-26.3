package net.chickalo.bugsbugsandmorebugs.portal;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.ElsewherePortalBlock;
import net.chickalo.bugsbugsandmorebugs.block.custom.VeilstoneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Pure geometry of one square, vertical Elsewhere portal. Holds no level reference and performs no
 * writes, so it can be shared by activation, teardown, travel and (later) a staged charging animation.
 *
 * <p>{@code base} is the bottom-centre frame block (activation accepts a click anywhere on the frame;
 * see {@link #findDormantAround}).
 * {@code size} is the interior edge length: odd, from {@link #MIN_SIZE} to {@link #MAX_SIZE}. Odd sizes
 * give every portal a single bottom-centre block and a single centre column; an even interior would
 * have no centre to click.
 *
 * <pre>
 *   axis = X (portal plane runs east-west)     axis = Z (plane runs north-south)
 *   F F F F F    y = base.y + size + 1
 *   F . . . F
 *   F . . . F    '.' interior, 'F' frame
 *   F . . . F
 *   F F B F F    y = base.y, 'B' = base
 * </pre>
 */
public record ElsewherePortalShape(BlockPos base, Direction.Axis axis, int size) {
    public static final int MIN_SIZE = 3;
    /** Inclusive. 21x21 matches the largest vanilla nether portal. */
    public static final int MAX_SIZE = 21;

    public ElsewherePortalShape {
        base = base.immutable();
        if (axis == Direction.Axis.Y) throw new IllegalArgumentException("portal axis must be horizontal");
    }

    /** Positive direction along the portal plane. */
    public Direction along() {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    public int half() {
        return (size - 1) / 2;
    }

    /** Lowest-coordinate interior block (bottom-left when looking along the normal). */
    public BlockPos interiorCorner() {
        return base.relative(along(), -half()).above();
    }

    /** Bottom-centre interior block, where arrivals are aimed. */
    public BlockPos interiorBottomCentre() {
        return base.above();
    }

    public boolean isValidSize() {
        return size >= MIN_SIZE && size <= MAX_SIZE && (size & 1) == 1;
    }

    public List<BlockPos> interior() {
        List<BlockPos> out = new ArrayList<>(size * size);
        BlockPos corner = interiorCorner();
        for (int y = 0; y < size; y++)
            for (int i = 0; i < size; i++)
                out.add(corner.relative(along(), i).above(y));
        return out;
    }

    /**
     * Frame blocks in "charging" order: starting at the base, spreading outward along the bottom
     * row in both directions, up both sides, and meeting at the top centre. Activation currently
     * applies them all in one tick; a staged animation can instead walk this list over time without
     * touching validation.
     */
    public List<BlockPos> frameInChargeOrder() {
        int h = half() + 1;           // offset of the side columns from the centre
        int top = size + 1;           // y offset of the top row
        Direction a = along();
        List<BlockPos> out = new ArrayList<>(4 * (size + 1));
        out.add(base);
        for (int i = 1; i <= h; i++) {          // bottom row, outward
            out.add(base.relative(a, -i));
            out.add(base.relative(a, i));
        }
        for (int y = 1; y < top; y++) {         // both sides, upward
            out.add(base.relative(a, -h).above(y));
            out.add(base.relative(a, h).above(y));
        }
        for (int i = h; i >= 1; i--) {          // top row, inward
            out.add(base.relative(a, -i).above(top));
            out.add(base.relative(a, i).above(top));
        }
        out.add(base.above(top));
        return out;
    }

    /** Whether {@code pos} lies in this portal's plane, frame included. */
    public boolean contains(BlockPos pos) {
        int h = half() + 1;
        int dy = pos.getY() - base.getY();
        if (dy < 0 || dy > size + 1) return false;
        if (axis == Direction.Axis.X) {
            return pos.getZ() == base.getZ() && Math.abs(pos.getX() - base.getX()) <= h;
        }
        return pos.getX() == base.getX() && Math.abs(pos.getZ() - base.getZ()) <= h;
    }

    public boolean frameMatches(BlockGetter level, Predicate<BlockState> frame) {
        for (BlockPos p : frameInChargeOrder()) {
            if (!frame.test(stateIfLoaded(level, p))) return false;
        }
        return true;
    }

    public boolean interiorMatches(BlockGetter level, Predicate<BlockState> test) {
        for (BlockPos p : interior()) {
            if (!test.test(stateIfLoaded(level, p))) return false;
        }
        return true;
    }

    /** A fully lit portal: every frame block charged, every interior block a portal on this axis. */
    public boolean isActive(BlockGetter level) {
        return frameMatches(level, VeilstoneBlock::isCharged)
                && interiorMatches(level, s -> s.is(ModBlocks.ELSEWHERE_PORTAL)
                        && s.getValue(ElsewherePortalBlock.AXIS) == axis);
    }

    private static BlockState stateIfLoaded(BlockGetter level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            return chunk == null ? Blocks.BEDROCK.defaultBlockState() : chunk.getBlockState(pos);
        }
        return level.getBlockState(pos);
    }

    // ------------------------------------------------------------------ detection

    /** Interior cells a portal may be lit over: air or anything replaceable (grass, snow, fluids). */
    public static boolean isClearForActivation(BlockState state) {
        return state.isAir() || (state.canBeReplaced() && !state.is(ModBlocks.ELSEWHERE_PORTAL));
    }

    /**
     * Treats {@code clicked} as the bottom-centre block of a dormant frame and looks for a complete,
     * square, unobstructed portal on either horizontal axis. Read-only and bounded: at most
     * {@code MAX_SIZE + 1} blocks are read to measure the height, then one pass over frame and
     * interior per axis.
     */
    public static Optional<ElsewherePortalShape> findDormant(BlockGetter level, BlockPos clicked) {
        if (!VeilstoneBlock.isDormant(stateIfLoaded(level, clicked))) return Optional.empty();
        int size = measureInterior(level, clicked, VeilstoneBlock::isDormant);
        if (size < 0) return Optional.empty();
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            ElsewherePortalShape shape = new ElsewherePortalShape(clicked, axis, size);
            if (shape.isValidSize()
                    && shape.frameMatches(level, VeilstoneBlock::isDormant)
                    && shape.interiorMatches(level, ElsewherePortalShape::isClearForActivation)) {
                return Optional.of(shape);
            }
        }
        return Optional.empty();
    }

    /**
     * Nether-portal-style lookup: finds the dormant frame that {@code clicked} belongs to, whether the
     * player clicked any frame block (corners included), a replaceable block inside the opening, or a
     * face that looks into the opening.
     *
     * <p>Each candidate interior cell is used as a seed: walk down, up and both ways along the axis
     * until a dormant Veilstone block is hit, which gives the opening's extent and therefore its
     * bottom-centre block; {@link #findDormant} then validates the whole frame exactly as before.
     * Every walk is capped at {@link #MAX_SIZE}, so a click reads a bounded number of blocks.
     */
    public static Optional<ElsewherePortalShape> findDormantAround(BlockGetter level, BlockPos clicked, Direction face) {
        Set<BlockPos> seeds = new LinkedHashSet<>();
        BlockState clickedState = stateIfLoaded(level, clicked);
        if (isClearForActivation(clickedState)) seeds.add(clicked);
        if (VeilstoneBlock.isDormant(clickedState)) {
            seeds.add(clicked.relative(face));
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Direction a = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
                // Edge blocks: the opening is directly above, below or beside them.
                seeds.add(clicked.above());
                seeds.add(clicked.below());
                seeds.add(clicked.relative(a));
                seeds.add(clicked.relative(a.getOpposite()));
                // Corner blocks: the opening is diagonal to them, within the portal plane.
                for (int dy : new int[]{1, -1}) {
                    seeds.add(clicked.relative(a).above(dy));
                    seeds.add(clicked.relative(a.getOpposite()).above(dy));
                }
            }
        } else {
            seeds.add(clicked.relative(face));
        }

        for (BlockPos seed : seeds) {
            if (!isClearForActivation(stateIfLoaded(level, seed))) continue;
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Direction a = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
                int down = walkToFrame(level, seed, Direction.DOWN);
                if (down < 0) continue;
                int up = walkToFrame(level, seed, Direction.UP);
                if (up < 0) continue;
                int neg = walkToFrame(level, seed, a.getOpposite());
                if (neg < 0) continue;
                int pos = walkToFrame(level, seed, a);
                if (pos < 0) continue;
                int height = down + up + 1;
                int width = neg + pos + 1;
                if (height != width || (width & 1) == 0) continue;
                BlockPos base = seed.below(down + 1).relative(a, (width - 1) / 2 - neg);
                // The click must belong to this portal: a frame/interior block, or a face into it.
                Optional<ElsewherePortalShape> shape = findDormant(level, base)
                        .filter(s -> s.axis() == axis && (s.contains(clicked) || s.contains(clicked.relative(face))));
                if (shape.isPresent()) return shape;
            }
        }
        return Optional.empty();
    }

    /** Clear cells between {@code from} (exclusive) and the next dormant frame block, or -1. */
    private static int walkToFrame(BlockGetter level, BlockPos from, Direction dir) {
        BlockPos.MutableBlockPos p = from.mutable();
        for (int n = 0; n <= MAX_SIZE; n++) {
            p.move(dir);
            BlockState s = stateIfLoaded(level, p);
            if (VeilstoneBlock.isDormant(s)) return n;
            if (!isClearForActivation(s)) return -1;
        }
        return -1;
    }

    /** Height of the clear column above {@code base} up to the next frame block, or -1. */
    private static int measureInterior(BlockGetter level, BlockPos base, Predicate<BlockState> frame) {
        BlockPos.MutableBlockPos p = base.mutable();
        for (int n = 0; n <= MAX_SIZE; n++) {
            p.move(Direction.UP);
            BlockState s = stateIfLoaded(level, p);
            if (frame.test(s)) return n;
            if (!isClearForActivation(s)) return -1;
        }
        return -1;
    }

    /**
     * Reconstructs the shape of a lit portal from any one of its interior blocks. Used when a portal
     * has no saved record (placed by commands, or saved before records existed). Bounded by
     * {@code MAX_SIZE} in every direction.
     */
    public static Optional<ElsewherePortalShape> fromPortalBlock(BlockGetter level, BlockPos inside) {
        BlockState state = stateIfLoaded(level, inside);
        if (!state.is(ModBlocks.ELSEWHERE_PORTAL)) return Optional.empty();
        Direction.Axis axis = state.getValue(ElsewherePortalBlock.AXIS);
        Direction a = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;

        BlockPos bottom = inside;
        for (int i = 0; i < MAX_SIZE && stateIfLoaded(level, bottom.below()).is(ModBlocks.ELSEWHERE_PORTAL); i++)
            bottom = bottom.below();
        BlockPos min = bottom;
        for (int i = 0; i < MAX_SIZE && stateIfLoaded(level, min.relative(a.getOpposite())).is(ModBlocks.ELSEWHERE_PORTAL); i++)
            min = min.relative(a.getOpposite());
        int width = 1;
        while (width <= MAX_SIZE && stateIfLoaded(level, min.relative(a, width)).is(ModBlocks.ELSEWHERE_PORTAL)) width++;
        if ((width & 1) == 0 || width < MIN_SIZE || width > MAX_SIZE) return Optional.empty();

        BlockPos base = min.relative(a, (width - 1) / 2).below();
        ElsewherePortalShape shape = new ElsewherePortalShape(base, axis, width);
        return shape.isActive(level) ? Optional.of(shape) : Optional.empty();
    }
}
