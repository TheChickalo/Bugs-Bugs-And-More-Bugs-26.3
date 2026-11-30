package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * Functional definition of a Myrmid room. Which blocks count as a room's functional infrastructure is data:
 * the {@code fixtures} block tag ({@code data/bugsbugsandmorebugs/tags/block/myrmid_room/<id>.json}), so datapacks
 * and other mods can add fixtures without code. Thresholds live here and are deliberately small: recognition is
 * driven by infrastructure and accessible space, never by dimensions, materials or lighting.
 *
 * @param id            stable identifier, also used in persistence
 * @param fixtures      block tag of the room's functional blocks
 * @param access        where a Myrmid stands to use a fixture
 * @param slotsPerFixture capacity contributed by each accessible fixture (0 for gathering-space rooms)
 * @param minFixtures   accessible fixtures needed when this is the chamber's dominant function
 * @param standalone    fixtures needed to form a separate room inside a chamber dominated by another function;
 *                      fewer become auxiliary fixtures of that room (e.g. a nursery's supply crates)
 * @param minFloor      walkable floor cells required in the chamber
 * @param capacity      how capacity is calculated
 * @param needsCeiling  the chamber must be roofed (underground) — used by pastures so open meadows don't qualify
 * @param infrastructure optional block tag of supporting infrastructure the room also needs (null = none)
 * @param minInfrastructure accessible infrastructure blocks required in the chamber
 */
public record MyrmidRoomType(String id, TagKey<Block> fixtures, Access access, int slotsPerFixture, int minFixtures,
                             int standalone, int minFloor, Capacity capacity, boolean needsCeiling,
                             TagKey<Block> infrastructure, int minInfrastructure) {
    public MyrmidRoomType(String id, TagKey<Block> fixtures, Access access, int slotsPerFixture, int minFixtures,
                          int standalone, int minFloor, Capacity capacity, boolean needsCeiling) {
        this(id, fixtures, access, slotsPerFixture, minFixtures, standalone, minFloor, capacity, needsCeiling, null, 0);
    }

    public enum Access {
        /** Stand on a horizontally adjacent walkable cell (crates, beds of fungus, brood bedding). */
        ADJACENT,
        /** Stand on the fixture if it is low enough, otherwise beside it (mats, nest bedding, forage). */
        ON_OR_ADJACENT
    }

    public enum Capacity {
        /** accessible fixtures x slotsPerFixture */
        PER_FIXTURE,
        /** walkable floor within {@link MyrmidChamberAnalyzer#GATHER_RADIUS} of the fixture, halved (Scent Chamber) */
        GATHERING_SPACE
    }

    public String displayName() { return id.replace('_', ' '); }
}
