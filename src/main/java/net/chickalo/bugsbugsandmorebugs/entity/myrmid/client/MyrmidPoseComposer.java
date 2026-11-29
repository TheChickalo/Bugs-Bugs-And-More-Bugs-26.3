package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimClip;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimFrame;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimLibrary;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimator;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidPersonality;

/** Turns a render state into part rotations. Mirror of tools/runtime.py compose(). */
public final class MyrmidPoseComposer {
    private MyrmidPoseComposer() {}

    public static void apply(MyrmidRenderState s, Map<String, ModelPart> parts) {
        MyrmidAnimFrame f = s.anim;
        MyrmidPersonality p = f.personality;
        Map<String, float[]> acc = new HashMap<>();
        float loco = MyrmidAnimator.smoothstep(0.02F, 0.18F, s.walkAnimationSpeed);

        // 1 locomotion
        MyrmidAnimLibrary.get(MyrmidAnimator.IDLE).blendInto(acc, f.animSeconds * p.idleVariation(), 1F, false, 1F, 1F, 1F);
        float wWalk = loco * (1F - f.runBlend), wRun = loco * f.runBlend;
        float cyc = f.locoPhase - Mth.floor(f.locoPhase);
        if (wWalk > 1.0E-4F) {
            MyrmidAnimClip c = MyrmidAnimLibrary.get(MyrmidAnimator.WALK);
            c.blendInto(acc, cyc * c.length, wWalk, false, 1F, 1F, 1F);
        }
        if (wRun > 1.0E-4F) {
            MyrmidAnimClip c = MyrmidAnimLibrary.get(MyrmidAnimator.RUN);
            c.blendInto(acc, cyc * c.length, wRun, false, 1F, 1F, 1F);
        }
        // 2-3 state clips and one-shot
        action(acc, f.prevStateClip, f.prevStateTime, f.prevStateWeight, loco, p);
        action(acc, f.stateClip, f.stateTime, f.stateWeight, loco, p);
        action(acc, f.oneShotClip, f.oneShotTime, f.oneShotWeight, loco, p);
        // 4 additive emotions + posture
        for (Map.Entry<String, Float> e : f.emotions.entrySet()) {
            if (MyrmidAnimLibrary.has(e.getKey()))
                MyrmidAnimLibrary.get(e.getKey()).blendInto(acc, f.animSeconds, e.getValue(), true, 1F, 1F, 1F);
        }
        acc.computeIfAbsent("body", k -> new float[6])[0] += p.postureLean();
        // 5 procedural: antenna micro-motion, head look
        antennae(acc, f.animSeconds, f.seed, p.antennaActivity());
        float act = Math.max(f.oneShotWeight, f.stateWeight);
        float look = (1F - 0.7F * act) * p.headTiltAmplitude();
        float[] h = acc.computeIfAbsent("head", k -> new float[6]);
        h[0] += Mth.clamp(s.xRot, -30F, 35F) * look;
        h[1] += Mth.clamp(s.yRot, -55F, 55F) * look;

        for (Map.Entry<String, float[]> e : acc.entrySet()) {
            ModelPart part = parts.get(e.getKey());
            if (part == null) continue;
            float[] v = e.getValue();
            part.xRot += v[0] * Mth.DEG_TO_RAD;
            part.yRot += v[1] * Mth.DEG_TO_RAD;
            part.zRot += v[2] * Mth.DEG_TO_RAD;
            part.x += v[3];
            part.y -= v[4];
            part.z += v[5];
        }
    }

    private static void action(Map<String, float[]> acc, String name, float t, float w, float loco, MyrmidPersonality p) {
        if (name == null || w <= 1.0E-4F) return;
        MyrmidAnimClip c = MyrmidAnimLibrary.get(name);
        float legW = c.legsYieldToLocomotion ? 1F - loco : 1F;
        c.blendInto(acc, t, w, false, legW, p.gestureAmplitude(), p.headTiltAmplitude());
    }

    private static void antennae(Map<String, float[]> acc, float t, int seed, float activity) {
        String[] sides = {"right", "left"};
        for (int i = 0; i < 2; i++) {
            float k = 1F + 0.17F * i;
            float s = seed * 0.37F + i * 2.1F;
            double n1 = Math.sin(t * 1.3F * k + s) * 0.6 + Math.sin(t * 2.9F * k + s * 1.7F) * 0.4;
            double n2 = Math.sin(t * 1.7F * k + s * 0.5F) * 0.5 + Math.sin(t * 3.7F * k + s * 2.3F) * 0.5;
            double flick = Math.pow(Math.max(0.0, Math.sin(t * 0.41F * k + s)), 14);
            acc.computeIfAbsent(sides[i] + "_antenna_base", x -> new float[6])[0] += (float) (activity * (1.4 * n1 + 7.0 * flick));
            acc.computeIfAbsent(sides[i] + "_antenna_tip", x -> new float[6])[0] -= (float) (activity * (1.2 * n2 + 3.0 * flick));
        }
    }
}
