package net.chickalo.bugsbugsandmorebugs.entity.predator.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.chickalo.bugsbugsandmorebugs.entity.predator.GiantWhipScorpionEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorAnimated;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * One renderer for all predators. Besides copying synchronized state it orients wall/ceiling-attached
 * whip scorpions (and climbing arthropods) onto the surface they cling to.
 */
public class PredatorRenderer<E extends Mob & PredatorAnimated> extends MobRenderer<E, PredatorRenderState, PredatorModel> {
    private final Identifier[] textures;

    public PredatorRenderer(EntityRendererProvider.Context context, PredatorModel model, float shadow, Identifier... textures) {
        super(context, model, shadow);
        this.textures = textures;
    }

    @Override public PredatorRenderState createRenderState() { return new PredatorRenderState(); }

    @Override
    public Identifier getTextureLocation(PredatorRenderState state) {
        return textures[Mth.clamp(state.variant, 0, textures.length - 1)];
    }

    @Override
    public void extractRenderState(E entity, PredatorRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.pose = entity.predatorPose();
        state.gait = entity.gait();
        state.variant = entity.variant();
        for (int i = 0; i < state.poseStates.length; i++) state.poseStates[i].copyFrom(entity.poseStates()[i]);
        state.turnRate = Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO);
        state.hurtTicks = entity.hurtTime > 0 ? entity.hurtTime - partialTicks : 0.0F;
        if (entity instanceof GiantWhipScorpionEntity whip) {
            state.attach = whip.attachment();
            state.attachFace = whip.attachFace();
        } else {
            state.attach = GiantWhipScorpionEntity.FLOOR;
        }
    }

    @Override
    protected void setupRotations(PredatorRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        float h = state.boundingBoxHeight / entityScale;
        if (state.attach == GiantWhipScorpionEntity.WALL && state.deathTime <= 0.0F) {
            Direction n = state.attachFace;
            float off = (state.boundingBoxWidth - state.boundingBoxHeight) * 0.5F / entityScale;
            poseStack.translate(-n.getStepX() * off, 0.0F, -n.getStepZ() * off);
            super.setupRotations(state, poseStack, n.getOpposite().toYRot(), entityScale);
            poseStack.translate(0.0F, h * 0.5F, 0.0F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);   // head up the wall, belly against it
            poseStack.translate(0.0F, -h * 0.5F, 0.0F);
            return;
        }
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        if (state.deathTime > 0.0F) return;
        if (state.attach == GiantWhipScorpionEntity.CEILING) {
            poseStack.translate(0.0F, h * 0.5F, 0.0F);
            poseStack.rotateDegrees(Axis.ZP, 180.0F);  // upside down, feet on the ceiling
            poseStack.translate(0.0F, -h * 0.5F, 0.0F);
        } else if (state.gait == PredatorGait.CLIMB && state.attach == GiantWhipScorpionEntity.FLOOR) {
            poseStack.translate(0.0F, h * 0.5F, 0.0F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);   // climbing: body follows the wall it is facing
            poseStack.translate(0.0F, -h * 0.5F, 0.0F);
        }
    }
}
