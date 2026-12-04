package net.chickalo.bugsbugsandmorebugs.block.custom;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Comparator;
import java.util.Set;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Wall-mounted, electrically separate analogue of redstone dust. */
public class CorundumWireBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    public static final EnumProperty<RedstoneSide> TOP = EnumProperty.create("top", RedstoneSide.class);
    public static final EnumProperty<RedstoneSide> BOTTOM = EnumProperty.create("bottom", RedstoneSide.class);
    public static final EnumProperty<RedstoneSide> LEFT = EnumProperty.create("left", RedstoneSide.class);
    public static final EnumProperty<RedstoneSide> RIGHT = EnumProperty.create("right", RedstoneSide.class);
    public static final BooleanProperty DOT = BooleanProperty.create("dot");
    private static final java.util.List<EnumProperty<RedstoneSide>> ARMS = java.util.List.of(TOP, BOTTOM, LEFT, RIGHT);

    public CorundumWireBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(POWER, 0).setValue(DOT, false)
                .setValue(TOP, RedstoneSide.SIDE).setValue(BOTTOM, RedstoneSide.SIDE).setValue(LEFT, RedstoneSide.SIDE).setValue(RIGHT, RedstoneSide.SIDE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWER, TOP, BOTTOM, LEFT, RIGHT, DOT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (!face.getAxis().isHorizontal()) return null;
        BlockState state = defaultBlockState().setValue(FACING, face);
        return state.canSurvive(context.getLevel(), context.getClickedPos())
                ? updateConnections(state, context.getLevel(), context.getClickedPos()) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(0, 0, 15, 16, 16, 16);
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 1);
            case WEST -> Block.box(15, 0, 0, 16, 16, 16);
            case EAST -> Block.box(0, 0, 0, 1, 16, 16);
            default -> throw new IllegalStateException("Corundum must face horizontally");
        };
    }

    private static Direction[] tangents(Direction face) {
        return new Direction[]{Direction.UP, Direction.DOWN, face.getCounterClockWise(), face.getClockWise()};
    }

    private boolean matches(BlockGetter level, BlockPos pos, Direction facing) {
        if (level instanceof Level l && !l.hasChunkAt(pos)) return false;
        BlockState other = level.getBlockState(pos);
        return other.is(this) && other.getValue(FACING) == facing;
    }

    private record Link(BlockPos pos, RedstoneSide side) {}

    private boolean clear(BlockGetter level, BlockPos pos) {
        if (level instanceof Level l && !l.hasChunkAt(pos)) return false;
        return level.getBlockState(pos).isAir();
    }

    /** Recessed wall wire owns the bridge across the exposed step face. */
    private Link candidate(BlockGetter level, BlockPos pos, Direction face, Direction tangent) {
        BlockPos straight = pos.relative(tangent);
        if (matches(level, straight, face)) return new Link(straight, RedstoneSide.SIDE);
        BlockPos outward = straight.relative(face);
        if (clear(level, pos.relative(face)) && matches(level, outward, face)
                && level.getBlockState(straight).isFaceSturdy(level, straight, tangent.getOpposite())) {
            return new Link(outward, RedstoneSide.UP);
        }
        if (clear(level, straight)) {
            BlockPos inward = straight.relative(face.getOpposite());
            if (matches(level, inward, face)
                    && level.getBlockState(pos.relative(face.getOpposite()))
                        .isFaceSturdy(level, pos.relative(face.getOpposite()), tangent)) {
                return new Link(inward, RedstoneSide.SIDE);
            }
            if (tangent.getAxis().isHorizontal() && matches(level, inward, tangent)) {
                return new Link(inward, RedstoneSide.SIDE);
            }
        }
        return null;
    }

    private Link link(BlockGetter level, BlockPos pos, Direction face, Direction tangent) {
        Link candidate = candidate(level, pos, face, tangent);
        if (candidate == null) return null;
        Direction otherFace = level.getBlockState(candidate.pos()).getValue(FACING);
        for (Direction reverse : tangents(otherFace)) {
            Link back = candidate(level, candidate.pos(), otherFace, reverse);
            if (back != null && back.pos().equals(pos)) return candidate;
        }
        return null;
    }

    private BlockPos wireNeighbor(BlockGetter level, BlockPos pos, Direction face, Direction tangent) {
        Link link = link(level, pos, face, tangent);
        return link == null ? null : link.pos();
    }

    private boolean source(BlockGetter level, BlockPos pos) {
        if (level instanceof Level l && !l.hasChunkAt(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.is(ModBlocks.CORUNDUM_BLOCK) || state.getBlock() instanceof CorundumSource;
    }

    /** Strength a direct source supplies (Corundum Block 15, CorundumSource components 0-15). */
    private static int sourcePower(BlockGetter level, BlockPos pos) {
        if (level instanceof Level l && !l.hasChunkAt(pos)) return 0;
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.CORUNDUM_BLOCK)) return 15;
        return state.getBlock() instanceof CorundumSource s ? Math.clamp(s.corundumPower(state, level, pos), 0, 15) : 0;
    }

    private static int maxSourcePower(BlockGetter level, BlockPos pos) {
        int best = 0;
        for (Direction dir : Direction.values()) best = Math.max(best, sourcePower(level, pos.relative(dir)));
        return best;
    }

    private boolean hasSource(BlockGetter level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (source(level, pos.relative(dir))) return true;
        }
        return false;
    }

    private boolean connected(BlockGetter level, BlockPos pos, Direction face, Direction tangent) {
        return wireNeighbor(level, pos, face, tangent) != null || source(level, pos.relative(tangent));
    }

    private BlockState updateConnections(BlockState state, BlockGetter level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        Direction[] dirs = tangents(face);
        RedstoneSide[] arms = new RedstoneSide[4];
        int count = 0;
        for (int i = 0; i < 4; i++) {
            Link link = link(level, pos, face, dirs[i]);
            arms[i] = link != null ? link.side()
                    : source(level, pos.relative(dirs[i])) ? RedstoneSide.SIDE : RedstoneSide.NONE;
            if (arms[i] != RedstoneSide.NONE) count++;
        }
        return applyArms(state, arms, count);
    }

    private BlockState applyArms(BlockState state, RedstoneSide[] arms, int count) {
        if (count == 0 && !state.getValue(DOT)) {
            java.util.Arrays.fill(arms, RedstoneSide.SIDE);
        } else if (count == 1) {
            for (int i = 0; i < 4; i++) if (arms[i] != RedstoneSide.NONE) {
                arms[i ^ 1] = RedstoneSide.SIDE;
                break;
            }
        }
        for (int i = 0; i < 4; i++) state = state.setValue(ARMS.get(i), arms[i]);
        return state;
    }

    private record SearchNode(BlockPos pos, int distance) {}
    private record PoweredNode(BlockPos pos, int power) {}
    private record WireNode(BlockState state, BlockState connections, List<BlockPos> neighbors, int directPower) {}

    // A strength-15 source can affect at most fifteen consecutive dust blocks.
    private static final int MAX_DISTANCE = 14;
    private static final ThreadLocal<Set<ServerLevel>> UPDATING =
            ThreadLocal.withInitial(HashSet::new);

    private boolean updating(ServerLevel level) {
        return UPDATING.get().contains(level);
    }

    private boolean liveWire(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.is(this) && state.canSurvive(level, pos);
    }

    private WireNode readNode(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Direction face = state.getValue(FACING);
        Direction[] dirs = tangents(face);
        List<BlockPos> neighbors = new ArrayList<>(4);
        RedstoneSide[] arms = new RedstoneSide[4];
        int count = 0;
        for (int i = 0; i < 4; i++) {
            Link link = link(level, pos, face, dirs[i]);
            if (link != null && liveWire(level, link.pos())) {
                neighbors.add(link.pos());
                arms[i] = link.side();
            } else {
                arms[i] = source(level, pos.relative(dirs[i])) ? RedstoneSide.SIDE : RedstoneSide.NONE;
            }
            if (arms[i] != RedstoneSide.NONE) count++;
        }
        return new WireNode(state, applyArms(state, arms, count), neighbors, maxSourcePower(level, pos));
    }

    /**
     * Recalculate the affected network in one server update. Start with every
     * nearby wire (including both sides of a broken connection), then walk
     * fourteen wire edges. Power farther away cannot depend on this edit.
     * Unaffected boundary wires provide their existing incoming power.
     */
    private void updateNetwork(ServerLevel level, BlockPos origin) {
        Set<ServerLevel> active = UPDATING.get();
        if (!active.add(level)) return;
        try {
            ArrayDeque<SearchNode> pending = new ArrayDeque<>();
            Set<BlockPos> visited = new HashSet<>();
            Map<BlockPos, WireNode> nodes = new java.util.LinkedHashMap<>();
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                if (Math.abs(x) + Math.abs(y) + Math.abs(z) > 2) continue;
                BlockPos pos = origin.offset(x, y, z);
                if (liveWire(level, pos) && visited.add(pos)) pending.addLast(new SearchNode(pos, 0));
            }
            while (!pending.isEmpty()) {
                SearchNode next = pending.removeFirst();
                WireNode node = readNode(level, next.pos());
                nodes.put(next.pos(), node);
                if (next.distance() == MAX_DISTANCE) continue;
                for (BlockPos neighbor : node.neighbors()) {
                    if (visited.add(neighbor)) pending.addLast(new SearchNode(neighbor, next.distance() + 1));
                }
            }

            // Multi-source strongest-first propagation: zero is the default,
            // and every edge reduces strength by one. Never seed from cached
            // power inside the region, so feedback loops cannot stay powered.
            Map<BlockPos, Integer> powers = new HashMap<>();
            PriorityQueue<PoweredNode> queue = new PriorityQueue<>(
                    Comparator.comparingInt(PoweredNode::power).reversed());
            for (var entry : nodes.entrySet()) {
                int power = entry.getValue().directPower();
                for (BlockPos neighbor : entry.getValue().neighbors()) {
                    if (!nodes.containsKey(neighbor)) {
                        power = Math.max(power, getCorundumPower(level, neighbor) - 1);
                    }
                }
                if (power > 0) {
                    powers.put(entry.getKey(), power);
                    queue.add(new PoweredNode(entry.getKey(), power));
                }
            }
            while (!queue.isEmpty()) {
                PoweredNode next = queue.remove();
                if (next.power() != powers.getOrDefault(next.pos(), 0) || next.power() <= 1) continue;
                for (BlockPos neighbor : nodes.get(next.pos()).neighbors()) {
                    int power = next.power() - 1;
                    if (nodes.containsKey(neighbor) && power > powers.getOrDefault(neighbor, 0)) {
                        powers.put(neighbor, power);
                        queue.add(new PoweredNode(neighbor, power));
                    }
                }
            }

            // Publish final shapes and strengths, not intermediate steps.
            // UPDATE_CLIENTS sends the new model immediately. Avoid recursive
            // shape/neighbor cascades while committing this already-solved batch.
            List<BlockPos> changed = new ArrayList<>();
            for (var entry : nodes.entrySet()) {
                BlockPos pos = entry.getKey();
                WireNode node = entry.getValue();
                BlockState current = level.getBlockState(pos);
                if (current != node.state()) continue;
                BlockState updated = node.connections().setValue(POWER, powers.getOrDefault(pos, 0));
                if (updated != current) {
                    level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    changed.add(pos);
                }
            }
            // Notify surrounding devices only after every wire has its final state.
            for (BlockPos pos : changed) level.updateNeighborsAt(pos, this);
        } finally {
            active.remove(level);
            if (active.isEmpty()) UPDATING.remove();
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbor, BlockState neighborState, RandomSource random) {
        if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        if (level instanceof ServerLevel server && updating(server)) return state;
        BlockState connected = updateConnections(state, level, pos);
        // Shape-only edits (e.g. structure placement) still get a repair tick;
        // ordinary placement and neighbor changes are handled synchronously.
        if (connected != state) ticks.scheduleTick(pos, this, 1);
        return connected;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!oldState.is(this) && level instanceof ServerLevel server) updateNetwork(server, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        updateNetwork(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel server) updateNetwork(server, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        updateNetwork(level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Direction face = state.getValue(FACING);
        for (Direction dir : tangents(face)) if (connected(level, pos, face, dir)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, updateConnections(state.cycle(DOT), level, pos), Block.UPDATE_ALL);
            updateNetwork(server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Explicit interface for future Corundum components; never call vanilla getSignal for this network. */
    public static int getCorundumPower(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.CORUNDUM_BLOCK)) return 15;
        if (state.getBlock() instanceof CorundumSource s) return Math.clamp(s.corundumPower(state, level, pos), 0, 15);
        return state.getBlock() instanceof CorundumWireBlock ? state.getValue(POWER) : 0;
    }

    @Override
    protected boolean isSignalSource(BlockState state) { return false; }

    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return false;
    }
}
