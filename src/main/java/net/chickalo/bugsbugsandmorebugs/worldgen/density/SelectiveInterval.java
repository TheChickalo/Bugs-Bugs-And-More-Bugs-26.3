package net.chickalo.bugsbugsandmorebugs.worldgen.density;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.op.IntervalSelectFunction;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Each selected cave profile is evaluated once per volume, regardless of how many intervals use it. */
record SelectiveInterval(IntervalSelectFunction choice) implements DensityFunction {
    static final MapCodec<SelectiveInterval> CODEC =
            IntervalSelectFunction.CODEC.xmap(SelectiveInterval::new, SelectiveInterval::choice);

    @Override
    public DensitySampler compileSampler(CompileContext context) {
        Map<DensityFunction, Integer> indices = new HashMap<>();
        List<DensitySampler> branches = new ArrayList<>();
        int[] intervals = new int[choice.functions().size()];
        for (int i = 0; i < intervals.length; i++) {
            intervals[i] = indices.computeIfAbsent(choice.functions().get(i), function -> {
                int index = branches.size();
                branches.add(function.compileSampler(context));
                return index;
            });
        }
        return new Sampler(choice.input().compileSampler(context), choice.thresholds().toFloatArray(),
                intervals, branches.toArray(DensitySampler[]::new));
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction rewritten = choice.rewriteChildren(rule);
        return rewritten == choice ? this : new SelectiveInterval((IntervalSelectFunction) rewritten);
    }

    @Override public Interval range() { return choice.range(); }
    @Override public int domainAxes() { return choice.domainAxes(); }
    @Override public MapCodec<SelectiveInterval> codec() { return CODEC; }

    private record Sampler(DensitySampler input, float[] thresholds, int[] intervals,
                           DensitySampler[] branches) implements DensitySampler {
        private int branchAt(float value) {
            int lo = 0;
            int hi = thresholds.length;
            while (lo < hi) {
                int middle = (lo + hi) >>> 1;
                if (value < thresholds[middle]) hi = middle;
                else lo = middle + 1;
            }
            return intervals[lo];
        }

        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            return branches[branchAt(input.sampleValue(context, x, y, z))].sampleValue(context, x, y, z);
        }

        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            try (var selection = context.acquireBuffer(volume)) {
                input.sampleVolume(context, selection, volume);
                BitSet used = new BitSet(branches.length);
                for (int i = 0; i < selection.size(); i++) {
                    int branch = branchAt(selection.get(i));
                    selection.set(i, branch);
                    used.set(branch);
                }
                if (used.cardinality() == 1) {
                    branches[used.nextSetBit(0)].sampleVolume(context, output, volume);
                    return;
                }
                try (var values = context.acquireBuffer(volume)) {
                    for (int branch = used.nextSetBit(0); branch >= 0; branch = used.nextSetBit(branch + 1)) {
                        branches[branch].sampleVolume(context, values, volume);
                        for (int i = 0; i < selection.size(); i++) {
                            if (selection.get(i) == branch) output.set(i, values.get(i));
                        }
                    }
                }
            }
        }
    }
}
