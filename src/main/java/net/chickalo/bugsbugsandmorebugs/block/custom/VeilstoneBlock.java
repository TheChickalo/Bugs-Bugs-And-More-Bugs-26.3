package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.portal.ElsewherePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Veilstone: an ordinary decorative block that becomes "charged" while it is part of an active
 * Elsewhere portal frame.
 *
 * <p>The charged look is a block state rather than a second registered block. That keeps a single
 * item, a single loot table and a single entry in tags, and makes the charged form impossible to
 * obtain in survival: every drop, pick-block and recipe resolves to the uncharged default state.
 * Light emission is state-dependent (see {@code ModBlocks.VEILSTONE}).
 */
public class VeilstoneBlock extends Block {
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

    public VeilstoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGED);
    }

    public static boolean isCharged(BlockState state) {
        return state.is(ModBlocks.VEILSTONE) && state.getValue(CHARGED);
    }

    public static boolean isDormant(BlockState state) {
        return state.is(ModBlocks.VEILSTONE) && !state.getValue(CHARGED);
    }

    /**
     * Fallback self-repair. Normal deactivation is handled explicitly by
     * {@link ElsewherePortals#dismantleAt}; this only catches charged blocks left behind by
     * something that bypassed it (commands, other mods). A charged block stays charged while it
     * touches a portal block, or while it is a frame corner next to a charged block that does.
     * The rule never changes any block other than this one, so it cannot recurse.
     */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (!state.getValue(CHARGED)) return state;
        return stillPowered(level, pos) ? state : state.setValue(CHARGED, false);
    }

    private static boolean stillPowered(LevelReader level, BlockPos pos) {
        if (touchesPortal(level, pos)) return true;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (isCharged(level.getBlockState(n)) && touchesPortal(level, n)) return true;
        }
        return false;
    }

    private static boolean touchesPortal(LevelReader level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(pos.relative(d)).is(ModBlocks.ELSEWHERE_PORTAL)) return true;
        }
        return false;
    }

    /** A charged block pushed by a piston arrives somewhere it no longer powers anything. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (movedByPiston && state.getValue(CHARGED) && !level.isClientSide()) {
            level.setBlock(pos, state.setValue(CHARGED, false), Block.UPDATE_ALL);
        }
    }

    /** Losing a charged frame block collapses the portal it belonged to. Server only. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (state.getValue(CHARGED) && !level.getBlockState(pos).is(ModBlocks.VEILSTONE)) {
            ElsewherePortals.dismantleAt(level, pos);
        }
    }
}
