package net.chickalo.bugsbugsandmorebugs.entity.millipede;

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

/** REAL IMPLEMENTATION, replacing the "SCAFFOLD" version -- see {@link GiantMillipedeEntity}'s class comment. */
public final class GiantMillipedeContent {
    public static Identifier id(String name) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name); }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("giant_millipede"));
    public static final EntityType<GiantMillipedeEntity> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("giant_millipede"),
            EntityType.Builder.of(GiantMillipedeEntity::new, MobCategory.AMBIENT).sized(1.2F, 0.45F).eyeHeight(0.25F).clientTrackingRange(8).build(KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("giant_millipede_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("giant_millipede_spawn_egg"),
            new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(ENTITY)));

    private GiantMillipedeContent() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(ENTITY, GiantMillipedeEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        SpawnPlacements.register(ENTITY, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GiantMillipedeEntity::canSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.tag(UndergroundTags.MILLIPEDE_HABITAT), MobCategory.AMBIENT, ENTITY, 12, 1, 2);
    }
}
