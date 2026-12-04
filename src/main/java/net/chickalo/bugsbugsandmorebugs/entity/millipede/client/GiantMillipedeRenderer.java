package net.chickalo.bugsbugsandmorebugs.entity.millipede.client;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.millipede.GiantMillipedeEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class GiantMillipedeRenderer extends MobRenderer<GiantMillipedeEntity, GiantMillipedeRenderState, GiantMillipedeModel> {
    private static final Identifier[] TEXTURES = { Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/giant_millipede/giant_millipede.png") };
    public GiantMillipedeRenderer(EntityRendererProvider.Context context) {
        super(context, new GiantMillipedeModel(context.bakeLayer(GiantMillipedeClient.LAYER)), 0.6F);
    }
    @Override protected float getFlipDegrees() { return 0.0F; } // death is fully animated; skip vanilla tip-over

    @Override public Identifier getTextureLocation(GiantMillipedeRenderState state) { return TEXTURES[0]; }
    @Override public GiantMillipedeRenderState createRenderState() { return new GiantMillipedeRenderState(); }
    @Override public void extractRenderState(GiantMillipedeEntity entity, GiantMillipedeRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.pose = entity.animPose();
        state.animation.copyFrom(entity.poseAnimation);
        state.hurtState.copyFrom(entity.hurtAnimation);
    }
}
