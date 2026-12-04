package net.chickalo.bugsbugsandmorebugs.entity.cavesnail.client;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.cavesnail.CaveSnailEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class CaveSnailRenderer extends MobRenderer<CaveSnailEntity, CaveSnailRenderState, CaveSnailModel> {
    private static final Identifier[] TEXTURES = { Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_snail/cave_snail_limestone.png"), Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_snail/cave_snail_rooted.png"), Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_snail/cave_snail_drowned.png"), Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_snail/cave_snail_stillwater.png") };
    public CaveSnailRenderer(EntityRendererProvider.Context context) {
        super(context, new CaveSnailModel(context.bakeLayer(CaveSnailClient.LAYER)), 0.45F);
    }
    @Override public Identifier getTextureLocation(CaveSnailRenderState state) { return TEXTURES[Math.clamp(state.caveVariant, 0, TEXTURES.length - 1)]; }
    @Override public CaveSnailRenderState createRenderState() { return new CaveSnailRenderState(); }
    @Override public void extractRenderState(CaveSnailEntity entity, CaveSnailRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.babySnail = entity.isBaby(); state.pose = entity.snailPose(); state.climbing = entity.climbing();
        state.caveVariant = entity.caveVariant();
        state.animation.copyFrom(entity.visualAnimation);
        state.hurtState.copyFrom(entity.hurtState);
    }
}
