package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import net.minecraft.client.renderer.entity.EntityRenderers;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Call from your ClientModInitializer#onInitializeClient(). */
public final class MyrmidClientRegistration {
    private MyrmidClientRegistration() {}

    public static void register() {
        // Fabric API 26.1 renamed EntityModelLayerRegistry -> ModelLayerRegistry.
        ModelLayerRegistry.registerModelLayer(MyrmidWorkerModel.LAYER, MyrmidWorkerModel::createBodyLayer);
        net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client.MyrmidBroodClient.register();
        EntityRenderers.register(MyrmidContent.WORKER, MyrmidWorkerRenderer::new);
        EntityRenderers.register(MyrmidContent.BROOD, net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client.MyrmidBroodRenderer::new);
    }
}
