package net.chickalo.bugsbugsandmorebugs.entity.springtail.client;

import net.chickalo.bugsbugsandmorebugs.entity.springtail.GiantSpringtailContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Call GiantSpringtailClient.register() from BugsBugsandMoreBugsClient, next to CaveBeetleClient.register(). */
public final class GiantSpringtailClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(GiantSpringtailContent.id("giant_springtail"), "main");
    private GiantSpringtailClient() {}
    public static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, GiantSpringtailModel::createBodyLayer);
        EntityRenderers.register(GiantSpringtailContent.ENTITY, GiantSpringtailRenderer::new);
    }
}
