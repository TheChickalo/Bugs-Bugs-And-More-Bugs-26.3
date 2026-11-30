package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimator;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodCarry;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.client.MyrmidRenderState;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.client.MyrmidWorkerModel;

/**
 * Draws carried brood between a worker's claws.
 *
 * Contract (validated against every nursery clip frame): the brood's bounds-centre sits at the
 * midpoint of right_hand_item and left_hand_item, gripDy px below it, in the worker's ROOT frame
 * (level, facing forward) - so the brood follows the claws through pickup, carry and placement but
 * never tilts with the torso. A small measured correction is blended out over 0.2 s after
 * "brood/attach" and in over 0.2 s before "brood/release" so there is no pop on the bedding.
 */
public class MyrmidCarriedBroodLayer extends RenderLayer<MyrmidRenderState, MyrmidWorkerModel> {
    private final MyrmidBroodModel brood;

    public MyrmidCarriedBroodLayer(RenderLayerParent<MyrmidRenderState, MyrmidWorkerModel> parent, EntityModelSet models) {
        super(parent);
        this.brood = new MyrmidBroodModel(models.bakeLayer(MyrmidBroodModel.LAYER));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, MyrmidRenderState state, float yRot, float xRot) {
        MyrmidBroodStage stage = state.carriedBrood;
        if (stage == null || stage == MyrmidBroodStage.NONE || stage == MyrmidBroodStage.EGG_CLUSTER) return;
        MyrmidWorkerModel model = getParentModel();

        poseStack.pushPose();
        model.translateToAttachment("right_hand_item", poseStack);
        Vector3f right = poseStack.last().pose().getTranslation(new Vector3f());
        poseStack.popPose();
        poseStack.pushPose();
        model.translateToAttachment("left_hand_item", poseStack);
        Vector3f left = poseStack.last().pose().getTranslation(new Vector3f());
        poseStack.popPose();

        poseStack.pushPose();
        // root frame: model root + "root" bone only (no body/mesosoma lean) -> level brood
        model.root().translateAndRotate(poseStack);
        model.rootBone.translateAndRotate(poseStack);
        poseStack.last().pose().setTranslation(right.add(left).mul(0.5F));
        float[] c = MyrmidBroodCarry.correction(stage, state.anim.oneShotClip, state.anim.oneShotTime);
        poseStack.translate((c[0]) / 16.0F, (stage.gripDy + c[1]) / 16.0F, (c[2]) / 16.0F);
        poseStack.translate(-stage.centreX / 16.0F, -stage.centreY / 16.0F, -stage.centreZ / 16.0F);

        MyrmidBroodRenderState bs = new MyrmidBroodRenderState();
        bs.stage = stage;
        bs.pigmented = state.carriedBroodPigmented;
        bs.outlineColor = state.outlineColor;
        bs.anim.stateClip = stage.carryClip;
        bs.anim.stateTime = state.anim.animSeconds;
        bs.anim.stateWeight = 1.0F;
        if (stage == MyrmidBroodStage.LARVA && stage.pickupClip().equals(state.anim.oneShotClip)) {
            // reflexive curl right after the claws close; ends in the carried (curled) pose
            bs.anim.oneShotClip = "myrmid.larva.picked_up";
            bs.anim.oneShotTime = Math.max(0.0F, state.anim.oneShotTime - MyrmidBroodCarry.attachTime(stage));
            bs.anim.oneShotWeight = 1.0F - MyrmidAnimator.smoothstep(0.6F, 0.8F, bs.anim.oneShotTime);
        }
        collector.submitModel(brood, bs, poseStack,
                bs.pigmented ? MyrmidBroodRenderer.TEXTURE_PIGMENTED : MyrmidBroodRenderer.TEXTURE,
                light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
