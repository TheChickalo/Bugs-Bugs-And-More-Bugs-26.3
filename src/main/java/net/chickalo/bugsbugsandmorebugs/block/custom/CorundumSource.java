package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block that powers adjacent Corundum wire with a variable strength (0-15). Read only through
 * {@link CorundumWireBlock#getCorundumPower}; never through vanilla redstone signals, so the two
 * networks stay electrically isolated.
 */
public interface CorundumSource {
    int corundumPower(BlockState state, BlockGetter level, BlockPos pos);
}
