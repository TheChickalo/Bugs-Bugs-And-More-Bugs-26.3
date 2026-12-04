package net.chickalo.bugsbugsandmorebugs.entity.caveisopod;

/** Stable network IDs (ordinal); duration in ticks (0 = continuous). Generated with the animation set. */
public enum CaveIsopodPose {
    IDLE(0, true),
    WALK(0, true),
    SWIM(0, false),
    FEED(0, false),
    CURL(20, false),
    CURLED(0, false),
    UNCURL(24, false);
    public final int ticks; public final boolean locomotion;
    CaveIsopodPose(int ticks, boolean locomotion) { this.ticks = ticks; this.locomotion = locomotion; }
    public boolean locksMovement() { return ticks > 0 || !locomotion; }
    public static CaveIsopodPose byId(int id) { return id >= 0 && id < values().length ? values()[id] : values()[0]; }
}
