package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

import static net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client.TitanRhinoBeetleRig.*;

/**
 * Procedural, speed-synchronised hexapod gait with terrain adaptation.
 *
 * <ul>
 *   <li>Gait phase is driven by distance travelled and yaw turned (accumulated by
 *       {@link TitanRhinoBeetleAnimator}), never by time, so planted feet do not slide at any speed.</li>
 *   <li>Slow speeds use a back-to-front ripple (wave) gait with duty factor 0.75 (4-5 feet down);
 *       towards brisk speed the phase offsets blend into an alternating tripod (duty 0.6).</li>
 *   <li>Each leg is a planar 2-bone IK chain (femur, tibia) in a vertical plane yawed about the hip;
 *       the tarsus is kept parallel to the ground.</li>
 *   <li>Terrain: per-foot ground offsets (px) plus body pitch/roll from the animator.</li>
 * </ul>
 * All rig math is done in BB space (see {@link TitanRhinoBeetleRig}); results are converted to
 * ModelPart space with (xRot, yRot, zRot) = (-rx, -ry, rz) and (x, y, z) offsets = (-x, -y, z).
 */
public final class TitanRhinoBeetleGait {
    private TitanRhinoBeetleGait() {}

    private static final double DEG = Math.PI / 180.0;

    public static void apply(TitanRhinoBeetleModel model, TitanRhinoBeetleRenderState s) {
        float w = clamp01(s.locomotionWeight);
        float ikWeight = Math.max(w, clamp01(s.terrainWeight));
        if (ikWeight <= 1.0e-3F) return;
        ModelPart body = model.part("body");
        if (body == null) return;

        // ---- gait parameters blended by speed
        float speed = Math.abs(s.groundSpeed);
        float bl = smoothstep(SLOW_SPEED_BPS, BRISK_SPEED_BPS, speed);
        float duty = lerp(SLOW_DUTY, BRISK_DUTY, bl);
        float stride = lerp(SLOW_STRIDE_PX, BRISK_STRIDE_PX, bl);
        float lift = lerp(SLOW_LIFT_PX, BRISK_LIFT_PX, bl) * w;
        float kt = speed * 16F / stride;                                  // cycles / s from travel
        float kr = Math.abs(s.turnRate) / TURN_DEG_PER_CYCLE;             // cycles / s from turning
        float tot = kt + kr;
        float fT = tot > 1.0e-4F ? kt / tot : 0F, fR = tot > 1.0e-4F ? kr / tot : 0F;
        float strideT = stride * fT * (s.groundSpeed < 0F ? -1F : 1F) * w;
        float turnDeg = TURN_DEG_PER_CYCLE * fR * Math.signum(s.turnRate) * w;

        double[][] ankles = new double[6][3];
        float sway = 0F, sag = 0F, liftSum = 0F, frontMinusHind = 0F;
        for (int i = 0; i < 6; i++) {
            float off = lerp(WAVE_OFFSETS[i], TRIPOD_OFFSETS[i], bl);
            float p = frac(s.gaitPhase - off);
            float sw = 1F - duty, q, lf;
            if (p < sw) {
                float e = ease(p / sw);
                q = 0.5F - e;
                lf = (float) Math.pow(Math.sin(Math.PI * p / sw), 1.2);
            } else {
                q = -0.5F + (p - sw) / duty;
                lf = 0F;
            }
            double nx = BIND_ANKLE[i][0], ny = BIND_ANKLE[i][1], nz = BIND_ANKLE[i][2] + SWEEP_CENTRE_DZ[i] * w;
            double th = -q * turnDeg * duty * DEG;
            double cx = TURN_CENTRE[0], cz = TURN_CENTRE[2];
            double rx = Math.cos(th) * (nx - cx) + Math.sin(th) * (nz - cz) + cx;
            double rz = -Math.sin(th) * (nx - cx) + Math.cos(th) * (nz - cz) + cz;
            ankles[i][0] = rx;
            ankles[i][1] = ny + lift * lf + s.footGround[i];
            ankles[i][2] = rz + q * strideT * duty;
            float swingW = lf * w;
            sway += -LEG_SIDE[i] * swingW;
            sag += LEG_SIDE[i] * swingW;
            liftSum += swingW;
            if (i < 2) frontMinusHind += swingW;
            if (i >= 4) frontMinusHind -= swingW;
        }

        // ---- body: terrain pitch/roll + subtle weight transfer (BB degrees / px)
        float bRx = s.terrainPitch + 0.35F * frontMinusHind;
        float bRy = 0.6F * sway;
        float bRz = s.terrainRoll - 0.7F * sag;
        float bPx = 0.3F * sway, bPy = -0.25F * liftSum + 0.1F * w + s.terrainBodyDrop;
        body.xRot += (float) (-bRx * DEG);
        body.yRot += (float) (-bRy * DEG);
        body.zRot += (float) (bRz * DEG);
        body.x += -bPx;
        body.y += -bPy;

        // total body offset as rendered (clips + this layer), back in BB space
        PartPose init = body.getInitialPose();
        double ax = -(body.xRot - init.xRot()), ay = -(body.yRot - init.yRot()), az = body.zRot - init.zRot();
        double px = -(body.x - init.x()), py = -(body.y - init.y()), pz = body.z - init.z();
        double[][] R = euler(ax, ay, az);

        for (int i = 0; i < 6; i++) {
            // entity-relative ankle -> thorax-local (thorax is unrotated relative to body)
            double dx = ankles[i][0] - BODY_PIVOT[0] - px, dy = ankles[i][1] - BODY_PIVOT[1] - py, dz = ankles[i][2] - BODY_PIVOT[2] - pz;
            double lx = R[0][0] * dx + R[1][0] * dy + R[2][0] * dz + BODY_PIVOT[0];
            double ly = R[0][1] * dx + R[1][1] * dy + R[2][1] * dz + BODY_PIVOT[1];
            double lz = R[0][2] * dx + R[1][2] * dy + R[2][2] * dz + BODY_PIVOT[2];
            double[] a = legIk(HIP[i], lx, ly, lz);
            String leg = LEGS[i];
            setLeg(model.part(leg + "_leg_upper"), (float) (-a[1] * DEG), (float) (-a[0] * DEG), ikWeight);
            setLeg(model.part(leg + "_leg_lower"), (float) (-a[2] * DEG), 0F, ikWeight);
            setLeg(model.part(leg + "_foot"), (float) (-a[3] * DEG), 0F, ikWeight);
        }

        // gentle secondary motion on the head, horn and antennae while walking
        float ph = (float) (s.gaitPhase * 2.0 * Math.PI);
        add(model.part("head"), 0.8F * (float) Math.sin(2 * ph + 1.0), 1.2F * (float) Math.sin(ph + 0.6) + 6F * Math.signum(s.turnRate) * fR, w);
        add(model.part("horn_tip"), 0.9F * (float) Math.sin(2 * ph - 0.9), 0F, w);
        add(model.part("right_antenna_base"), 3F * (float) Math.sin(2 * ph - 1.2) - 3F, 0F, w);
        add(model.part("left_antenna_base"), 3F * (float) Math.sin(2 * ph - 1.6) - 3F, 0F, w);
    }

