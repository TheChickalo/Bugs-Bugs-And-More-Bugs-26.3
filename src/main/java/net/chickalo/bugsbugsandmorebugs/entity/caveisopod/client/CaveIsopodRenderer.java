package net.chickalo.bugsbugsandmorebugs.entity.caveisopod.client;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.caveisopod.CaveIsopodEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class CaveIsopodRenderer extends MobRenderer<CaveIsopodEntity, CaveIsopodRenderState, CaveIsopodModel> {
    private static final Identifier[] TEXTURES = { Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_isopod/cave_isopod.png"), Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_isopod/cave_isopod_ochre.png"), Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "textures/entity/cave_isopod/cave_isopod_verdigris.png") };
    public CaveIsopodRenderer(EntityRendererProvider.Context context) {
        super(context, new CaveIsopodModel(context.bakeLayer(CaveIsopodClient.LAYER)), 0.45F);
    }
    @Override protected float getFlipDegrees() { return 0.0F; } // death is fully animated; skip vanilla tip-over

    @Override public Identifier getTextureLocation(CaveIsopodRenderState state) { return TEXTURES[Math.clamp(state.variant, 0, TEXTURES.length - 1)]; }
    @Override public CaveIsopodRenderState createRenderState() { return new CaveIsopodRenderState(); }
    @Override public void extractRenderState(CaveIsopodEntity entity, CaveIsopodRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.pose = entity.animPose();
        state.animation.copyFrom(entity.poseAnimation);
        state.hurtState.copyFrom(entity.hurtAnimation);
        state.variant = entity.variant();
    }
}
