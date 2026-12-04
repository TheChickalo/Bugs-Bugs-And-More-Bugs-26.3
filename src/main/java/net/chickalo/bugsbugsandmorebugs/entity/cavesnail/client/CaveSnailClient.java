package net.chickalo.bugsbugsandmorebugs.entity.cavesnail.client;

import net.chickalo.bugsbugsandmorebugs.entity.cavesnail.CaveSnailContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Call CaveSnailClient.register() from BugsBugsandMoreBugsClient, next to CaveBeetleClient.register(). */
public final class CaveSnailClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CaveSnailContent.id("cave_snail"), "main");
    private CaveSnailClient() {}
    public static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, CaveSnailModel::createBodyLayer);
        EntityRenderers.register(CaveSnailContent.ENTITY, CaveSnailRenderer::new);
    }
}
