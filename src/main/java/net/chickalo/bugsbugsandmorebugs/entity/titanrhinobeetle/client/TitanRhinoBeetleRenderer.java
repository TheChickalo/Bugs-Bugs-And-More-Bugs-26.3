package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client;
import net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
public final class TitanRhinoBeetleRenderer extends MobRenderer<TitanRhinoBeetleEntity, TitanRhinoBeetleRenderState, TitanRhinoBeetleModel> {
    public static final Identifier[] TEXTURES = { tex("titan_rhino_beetle"), tex("titan_rhino_beetle_chestnut"), tex("titan_rhino_beetle_dark_mahogany"), tex("titan_rhino_beetle_black_umber"), tex("titan_rhino_beetle_golden_brown") };
    private static Identifier tex(String name) { return TitanRhinoBeetleContent.id("textures/entity/titan_rhino_beetle/"+name+".png"); }
    public TitanRhinoBeetleRenderer(EntityRendererProvider.Context ctx) { super(ctx, new TitanRhinoBeetleModel(ctx.bakeLayer(TitanRhinoBeetleClient.LAYER)), 1.6F); }
    @Override public TitanRhinoBeetleRenderState createRenderState() { return new TitanRhinoBeetleRenderState(); }
    @Override public void extractRenderState(TitanRhinoBeetleEntity e, TitanRhinoBeetleRenderState state, float partial) {
        super.extractRenderState(e, state, partial); TitanRhinoBeetleClient.animator(e).extract(state, partial); state.variant = Math.floorMod(e.variant(), TEXTURES.length);
    }
    @Override public Identifier getTextureLocation(TitanRhinoBeetleRenderState state) { return TEXTURES[state.variant]; }
    @Override protected float getFlipDegrees() { return 0F; }
}
