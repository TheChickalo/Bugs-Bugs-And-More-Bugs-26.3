package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodAnimated;

/**
 * Renders brood lying on bedding for any Entity implementing MyrmidBroodAnimated. Not registered
 * (same convention as AphidRenderer); register it for your brood entity type when that exists.
 * Transforms mirror LivingEntityRenderer so the model sits on the entity's feet like every mob here.
 */
public class MyrmidBroodRenderer<T extends Entity & MyrmidBroodAnimated> extends EntityRenderer<T, MyrmidBroodRenderState> {
    public static final Identifier TEXTURE = tex("myrmid_brood");
    public static final Identifier TEXTURE_PIGMENTED = tex("myrmid_brood_pigmented");
    private final MyrmidBroodModel model;

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "textures/entity/myrmid/" + name + ".png");
    }

    public MyrmidBroodRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new MyrmidBroodModel(context.bakeLayer(MyrmidBroodModel.LAYER));
    }

    @Override
    public MyrmidBroodRenderState createRenderState() {
        return new MyrmidBroodRenderState();
    }

    @Override
    public void extractRenderState(T entity, MyrmidBroodRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.stage = entity.broodStage();
        state.pigmented = entity.broodPigmented();
        state.yRot = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        entity.broodAnimator().extract(state.anim, partialTick);
    }

    @Override
    public void submit(MyrmidBroodRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(new org.joml.Matrix4f().rotation(
                Axis.YP.rotationDegrees(180.0F - state.yRot)
        ));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        collector.submitModel(model, state, poseStack, state.pigmented ? TEXTURE_PIGMENTED : TEXTURE,
                state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
