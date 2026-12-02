package net.chickalo.bugsbugsandmorebugs.block.custom;

import java.util.ArrayDeque;
import java.util.HashSet;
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
        return level.getBlockState(pos).is(ModBlocks.CORUNDUM_BLOCK);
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

    /** Recompute from real sources, never cached wire power: loops cannot sustain themselves. */
    private int calculatePower(ServerLevel level, BlockPos start) {
        ArrayDeque<SearchNode> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(new SearchNode(start, 0));
        visited.add(start);
        while (!queue.isEmpty()) {
            SearchNode node = queue.removeFirst();
            BlockState state = level.getBlockState(node.pos());
            if (!state.is(this) || !state.canSurvive(level, node.pos())) continue;
            if (hasSource(level, node.pos())) return 15 - node.distance();
            if (node.distance() == 14) continue;
            Direction face = state.getValue(FACING);
            for (Direction tangent : tangents(face)) {
                BlockPos next = wireNeighbor(level, node.pos(), face, tangent);
                if (next != null && visited.add(next)) queue.addLast(new SearchNode(next, node.distance() + 1));
            }
        }
        return 0;
    }

    /** Queue face and diagonal neighbors, including wires across outside corners. */
    private void scheduleNetwork(ServerLevel level, BlockPos pos) {
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (Math.abs(x) + Math.abs(y) + Math.abs(z) > 2) continue;
            BlockPos next = pos.offset(x, y, z);
            if (level.hasChunkAt(next) && level.getBlockState(next).is(this)) level.scheduleTick(next, this, 1);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbor, BlockState neighborState, RandomSource random) {
        if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        ticks.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!oldState.is(this) && level instanceof ServerLevel server) scheduleNetwork(server, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        scheduleNetwork(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel server) server.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        BlockState updated = updateConnections(state, level, pos).setValue(POWER, calculatePower(level, pos));
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            scheduleNetwork(level, pos);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Direction face = state.getValue(FACING);
        for (Direction dir : tangents(face)) if (connected(level, pos, face, dir)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, updateConnections(state.cycle(DOT), level, pos), Block.UPDATE_ALL);
            scheduleNetwork(server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Explicit interface for future Corundum components; never call vanilla getSignal for this network. */
    public static int getCorundumPower(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.CORUNDUM_BLOCK)) return 15;
        return state.getBlock() instanceof CorundumWireBlock ? state.getValue(POWER) : 0;
    }

    @Override
    protected boolean isSignalSource(BlockState state) { return false; }

    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return false;
    }
}
