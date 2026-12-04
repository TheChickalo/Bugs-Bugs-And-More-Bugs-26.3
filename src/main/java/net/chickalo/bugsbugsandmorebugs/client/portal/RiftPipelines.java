package net.chickalo.bugsbugsandmorebugs.client.portal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/**
 * Render pipelines for the Elsewhere portal.
 *
 * <p>Both are registered as <em>optional</em>: if a shader fails to compile on some backend or
 * driver, vanilla logs a warning instead of aborting the resource reload, and
 * {@link #riftAvailable()} / {@link #screenAvailable()} report false so callers fall back
 * (the plain animated portal texture; no screen effect). Shaders use the same dialect as
 * vanilla's (explicit locations, std140 blocks, {@code GL_ARB_separate_shader_objects}) so the
 * backend can translate them like any vanilla shader; no raw GL calls are made anywhere.
 */
@Environment(EnvType.CLIENT)
public final class RiftPipelines {
    /**
     * Portal surface: same bind groups as vanilla's end portal minus its samplers (everything is
     * procedural). Opaque, depth-tested and written, no culling so one pass serves both sides.
     * Vertex data: Position (camera-relative), UV0 = portal-local block coordinates, Color = packed
     * per-portal parameters (see ElsewherePortalRenderer).
     */
    public static final RenderPipeline RIFT = RenderPipelines.registerOptional(
            RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withLocation(id("pipeline/elsewhere_rift"))
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .withVertexShader(id("core/elsewhere_rift"))
                    .withFragmentShader(id("core/elsewhere_rift"))
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withColorTargetState(ColorTargetState.DEFAULT)
                    .withDepthStencilState(DepthStencilState.DEFAULT)
                    .withCull(false)
                    .build());

    public static final RenderType RIFT_TYPE = RenderType.create(
            BugsBugsAndMoreBugs.MOD_ID + "_elsewhere_rift", RenderSetup.builder(RIFT).createRenderSetup());

    /**
     * Full-screen pass, built exactly like a vanilla post pass (screenquad vertex shader, no
     * vertex buffer, one triangle) with its own per-frame uniform block.
     */
    public static final RenderPipeline SCREEN = RenderPipelines.registerOptional(
            RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(id("pipeline/elsewhere_screen"))
                    .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
                    .withFragmentShader(id("post/elsewhere_screen"))
                    .withBindGroupLayout(BindGroupLayout.builder()
                            .withUniform("InSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                            .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                            .withUniform("RiftScreen", UniformType.UNIFORM_BUFFER)
                            .build())
                    .withColorTargetState(ColorTargetState.DEFAULT)
                    .build());

    private RiftPipelines() {}

    /** Forces class initialisation (pipeline registration) before the first resource load. */
    public static void init() {}

    // Availability is resolved once per resource reload. Vanilla does not cache a failed compile, so
    // asking RenderSystem every frame for a broken pipeline would recompile it every frame.
    private static Boolean riftOk;
    private static Boolean screenOk;

    public static boolean riftAvailable() {
        if (riftOk == null) riftOk = check(RIFT);
        return riftOk;
    }

    public static boolean screenAvailable() {
        if (screenOk == null) screenOk = check(SCREEN);
        return screenOk;
    }

    /** Called after every shader reload (see ElsewhereRiftClient). */
    public static void invalidate() {
        riftOk = null;
        screenOk = null;
    }

    private static boolean check(RenderPipeline pipeline) {
        try {
            boolean ok = RenderSystem.getCompiledPipelineNullable(pipeline) != null;
            if (!ok) {
                BugsBugsAndMoreBugs.LOGGER.warn("Elsewhere portal pipeline {} is unavailable; using the fallback look", pipeline.getLocation());
            }
            return ok;
        } catch (RuntimeException e) {
            BugsBugsAndMoreBugs.LOGGER.warn("Elsewhere portal pipeline {} failed; using the fallback look", pipeline.getLocation(), e);
            return false;
        }
    }

    /** Disables a pipeline after a runtime failure until the next resource reload. */
    public static void markRiftBroken() {
        riftOk = false;
    }

    public static void markScreenBroken() {
        screenOk = false;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path);
    }
}
