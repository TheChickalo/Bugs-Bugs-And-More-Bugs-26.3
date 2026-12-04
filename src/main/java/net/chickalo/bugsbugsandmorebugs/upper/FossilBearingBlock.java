package net.chickalo.bugsbugsandmorebugs.upper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Uses vanilla excavation and decay while remaining part of the cave wall or floor. */
final class FossilBearingBlock extends BrushableBlock {
    FossilBearingBlock(Block host, Properties properties) {
        super(host, SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED, properties);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity fossil) {
            fossil.checkReset(level);
        }
    }
}
