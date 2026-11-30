package net.chickalo.bugsbugsandmorebugs.entity.aphid;

import java.util.Arrays;

/** Aphid animation identifiers (see documentation/animation_manifest.md). GENERATED. */
public enum AphidAnimation {
    IDLE("aphid.idle", 4.0F, true, Kind.BASE),
    IDLE_LOOK_AROUND("aphid.idle.look_around", 5.0F, true, Kind.BASE),
    IDLE_SHIFT_WEIGHT("aphid.idle.shift_weight", 4.5F, true, Kind.BASE),
    WALK("aphid.walk", 1.0F, true, Kind.LOCOMOTION),
    SCURRY("aphid.scurry", 0.62F, true, Kind.LOCOMOTION),
    INVESTIGATE_PLANT("aphid.investigate_plant", 2.6F, false, Kind.ONE_SHOT),
    FEED("aphid.feed", 3.2F, true, Kind.STATE),
    FEED_END("aphid.feed_end", 1.4F, false, Kind.ONE_SHOT),
    PRODUCE_HONEYDEW("aphid.produce_honeydew", 1.8F, false, Kind.ONE_SHOT),
    BEING_TENDED("aphid.being_tended", 2.4F, true, Kind.STATE),
    CONTENT("aphid.content", 1.5F, false, Kind.ONE_SHOT),
    GROOM("aphid.groom", 2.4F, false, Kind.ONE_SHOT),
    REST("aphid.rest", 6.0F, true, Kind.STATE),
    STARTLED("aphid.startled", 0.9F, false, Kind.ONE_SHOT),
    ALERT("aphid.alert", 3.0F, true, Kind.STATE),
    AIRBORNE("aphid.airborne", 0.8F, true, Kind.STATE),
    LAND("aphid.land", 0.6F, false, Kind.ONE_SHOT),
    HURT("aphid.hurt", 0.5F, false, Kind.ONE_SHOT),
    DEATH("aphid.death", 1.0F, false, Kind.ONE_SHOT);

    public enum Kind { BASE, LOCOMOTION, STATE, ONE_SHOT }

    public static final AphidAnimation[] VALUES = values();
    /** Blend-weighted loops sampled on global time (feed, being_tended, rest, alert, airborne). */
    public static final AphidAnimation[] STATE_LOOPS = Arrays.stream(VALUES).filter(a -> a.kind == Kind.STATE).toArray(AphidAnimation[]::new);
    /** Rest-to-rest one-shots driven by AnimationState (death is driven by deathTime instead). */
    public static final AphidAnimation[] ONE_SHOTS = Arrays.stream(VALUES).filter(a -> a.kind == Kind.ONE_SHOT && a != DEATH).toArray(AphidAnimation[]::new);

    public final String id;
    public final float lengthSeconds;
    public final boolean looping;
    public final Kind kind;

    AphidAnimation(String id, float lengthSeconds, boolean looping, Kind kind) {
        this.id = id;
        this.lengthSeconds = lengthSeconds;
        this.looping = looping;
        this.kind = kind;
    }

    /** Length in ticks, rounded up; use to stop one-shot AnimationStates. */
    public int lengthTicks() {
        return (int) Math.ceil(this.lengthSeconds * 20.0F);
    }
}
