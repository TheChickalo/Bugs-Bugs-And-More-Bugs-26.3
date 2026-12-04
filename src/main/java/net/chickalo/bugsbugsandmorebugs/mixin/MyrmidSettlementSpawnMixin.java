package net.chickalo.bugsbugsandmorebugs.mixin;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorSpawnRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses NATURAL hostile ({@link Enemy}) spawning inside OCCUPIED Myrmid settlements in the Elsewhere only.
 * NaturalSpawner is only used for natural spawning, so spawners, trial spawners, structure-placed mobs, eggs, commands
 * and scripted encounters are unaffected. The check is an O(1) cell lookup in {@code MyrmidTerritoryIndex}, and the
 * Elsewhere/Enemy tests short-circuit everything else (no effect on Overworld spawning).
 */
@Mixin(NaturalSpawner.class)
public abstract class MyrmidSettlementSpawnMixin {
    @Inject(method = "isValidPositionForMob", at = @At("HEAD"), cancellable = true)
    private static void bbmb$noHostilesInSettlements(ServerLevel level, Mob mob, double nearestPlayerDistanceSqr,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (mob instanceof Enemy && PredatorSpawnRules.suppressHostileSpawn(level, mob.blockPosition(), mob)) cir.setReturnValue(false);
    }
}
