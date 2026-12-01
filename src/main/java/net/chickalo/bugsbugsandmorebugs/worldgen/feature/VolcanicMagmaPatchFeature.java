package net.chickalo.bugsbugsandmorebugs.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomeFamilies;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Irregular magma exposures and oxidized red clay lenses in volcanic terrain.
 * Only natural exposed rock is replaced; clay follows the hillside and can
 * continue a short distance beneath it. No artificial masonry is generated.
 */
public record VolcanicMagmaPatchFeature() implements Feature {
    public static final MapCodec<VolcanicMagmaPatchFeature> CODEC =
            MapCodec.unit(new VolcanicMagmaPatchFeature());

    @Override
    public MapCodec<VolcanicMagmaPatchFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator,
                         RandomSource random, BlockPos origin) {
        int centerY = surfaceY(level, origin.getX(), origin.getZ());
        if (centerY <= 60 || centerY >= level.getMaxY() - 1) return false;

        BlockPos center = new BlockPos(origin.getX(), centerY, origin.getZ());
        if (!ModBiomeFamilies.volcanic(level.getBiome(center))
                || !isExposedVolcanicRock(level, center)) return false;

        boolean foothills = level.getBiome(center).is(ModBiomes.ASHEN_FOOTHILLS);
        boolean clay = random.nextFloat() < (foothills ? 0.65F : 0.40F);
        int radius = clay ? 3 + random.nextInt(4) : 1 + random.nextInt(4);
        int radiusZ = clay ? 2 + random.nextInt(4) : radius;
        BlockState replacement = clay ? ModBlocks.CLAY_LINING.defaultBlockState()
                : Blocks.MAGMA_BLOCK.defaultBlockState();
        int changed = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                double distance = Math.sqrt(dx * dx / (double)(radius * radius)
                        + dz * dz / (double)(radiusZ * radiusZ));
                if (distance > 1.0 + 0.16 * (random.nextDouble() - 0.5)) continue;
                if (random.nextFloat() > (distance < 0.65 ? 0.96F : 0.68F)) continue;

                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                int y = surfaceY(level, x, z);
                if (Math.abs(y - centerY) > (clay ? 5 : 2) || y <= 60
                        || y >= level.getMaxY() - 1) continue;

                BlockPos ground = new BlockPos(x, y, z);
                if (!ModBiomeFamilies.volcanic(level.getBiome(ground))
                        || !isExposedVolcanicRock(level, ground)) continue;
                if (level.setBlock(ground, replacement, 2)) changed++;
                if (clay) {
                    // Taper the deposit into the hillside, rather than painting a flat red carpet.
                    int depth = distance < 0.55 && random.nextFloat() < 0.65F ? 2 : 1;
                    for (int d = 1; d <= depth; d++) {
                        BlockPos below = ground.below(d);
                        if (!ModBiomeFamilies.volcanic(level.getBiome(below))
                                || !naturalRock(level.getBlockState(below))) break;
                        if (level.setBlock(below, replacement, 2)) changed++;
                    }
                }
            }
        }
        return changed > 0;
    }

    private static int surfaceY(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
    }

    private static boolean isExposedVolcanicRock(WorldGenLevel level, BlockPos ground) {
        if (!level.getFluidState(ground).isEmpty()
                || !level.getFluidState(ground.above()).isEmpty()
                || !level.getBlockState(ground.above()).isAir()) return false;

        return naturalRock(level.getBlockState(ground));
    }

    private static boolean naturalRock(BlockState state) {
        return state.is(ModBlocks.RHYOLITE) || state.is(ModBlocks.DACITE)
                || state.is(ModBlocks.LAPILLI) || state.is(Blocks.BASALT);
    }
}
