package net.chickalo.bugsbugsandmorebugs.mixin.underground;

import net.chickalo.bugsbugsandmorebugs.entity.cavebeetle.CaveBeetleEntity;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundItems;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cave Beetle renewable Chitin (Revision 2 #6): every {@link UndergroundTuning#CAVE_BEETLE_DIGESTIONS_PER_MOLT}th
 * completed digestion, the beetle sheds a Chitin fragment alongside the Bone Meal it already produces -- a light
 * molt, not a new mechanic bolted on top of an unrelated one. This does NOT re-register CaveBeetleEntity and does
 * not touch its private fields; it only observes the existing digestion-completion point (immediately after the
 * vanilla Bone Meal spawnAtLocation call in {@code tick()}) and keeps its own counter.
 *
 * NOTE (status, not a claim of success): written to match this project's existing Mixin conventions
 * (see CropBlockMixin/BerryBushPathfindingMixin) and registered in bugsbugsandmorebugs.mixins.json,
 * but the INVOKE target string below has not been verified against a live Mixin transformer/obfuscation
 * mapping in this environment (no Minecraft runtime available here) -- only plain javac type-checking of
 * this file in isolation was possible. Verify with an actual `runClient`/`runServer` before release.
 */
@Mixin(CaveBeetleEntity.class)
public abstract class CaveBeetleMoltMixin {
    @Unique
    private int bugs$digestionsSinceMolt = 0;

    @Inject(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/chickalo/bugsbugsandmorebugs/entity/cavebeetle/CaveBeetleEntity;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;",
            shift = At.Shift.AFTER))
    private void bugs$moltOnDigest(CallbackInfo ci) {
        if (++bugs$digestionsSinceMolt < UndergroundTuning.CAVE_BEETLE_DIGESTIONS_PER_MOLT) return;
        bugs$digestionsSinceMolt = 0;
        Entity self = (Entity) (Object) this;
        if (!(self.level() instanceof ServerLevel server)) return;
        server.addFreshEntity(new ItemEntity(server, self.getX(), self.getY(), self.getZ(), new ItemStack(UndergroundItems.CHITIN)));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void bugs$saveMolt(ValueOutput out, CallbackInfo ci) {
        out.putInt("BugsDigestionsSinceMolt", bugs$digestionsSinceMolt);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void bugs$loadMolt(ValueInput in, CallbackInfo ci) {
        bugs$digestionsSinceMolt = Math.max(0, in.getIntOr("BugsDigestionsSinceMolt", 0));
    }
}
