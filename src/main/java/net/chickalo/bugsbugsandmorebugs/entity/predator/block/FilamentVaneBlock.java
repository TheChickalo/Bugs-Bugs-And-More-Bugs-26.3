package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Filament Vane - DIRECTIONAL LONG-RANGE VIBRATION DETECTOR.
 * A pedipalp-fragment vane strung with filaments that only resonates with vibration arriving along its facing:
 * a 3x3 beam, 16 blocks deep, straight out from the face. Strength = 16 - distance along the beam (min 1) of the
 * nearest qualifying mover. With APPROACH_ONLY set (use with an empty hand to toggle) it ignores anything that is not
 * moving toward the vane, so it can tell "coming in" from "walking past/leaving" - e.g. a corridor alarm.
 */
public class FilamentVaneBlock extends AbstractFilamentDetectorBlock {
    public static final BooleanProperty APPROACH_ONLY = BooleanProperty.create("approach_only");
    public static final int LENGTH = 16;

    public FilamentVaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(APPROACH_ONLY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(APPROACH_ONLY);
    }

    @Override
    protected int sense(BlockState state, ServerLevel level, BlockPos pos) {
        Direction f = state.getValue(FACING);
        Direction side = f.getClockWise();
        AABB beam = AABB.encapsulatingFullBlocks(pos.relative(f).relative(side).below(), pos.relative(f, LENGTH).relative(side.getOpposite()).above());
        Vec3 origin = plate(state, pos);
        Vec3 axis = new Vec3(f.getStepX(), 0, f.getStepZ());
        boolean approachOnly = state.getValue(APPROACH_ONLY);
        int best = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, beam, AbstractFilamentDetectorBlock::moving)) {
            double along = e.position().subtract(origin).dot(axis);
            if (along <= 0) continue;
            if (approachOnly && e.getDeltaMovement().dot(axis) > -0.01) continue; // must be moving back toward the vane
            best = Math.max(best, Math.max(1, 16 - (int) Math.ceil(along)));
        }
        return best;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(APPROACH_ONLY), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.4F, state.getValue(APPROACH_ONLY) ? 0.7F : 1.1F);
        }
        return InteractionResult.SUCCESS;
    }
}
