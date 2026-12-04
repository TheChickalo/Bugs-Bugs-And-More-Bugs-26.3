package net.chickalo.bugsbugsandmorebugs.client.portal;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * Proximity, facing and entry-transition state for every client-side portal effect.
 *
 * <p>Targets are recomputed once per client tick (20 Hz) from the portals the renderer has drawn
 * recently ({@link ClientPortalIndex#recent()}); each value is eased toward its target and the
 * screen pass interpolates between the last two ticks with the frame's partial tick, so nothing
 * steps visibly and nothing is computed per frame beyond a lerp.
 *
 * <p>Distance is measured from the camera to the closest point of the nearest opening's surface,
 * so large portals behave correctly. The progression follows the design table: 12-8 blocks faint
 * shimmer and stars, 8-4 mild chromatic aberration, 4-2 restrained RGB separation, 2-0 strongest
 * distortion and localised glitches, inside the portal a short stronger transition. Screen
 * effects are scaled by how directly the camera faces the portal; particles are not.
 */
@Environment(EnvType.CLIENT)
public final class RiftEffects {
    /** Ticks to fully charge the entry transition; matches the survival portal delay. */
    private static final float TRANSITION_IN_TICKS = 80.0F;
    private static final float TRANSITION_OUT_PER_TICK = 1.0F / 25.0F;
    private static final float EASE = 0.18F;

    // Current and previous-tick values (for per-frame interpolation).
    private static float shimmer, shimmerO;
    private static float chroma, chromaO;
    private static float glitchZone, glitchZoneO;
    private static float edge, edgeO;
    private static float transition, transitionO;

    // Glitch bursts: short, irregular, never full-screen flashes.
    private static int glitchTicks;
    private static float glitchAmp;
    private static float glitchSeed;

    // Nearest portal, for localised effects and the renderer's energy boost.
    private static ClientPortalIndex.@Nullable PortalView nearest;
    private static double nearestDistance = Double.MAX_VALUE;

    // Impact pulses while touching the portal.
    private static final int PULSE_PERIOD_TICKS = 32;   // 1.6 s between pulses
    private static final float PULSE_SECONDS = 1.6F;    // each pulse sweeps and fades within this
    private static long pulseStart = Long.MIN_VALUE;
    private static long gameTime;

    private static @Nullable ClientLevel lastLevel;
    private static final RandomSource RANDOM = RandomSource.create();

    private RiftEffects() {}

    public static void tick(Minecraft mc) {
        shimmerO = shimmer;
        chromaO = chroma;
        glitchZoneO = glitchZone;
        edgeO = edge;
        transitionO = transition;

        ClientLevel level = mc.level;
        if (level != lastLevel) {
            // New dimension, reconnect or disconnect: drop cached portals; the transition fades out.
            ClientPortalIndex.clear();
            lastLevel = level;
            nearest = null;
            pulseStart = Long.MIN_VALUE;
        }
        if (level == null || mc.player == null) {
            ease(0, 0, 0, 0);
            transition = Math.max(0.0F, transition - TRANSITION_OUT_PER_TICK);
            glitchTicks = 0;
            return;
        }
        gameTime = level.getGameTime();
        ClientPortalIndex.tick(gameTime);
        if (mc.isPaused()) return;

        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 cam = camera.position();
        Vec3 look = Vec3.directionFromRotation(camera.xRot(), camera.yRot());

        // Nearest opening by true surface distance.
        nearest = null;
        nearestDistance = Double.MAX_VALUE;
        for (ClientPortalIndex.PortalView v : ClientPortalIndex.recent()) {
            double d = v.closestPoint(cam).distanceTo(cam);
            if (d < nearestDistance) {
                nearestDistance = d;
                nearest = v;
            }
        }

        float d = (float) nearestDistance;
        float facing = 0.0F;
        if (nearest != null) {
            Vec3 to = nearest.closestPoint(cam).subtract(cam);
            double len = to.length();
            float dot = len < 1.0E-4 ? 1.0F : (float) (to.scale(1.0 / len).dot(look));
            facing = smoothstep(0.15F, 0.85F, dot);
            facing = Math.max(facing, 1.0F - smoothstep(0.6F, 1.6F, d)); // standing in it: always "facing"
        }

        float k = RiftVisualConfig.intensity;
        float shimmerT = nearest == null ? 0.0F : 1.0F - smoothstep(8.0F, 12.0F, d);
        float chromaT = nearest == null ? 0.0F : (0.18F * (1.0F - smoothstep(4.0F, 8.0F, d))
                + 0.37F * (1.0F - smoothstep(2.0F, 4.0F, d))
                + 0.45F * (1.0F - smoothstep(0.0F, 2.0F, d))) * facing * k;
        float glitchT = nearest == null ? 0.0F : (1.0F - smoothstep(0.5F, 3.0F, d)) * facing * k;
        float edgeT = nearest == null ? 0.0F : (1.0F - smoothstep(3.0F, 9.0F, d)) * facing * k;

        // Entry transition: rises over the portal delay while inside, reverses when stepping out.
        boolean inside = insidePortal(level, mc.player.getBoundingBox());
        float step = mc.player.getAbilities().invulnerable ? 1.0F / 6.0F : 1.0F / TRANSITION_IN_TICKS;
        transition = inside ? Math.min(1.0F, transition + step) : Math.max(0.0F, transition - TRANSITION_OUT_PER_TICK);
        // Each pulse starts on contact, then every PULSE_PERIOD_TICKS while contact lasts. A running
        // pulse always finishes its sweep, even after stepping out.
        if (inside && RiftVisualConfig.pulseActive()
                && (pulseStart == Long.MIN_VALUE || gameTime - pulseStart >= PULSE_PERIOD_TICKS || gameTime < pulseStart)) {
            pulseStart = gameTime;
        }
        chromaT = Math.max(chromaT, transition * 0.85F * k);
        edgeT = Math.max(edgeT, transition * 0.7F * k);

        if (!RiftVisualConfig.chromaticAberration) chromaT = 0.0F;
        if (!RiftVisualConfig.edgeShimmer) edgeT = 0.0F;
        if (!RiftVisualConfig.glitchesActive()) glitchT = 0.0F;
        ease(shimmerT, chromaT, glitchT, edgeT);

        tickGlitches();
    }

    /** Irregular, short bursts: ~1 per second at the strongest, rarer further out. */
    private static void tickGlitches() {
        if (glitchTicks > 0) {
            glitchTicks--;
            glitchSeed = RANDOM.nextFloat();          // fragments reshuffle during a burst
            return;
        }
        float strength = Math.max(glitchZone, RiftVisualConfig.glitchesActive() ? transition * 0.6F : 0.0F);
        if (strength > 0.02F && RANDOM.nextFloat() < strength * 0.05F) {
            glitchTicks = 1 + RANDOM.nextInt(4);
            glitchAmp = 0.35F + 0.65F * RANDOM.nextFloat() * strength;
            glitchSeed = RANDOM.nextFloat();
        }
    }

    private static void ease(float shimmerT, float chromaT, float glitchT, float edgeT) {
        shimmer += (shimmerT - shimmer) * EASE;
        chroma += (chromaT - chroma) * EASE;
        glitchZone += (glitchT - glitchZone) * EASE;
        edge += (edgeT - edge) * EASE;
        if (shimmer < 1.0E-3F && shimmerT == 0.0F) shimmer = 0.0F;
        if (chroma < 1.0E-3F && chromaT == 0.0F) chroma = 0.0F;
        if (glitchZone < 1.0E-3F && glitchT == 0.0F) glitchZone = 0.0F;
        if (edge < 1.0E-3F && edgeT == 0.0F) edge = 0.0F;
    }

    private static boolean insidePortal(ClientLevel level, AABB box) {
        for (BlockPos p : BlockPos.betweenClosed(
                (int) Math.floor(box.minX), (int) Math.floor(box.minY), (int) Math.floor(box.minZ),
                (int) Math.floor(box.maxX), (int) Math.floor(box.maxY), (int) Math.floor(box.maxZ))) {
            if (level.getBlockState(p).is(ModBlocks.ELSEWHERE_PORTAL)) return true;
        }
        return false;
    }

    /** Drops everything immediately (disconnect, resource problems). */
    public static void reset() {
        shimmer = shimmerO = chroma = chromaO = glitchZone = glitchZoneO = edge = edgeO = transition = transitionO = 0.0F;
        glitchTicks = 0;
        pulseStart = Long.MIN_VALUE;
        nearest = null;
        nearestDistance = Double.MAX_VALUE;
        lastLevel = null;
        ClientPortalIndex.clear();
    }

    // ------------------------------------------------------------------ per-frame accessors

    public static float shimmer(float pt) { return lerp(pt, shimmerO, shimmer); }
    public static float chroma(float pt) { return lerp(pt, chromaO, chroma); }
    public static float edge(float pt) { return lerp(pt, edgeO, edge); }
    public static float transition(float pt) { return lerp(pt, transitionO, transition); }
    public static float glitch() { return glitchTicks > 0 ? glitchAmp : 0.0F; }
    public static float glitchZone(float pt) { return lerp(pt, glitchZoneO, glitchZone); }
    public static float glitchSeed() { return glitchSeed; }

    public static ClientPortalIndex.@Nullable PortalView nearest() { return nearest; }
    public static double nearestDistance() { return nearestDistance; }

    /** Seconds since the current impact pulse started, or -1 when no pulse is running. */
    public static float pulseAge(float pt) {
        if (pulseStart == Long.MIN_VALUE || !RiftVisualConfig.pulseActive()) return -1.0F;
        float age = (gameTime - pulseStart + pt) / 20.0F;
        return age < PULSE_SECONDS ? age : -1.0F;
    }

    /** True when any screen-space effect would draw something this frame. */
    public static boolean screenActive(float pt) {
        return chroma(pt) > 0.002F || edge(pt) > 0.002F || glitch() > 0.0F || transition(pt) > 0.002F
                || pulseAge(pt) >= 0.0F;
    }

    /** Extra prominence for a portal's interior layers: the nearest one brightens as you approach and enter. */
    public static float energyFor(ClientPortalIndex.PortalView view) {
        if (nearest == null || !nearest.min().equals(view.min())) return 0.0F;
        return Math.min(1.0F, Math.max(transition, 1.0F - smoothstep(0.5F, 6.0F, (float) nearestDistance) * 1.0F) * 0.8F);
    }

    /**
     * The nearest portal's centre in screen UV (0..1, origin bottom-left), its approximate
     * on-screen radius, and whether it is in front of the camera. Used to localise distortion.
     */
    public static float[] focus(Minecraft mc) {
        ClientPortalIndex.PortalView v = nearest;
        if (v == null) return new float[]{0.5F, 0.5F, 0.0F, 0.0F};
        Camera camera = mc.gameRenderer.mainCamera();
        Matrix4f vp = camera.getViewRotationProjectionMatrix(new Matrix4f());
        Vec3 cam = camera.position();
        Vec3 c = v.centre().subtract(cam);
        Vec3 e = v.centre().add(0, v.size() / 2.0, 0).subtract(cam);
        Vector4f pc = vp.transform(new Vector4f((float) c.x, (float) c.y, (float) c.z, 1.0F));
        Vector4f pe = vp.transform(new Vector4f((float) e.x, (float) e.y, (float) e.z, 1.0F));
        if (pc.w <= 0.05F) return new float[]{0.5F, 0.5F, 0.0F, 0.0F};
        float cx = pc.x / pc.w * 0.5F + 0.5F, cy = pc.y / pc.w * 0.5F + 0.5F;
        float ex = pe.x / Math.max(pe.w, 0.05F) * 0.5F + 0.5F, ey = pe.y / Math.max(pe.w, 0.05F) * 0.5F + 0.5F;
        float radius = (float) Math.min(1.5, Math.max(0.05, Math.hypot(ex - cx, ey - cy) * 1.3));
        boolean onScreen = cx > -0.3F && cx < 1.3F && cy > -0.3F && cy < 1.3F;
        return new float[]{cx, cy, radius, onScreen ? 1.0F : 0.0F};
    }

    static float smoothstep(float e0, float e1, float x) {
        float t = Math.max(0.0F, Math.min(1.0F, (x - e0) / (e1 - e0)));
        return t * t * (3.0F - 2.0F * t);
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }
}
