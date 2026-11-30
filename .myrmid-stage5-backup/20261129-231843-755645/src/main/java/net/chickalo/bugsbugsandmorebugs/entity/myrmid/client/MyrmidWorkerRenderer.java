package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimated;

/** Works for any Mob that implements MyrmidAnimated (your MyrmidEntity). */
public class MyrmidWorkerRenderer<T extends Mob & MyrmidAnimated>
        extends MobRenderer<T, MyrmidRenderState, MyrmidWorkerModel> {

    public MyrmidWorkerRenderer(EntityRendererProvider.Context context) {
        super(context, new MyrmidWorkerModel(context.bakeLayer(MyrmidWorkerModel.LAYER)), 0.45F);
    }

    @Override
    public MyrmidRenderState createRenderState() {
        return new MyrmidRenderState();
    }

    @Override
    public void extractRenderState(T entity, MyrmidRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.colony = MyrmidColony.values()[Math.floorMod(entity.myrmidColony(), MyrmidColony.values().length)];
        entity.myrmidAnimator().extract(state.anim, partialTick);
    }

    @Override
    public Identifier getTextureLocation(MyrmidRenderState state) {
        return state.colony.texture;
    }
}
