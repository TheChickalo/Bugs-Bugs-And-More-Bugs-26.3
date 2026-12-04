package net.chickalo.bugsbugsandmorebugs.underground.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.chickalo.bugsbugsandmorebugs.block.custom.TilledLoamBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Frass-enriched soil. On each of its own random ticks it gives the plant above it one extra random tick.
 * Used as a sub-soil, it also boosts the plant on farmland (or the project's tilled loam) placed on top of it.
 * The bonus is bounded by vanilla's random tick rate, so it roughly doubles growth rather than forcing it.
 * Mushrooms survive on it at any light because it is in {@code #minecraft:mushroom_grow_block}.
 */
public class EnrichedLoamBlock extends Block {
    public EnrichedLoamBlock(Properties properties) { super(properties); }

    @Override protected boolean isRandomlyTicking(BlockState state) { return true; }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos plantPos = pos.above();
        BlockState plant = level.getBlockState(plantPos);
        if (plant.getBlock() instanceof FarmlandBlock || plant.getBlock() instanceof TilledLoamBlock) {
            plantPos = plantPos.above();
            plant = level.getBlockState(plantPos);
        }
        if (!plant.isAir() && plant.isRandomlyTicking() && !(plant.getBlock() instanceof EnrichedLoamBlock)) {
            plant.randomTick(level, plantPos, random);
        }
    }
}
