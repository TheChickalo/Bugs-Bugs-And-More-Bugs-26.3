package net.chickalo.bugsbugsandmorebugs.entity.springtail;

/** Stable network IDs (ordinal); duration in ticks (0 = continuous). Generated with the animation set. */
public enum GiantSpringtailPose {
    IDLE(0, true),
    WALK(0, true),
    HOP(16, false),
    FEED(0, false),
    GROOM(48, false),
    ESCAPE(12, false);
    public final int ticks; public final boolean locomotion;
    GiantSpringtailPose(int ticks, boolean locomotion) { this.ticks = ticks; this.locomotion = locomotion; }
    public boolean locksMovement() { return ticks > 0 || !locomotion; }
    public static GiantSpringtailPose byId(int id) { return id >= 0 && id < values().length ? values()[id] : values()[0]; }
}
