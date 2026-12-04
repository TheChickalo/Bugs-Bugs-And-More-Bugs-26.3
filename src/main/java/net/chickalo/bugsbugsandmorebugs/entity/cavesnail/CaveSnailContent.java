package net.chickalo.bugsbugsandmorebugs.entity.cavesnail;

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
 * REAL IMPLEMENTATION, replacing the "SCAFFOLD (requires Java implementation and compilation)"
 * version. The real {@code FabricEntityType.Builder.createMob(...)} in this project's Fabric API
 * version takes no spawn-placement lambda argument -- {@link SpawnPlacements#register} is the real,
 * separate call for that, used here instead. Biome entries use the data-driven
 * {@link UndergroundTags#CAVE_SNAIL_HABITAT} tag rather than four separate hardcoded, sometimes
 * not-yet-existing biome IDs, so this keeps working however the datapack's biome tag is populated.
 */
public final class CaveSnailContent {
    public static Identifier id(String name) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name); }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("cave_snail"));
    public static final EntityType<CaveSnailEntity> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("cave_snail"),
            EntityType.Builder.of(CaveSnailEntity::new, MobCategory.AMBIENT).sized(0.77F, 0.85F).eyeHeight(0.4F).clientTrackingRange(8).build(KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("cave_snail_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("cave_snail_spawn_egg"),
            new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(ENTITY)));

    private CaveSnailContent() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(ENTITY, CaveSnailEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        SpawnPlacements.register(ENTITY, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CaveSnailEntity::canSpawnCaveSnail);
        BiomeModifications.addSpawn(BiomeSelectors.tag(UndergroundTags.CAVE_SNAIL_HABITAT), MobCategory.AMBIENT, ENTITY, 10, 1, 3);
    }
}
