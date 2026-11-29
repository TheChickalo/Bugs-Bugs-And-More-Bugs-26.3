package net.chickalo.bugsbugsandmorebugs.mixin;

import net.chickalo.bugsbugsandmorebugs.item.WeaponGrip;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerGripMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void bbmb$updateGrip(CallbackInfo ci) {
        WeaponGrip.update((Player)(Object)this);
    }

    // Refresh immediately before a normal attack as well, including rapid slot swaps.
    @Inject(method = "attack", at = @At("HEAD"))
    private void bbmb$refreshAttackGrip(CallbackInfo ci) {
        WeaponGrip.update((Player)(Object)this);
    }

    // Retain the sword item tag for compatibility, but keep the halberd single-target.
    @Inject(method = "isSweepAttack", at = @At("HEAD"), cancellable = true)
    private void bbmb$noHalberdSweep(boolean full, boolean critical, boolean knockback,
                                     CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player)(Object)this;
        if (WeaponGrip.kind(player.getMainHandItem()) == WeaponGrip.Kind.HALBERD)
            cir.setReturnValue(false);
    }
}
