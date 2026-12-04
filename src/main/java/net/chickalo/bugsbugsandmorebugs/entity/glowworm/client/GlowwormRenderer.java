package net.chickalo.bugsbugsandmorebugs.entity.glowworm.client;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class GlowwormRenderer extends MobRenderer<GlowwormEntity, GlowwormRenderState, GlowwormModel> {
    private static final Identifier[] TEXTURES = { Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/glowworm/glowworm.png") };
    public GlowwormRenderer(EntityRendererProvider.Context context) {
        super(context, new GlowwormModel(context.bakeLayer(GlowwormClient.LAYER)), 0.0F);
    }
    // TODO(Java): emissive layer using textures/entity/glowworm/glowworm_glow.png (eyes-style, full bright), alpha scaled by state.glow.

    @Override protected float getFlipDegrees() { return 0.0F; } // death is fully animated; skip vanilla tip-over

    @Override public Identifier getTextureLocation(GlowwormRenderState state) { return TEXTURES[0]; }
    @Override public GlowwormRenderState createRenderState() { return new GlowwormRenderState(); }
    @Override public void extractRenderState(GlowwormEntity entity, GlowwormRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.pose = entity.animPose();
        state.animation.copyFrom(entity.poseAnimation);
        state.hurtState.copyFrom(entity.hurtAnimation);
        state.attached = entity.isAttached();
    }
}
