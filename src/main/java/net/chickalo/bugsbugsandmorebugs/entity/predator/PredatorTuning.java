package net.chickalo.bugsbugsandmorebugs.entity.predator;

/**
 * Every balance number in one place. Damage values are the Normal-difficulty values; vanilla
 * difficulty scaling applies on top. Ticks are game ticks (20 per second). These are starting
 * values chosen against vanilla references (spider 16 HP / 2 dmg, cave spider 12 HP, zombie 20 HP / 3 dmg)
 * and have not been playtested.
 */
public final class PredatorTuning {
    private PredatorTuning() {}

    /** Per-species combat profile. prep = telegraph length, hitFrame = ticks into ATTACK when damage lands. */
    public record Profile(double health, double damage, double armor, double speed, double follow,
                          int prepTicks, int attackTicks, int hitFrame, int recoverTicks, int cooldownTicks,
                          double reach, int territory, int leash) {}

    public static final Profile CENTIPEDE_RHYOLITE = new Profile(12, 3, 2, 0.26, 16, 12, 7, 3, 20, 20, 1.6, 16, 24);
    public static final Profile CENTIPEDE_SCHIST   = new Profile(22, 5, 4, 0.28, 20, 10, 7, 3, 16, 16, 2.0, 18, 28);
    public static final Profile BURROW_SPIDER      = new Profile(18, 4, 3, 0.24, 12, 10, 7, 3, 20, 24, 1.5, 6, 7);
    public static final Profile WHIP_SCORPION      = new Profile(28, 5, 5, 0.25, 16, 14, 6, 2, 24, 30, 2.2, 14, 18);
    public static final Profile DIVING_BEETLE      = new Profile(20, 4, 3, 0.70, 16, 10, 8, 3, 20, 30, 1.6, 20, 24);
    public static final Profile ANTLION_LARVA      = new Profile(10, 3, 1, 0.18, 6, 8, 7, 2, 24, 20, 1.3, 2, 3);

    /** Schist (Y < 0) tier bonus for species that live in both layers. Centipedes use their own Schist profile. */
    public static final double SCHIST_HEALTH_MULTIPLIER = 1.25;
    public static final double SCHIST_DAMAGE_BONUS = 1.0;

    // --- status effects: rare, short, never stacked or refreshed
    public static final float SCHIST_VENOM_CHANCE = 0.25F;
    public static final int VENOM_TICKS_NORMAL = 60;
    public static final int VENOM_TICKS_HARD = 100;
    public static final int VENOM_TARGET_COOLDOWN = 200;

    // --- ecology
    public static final int HUNGER_MAX = 100;
    public static final int HUNGER_HUNT_THRESHOLD = 55;
    public static final int HUNGER_TICK_INTERVAL = 60;        // +1 hunger every 3 s -> hungry again ~3 min after a meal
    public static final int MEAL_VALUE = 70;
    public static final int FEED_TICKS = 60;
    public static final int PREY_PROTECTION_RADIUS = 24;
    public static final int PREY_MIN_LOCAL_POPULATION = 3;    // never hunt a prey type below this local count
    public static final int GLOBAL_KILL_WINDOW = 6000;        // 5 min
    public static final int MAX_KILLS_PER_WINDOW_PER_REGION = 3;

    // --- population
    public static final int SHARED_DENSITY_RADIUS = 48;
    public static final int SHARED_DENSITY_CAP = 6;
    public static final int MYRMID_BUFFER = 16;               // extra blocks around a colony territory with no natural predator spawns

    // --- warnings and detection
    public static final double CENTIPEDE_THREAT_RANGE = 7.0;
    public static final double CENTIPEDE_ENGAGE_RANGE = 4.5;
    public static final int CENTIPEDE_THREAT_TICKS = 32;
    public static final double SPIDER_AMBUSH_RANGE = 2.75;
    public static final double WHIP_SENSE_RANGE = 12.0;
    public static final double WHIP_SENSE_RANGE_SNEAKING = 4.0;
    public static final double WHIP_WARNING_RANGE = 8.0;
    public static final double WHIP_ENGAGE_RANGE = 4.5;
    public static final int WHIP_WARNING_TICKS = 40;
    public static final int BEETLE_AIR_MAX = 2400;
    public static final int BEETLE_SURFACE_AT = 400;
    public static final int ANTLION_GROWTH_TO_PUPATE = 4;
}
