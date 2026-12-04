package net.chickalo.bugsbugsandmorebugs.entity.caveisopod;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * REAL IMPLEMENTATION, replacing the "SCAFFOLD" version. The manifest's own
 * "UNDERGROUND_WATER_CREATURE" category is not a real vanilla {@link MobCategory} (no such constant
 * exists, and this mod registers no custom one) -- {@code WATER_CREATURE} is used here as the closest
 * real equivalent for a passive, water-tolerant spawn-cap bucket; noted in the compatibility report.
 */
public final class CaveIsopodContent {
    public static Identifier id(String name) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name); }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("cave_isopod"));
    public static final EntityType<CaveIsopodEntity> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("cave_isopod"),
            EntityType.Builder.of(CaveIsopodEntity::new, MobCategory.WATER_CREATURE).sized(0.85F, 0.4F).eyeHeight(0.2F).clientTrackingRange(8).build(KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("cave_isopod_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("cave_isopod_spawn_egg"),
            new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(ENTITY)));

    private CaveIsopodContent() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(ENTITY, CaveIsopodEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        SpawnPlacements.register(ENTITY, SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR_WG, CaveIsopodEntity::canSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.tag(UndergroundTags.ISOPOD_HABITAT), MobCategory.WATER_CREATURE, ENTITY, 16, 1, 3);
    }
}
