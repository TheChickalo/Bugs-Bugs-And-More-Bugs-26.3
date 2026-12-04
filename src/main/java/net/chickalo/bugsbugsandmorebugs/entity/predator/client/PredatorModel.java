package net.chickalo.bugsbugsandmorebugs.entity.predator.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorGait;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorPose;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Shared animation driver for every predator model, following the Cave Beetle pattern:
 * reset all parts each frame -> distance-driven gait loop (suppressed by gait-locking poses) ->
 * time-based idle -> additive turn lean -> synchronized pose clips -> hurt flinch -> death curl.
 */
public abstract class PredatorModel extends EntityModel<PredatorRenderState> {
    public record GaitClip(String clip, float speedFactor, float scaleFactor) {}

    public static final class Spec {
        String idle, turn, hurt, death;
        boolean idleOnlyInWater;
        final EnumSet<PredatorGait> noIdleGaits = EnumSet.noneOf(PredatorGait.class);
        final EnumMap<PredatorGait, GaitClip> gaits = new EnumMap<>(PredatorGait.class);
        final EnumMap<PredatorPose, String> poses = new EnumMap<>(PredatorPose.class);
        final Map<Integer, Float> scales = new HashMap<>();
        final Map<Integer, List<String>> hidden = new HashMap<>();

        public static Spec builder() { return new Spec(); }
        public Spec idle(String c) { idle = c; return this; }
        public Spec turn(String c) { turn = c; return this; }
        public Spec hurt(String c) { hurt = c; return this; }
        public Spec death(String c) { death = c; return this; }
        public Spec idleOnlyInWater() { idleOnlyInWater = true; return this; }
        public Spec noIdleWhile(PredatorGait g) { noIdleGaits.add(g); return this; }
        public Spec gait(PredatorGait g, String clip, float speed, float scale) { gaits.put(g, new GaitClip(clip, speed, scale)); return this; }
        public Spec pose(PredatorPose p, String clip) { poses.put(p, clip); return this; }
        public Spec variantScale(int variant, float scale) { scales.put(variant, scale); return this; }
        public Spec hideForVariant(int variant, String part) { hidden.computeIfAbsent(variant, v -> new ArrayList<>()).add(part); return this; }
        public Spec build() { return this; }
    }

    private final Map<String, KeyframeAnimation> clips = new HashMap<>();
    private final Spec spec;
    private final ModelPart body;
    private final Map<Integer, List<ModelPart>> hiddenParts = new HashMap<>();
    private final List<ModelPart> hideable = new ArrayList<>();

    protected PredatorModel(ModelPart root, Map<String, AnimationDefinition> definitions, Spec spec) {
        super(root);
        this.spec = spec;
        definitions.forEach((name, def) -> clips.put(name, def.bake(root)));
        this.body = root.getChild("root");
        Function<String, ModelPart> lookup = root.createPartLookup();
        spec.hidden.forEach((variant, names) -> {
            List<ModelPart> parts = new ArrayList<>();
            for (String n : names) {
                ModelPart p = lookup.apply(n);
                if (p != null) { parts.add(p); if (!hideable.contains(p)) hideable.add(p); }
            }
            hiddenParts.put(variant, parts);
        });
    }

    private void play(String name, long millis, float scale) {
        KeyframeAnimation a = name == null ? null : clips.get(name);
        if (a != null) a.apply(millis, scale);
    }

    @Override
    public void setupAnim(PredatorRenderState state) {
        root().getAllParts().forEach(ModelPart::resetPose);
        float age = state.ageInTicks;
        long ageMillis = (long) (age * 50.0F);
        PredatorPose pose = state.pose;

        GaitClip gait = spec.gaits.get(state.gait);
        if (gait != null && !pose.locksGait) {
            KeyframeAnimation a = clips.get(gait.clip());
            if (a != null) {
                if (gait.speedFactor() <= 0.0F) a.apply(ageMillis, 1.0F);   // time-driven (flight)
                else a.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, gait.speedFactor(), gait.scaleFactor());
            }
        }
        boolean idleAllowed = !pose.locksGait && pose != PredatorPose.WING_ADJUST && !spec.noIdleGaits.contains(state.gait) && (!spec.idleOnlyInWater || state.isInWater);
        if (idleAllowed) play(spec.idle, ageMillis, 1.0F);
        if (spec.turn != null && Math.abs(state.turnRate) > 0.5F) play(spec.turn, 0L, Mth.clamp(state.turnRate / 10.0F, -1.0F, 1.0F));

        for (Map.Entry<PredatorPose, String> e : spec.poses.entrySet()) {
            KeyframeAnimation a = clips.get(e.getValue());
            if (a != null) a.apply(state.poseStates[e.getKey().ordinal()], age, 1.0F);
        }
        if (state.hurtTicks > 0.0F && state.deathTime <= 0.0F) play(spec.hurt, (long) ((10.0F - state.hurtTicks) * 50.0F), 1.0F);
        if (state.deathTime > 0.0F) play(spec.death, (long) (state.deathTime * 50.0F), 1.0F);

        float scale = spec.scales.getOrDefault(state.variant, 1.0F);
        body.xScale = body.yScale = body.zScale = scale;
        if (!hideable.isEmpty()) {
            List<ModelPart> hide = hiddenParts.getOrDefault(state.variant, List.of());
            for (ModelPart p : hideable) p.visible = !hide.contains(p);
        }
    }
}
