package net.chickalo.bugsbugsandmorebugs.entity.glowworm.client;

import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Call GlowwormClient.register() from BugsBugsandMoreBugsClient, next to CaveBeetleClient.register(). */
public final class GlowwormClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(GlowwormContent.id("glowworm"), "main");
    private GlowwormClient() {}
    public static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, GlowwormModel::createBodyLayer);
        EntityRenderers.register(GlowwormContent.ENTITY, GlowwormRenderer::new);
    }
}
