package net.chickalo.bugsbugsandmorebugs.mixin;

import net.chickalo.bugsbugsandmorebugs.client.portal.RiftScreenEffect;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the Elsewhere portal screen pass right after vanilla's post effects: the frame holds the
 * finished world image but not yet the HUD, chat or any screen. Fabric API exposes no event at
 * this point in 26.3, so this is the narrowest hook available. The pass returns immediately when
 * no portal effect is active.
 */
@Mixin(GameRenderer.class)
public abstract class ElsewhereRiftScreenMixin {
    @Inject(method = "applyPostEffects", at = @At("TAIL"))
    private void bbb$elsewhereRiftScreen(CallbackInfo ci) {
        RiftScreenEffect.apply(((GameRenderer) (Object) this).mainRenderTarget());
    }
}
