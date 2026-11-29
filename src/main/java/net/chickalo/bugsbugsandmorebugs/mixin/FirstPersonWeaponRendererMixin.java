package net.chickalo.bugsbugsandmorebugs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.chickalo.bugsbugsandmorebugs.entity.client.BbmbFirstPersonAnimations;
import net.chickalo.bugsbugsandmorebugs.entity.client.WeaponGripAnimations;
import net.chickalo.bugsbugsandmorebugs.item.WeaponGrip;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item-only animation, after the camera transform but without vanilla swing
 * transforms stacked on the authored move. Offhand and vanilla items untouched.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonWeaponRendererMixin {
    @Unique private float bbmb$partialTicks;
    @Unique private record BbmbBasePose(Matrix4f pose, Matrix3f normal) {}

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), require = 0)
    private void bbmb$readPartial(float partialTicks, PoseStack stack, SubmitNodeCollector collector,
            PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        bbmb$partialTicks = partialTicks;
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
    private void bbmb$captureBase(CallbackInfo ci, @Local(argsOnly = true) PoseStack stack,
            @Share("bbmb_base") LocalRef<BbmbBasePose> base) {
        var pose = stack.last();
        base.set(new BbmbBasePose(new Matrix4f(pose.pose()), new Matrix3f(pose.normal())));
    }

    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"), require = 0)
    private void bbmb$submitWeapon(ItemStackRenderState item, PoseStack stack, SubmitNodeCollector collector,
            int light, int overlay, int seed, Operation<Void> original, @Local HumanoidArm arm,
            @Share("bbmb_base") LocalRef<BbmbBasePose> base) {
        var player = Minecraft.getInstance().player;
        if (player == null || arm != player.getMainArm() || base.get() == null
                || !FabricLoader.getInstance().isModLoaded("player_animation_library")) {
            original.call(item,stack,collector,light,overlay,seed);
            return;
        }
        var kind = WeaponGrip.kind(player.getMainHandItem());
        if (kind == WeaponGrip.Kind.NONE || player.isUsingItem()) {
            original.call(item,stack,collector,light,overlay,seed);
            return;
        }
        float[] pose = WeaponGripAnimations.firstPersonPose(player,bbmb$partialTicks);
        if (pose == null) {
            original.call(item,stack,collector,light,overlay,seed);
            return;
        }

        stack.pushPose();
        try {
            // Discard only the item-local whack/stab/equip transforms for this
            // draw. The original camera/view transform is restored intact.
            stack.last().pose().set(base.get().pose());
            stack.last().normal().set(base.get().normal());
            int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
            stack.translate(invert * .56f, -.52f, -.72f);
            var weapon = kind == WeaponGrip.Kind.GREATSWORD
                    ? BbmbFirstPersonAnimations.Weapon.GREATSWORD
                    : BbmbFirstPersonAnimations.Weapon.HALBERD;
            BbmbFirstPersonAnimations.apply(stack,weapon,pose,invert);
            original.call(item,stack,collector,light,overlay,seed);
        } finally {
            stack.popPose();
        }
    }
}
