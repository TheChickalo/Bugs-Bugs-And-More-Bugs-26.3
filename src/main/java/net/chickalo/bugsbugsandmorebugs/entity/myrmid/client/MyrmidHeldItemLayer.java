package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage;
import org.joml.Matrix4f;

/** Uses the animated manipulator socket, not the humanoid arm rig. */
public final class MyrmidHeldItemLayer extends RenderLayer<MyrmidRenderState, MyrmidWorkerModel> {
    public MyrmidHeldItemLayer(RenderLayerParent<MyrmidRenderState, MyrmidWorkerModel> parent) { super(parent); }
    @Override public void submit(PoseStack pose, SubmitNodeCollector collector, int light, MyrmidRenderState state, float yRot, float xRot) {
        if (state.heldItem.isEmpty() || state.carriedBrood != MyrmidBroodStage.NONE) return;
        pose.pushPose();
        getParentModel().translateToAttachment("right_hand_item", pose);
        pose.mulPose(new Matrix4f().rotationX((float)-Math.PI / 2));
        pose.scale(0.65F, 0.65F, 0.65F);
        state.heldItem.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
