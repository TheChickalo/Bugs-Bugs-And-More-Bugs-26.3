package net.chickalo.bugsbugsandmorebugs.entity.caveisopod.client;

import net.chickalo.bugsbugsandmorebugs.entity.caveisopod.CaveIsopodContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Call CaveIsopodClient.register() from BugsBugsandMoreBugsClient, next to CaveBeetleClient.register(). */
public final class CaveIsopodClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CaveIsopodContent.id("cave_isopod"), "main");
    private CaveIsopodClient() {}
    public static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, CaveIsopodModel::createBodyLayer);
        EntityRenderers.register(CaveIsopodContent.ENTITY, CaveIsopodRenderer::new);
    }
}
