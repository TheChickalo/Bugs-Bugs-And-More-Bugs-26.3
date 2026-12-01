package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ground-grown crystal cluster: unlike the other CaveClusterBlock plants, this one has a small physical
 * hitbox (matching vanilla amethyst cluster's up-facing shape) instead of being fully walk-through. */
public class CrystalClusterBlock extends CaveClusterBlock {
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 7.0, 12.0);
    public CrystalClusterBlock(Properties p) { super(p); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
