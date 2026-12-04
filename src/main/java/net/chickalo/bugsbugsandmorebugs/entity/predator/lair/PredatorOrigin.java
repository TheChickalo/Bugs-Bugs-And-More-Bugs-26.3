package net.chickalo.bugsbugsandmorebugs.entity.predator.lair;

import net.minecraft.world.entity.EntitySpawnReason;

/**
 * Why a predator exists. Saved on the entity ("Origin") and used to keep the spawning systems apart:
 *  NATURAL    - NaturalSpawner / chunk generation: obeys habitat, burial, light, Sundering, Myrmid and density rules; may despawn.
 *  LAIR       - produced by a dormant lair block (burrow / pit) or assigned to one: persistent, tethered to the lair.
 *  ENCOUNTER  - owned by a structure encounter (dungeons): persistent, counted against the encounter's bounded population.
 *  SPAWNER    - a mob spawner / trial spawner placed by a structure: vanilla rules, not counted by natural caps.
 *  PLAYER     - spawn egg, command, dispenser: no habitat rules at all.
 *  RESERVED   - reserved for the separate miniboss package (supporting adds); this package never assigns it.
 */
public enum PredatorOrigin {
    NATURAL, LAIR, ENCOUNTER, SPAWNER, PLAYER, RESERVED;

    public static PredatorOrigin of(EntitySpawnReason reason) {
        return switch (reason) {
            case NATURAL, CHUNK_GENERATION -> NATURAL;
            case STRUCTURE -> ENCOUNTER;
            case SPAWNER, TRIAL_SPAWNER -> SPAWNER;
            case SPAWN_ITEM_USE, COMMAND, DISPENSER, BUCKET -> PLAYER;
            default -> NATURAL;
        };
    }

    public boolean persistent() { return this == LAIR || this == ENCOUNTER; }

    public static PredatorOrigin byName(String name) {
        try { return valueOf(name); } catch (IllegalArgumentException e) { return NATURAL; }
    }
}
