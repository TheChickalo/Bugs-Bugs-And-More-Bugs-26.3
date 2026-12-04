package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.chickalo.bugsbugsandmorebugs.entity.predator.AntlionEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Sediment-crusted silk cocoon left by a pupating larva. Hatches one non-hostile adult antlion after
 * roughly half an hour of loaded time (1/24 per random tick at the default random tick speed).
 */
public class AntlionCocoonBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 7, 12);

    public AntlionCocoonBlock(Properties properties) { super(properties); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override protected boolean isRandomlyTicking(BlockState state) { return true; }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) != 0) return;
        AntlionEntity adult = PredatorContent.ANTLION.create(level, EntitySpawnReason.BREEDING);
        if (adult == null) return;
        adult.snapTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, random.nextFloat() * 360F, 0);
        level.removeBlock(pos, false);
        level.addFreshEntity(adult);
        level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.02);
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 0.6F, 1.6F);
    }
}
