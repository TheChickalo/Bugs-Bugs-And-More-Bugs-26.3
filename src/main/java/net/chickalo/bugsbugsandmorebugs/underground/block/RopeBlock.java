package net.chickalo.bugsbugsandmorebugs.underground.block;

import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared climbing-rope behaviour for every rope in the mod (Climbing Rope, Luminous Climbing Rope, and future
 * Royal / Astral silk ropes). A new rope is one {@link RopeSettings} plus a registration line; nothing here
 * needs copying.
 *
 * <ul>
 *   <li>Hangs from the underside of a block that supports its centre (full blocks, fences, walls, chains) or from
 *       any other rope in {@code #bugsbugsandmorebugs:ropes}, so different ropes can be spliced in one line.</li>
 *   <li>Using any rope item on a rope lowers that rope to the bottom of the line (server side; clients just see
 *       the block update, so multiplayer stays in sync).</li>
 *   <li>Climbable through {@code #minecraft:climbable}; no collision, waterloggable.</li>
 *   <li>Losing support never deletes items silently: the segment schedules a tick and is destroyed with drops,
 *       which cascades down the line. Every segment drops only itself, once, so there is no duplication.
 *       Creative players breaking a segment clear the line below without drops.</li>
 * </ul>
 */
public class RopeBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5);
    /** Longest line searched when lowering a rope. */
    public static final int MAX_LINE = 256;

    private final RopeSettings settings;

    public RopeBlock(RopeSettings settings, Properties properties) {
        super(properties);
        this.settings = settings;
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    public RopeSettings settings() { return settings; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(WATERLOGGED); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }

    public static boolean isRope(BlockState state) { return state.is(UndergroundTags.ROPES) || state.getBlock() instanceof RopeBlock; }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState support = level.getBlockState(above);
        return isRope(support) || Block.canSupportCenter(level, above, Direction.DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        BlockState state = defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (side == Direction.UP && !state.canSurvive(level, pos)) ticks.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof RopeBlock rope)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        BlockPos end = pos;
        int steps = 0;
        while (isRope(level.getBlockState(end.below())) && steps++ < MAX_LINE) end = end.below();
        BlockPos target = end.below();
        if (steps >= MAX_LINE || !level.isInWorldBounds(target)) return InteractionResult.FAIL;
        BlockState existing = level.getBlockState(target);
        boolean water = existing.getFluidState().is(Fluids.WATER) && existing.getFluidState().isSource();
        if (!(existing.isAir() || water) || !player.mayUseItemAt(target, Direction.DOWN, stack)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            level.setBlock(target, rope.defaultBlockState().setValue(WATERLOGGED, water), Block.UPDATE_ALL);
            level.playSound(null, target, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative()) {
            // Clear the line below bottom-up so no segment loses support and drops items.
            BlockPos end = pos;
            int steps = 0;
            while (isRope(level.getBlockState(end.below())) && steps++ < MAX_LINE) end = end.below();
            for (BlockPos p = end; p.getY() < pos.getY(); p = p.above()) {
                level.setBlock(p, level.getFluidState(p).createLegacyBlock(), Block.UPDATE_ALL);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
        // Extension point for faster ropes (Royal / Astral silk): extra lift while actively climbing.
        if (settings.climbBoost() > 0 && entity instanceof LivingEntity living && living.onClimbable() && living.getDeltaMovement().y > 0.0) {
            Vec3 v = living.getDeltaMovement();
            living.setDeltaMovement(v.x, Math.min(v.y + settings.climbBoost(), 0.4), v.z);
        }
    }

    /** Per-rope tuning. {@code light} is applied through the block properties at registration. */
    public record RopeSettings(int light, double climbBoost) {
        public static final RopeSettings PLAIN = new RopeSettings(0, 0.0);
        public static final RopeSettings LUMINOUS = new RopeSettings(7, 0.0);
    }
}
