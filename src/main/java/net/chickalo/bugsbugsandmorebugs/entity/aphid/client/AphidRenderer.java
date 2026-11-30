package net.chickalo.bugsbugsandmorebugs.entity.aphid.client;

import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidAnimation;
import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidAnimated;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Works for any Mob implementing AphidAnimated (same pattern as MyrmidWorkerRenderer). Not registered. */
public class AphidRenderer<T extends Mob & AphidAnimated> extends MobRenderer<T, AphidRenderState, AphidModel> {
    public static final Identifier[] VARIANTS = {
            tex("aphid_green"), tex("aphid_golden"), tex("aphid_dark"),
            tex("aphid_rose"), tex("aphid_pale"), tex("aphid_woolly")
    };

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "textures/entity/aphid/" + name + ".png");
    }

    public AphidRenderer(EntityRendererProvider.Context context) {
        super(context, new AphidModel(context.bakeLayer(AphidModel.LAYER)), 0.25F);
    }

    @Override
    public AphidRenderState createRenderState() {
        return new AphidRenderState();
    }

    @Override
    public void extractRenderState(T entity, AphidRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        for (AphidAnimation a : AphidAnimation.VALUES) {
            state.state(a).copyFrom(entity.aphidAnimationState(a));
            state.setBlend(a, entity.aphidBlend(a, partialTick));
        }
        state.scurrying = entity.aphidScurrying();
        state.variant = Math.floorMod(entity.aphidVariant(), VARIANTS.length);
    }

    @Override
    public Identifier getTextureLocation(AphidRenderState state) {
        return VARIANTS[state.variant];
    }
}
