package net.chickalo.bugsbugsandmorebugs.client.portal;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * The portal's full-screen pass. Called from {@code ElsewhereRiftScreenMixin} at the end of
 * {@code GameRenderer.applyPostEffects}: after the world and any vanilla post effect, before the
 * HUD, so menus, chat and inventory are never touched.
 *
 * <p>Built like vanilla's {@code PostPass}: copy the main colour target to a private texture, then
 * draw one full-screen triangle into the main target that samples the copy. Unlike a data-driven
 * post chain, the uniform block is rewritten every frame, so strength follows the player smoothly.
 * The pass is skipped entirely on frames where nothing would be drawn, so there is no cost away
 * from portals and no lingering state after leaving, teleporting or disconnecting.
 *
 * <p>GPU resources: one copy target (recreated on resize) and one small ring buffer, created
 * lazily and released by {@link #close()} on client shutdown. Any runtime failure disables the
 * effect until the next resource reload instead of crashing the frame.
 */
@Environment(EnvType.CLIENT)
public final class RiftScreenEffect {
    /** std140: four vec4 + mat4. */
    private static final int UBO_SIZE = 4 * 16 + 64;

    private static @Nullable TextureTarget copy;
    private static @Nullable MappableRingBuffer ubo;

    private RiftScreenEffect() {}

    public static void apply(RenderTarget main) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (!RiftEffects.screenActive(pt) || !RiftPipelines.screenAvailable()) return;
        GpuTexture source = main.getColorTexture();
        if (source == null || main.getColorTextureView() == null) return;

        try {
            ensureResources(main, source);
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.copyTextureToTexture(source, copy.getColorTexture(), 0, 0, 0, 0, 0, main.width, main.height);

            float[] focus = RiftEffects.focus(mc);
            // Impact pulse: needs depth to place the wavefront on the landscape.
            GpuTextureView depth = main.getDepthTextureView();
            float pulseAge = depth == null ? -1.0F : RiftEffects.pulseAge(pt);
            Matrix4f inverseViewProj = mc.gameRenderer.mainCamera().getViewRotationProjectionMatrix(new Matrix4f()).invert();
            float seconds = (mc.level.getGameTime() % 24000L + pt) / 20.0F;
            try (GpuBufferSlice.MappedView view = ubo.currentBuffer().map(false, true)) {
                Std140Builder.intoBuffer(view.data())
                        .putVec4(RiftEffects.chroma(pt), RiftEffects.glitch(), RiftEffects.edge(pt), RiftEffects.transition(pt))
                        .putVec4(seconds, RiftEffects.glitchSeed(), RiftVisualConfig.reducedMotion ? 1.0F : 0.0F, RiftEffects.glitchZone(pt))
                        .putVec4(focus[0], focus[1], focus[2], focus[3])
                        .putVec4(pulseAge, RiftVisualConfig.impactFrames ? 1.0F : 0.0F, Math.min(1.0F, RiftVisualConfig.intensity), 0.0F)
                        .putMat4f(inverseViewProj);
            }

            try (RenderPass pass = encoder.createRenderPass(() -> "Elsewhere rift screen", main.getColorTextureView(), Optional.empty())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(RiftPipelines.SCREEN));
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("RiftScreen", ubo.currentBuffer());
                pass.setUniform("InSampler", copy.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                // Depth is only read when a pulse runs; otherwise any valid view satisfies the layout.
                pass.setUniform("DepthSampler", depth != null ? depth : copy.getColorTextureView(),
                        RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.draw(3, 1, 0, 0);
            }
            ubo.rotate();
        } catch (RuntimeException e) {
            BugsBugsAndMoreBugs.LOGGER.warn("Elsewhere portal screen effect disabled until the next resource reload", e);
            RiftPipelines.markScreenBroken();
            close();
        }
    }

    private static void ensureResources(RenderTarget main, GpuTexture source) {
        if (copy == null || copy.width != main.width || copy.height != main.height) {
            if (copy != null) copy.destroyBuffers();
            copy = new TextureTarget(BugsBugsAndMoreBugs.MOD_ID + " rift screen copy", main.width, main.height, source.getFormat(), null);
        }
        if (ubo == null) {
            ubo = new MappableRingBuffer(() -> BugsBugsAndMoreBugs.MOD_ID + " rift screen", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, UBO_SIZE);
        }
    }

    /** Releases GPU resources. Safe to call repeatedly; they are recreated on demand. */
    public static void close() {
        if (copy != null) {
            copy.destroyBuffers();
            copy = null;
        }
        if (ubo != null) {
            ubo.close();
            ubo = null;
        }
    }
}
