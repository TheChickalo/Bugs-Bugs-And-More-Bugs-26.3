package net.chickalo.bugsbugsandmorebugs.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Small, contained volcanic seeps and pools with a natural magma, basalt and red clay rim.
 * Every lava source has a solid floor and rock on every horizontal side before carving.
 */
public record VolcanicVentFeature(boolean foothills) implements Feature {
    public static final MapCodec<VolcanicVentFeature> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.BOOL.fieldOf("foothills").forGetter(VolcanicVentFeature::foothills)
            ).apply(instance, VolcanicVentFeature::new));

    @Override public MapCodec<VolcanicVentFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator,
                         RandomSource random, BlockPos origin) {
        int x=origin.getX(), z=origin.getZ();
        int y=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z)-1;
        if(y<65 || y>level.getMaxY()-4) return false;
        BlockPos center=new BlockPos(x,y,z);
        if (!belongs(level, center) || !bareRock(level, center)) return false;

        int radius=foothills ? 2 + random.nextInt(3) : 3 + random.nextInt(3);
        int changed=0;
        for (int dx=-radius; dx<=radius; dx++) {
            for (int dz=-radius; dz<=radius; dz++) {
                double q=(dx*dx+dz*dz)/(double)(radius*radius);
                if(q>1.1 || (q>0.65 && random.nextFloat()<0.26F))continue;
                int bx=x+dx,bz=z+dz;
                int by=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,bx,bz)-1;
                if(Math.abs(by-y)>2)continue;
                BlockPos at=new BlockPos(bx,by,bz);
                if(!belongs(level,at) || !bareRock(level,at))continue;
                float roll=random.nextFloat();
                BlockState next=roll<0.26F
                        ? Blocks.MAGMA_BLOCK.defaultBlockState()
                        : roll<0.50F ? ModBlocks.LAPILLI.defaultBlockState()
                        : roll<0.68F ? Blocks.BASALT.defaultBlockState()
                        : roll<0.84F ? ModBlocks.CLAY_LINING.defaultBlockState()
                        : ModBlocks.DACITE.defaultBlockState();
                if(!level.getBlockState(at).equals(next)
                        && level.setBlock(at,next,2))changed++;
            }
        }

        // Plan a compact connected basin before replacing any cells. Validate the entire
        // floor and rim first; steep or broken terrain gets a smaller pool or no lava.
        if (random.nextFloat() < (foothills ? 0.60F : 0.80F) && sealed(level, center)) {
            java.util.Set<BlockPos> pool = new java.util.LinkedHashSet<>();
            pool.add(center);
            int target = 1 + random.nextInt(foothills ? 3 : 5);
            java.util.List<BlockPos> frontier = new java.util.ArrayList<>();
            for (Direction dir : Direction.Plane.HORIZONTAL) frontier.add(center.relative(dir));
            while (pool.size() < target && !frontier.isEmpty()) {
                BlockPos candidate = frontier.remove(random.nextInt(frontier.size()));
                if (pool.contains(candidate) || candidate.distSqr(center) > 4 || !sealed(level, candidate)) continue;
                pool.add(candidate);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos next = candidate.relative(dir);
                    if (!pool.contains(next) && !frontier.contains(next)) frontier.add(next);
                }
            }
            for (BlockPos cell : pool) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos edge = cell.relative(dir);
                    if (!pool.contains(edge) && belongs(level, edge) && bareRock(level, edge)) {
                        level.setBlock(edge, random.nextBoolean() ? Blocks.MAGMA_BLOCK.defaultBlockState()
                                : Blocks.BASALT.defaultBlockState(), 2);
                    }
                }
            }
            for (BlockPos cell : pool) {
                if (level.setBlock(cell, Blocks.LAVA.defaultBlockState(), 2)) changed++;
            }
        }
        return changed>0;
    }

    private boolean belongs(WorldGenLevel level,BlockPos at) {
        return level.getBiome(at).is(foothills
                ? ModBiomes.ASHEN_FOOTHILLS:ModBiomes.VOLCANIC_PEAK);
    }

    private static boolean bareRock(WorldGenLevel level,BlockPos at) {
        if(!level.getFluidState(at).isEmpty()
                || !level.getFluidState(at.above()).isEmpty()
                || !level.getBlockState(at.above()).isAir())return false;
        return naturalRock(level.getBlockState(at));
    }

    private static boolean naturalRock(BlockState old) {
        return old.is(ModBlocks.RHYOLITE) || old.is(ModBlocks.DACITE)
                || old.is(ModBlocks.LAPILLI) || old.is(Blocks.BASALT)
                || old.is(Blocks.MAGMA_BLOCK) || old.is(ModBlocks.CLAY_LINING);
    }

    private boolean sealed(WorldGenLevel level, BlockPos at) {
        if (!belongs(level, at) || !bareRock(level, at)) return false;
        BlockPos floor = at.below();
        if (!naturalRock(level.getBlockState(floor)) || !level.getFluidState(floor).isEmpty()) return false;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = at.relative(dir);
            if (!belongs(level, neighbor) || !level.getFluidState(neighbor).isEmpty()
                    || !naturalRock(level.getBlockState(neighbor))) return false;
        }
        return true;
    }
}