    /** Returns BB-space absolute angles {yaw, upperRx, lowerRx, footRx} in degrees. */
    static double[] legIk(float[] hip, double ax, double ay, double az) {
        double dx = ax - hip[0], dy = ay - hip[1], dz = az - hip[2];
        double r = Math.hypot(dx, dz), v = -dy;
        double yaw = Math.atan2(-dx, -dz);
        double phi = Math.atan2(v, r);
        double d = Math.hypot(r, v);
        d = Math.min(Math.max(d, Math.abs(FEMUR - TIBIA) + 1.0e-3), FEMUR + TIBIA - 1.0e-3);
        r = d * Math.cos(phi);
        v = d * Math.sin(phi);
        double cosk = (FEMUR * FEMUR + d * d - TIBIA * TIBIA) / (2 * FEMUR * d);
        double alpha = phi - Math.acos(Math.max(-1, Math.min(1, cosk)));
        double kx = FEMUR * Math.cos(alpha), ky = -FEMUR * Math.sin(alpha);
        double beta = Math.atan2(v + ky, r - kx);
        return new double[]{Math.toDegrees(yaw), -Math.toDegrees(alpha), -Math.toDegrees(beta - alpha), Math.toDegrees(beta)};
    }

    private static void setLeg(ModelPart p, float xRot, float yRot, float w) {
        if (p == null) return;
        p.xRot += (xRot - p.xRot) * w;
        p.yRot += (yRot - p.yRot) * w;
    }

    private static void add(ModelPart p, float rxDeg, float ryDeg, float w) {
        if (p == null) return;
        p.xRot += (float) (-rxDeg * DEG) * w;
        p.yRot += (float) (-ryDeg * DEG) * w;
    }

    /** R = Rz(c) * Ry(b) * Rx(a), BB space, radians in. */
    static double[][] euler(double a, double b, double c) {
        double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b), cc = Math.cos(c), sc = Math.sin(c);
        return new double[][]{
                {cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa},
                {sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa},
                {-sb, cb * sa, cb * ca}};
    }

    static float ease(float x) { x = clamp01(x); return 0.5F - 0.5F * (float) Math.cos(Math.PI * x); }
    static float frac(float x) { return x - (float) Math.floor(x); }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    static float clamp01(float x) { return x < 0F ? 0F : Math.min(1F, x); }
    static float smoothstep(float e0, float e1, float x) { float t = clamp01((x - e0) / (e1 - e0)); return t * t * (3F - 2F * t); }
}
