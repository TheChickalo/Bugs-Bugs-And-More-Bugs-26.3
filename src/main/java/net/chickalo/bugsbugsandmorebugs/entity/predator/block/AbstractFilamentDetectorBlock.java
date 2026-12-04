package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.chickalo.bugsbugsandmorebugs.block.custom.CorundumSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Shared base for the Sensory Filament detector family. Every detector is:
 *  - wall-mounted on a horizontal face, exactly like Corundum dust, so it lives inside the vertical Corundum system;
 *  - a terminal {@link CorundumSource}: it feeds adjacent Corundum wire but never relays or transmits a signal, so it
 *    cannot create a new (e.g. floor/horizontal) transmission path, and it never emits vanilla redstone;
 *  - polled by a scheduled tick (no block entity), publishing a new POWER only when the value changes, with a single
 *    neighbour notification after the state is written (so the wire's synchronous bounded recompute runs once).
 * Subclasses only decide what they sense ({@link #sense}).
 */
public abstract class AbstractFilamentDetectorBlock extends Block implements CorundumSource {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    protected AbstractFilamentDetectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, POWER); }

    /** Ticks between polls. */
    protected int interval() { return 4; }

    /** Target strength 0-15 for this poll. */
    protected abstract int sense(BlockState state, ServerLevel level, BlockPos pos);

    /** How the published value moves toward the sensed one (default: rise instantly, decay one level per poll). */
    protected int next(int current, int sensed) { return Math.max(sensed, current - 1); }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (!face.getAxis().isHorizontal()) return null;
        BlockState state = defaultBlockState().setValue(FACING, face);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos neighbor, BlockState neighborState, RandomSource random) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(3, 3, 13, 13, 13, 16);
            case SOUTH -> Block.box(3, 3, 0, 13, 13, 3);
            case WEST -> Block.box(13, 3, 3, 16, 13, 13);
            default -> Block.box(0, 3, 3, 3, 13, 13);
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) level.scheduleTick(pos, this, interval());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, interval());
        int current = state.getValue(POWER);
        int value = Math.clamp(next(current, Math.clamp(sense(state, level, pos), 0, 15)), 0, 15);
        if (value == current) return;
        // UPDATE_CLIENTS only: the single explicit notification below drives the wire network once.
        level.setBlock(pos, state.setValue(POWER, value), Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(pos, this);
        if (value > current) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.15, 0.15, 0.15, 0.0);
        }
    }

    @Override
    public int corundumPower(BlockState state, BlockGetter level, BlockPos pos) { return state.getValue(POWER); }

    // ------------------------------------------------------------------ shared sensing helpers
    /** Movement, not presence: still or sneaking creatures (and spectators) are not felt. */
    public static boolean moving(LivingEntity e) {
        if (e.isSpectator() || e.isShiftKeyDown() || !e.isAlive()) return false;
        if (e instanceof Player p && p.getAbilities().flying) return true;
        return e.getDeltaMovement().horizontalDistanceSqr() > 2.5E-4 || !e.onGround();
    }

    /** Presence: any living creature except spectators, still or sneaking alike. */
    public static boolean present(LivingEntity e) {
        return e.isAlive() && !e.isSpectator();
    }

    /** Centre of the detector plate, nudged off the wall. */
    protected static Vec3 plate(BlockState state, BlockPos pos) {
        Direction f = state.getValue(FACING);
        return Vec3.atCenterOf(pos).add(f.getStepX() * -0.35, 0, f.getStepZ() * -0.35);
    }
}
