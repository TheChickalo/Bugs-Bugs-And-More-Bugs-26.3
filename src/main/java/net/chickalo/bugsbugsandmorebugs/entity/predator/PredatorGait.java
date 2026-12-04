package net.chickalo.bugsbugsandmorebugs.entity.predator;

/** Locomotion mode, synchronized so the client chooses the right walk-driven loop. */
public enum PredatorGait {
    GROUND, RUN, CLIMB, CEILING, SIDEWAYS, RETREAT, SWIM, ACCELERATE, CRAWL, FLY;

    public static PredatorGait byId(int id) {
        PredatorGait[] values = values();
        return id >= 0 && id < values.length ? values[id] : GROUND;
    }
}
