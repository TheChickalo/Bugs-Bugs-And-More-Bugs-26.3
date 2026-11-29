package net.chickalo.bugsbugsandmorebugs.block.custom;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CorundumWireBlock extends Block {
    private static final Map<Direction, EnumProperty<RedstoneSide>> SIDES = Map.of(
            Direction.NORTH, BlockStateProperties.NORTH_REDSTONE, Direction.SOUTH, BlockStateProperties.SOUTH_REDSTONE,
            Direction.EAST, BlockStateProperties.EAST_REDSTONE, Direction.WEST, BlockStateProperties.WEST_REDSTONE);
    private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 1, 16);

    public CorundumWireBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(BlockStateProperties.POWER, 0);
        for (var side : SIDES.values()) state = state.setValue(side, RedstoneSide.NONE);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.POWER, BlockStateProperties.NORTH_REDSTONE, BlockStateProperties.SOUTH_REDSTONE,
                BlockStateProperties.EAST_REDSTONE, BlockStateProperties.WEST_REDSTONE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbor, BlockState neighborState, RandomSource random) {
        if (side == Direction.DOWN && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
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

    private void scheduleNetwork(ServerLevel level, BlockPos pos) {
        level.scheduleTick(pos, this, 1);
        // A one-block step connects diagonal neighbors that ordinary block updates miss.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos neighbor = next.offset(0, dy, 0);
                if (level.getBlockState(neighbor).is(this)) level.scheduleTick(neighbor, this, 1);
            }
        }
    }

    private BlockPos wireNeighbor(BlockGetter level, BlockPos pos, Direction direction) {
        BlockPos next = pos.relative(direction);
        BlockState side = level.getBlockState(next);
        if (side.is(this)) return next;
        if (side.isFaceSturdy(level, next, Direction.UP)
                && !level.getBlockState(pos.above()).isRedstoneConductor(level, pos.above())
                && level.getBlockState(next.above()).is(this)) return next.above();
        if (!side.isRedstoneConductor(level, next) && level.getBlockState(next.below()).is(this)) return next.below();
        return null;
    }

    private int externalSignal(ServerLevel level, BlockPos pos, Direction direction) {
        BlockPos next = pos.relative(direction);
        BlockState source = level.getBlockState(next);
        if (source.is(this) || source.is(Blocks.REDSTONE_WIRE)) return 0;
        int power = source.getSignal(level, next, direction);
        if (source.isRedstoneConductor(level, next)) {
            for (Direction face : Direction.values()) {
                BlockPos inputPos = next.relative(face);
                BlockState input = level.getBlockState(inputPos);
                if (!input.is(this) && !input.is(Blocks.REDSTONE_WIRE))
                    power = Math.max(power, input.getDirectSignal(level, inputPos, face));
            }
        }
        return power;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int power = 0;
        BlockState updated = state;
        for (Direction side : Direction.values()) {
            power = Math.max(power, externalSignal(level, pos, side));
            if (!side.getAxis().isHorizontal()) continue;
            BlockPos other = wireNeighbor(level, pos, side);
            RedstoneSide connection = RedstoneSide.NONE;
            if (other != null) {
                power = Math.max(power, level.getBlockState(other).getValue(BlockStateProperties.POWER) - 1);
                connection = other.getY() > pos.getY() ? RedstoneSide.UP : RedstoneSide.SIDE;
            } else {
                BlockPos neighbor = pos.relative(side);
                BlockState adjacent = level.getBlockState(neighbor);
                if (!adjacent.is(Blocks.REDSTONE_WIRE) && adjacent.shouldRedstoneWireConnectTo(level, neighbor, side))
                    connection = RedstoneSide.SIDE;
            }
            updated = updated.setValue(SIDES.get(side), connection);
        }
        updated = updated.setValue(BlockStateProperties.POWER, power);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            scheduleNetwork(level, pos);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return false;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        BlockState receiver = level.getBlockState(pos.relative(direction.getOpposite()));
        if (direction == Direction.DOWN || receiver.is(Blocks.REDSTONE_WIRE)) return 0;
        return state.getValue(BlockStateProperties.POWER);
    }
}
