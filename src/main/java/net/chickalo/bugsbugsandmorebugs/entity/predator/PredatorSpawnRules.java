package net.chickalo.bugsbugsandmorebugs.entity.predator;

import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorLairs;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Natural-spawn rules. Only NATURAL / CHUNK_GENERATION spawns are filtered here; lairs, structure encounters, spawners,
 * eggs and commands are distinguished by {@link net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorOrigin}
 * and handled by their own systems.
 *
 * There is no fixed upper Y limit any more: Rhyolite rises into elevated terrain and some cave biomes reach the surface.
 * Instead a natural spawn needs ALL of:
 *  1. the Elsewhere dimension;
 *  2. biome identity: the species' habitat tag, and not {@code #predator_excluded} (Lantern Meadows stays peaceful);
 *  3. burial: zero sky light at the position AND a species minimum depth below the WORLD_SURFACE heightmap;
 *  4. darkness (species that need it) via {@link Monster#isDarkEnoughToSpawn};
 *  5. strictly above the Sundering Horizon (Y >= -58);
 *  6. outside occupied Myrmid territory plus a 16-block buffer; shared and species density caps;
 *  7. the species microhabitat (substrate, walls, water body...) checked by the caller.
 */
public final class PredatorSpawnRules {
    private PredatorSpawnRules() {}

    public static final int SCHIST_BOTTOM = PredatorLairs.SUNDERING_TOP + 2; // -58: one clear block above the band

    public static boolean isSchist(BlockPos pos) { return pos.getY() < 0; }

    public static boolean inElsewhere(ServerLevelAccessor level) {
        return level.getLevel().dimension().equals(ModDimensions.ELSEWHEREDIM_LEVEL_KEY);
    }

    public static boolean isNatural(EntitySpawnReason reason) {
        return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
    }

    @SafeVarargs
    public static boolean inHabitat(ServerLevelAccessor level, BlockPos pos, TagKey<Biome>... habitats) {
        Holder<Biome> biome = level.getBiome(pos);
        if (biome.is(PredatorTags.PREDATOR_EXCLUDED)) return false;
        for (TagKey<Biome> tag : habitats) if (biome.is(tag)) return true;
        return false;
    }

    /** Buried: no sky light reaches the spot, and it is at least {@code minDepth} below the local surface. */
    public static boolean buried(ServerLevelAccessor level, BlockPos pos, int minDepth) {
        if (level.getBrightness(LightLayer.SKY, pos) > 0) return false;
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - pos.getY() >= minDepth;
    }

    /** Common gate for natural spawns. Returns true immediately for every non-natural reason. */
    @SafeVarargs
    public static boolean commonNatural(ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random,
                                        boolean needsDarkness, int minDepth, TagKey<Biome>... habitats) {
        if (!isNatural(reason)) return true;
        if (!inElsewhere(level)) return false;
        if (pos.getY() < SCHIST_BOTTOM) return false;
        if (!inHabitat(level, pos, habitats)) return false;
        if (!buried(level, pos, minDepth)) return false;
        if (needsDarkness && !Monster.isDarkEnoughToSpawn(level, pos, random)) return false;
        ServerLevel server = level.getLevel();
        if (!outsideMyrmidTerritory(server, pos, PredatorTuning.MYRMID_BUFFER)) return false;
        return sharedDensityOk(server, pos);
    }

    /** True when the position is outside every occupied Myrmid settlement (plus an optional buffer). */
    public static boolean outsideMyrmidTerritory(ServerLevel level, BlockPos pos, int buffer) {
        return MyrmidTerritoryIndex.occupiedColonyAt(level, pos, buffer) == null;
    }

    public static boolean sharedDensityOk(ServerLevel level, BlockPos pos) {
        int r = PredatorTuning.SHARED_DENSITY_RADIUS;
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(r),
                e -> e.getType().builtInRegistryHolder().is(PredatorTags.PREDATORS)).size() < PredatorTuning.SHARED_DENSITY_CAP;
    }

    public static boolean speciesDensityOk(ServerLevelAccessor level, BlockPos pos, EntityType<?> type, int radius, int cap) {
        return level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(radius), e -> e.getType() == type).size() < cap;
    }

    public static boolean sturdyFloor(ServerLevelAccessor level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && level.getFluidState(pos).isEmpty();
    }

    /**
     * Myrmid settlement protection for EVERY natural hostile spawn (called from the NaturalSpawner mixin):
     * Elsewhere only, occupied colonies only, connected-Scentnode territory, no buffer, and entity types in
     * {@code #ignores_myrmid_spawn_protection} are never blocked. Spawners/structures/eggs never reach this.
     */
    public static boolean suppressHostileSpawn(ServerLevel level, BlockPos pos, Mob mob) {
        if (!MyrmidTerritoryIndex.indexed(level)) return false;
        if (mob.getType().builtInRegistryHolder().is(PredatorTags.IGNORES_MYRMID_SPAWN_PROTECTION)) return false;
        return MyrmidTerritoryIndex.occupiedColonyAt(level, pos, 0) != null;
    }
}
