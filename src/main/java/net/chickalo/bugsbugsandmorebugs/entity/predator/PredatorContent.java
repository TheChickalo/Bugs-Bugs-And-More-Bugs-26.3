package net.chickalo.bugsbugsandmorebugs.entity.predator;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.AntlionPitBlock;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.fabricmc.fabric.api.registry.LandPathTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * Registration entry point for the underground predator package. Call {@link #register()} from
 * {@code BugsBugsAndMoreBugs#onInitialize} after the existing content registrations.
 */
public final class PredatorContent {
    private PredatorContent() {}

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path); }
    private static ResourceKey<EntityType<?>> key(String path) { return ResourceKey.create(Registries.ENTITY_TYPE, id(path)); }

    public static final EntityType<CaveCentipedeEntity> CAVE_CENTIPEDE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("cave_centipede"),
        FabricEntityType.Builder.createMob(CaveCentipedeEntity::new, MobCategory.MONSTER,
                b -> b.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CaveCentipedeEntity::canSpawn))
            .sized(0.9F, 0.35F).eyeHeight(0.25F).clientTrackingRange(8).build(key("cave_centipede")));

    public static final EntityType<BurrowSpiderEntity> BURROW_SPIDER = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("burrow_spider"),
        FabricEntityType.Builder.createMob(BurrowSpiderEntity::new, MobCategory.MONSTER,
                b -> b.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BurrowSpiderEntity::canSpawn))
            .sized(0.9F, 0.55F).eyeHeight(0.4F).clientTrackingRange(8).build(key("burrow_spider")));

    public static final EntityType<GiantWhipScorpionEntity> GIANT_WHIP_SCORPION = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("giant_whip_scorpion"),
        FabricEntityType.Builder.createMob(GiantWhipScorpionEntity::new, MobCategory.MONSTER,
                b -> b.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GiantWhipScorpionEntity::canSpawn))
            .sized(1.2F, 0.4F).eyeHeight(0.3F).clientTrackingRange(10).build(key("giant_whip_scorpion")));

    public static final EntityType<GiantDivingBeetleEntity> GIANT_DIVING_BEETLE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("giant_diving_beetle"),
        FabricEntityType.Builder.createMob(GiantDivingBeetleEntity::new, MobCategory.MONSTER,
                b -> b.spawnPlacement(SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, GiantDivingBeetleEntity::canSpawn))
            .sized(0.9F, 0.45F).eyeHeight(0.3F).clientTrackingRange(8).build(key("giant_diving_beetle")));

    public static final EntityType<AntlionLarvaEntity> ANTLION_LARVA = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("antlion_larva"),
        FabricEntityType.Builder.createMob(AntlionLarvaEntity::new, MobCategory.MONSTER,
                b -> b.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AntlionLarvaEntity::canSpawn))
            .sized(0.6F, 0.4F).eyeHeight(0.25F).clientTrackingRange(8).build(key("antlion_larva")));

    public static final EntityType<AntlionEntity> ANTLION = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("antlion"),
        FabricEntityType.Builder.createMob(AntlionEntity::new, MobCategory.AMBIENT, b -> b.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) -> PredatorSpawnRules.sturdyFloor(level, pos) && PredatorSpawnRules.commonNatural(level, reason, pos, random, false, 10, PredatorTags.ANTLION_HABITAT) && PredatorSpawnRules.speciesDensityOk(level, pos, type, 24, 2)))
            .sized(0.6F, 0.3F).eyeHeight(0.2F).clientTrackingRange(8).build(key("antlion")));

    private static Item egg(String name, EntityType<?> type) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, id(name + "_spawn_egg"));
        return Registry.register(BuiltInRegistries.ITEM, k, new SpawnEggItem(new Item.Properties().setId(k).spawnEgg(type)));
    }

    public static final Item CAVE_CENTIPEDE_EGG = egg("cave_centipede", CAVE_CENTIPEDE);
    public static final Item BURROW_SPIDER_EGG = egg("burrow_spider", BURROW_SPIDER);
    public static final Item GIANT_WHIP_SCORPION_EGG = egg("giant_whip_scorpion", GIANT_WHIP_SCORPION);
    public static final Item GIANT_DIVING_BEETLE_EGG = egg("giant_diving_beetle", GIANT_DIVING_BEETLE);
    public static final Item ANTLION_LARVA_EGG = egg("antlion_larva", ANTLION_LARVA);
    public static final Item ANTLION_EGG = egg("antlion", ANTLION);

    public static void register() {
        PredatorBlocks.register();
        PredatorItems.register();
        SharedMaterialDrops.register();

        FabricDefaultAttributeRegistry.register(CAVE_CENTIPEDE, AbstractPredator.attributesFor(PredatorTuning.CENTIPEDE_RHYOLITE));
        FabricDefaultAttributeRegistry.register(BURROW_SPIDER, AbstractPredator.attributesFor(PredatorTuning.BURROW_SPIDER));
        FabricDefaultAttributeRegistry.register(GIANT_WHIP_SCORPION, AbstractPredator.attributesFor(PredatorTuning.WHIP_SCORPION));
        FabricDefaultAttributeRegistry.register(GIANT_DIVING_BEETLE, AbstractPredator.attributesFor(PredatorTuning.DIVING_BEETLE));
        FabricDefaultAttributeRegistry.register(ANTLION_LARVA, AbstractPredator.attributesFor(PredatorTuning.ANTLION_LARVA));
        FabricDefaultAttributeRegistry.register(ANTLION, AntlionEntity.createAttributes());

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> {
            out.accept(CAVE_CENTIPEDE_EGG); out.accept(BURROW_SPIDER_EGG); out.accept(GIANT_WHIP_SCORPION_EGG);
            out.accept(GIANT_DIVING_BEETLE_EGG); out.accept(ANTLION_LARVA_EGG); out.accept(ANTLION_EGG);
        });

        // Natural spawns: biome tags (optional entries for biomes that do not exist yet) + per-species canSpawn checks.
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.CENTIPEDE_HABITAT), MobCategory.MONSTER, CAVE_CENTIPEDE, 60, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.SPIDER_HABITAT), MobCategory.MONSTER, BURROW_SPIDER, 40, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.WHIP_SCORPION_HABITAT), MobCategory.MONSTER, GIANT_WHIP_SCORPION, 25, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.WHIP_SCORPION_RARE_HABITAT), MobCategory.MONSTER, GIANT_WHIP_SCORPION, 6, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.DIVING_BEETLE_HABITAT), MobCategory.MONSTER, GIANT_DIVING_BEETLE, 30, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.ANTLION_HABITAT), MobCategory.MONSTER, ANTLION_LARVA, 35, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(PredatorTags.ANTLION_HABITAT), MobCategory.AMBIENT, ANTLION, 3, 1, 1);

        // Myrmids (and other land mobs) treat occupied pit centres as damaging and avoid the slopes when they can.
        LandPathTypeRegistry.register(PredatorBlocks.ANTLION_PIT, (state, neighbor) -> {
            boolean center = state.getValue(AntlionPitBlock.PART) == AntlionPitBlock.Part.CENTER;
            if (center && state.getValue(AntlionPitBlock.OCCUPIED)) return neighbor ? PathType.DAMAGING_IN_NEIGHBOR : PathType.DAMAGING;
            return neighbor ? null : PathType.DAMAGING_IN_NEIGHBOR;
        });
    }
}
