package net.chickalo.bugsbugsandmorebugs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.generator.ConstantFunction;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.MaterialRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;

@Mixin(MaterialRuleContext.class)
abstract class ElsewhereOreDensityMixin {
    // Material rules compile independently, even when they ask for the same volume.
    // Scope this cache to one chunk's material context and the mod's shared vein functions.
    @Unique
    private final Map<ResourceKey<DensityFunction>, MaterialRules.DensityGetter> bugs$oreDensities = new HashMap<>();

    @WrapMethod(method = "getDensitiesInChunk")
    private MaterialRules.DensityGetter bugs$reuseOreDensity(DensityFunction function, boolean precompute,
                                                              Operation<MaterialRules.DensityGetter> original) {
        if (precompute && function instanceof ConstantFunction constant) return constant::value;
        if (precompute && function instanceof DensityFunctions.HolderHolder reference) {
            ResourceKey<DensityFunction> key = reference.function().unwrapKey().orElse(null);
            if (key != null && key.identifier().getNamespace().equals(BugsBugsAndMoreBugs.MOD_ID)
                    && key.identifier().getPath().startsWith("ore_vein/")) {
                return bugs$oreDensities.computeIfAbsent(key, ignored -> original.call(function, true));
            }
        }
        return original.call(function, precompute);
    }
}
