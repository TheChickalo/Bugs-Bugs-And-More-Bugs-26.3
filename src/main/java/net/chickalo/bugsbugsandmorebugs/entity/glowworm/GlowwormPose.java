package net.chickalo.bugsbugsandmorebugs.entity.glowworm;

/** Stable network IDs (ordinal); duration in ticks (0 = continuous). Generated with the animation set. */
public enum GlowwormPose {
    HANGING_IDLE(0, false),
    CRAWL(0, true),
    PRODUCE_THREAD(60, false),
    RETREAT(20, false),
    HIDDEN(0, false),
    EMERGE(32, false),
    FEED(40, false);
    public final int ticks; public final boolean locomotion;
    GlowwormPose(int ticks, boolean locomotion) { this.ticks = ticks; this.locomotion = locomotion; }
    public boolean locksMovement() { return ticks > 0 || !locomotion; }
    public static GlowwormPose byId(int id) { return id >= 0 && id < values().length ? values()[id] : values()[0]; }
}
