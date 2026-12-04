package net.chickalo.bugsbugsandmorebugs.underground;

/**
 * Every balance number of the passive underground ecosystem in one place. Ticks unless stated otherwise.
 * Production timers only advance while a player is within {@link #PRODUCTION_PLAYER_RANGE}, so farms in
 * force-loaded chunks with nobody nearby produce nothing.
 */
public final class UndergroundTuning {
    private UndergroundTuning() {}

    // ---- shared limits
    public static final double PRODUCTION_PLAYER_RANGE = 48.0;
    /** Breeding is refused when this many of the same species are within BREED_CROWD_RADIUS. */
    public static final int BREED_CROWD_LIMIT = 10;
    public static final double BREED_CROWD_RADIUS = 16.0;

    // ---- decomposers: items eaten per Frass, digestion time, max queued
    public static final int SPRINGTAIL_ITEMS_PER_FRASS = 3;
    public static final int SPRINGTAIL_DIGEST_TICKS = 400;
    public static final int MILLIPEDE_ITEMS_PER_FRASS = 4;
    public static final int MILLIPEDE_DIGEST_TICKS = 600;
    public static final int ISOPOD_ITEMS_PER_FRASS = 2;
    public static final int ISOPOD_DIGEST_TICKS = 300;
    /** A decomposer holds at most this many uneaten-but-swallowed items; it ignores food while full. */
    public static final int DIGEST_BUFFER = 6;
    public static final int EAT_COOLDOWN = 60;

    // ---- molts
    public static final int SPRINGTAIL_MOLT_MIN = 6000, SPRINGTAIL_MOLT_MAX = 9000, SPRINGTAIL_MOLT_MEALS = 2;
    // ---- giant springtail natural spawning / behavior
    public static final int SPRINGTAIL_LOCAL_CAP = 6;
    public static final double SPRINGTAIL_LOCAL_RADIUS = 24.0;
    public static final double SPRINGTAIL_EAT_SEARCH_RADIUS = 8.0;
    public static final int ISOPOD_MOLT_MIN = 12000, ISOPOD_MOLT_MAX = 18000, ISOPOD_MOLT_MEALS = 3, ISOPOD_SECOND_HALF_DELAY = 1200;
    // ---- cave isopod natural spawning / defense
    public static final int ISOPOD_LOCAL_CAP = 4;
    public static final double ISOPOD_LOCAL_RADIUS = 32.0;
    public static final double ISOPOD_ARMOR_BASE = 2.0, ISOPOD_ARMOR_CURLED_BONUS = 8.0;
    public static final double ISOPOD_THREAT_RANGE = 6.0;
    public static final int ISOPOD_CURL_MIN = 60, ISOPOD_CURL_MAX = 140;
    // ---- giant millipede natural spawning / defense
    public static final int MILLIPEDE_LOCAL_CAP = 2;
    public static final double MILLIPEDE_LOCAL_RADIUS = 32.0;
    public static final double MILLIPEDE_ARMOR_BASE = 2.0, MILLIPEDE_ARMOR_CURLED_BONUS = 10.0;
    public static final double MILLIPEDE_THREAT_RANGE = 6.0;
    public static final int MILLIPEDE_CURL_MIN = 80, MILLIPEDE_CURL_MAX = 180;
    /** How long after being hurt a curled millipede still counts as "provoked" for bottling Defensive Secretion. */
    public static final int MILLIPEDE_PROVOKED_WINDOW = 100;
    /** The existing Cave Beetle sheds one Chitin on every Nth completed digestion. */
    public static final int CAVE_BEETLE_DIGESTIONS_PER_MOLT = 3;

    // ---- glowworm
    public static final int GLOWWORM_SILK_MIN = 2400, GLOWWORM_SILK_MAX = 4800;
    public static final int GLOWWORM_FED_DURATION = 6000;
    public static final int GLOWWORM_MAX_CHAIN = 3;
    public static final int GLOWWORM_SECRETION_COOLDOWN = 6000;
    public static final int GLOWWORM_HIDE_MIN = 200, GLOWWORM_HIDE_MAX = 400;
    public static final int GLOWWORM_REFUGE_RADIUS = 6;
    public static final double GLOWWORM_THREAT_RANGE = 5.0;
    public static final int GLOWWORM_LOCAL_CAP = 12;
    public static final double GLOWWORM_LOCAL_RADIUS = 16.0;
    public static final int GLOWWORM_HABITAT_WATER_RADIUS = 8;
    public static final int GLOWWORM_MAX_BLOCK_LIGHT = 7;

    // ---- millipede
    public static final int MILLIPEDE_SECRETION_COOLDOWN = 6000;
    public static final float MILLIPEDE_ENRICH_CHANCE = 0.10F;
    public static final int MILLIPEDE_BLOCK_EAT_COOLDOWN = 1200;

    // ---- isopod
    public static final int ISOPOD_DRY_GRACE = 1200;
    public static final int ISOPOD_DRY_DAMAGE_INTERVAL = 40;

    // ---- cave snail
    public static final int CAVE_SNAIL_SLIME_INTERVAL = 400;
    public static final int CAVE_SNAIL_GRAZE_COOLDOWN = 1200;

    // ---- aphid natural spawning (existing mob)
    public static final int APHID_LOCAL_CAP = 6;
    public static final double APHID_LOCAL_RADIUS = 24.0;

    // ---- repellent salve
    public static final int REPELLENT_DURATION = 3600;
    public static final double REPELLENT_RADIUS = 16.0;
}
