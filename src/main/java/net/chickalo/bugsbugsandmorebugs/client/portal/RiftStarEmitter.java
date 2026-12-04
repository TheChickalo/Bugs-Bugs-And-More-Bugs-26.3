package net.chickalo.bugsbugsandmorebugs.client.portal;

import net.chickalo.bugsbugsandmorebugs.particle.ModParticles;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns the portal's star particles, client side, once per tick.
 *
 * <p>Only portals the renderer drew recently are considered (no world scanning). Stars appear at
 * independent random moments from the opening's surface and edges and drift outward at varied
 * speeds. Close to a portal they become more numerous, some spawn part of the way toward the
 * camera, and while the player stands in the rift a few drift toward the camera. Rates are capped
 * per portal and per tick, and scaled by the particle-density setting (0 disables them).
 */
@Environment(EnvType.CLIENT)
public final class RiftStarEmitter {
    private static final double RANGE = 16.0;
    private static final int MAX_PER_PORTAL_PER_TICK = 2;
    private static final int MAX_PER_TICK = 5;
    private static final RandomSource RANDOM = RandomSource.create();

    private RiftStarEmitter() {}

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        float density = RiftVisualConfig.particleDensity;
        if (density <= 0.0F) return;

        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 cam = camera.position();
        double motion = RiftVisualConfig.reducedMotion ? 0.35 : 1.0;
        int budget = MAX_PER_TICK;

        for (ClientPortalIndex.PortalView v : ClientPortalIndex.recent()) {
            if (budget <= 0) break;
            double d = v.closestPoint(cam).distanceTo(cam);
            if (d > RANGE) continue;
            float prox = 1.0F - RiftEffects.smoothstep(2.0F, 12.0F, (float) d);
            double rate = density * (0.04 + 0.12 * prox) * Math.sqrt((double) v.size() * v.size());
            int count = (int) rate + (RANDOM.nextDouble() < rate - (int) rate ? 1 : 0);
            count = Math.min(Math.min(count, MAX_PER_PORTAL_PER_TICK), budget);
            for (int i = 0; i < count; i++) spawnFromPortal(level, v, cam, prox, motion);
            budget -= count;
        }

        // Entering: a few stars gather around the player and drift toward the camera.
        float transition = RiftEffects.transition(1.0F);
        if (transition > 0.05F && budget > 0) {
            Vec3 look = Vec3.directionFromRotation(camera.xRot(), camera.yRot());
            double want = transition * 0.9 * density;
            int n = (int) want + (RANDOM.nextDouble() < want - (int) want ? 1 : 0);
            for (int i = 0; i < Math.min(n, budget); i++) {
                Vec3 p = cam.add(look.scale(1.0 + RANDOM.nextDouble() * 1.8))
                        .add(spread(0.9), spread(0.7), spread(0.9));
                Vec3 vel = cam.subtract(p).scale((0.012 + RANDOM.nextDouble() * 0.012) * motion);
                level.addParticle(pick(), p.x, p.y, p.z, vel.x, vel.y, vel.z);
            }
        }
    }

    private static void spawnFromPortal(ClientLevel level, ClientPortalIndex.PortalView v, Vec3 cam, float prox, double motion) {
        int size = v.size();
        double a, b;
        if (RANDOM.nextFloat() < 0.35F) {                      // from the edges
            boolean vertical = RANDOM.nextBoolean();
            double t = RANDOM.nextDouble() * size;
            double edge = (RANDOM.nextBoolean() ? 0.0 : size) + spread(0.15);
            a = vertical ? edge : t;
            b = vertical ? t : edge;
        } else {                                               // from the interior
            a = RANDOM.nextDouble() * size;
            b = RANDOM.nextDouble() * size;
        }
        boolean alongX = v.axis() == Direction.Axis.X;
        Vec3 normal = v.normal();
        // Prefer the side the camera is on, but not always.
        Vec3 surface = alongX
                ? new Vec3(v.min().getX() + a, v.min().getY() + b, v.min().getZ() + 0.5)
                : new Vec3(v.min().getX() + 0.5, v.min().getY() + b, v.min().getZ() + a);
        double camSide = Math.signum(cam.subtract(surface).dot(normal));
        double side = RANDOM.nextFloat() < 0.75F && camSide != 0 ? camSide : (RANDOM.nextBoolean() ? 1 : -1);
        Vec3 pos = surface.add(normal.scale(side * (0.15 + RANDOM.nextDouble() * 0.45)));

        // Up close, some stars appear nearer the camera than the portal.
        if (prox > 0.6F && RANDOM.nextFloat() < 0.25F * prox) {
            pos = pos.lerp(cam, 0.25 + RANDOM.nextDouble() * 0.3);
        }

        double out = (0.004 + RANDOM.nextDouble() * 0.014) * motion;
        double tx = spread(0.006) * motion, ty = spread(0.006) * motion;
        Vec3 vel = normal.scale(side * out).add(alongX ? new Vec3(tx, ty, 0) : new Vec3(0, ty, tx));
        level.addParticle(pick(), pos.x, pos.y, pos.z, vel.x, vel.y, vel.z);
    }

    private static SimpleParticleType pick() {
        return RANDOM.nextFloat() < 0.3F ? ModParticles.RIFT_SPARKLE : ModParticles.RIFT_STAR;
    }

    private static double spread(double r) {
        return (RANDOM.nextDouble() * 2.0 - 1.0) * r;
    }
}
