package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Filament Seismograph - OMNIDIRECTIONAL MOVEMENT GAUGE.
 * Feels moving, non-sneaking creatures in every direction within 8 blocks; strength = 15 - floor(1.5 x distance)
 * (min 1) of the nearest mover, decaying one level per poll. Reads like the whip scorpion's own sense.
 */
public class FilamentSeismographBlock extends AbstractFilamentDetectorBlock {
    public static final double RANGE = 8.0;

    public FilamentSeismographBlock(Properties properties) { super(properties); }

    @Override
    protected int sense(BlockState state, ServerLevel level, BlockPos pos) {
        Vec3 c = plate(state, pos);
        int best = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(RANGE), AbstractFilamentDetectorBlock::moving)) {
            double d = Math.sqrt(e.distanceToSqr(c));
            if (d <= RANGE) best = Math.max(best, Math.max(1, 15 - (int) Math.floor(d * 1.5)));
        }
        return best;
    }
}
