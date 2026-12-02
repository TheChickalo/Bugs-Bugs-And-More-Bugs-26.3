package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.portal.ElsewherePortalTravel;
import net.chickalo.bugsbugsandmorebugs.portal.ElsewherePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The surface of a lit Elsewhere portal. Entities travel by standing in it (vanilla portal processor,
 * vanilla cooldowns); it has no collision, no drops and no item.
 *
 * <p>Rendering is a plain animated block model for now. A future parallax or shader surface can
 * replace the model without touching this class: the axis property already tells a renderer which
 * plane to draw, and nothing here depends on how the surface looks.
 */
public class ElsewherePortalBlock extends Block implements Portal {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape X_PLANE = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape Z_PLANE = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

    /** Survival delay, matching the vanilla nether portal default (80 ticks = 4 s). */
    public static final int PLAYER_TRANSITION_TICKS = 80;

    public ElsewherePortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z_PLANE : X_PLANE;
    }

    /**
     * Vanilla-style structural rule, kept as a fallback for portals that bypass
     * {@link ElsewherePortals#dismantleAt}: a neighbour in the portal's own plane must be another
     * portal block on the same axis or a charged Veilstone frame block. Anything else turns this
     * block to air, and that change cascades through the rest of the surface.
     */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        Direction.Axis axis = state.getValue(AXIS);
        boolean inPlane = direction.getAxis() == Direction.Axis.Y || direction.getAxis() == axis;
        if (inPlane && !supports(neighborState, axis)) return Blocks.AIR.defaultBlockState();
        return state;
    }

    private static boolean supports(BlockState neighbor, Direction.Axis axis) {
        if (neighbor.is(ModBlocks.ELSEWHERE_PORTAL)) return neighbor.getValue(AXIS) == axis;
        return VeilstoneBlock.isCharged(neighbor);
    }

    /** Any loss of a portal block (commands, explosions, creative breaking) collapses the portal. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (!ElsewherePortals.isDismantling() && !level.getBlockState(pos).is(this)) {
            ElsewherePortals.dismantleAt(level, pos);
        }
    }

    // ------------------------------------------------------------------ travel

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effectApplier, boolean intersects) {
        // Runs on both sides like vanilla: the client needs its own portal process for the
        // nausea wobble and the ambient trigger sound.
        if (entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        if (entity instanceof Player player) {
            return player.getAbilities().invulnerable ? 1 : PLAYER_TRANSITION_TICKS;
        }
        return 0;
    }

    @Override
    public @Nullable TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return ElsewherePortalTravel.destinationFor(level, entity, pos);
    }

    @Override
    public Portal.Transition getLocalTransition() {
        return Portal.Transition.CONFUSION;
    }

    // ------------------------------------------------------------------ presentation

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        double side = random.nextBoolean() ? 0.62 : 0.38;
        double x = pos.getX() + (alongX ? random.nextDouble() : side);
        double y = pos.getY() + random.nextDouble();
        double z = pos.getZ() + (alongX ? side : random.nextDouble());
        double drift = (random.nextDouble() - 0.5) * 0.05;
        level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z,
                alongX ? drift : (side - 0.5) * 0.04, 0.01, alongX ? (side - 0.5) * 0.04 : drift);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}
