package net.chickalo.bugsbugsandmorebugs.client.portal;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.entity.ElsewherePortalBlockEntities;
import net.chickalo.bugsbugsandmorebugs.particle.ModParticles;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

import java.util.Map;

/**
 * Client wiring for the Elsewhere portal's visuals. Everything here is client-only and is reached
 * solely from the client entrypoint, so a dedicated server never loads it. Gameplay does not
 * depend on any of it: with every effect disabled (or every shader failing) the portal still
 * renders its plain animated texture and works exactly the same.
 */
@Environment(EnvType.CLIENT)
public final class ElsewhereRiftClient {
    private ElsewhereRiftClient() {}

    public static void init() {
        RiftVisualConfig.load();
        RiftPipelines.init();

        BlockEntityRenderers.register(ElsewherePortalBlockEntities.ELSEWHERE_PORTAL, ElsewherePortalRenderer::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.RIFT_STAR, RiftStarParticle.StarProvider::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.RIFT_SPARKLE, RiftStarParticle.SparkleProvider::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            RiftEffects.tick(client);
            RiftStarEmitter.tick(client);
        });
        // Leaving a world drops all effect state at once; dimension changes fade out on their own.
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> RiftEffects.reset());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> RiftScreenEffect.close());

        // Re-check pipeline availability after every shader reload (vanilla reloads them first).
        Identifier reloadId = Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "elsewhere_rift_pipelines");
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(reloadId, new SimpleReloadListener<Void>() {
            @Override
            protected Void prepare(SharedState state) {
                return null;
            }

            @Override
            protected void apply(Void prepared, SharedState state) {
                RiftPipelines.invalidate();
                RiftScreenEffect.close();
            }
        });
        ResourceLoader.get(PackType.CLIENT_RESOURCES).addListenerOrdering(ResourceReloaderKeys.Client.SHADERS, reloadId);

        registerCommand();
    }

    /**
     * {@code /elsewherefx} shows the settings; {@code /elsewherefx <option> <value>} changes and saves
     * one; {@code /elsewherefx reload} rereads the file.
     */
    private static void registerCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
                ClientCommands.literal("elsewherefx")
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(Component.literal("Elsewhere portal visuals:"));
                            for (Map.Entry<String, String> e : RiftVisualConfig.values().entrySet()) {
                                ctx.getSource().sendFeedback(Component.literal("  " + e.getKey() + " = " + e.getValue()));
                            }
                            return 1;
                        })
                        .then(ClientCommands.literal("reload").executes(ctx -> {
                            RiftVisualConfig.load();
                            ctx.getSource().sendFeedback(Component.literal("Reloaded " + RiftVisualConfig.path().getFileName()));
                            return 1;
                        }))
                        .then(ClientCommands.argument("option", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    RiftVisualConfig.values().keySet().forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .then(ClientCommands.argument("value", StringArgumentType.word()).executes(ctx -> {
                                    String option = StringArgumentType.getString(ctx, "option");
                                    String value = StringArgumentType.getString(ctx, "value");
                                    if (RiftVisualConfig.set(option, value)) {
                                        ctx.getSource().sendFeedback(Component.literal(option + " = " + RiftVisualConfig.values().get(option)));
                                        return 1;
                                    }
                                    ctx.getSource().sendError(Component.literal("Unknown option or value: " + option + " " + value));
                                    return 0;
                                })))));
    }
}
