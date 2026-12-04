package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.chickalo.bugsbugsandmorebugs.entity.predator.BurrowSpiderEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Signal lines radiating from an occupied burrow (real trapdoor spiders do this). Purely a floor
 * decal with no collision - but stepping on one tells the owner exactly where you are.
 * The clearest environmental clue that a burrow is occupied. Shears collect it.
 */
public class SilkTriplineBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public SilkTriplineBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos neighbor, BlockState neighborState, RandomSource random) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof LivingEntity living) || entity instanceof BurrowSpiderEntity) return;
        if ((server.getGameTime() + pos.asLong()) % 5 != 0) return;
        for (BurrowSpiderEntity spider : server.getEntitiesOfClass(BurrowSpiderEntity.class, new AABB(pos).inflate(5))) {
            spider.onTripline(living, pos);
        }
    }

    /** Spider places up to two new lines 2-3 blocks from its burrow (max four around one burrow). */
    public static void spinAround(ServerLevel level, BlockPos burrow, RandomSource random) {
        int existing = 0;
        for (BlockPos p : BlockPos.betweenClosed(burrow.offset(-3, -1, -3), burrow.offset(3, 2, 3))) {
            if (level.getBlockState(p).is(PredatorBlocks.SILK_TRIPLINE)) existing++;
        }
        for (int i = 0, placed = 0; i < 8 && placed < 2 && existing + placed < 4; i++) {
            BlockPos p = burrow.offset(random.nextInt(7) - 3, 1, random.nextInt(7) - 3);
            if (p.distSqr(burrow.above()) < 4) continue;
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos q = p.above(dy);
                if (level.getBlockState(q).isAir() && PredatorBlocks.SILK_TRIPLINE.defaultBlockState().canSurvive(level, q)) {
                    level.setBlock(q, PredatorBlocks.SILK_TRIPLINE.defaultBlockState(), 3);
                    placed++;
                    break;
                }
            }
        }
    }
}
