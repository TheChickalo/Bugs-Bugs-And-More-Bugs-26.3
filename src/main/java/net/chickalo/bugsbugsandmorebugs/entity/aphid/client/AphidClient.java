package net.chickalo.bugsbugsandmorebugs.entity.aphid.client;
import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
public final class AphidClient {
    private AphidClient() {}
    public static void register() {
        ModelLayerRegistry.registerModelLayer(AphidModel.LAYER, AphidModel::createBodyLayer);
        EntityRenderers.register(AphidContent.APHID, AphidRenderer::new);
    }
}
