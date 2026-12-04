package net.chickalo.bugsbugsandmorebugs.entity.millipede.client;

import net.chickalo.bugsbugsandmorebugs.entity.millipede.GiantMillipedeContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Call GiantMillipedeClient.register() from BugsBugsandMoreBugsClient, next to CaveBeetleClient.register(). */
public final class GiantMillipedeClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(GiantMillipedeContent.id("giant_millipede"), "main");
    private GiantMillipedeClient() {}
    public static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, GiantMillipedeModel::createBodyLayer);
        EntityRenderers.register(GiantMillipedeContent.ENTITY, GiantMillipedeRenderer::new);
    }
}
