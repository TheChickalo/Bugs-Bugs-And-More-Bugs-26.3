package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Call from MyrmidClientRegistration.register() (before the worker renderer is created). */
public final class MyrmidBroodClient {
    private MyrmidBroodClient() {}

    public static void register() {
        ModelLayerRegistry.registerModelLayer(MyrmidBroodModel.LAYER, MyrmidBroodModel::createBodyLayer);
    }
}
