package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.item.ItemDisplayContext;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidWorkerEntity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimated;

/** Works for any Mob that implements MyrmidAnimated (your MyrmidEntity). */
public class MyrmidWorkerRenderer<T extends Mob & MyrmidAnimated>
        extends MobRenderer<T, MyrmidRenderState, MyrmidWorkerModel> {

    private final ItemModelResolver itemModels;
    public MyrmidWorkerRenderer(EntityRendererProvider.Context context) {
        super(context, new MyrmidWorkerModel(context.bakeLayer(MyrmidWorkerModel.LAYER)), 0.45F);
        this.itemModels = context.getItemModelResolver();
        this.addLayer(new MyrmidHeldItemLayer(this));
        this.addLayer(new net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client.MyrmidCarriedBroodLayer(this, context.getModelSet()));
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
        state.heldItem.clear();
        if (entity instanceof MyrmidWorkerEntity worker && !worker.displayedItem().isEmpty())
            itemModels.updateForLiving(state.heldItem, worker.displayedItem(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
        if (entity instanceof net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodCarrier carrier) {
            state.carriedBrood = carrier.carriedBrood();
            state.carriedBroodPigmented = carrier.carriedBroodPigmented();
        } else {
            state.carriedBrood = net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage.NONE;
            state.carriedBroodPigmented = false;
        }
    }

    @Override
    public Identifier getTextureLocation(MyrmidRenderState state) {
        return state.colony.texture;
    }
}
