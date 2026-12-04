package net.chickalo.bugsbugsandmorebugs.worldgen.density;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.op.RangeChoiceFunction;

/** Skips unused terrain branches and samples height gates over the relevant slices. */
record SelectiveRangeChoice(RangeChoiceFunction choice) implements DensityFunction {
    static final MapCodec<SelectiveRangeChoice> CODEC =
            RangeChoiceFunction.CODEC.xmap(SelectiveRangeChoice::new, SelectiveRangeChoice::choice);

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        return new Sampler(choice.input().compileSampler(context),
                choice.whenInRange().compileSampler(context), choice.whenOutOfRange().compileSampler(context),
                choice.minInclusive(), choice.maxExclusive(), (choice.input().domainAxes() & ~AXIS_Y) == 0);
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction rewritten = choice.rewriteChildren(rule);
        return rewritten == choice ? this : new SelectiveRangeChoice((RangeChoiceFunction) rewritten);
    }

    @Override public Interval range() { return choice.range(); }
    @Override public int domainAxes() { return choice.domainAxes(); }
    @Override public MapCodec<SelectiveRangeChoice> codec() { return CODEC; }

    private record Sampler(DensitySampler input, DensitySampler inside, DensitySampler outside,
                           float minInclusive, float maxExclusive, boolean vertical) implements DensitySampler {
        private boolean contains(float value) {
            return value >= minInclusive && value < maxExclusive;
        }

        private DensitySampler select(SamplerContext context, int x, int y, int z) {
            float value = input.sampleValue(context, x, y, z);
            return contains(value) ? inside : outside;
        }

        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            return select(context, x, y, z).sampleValue(context, x, y, z);
        }

        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            if (!vertical) {
                sampleMaskedVolume(context, output, volume);
                return;
            }
            int start = 0;
            while (start < volume.sizeY()) {
                DensitySampler branch = select(context, volume.minBlockX(), volume.blockY(start), volume.minBlockZ());
                int end = start + 1;
                while (end < volume.sizeY()
                        && select(context, volume.minBlockX(), volume.blockY(end), volume.minBlockZ()) == branch) {
                    end++;
                }
                if (start == 0 && end == volume.sizeY()) {
                    branch.sampleVolume(context, output, volume);
                    return;
                }

                DensityVolume slice = new DensityVolume(volume.sizeX(), end - start, volume.sizeZ(),
                        volume.minBlockX(), volume.blockY(start), volume.minBlockZ(),
                        volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ());
                try (var buffer = context.acquireBuffer(slice)) {
                    branch.sampleVolume(context, buffer, slice);
                    for (int x = 0; x < volume.sizeX(); x++) {
                        for (int z = 0; z < volume.sizeZ(); z++) {
                            for (int y = start; y < end; y++) {
                                output.set(volume.indexUnchecked(x, y, z),
                                        buffer.get(slice.indexUnchecked(x, y - start, z)));
                            }
                        }
                    }
                }
                start = end;
            }
        }

        private void sampleMaskedVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            try (var mask = context.acquireBuffer(volume)) {
                input.sampleVolume(context, mask, volume);
                boolean first = contains(mask.get(0));
                int i = 1;
                while (i < output.size() && contains(mask.get(i)) == first) i++;
                if (i == output.size()) {
                    (first ? inside : outside).sampleVolume(context, output, volume);
                    return;
                }

                inside.sampleVolume(context, output, volume);
                try (var other = context.acquireBuffer(volume)) {
                    outside.sampleVolume(context, other, volume);
                    for (int index = 0; index < output.size(); index++) {
                        if (!contains(mask.get(index))) output.set(index, other.get(index));
                    }
                }
            }
        }
    }
}
