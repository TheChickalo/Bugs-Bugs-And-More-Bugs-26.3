package net.chickalo.bugsbugsandmorebugs.entity.predator.client;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorBlocks;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorContent;
import net.chickalo.bugsbugsandmorebugs.entity.predator.client.model.*;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.Identifier;

/** Client registration. Call {@link #register()} from {@code BugsBugsandMoreBugsClient#onInitializeClient}. */
public final class PredatorClient {
    private PredatorClient() {}

    private static ModelLayerLocation layer(String name) { return new ModelLayerLocation(PredatorContent.id(name), "main"); }
    private static Identifier tex(String entity, String variant) {
        return PredatorContent.id("textures/entity/" + entity + "/" + entity + "_" + variant + ".png");
    }

    public static final ModelLayerLocation CAVE_CENTIPEDE = layer("cave_centipede");
    public static final ModelLayerLocation BURROW_SPIDER = layer("burrow_spider");
    public static final ModelLayerLocation GIANT_WHIP_SCORPION = layer("giant_whip_scorpion");
    public static final ModelLayerLocation GIANT_DIVING_BEETLE = layer("giant_diving_beetle");
    public static final ModelLayerLocation ANTLION_LARVA = layer("antlion_larva");
    public static final ModelLayerLocation ANTLION = layer("antlion");

    public static void register() {
        ModelLayerRegistry.registerModelLayer(CAVE_CENTIPEDE, CaveCentipedeModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(BURROW_SPIDER, BurrowSpiderModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(GIANT_WHIP_SCORPION, GiantWhipScorpionModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(GIANT_DIVING_BEETLE, GiantDivingBeetleModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ANTLION_LARVA, AntlionLarvaModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ANTLION, AntlionModel::createBodyLayer);

        EntityRenderers.register(PredatorContent.CAVE_CENTIPEDE, ctx -> new PredatorRenderer<>(ctx,
            new CaveCentipedeModel(ctx.bakeLayer(CAVE_CENTIPEDE)), 0.5F, tex("cave_centipede", "rhyolite"), tex("cave_centipede", "schist")));
        EntityRenderers.register(PredatorContent.BURROW_SPIDER, ctx -> new PredatorRenderer<>(ctx,
            new BurrowSpiderModel(ctx.bakeLayer(BURROW_SPIDER)), 0.5F, tex("burrow_spider", "rooted"), tex("burrow_spider", "drowned")));
        EntityRenderers.register(PredatorContent.GIANT_WHIP_SCORPION, ctx -> new PredatorRenderer<>(ctx,
            new GiantWhipScorpionModel(ctx.bakeLayer(GIANT_WHIP_SCORPION)), 0.6F, tex("giant_whip_scorpion", "schist"), tex("giant_whip_scorpion", "glowworm")));
        EntityRenderers.register(PredatorContent.GIANT_DIVING_BEETLE, ctx -> new PredatorRenderer<>(ctx,
            new GiantDivingBeetleModel(ctx.bakeLayer(GIANT_DIVING_BEETLE)), 0.45F, tex("giant_diving_beetle", "stillwater")));
        EntityRenderers.register(PredatorContent.ANTLION_LARVA, ctx -> new PredatorRenderer<>(ctx,
            new AntlionLarvaModel(ctx.bakeLayer(ANTLION_LARVA)), 0.3F, tex("antlion_larva", "ember")));
        EntityRenderers.register(PredatorContent.ANTLION, ctx -> new PredatorRenderer<>(ctx,
            new AntlionModel(ctx.bakeLayer(ANTLION)), 0.25F, tex("antlion", "ember")));
    }
}
