package net.chickalo.bugsbugsandmorebugs.entity.glowworm;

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

/** REAL IMPLEMENTATION, replacing the "SCAFFOLD" version -- see {@link GlowwormEntity}'s class comment. */
public final class GlowwormContent {
    public static Identifier id(String name) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name); }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("glowworm"));
    public static final EntityType<GlowwormEntity> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("glowworm"),
            EntityType.Builder.of(GlowwormEntity::new, MobCategory.AMBIENT).sized(0.3F, 0.2F).eyeHeight(0.1F).clientTrackingRange(6).build(KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("glowworm_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("glowworm_spawn_egg"),
            new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(ENTITY)));

    private GlowwormContent() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(ENTITY, GlowwormEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        SpawnPlacements.register(ENTITY, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GlowwormEntity::canSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.tag(UndergroundTags.GLOWWORM_STRONGHOLD), MobCategory.AMBIENT, ENTITY, 40, 2, 5);
        BiomeModifications.addSpawn(BiomeSelectors.tag(UndergroundTags.GLOWWORM_HABITAT), MobCategory.AMBIENT, ENTITY, 12, 1, 3);
    }
}
