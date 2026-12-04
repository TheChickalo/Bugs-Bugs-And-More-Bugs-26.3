package net.chickalo.bugsbugsandmorebugs.entity.springtail.client;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.springtail.GiantSpringtailEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class GiantSpringtailRenderer extends MobRenderer<GiantSpringtailEntity, GiantSpringtailRenderState, GiantSpringtailModel> {
    private static final Identifier[] TEXTURES = { Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/giant_springtail/giant_springtail.png") };
    public GiantSpringtailRenderer(EntityRendererProvider.Context context) {
        super(context, new GiantSpringtailModel(context.bakeLayer(GiantSpringtailClient.LAYER)), 0.3F);
    }
    @Override public Identifier getTextureLocation(GiantSpringtailRenderState state) { return TEXTURES[0]; }
    @Override public GiantSpringtailRenderState createRenderState() { return new GiantSpringtailRenderState(); }
    @Override public void extractRenderState(GiantSpringtailEntity entity, GiantSpringtailRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.pose = entity.animPose();
        state.animation.copyFrom(entity.poseAnimation);
        state.hurtState.copyFrom(entity.hurtAnimation);
    }
}
