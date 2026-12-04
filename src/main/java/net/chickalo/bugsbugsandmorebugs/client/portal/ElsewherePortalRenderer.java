package net.chickalo.bugsbugsandmorebugs.client.portal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.chickalo.bugsbugsandmorebugs.block.entity.ElsewherePortalBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the Elsewhere rift over a portal block: two quads just outside the existing 4 px portal
 * model, using {@link RiftPipelines#RIFT}.
 *
 * <p>Continuity: every quad carries its <em>portal-local</em> coordinates (block offsets inside
 * the opening) rather than per-block UVs, and the shader samples all layers in that space, so a
 * 3x3, 5x5 or 21x21 opening reads as one surface with no seams. Only interior blocks have quads,
 * so the effect is clipped to the opening by construction, and only the two broad faces are drawn
 * (no faces between neighbouring portal blocks).
 *
 * <p>Fallback: the portal's normal animated model is always rendered underneath. When custom
 * rendering is disabled, or the pipeline is unavailable, nothing is submitted here and the model
 * shows. The quads sit 1/32 block outside the model's faces so they always win the depth test
 * without z-fighting.
 */
@Environment(EnvType.CLIENT)
public class ElsewherePortalRenderer implements BlockEntityRenderer<ElsewherePortalBlockEntity, ElsewherePortalRenderState> {
    /** Model faces are at 6/16 and 10/16; the rift sits half a pixel outside them. */
    private static final float NEAR = 5.5F / 16.0F;
    private static final float FAR = 10.5F / 16.0F;

    public ElsewherePortalRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public ElsewherePortalRenderState createRenderState() {
        return new ElsewherePortalRenderState();
    }

    @Override
    public void extractRenderState(ElsewherePortalBlockEntity blockEntity, ElsewherePortalRenderState state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.draw = false;
        Level level = blockEntity.getLevel();
        if (level == null) return;

        // Always index the portal, even with custom rendering off: proximity effects use it.
        ClientPortalIndex.PortalView view = ClientPortalIndex.lookup(level, blockEntity.getBlockPos(), blockEntity.getBlockState());
        ClientPortalIndex.markSeen(view);

        if (!RiftVisualConfig.customRendering || !RiftPipelines.riftAvailable()) return;
        state.draw = true;
        state.alongX = view.axis() == Direction.Axis.X;
        state.localAlong = view.localAlong(blockEntity.getBlockPos());
        state.localUp = view.localUp(blockEntity.getBlockPos());
        state.packed = pack(state.alongX, RiftVisualConfig.reducedMotion, view.seed(), view.size(), RiftEffects.energyFor(view));
    }

    /**
     * Per-portal parameters squeezed into the vertex colour (8 bits each), decoded in
     * elsewhere_rift.fsh: R = axis (bit 7) and reduced motion (bit 6); G = seed; B = size * 8
     * (opening edge up to 31 blocks); A = energy (entry transition / proximity prominence).
     */
    static int pack(boolean alongX, boolean reducedMotion, float seed, int size, float energy) {
        int r = (alongX ? 0 : 128) | (reducedMotion ? 64 : 0);
        int g = Math.min(255, Math.max(0, (int) (seed * 256.0F)));
        int b = Math.min(255, Math.max(0, size * 8));
        int a = Math.min(255, Math.max(0, Math.round(energy * 255.0F)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public void submit(ElsewherePortalRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.draw) return;
        final float u0 = state.localAlong, v0 = state.localUp;
        final int colour = state.packed;
        final boolean alongX = state.alongX;
        collector.submitCustomGeometry(poseStack, RiftPipelines.RIFT_TYPE, (pose, buffer) -> {
            for (float depth : new float[]{NEAR, FAR}) {
                if (alongX) {
                    quad(buffer, pose, 0, 0, depth, 1, 0, depth, 1, 1, depth, 0, 1, depth, u0, v0, colour);
                } else {
                    quad(buffer, pose, depth, 0, 0, depth, 0, 1, depth, 1, 1, depth, 1, 0, u0, v0, colour);
                }
            }
        });
    }

    /** Corners in order: (along 0, up 0), (1, 0), (1, 1), (0, 1). */
    private static void quad(VertexConsumer buffer, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, int colour) {
        buffer.addVertex(pose, x0, y0, z0).setUv(u0, v0).setColor(colour);
        buffer.addVertex(pose, x1, y1, z1).setUv(u0 + 1.0F, v0).setColor(colour);
        buffer.addVertex(pose, x2, y2, z2).setUv(u0 + 1.0F, v0 + 1.0F).setColor(colour);
        buffer.addVertex(pose, x3, y3, z3).setUv(u0, v0 + 1.0F).setColor(colour);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
