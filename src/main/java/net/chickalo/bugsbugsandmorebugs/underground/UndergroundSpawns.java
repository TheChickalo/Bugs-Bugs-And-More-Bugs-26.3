package net.chickalo.bugsbugsandmorebugs.underground;

import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent;
import net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Revision 2 #6: natural Aphid spawning in suitable underground vegetation, on top of the Myrmid
 * pasture placement AphidEntity already has, WITHOUT a second registration of the entity type
 * (AphidContent.APHID is reused as-is). Also the population-density cap that keeps it from growing
 * without bound -- AphidEntity has no breeding of its own (it extends PathfinderMob, not Animal), so
 * the only uncontrolled-growth vector is spawn density, which this caps directly.
 *
 * NOTE: Cave Snail, Glowworm, Giant Springtail, Cave Isopod, and Giant Millipede each self-register
 * their own SpawnPlacements + BiomeModifications inside their own {@code *Content.register()} method
 * (package net.chickalo.bugsbugsandmorebugs.entity.{cavesnail,glowworm,springtail,caveisopod,millipede}),
 * matching the convention already used by the pre-existing CaveBeetleContent. This file only ever
 * owned the Aphid spawn, so it is not duplicated here.
 */
public final class UndergroundSpawns {
    private UndergroundSpawns() {}

    public static void registerUndergroundSpawns() {
        SpawnPlacements.register(AphidContent.APHID, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                UndergroundSpawns::canSpawnAphid);
        BiomeModifications.addSpawn(BiomeSelectors.tag(UndergroundTags.APHID_HABITAT), MobCategory.CREATURE, AphidContent.APHID,
                8, 1, 2);
    }

    private static boolean canSpawnAphid(net.minecraft.world.entity.EntityType<AphidEntity> type, ServerLevelAccessor level,
                                          net.minecraft.world.entity.EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).is(UndergroundTags.APHID_HOST_PLANTS)) return false;
        if (!level.getBlockState(pos).isAir()) return false;
        if (level.getRawBrightness(pos, 0) > 7) return false; // underground vegetation, not open daylight meadow
        AABB area = new AABB(pos).inflate(UndergroundTuning.APHID_LOCAL_RADIUS);
        int nearby = level.getEntitiesOfClass(AphidEntity.class, area).size();
        return nearby < UndergroundTuning.APHID_LOCAL_CAP;
    }
}
