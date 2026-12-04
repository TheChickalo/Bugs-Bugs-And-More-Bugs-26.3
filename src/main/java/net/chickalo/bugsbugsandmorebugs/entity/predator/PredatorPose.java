package net.chickalo.bugsbugsandmorebugs.entity.predator;

/** Synchronized action states shared by every predator. Each species maps the poses it uses to clips. */
public enum PredatorPose {
    IDLE(false),
    THREAT(true),
    WARNING(true),
    PROBE(false),
    ATTACK_PREP(true),
    ATTACK(true),
    RECOVER(true),
    FEED(true),
    BURROW(true),
    WAIT(true),
    EMERGE(true),
    SILK(true),
    SURFACE(true),
    DIVE(true),
    PUPATE(true),
    TAKEOFF(true),
    LAND(true),
    WING_ADJUST(false);

    /** Whether the locomotion (gait) clip is suppressed while this pose plays. */
    public final boolean locksGait;

    PredatorPose(boolean locksGait) { this.locksGait = locksGait; }

    public static PredatorPose byId(int id) {
        PredatorPose[] values = values();
        return id >= 0 && id < values.length ? values[id] : IDLE;
    }
}
