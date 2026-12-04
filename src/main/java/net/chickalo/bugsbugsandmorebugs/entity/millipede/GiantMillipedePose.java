package net.chickalo.bugsbugsandmorebugs.entity.millipede;

/** Stable network IDs (ordinal); duration in ticks (0 = continuous). Generated with the animation set. */
public enum GiantMillipedePose {
    IDLE(0, true),
    WALK(0, true),
    FEED(0, false),
    CURL(28, false),
    CURLED(0, false),
    SECRETE(30, false),
    UNCURL(32, false);
    public final int ticks; public final boolean locomotion;
    GiantMillipedePose(int ticks, boolean locomotion) { this.ticks = ticks; this.locomotion = locomotion; }
    public boolean locksMovement() { return ticks > 0 || !locomotion; }
    public static GiantMillipedePose byId(int id) { return id >= 0 && id < values().length ? values()[id] : values()[0]; }
}
