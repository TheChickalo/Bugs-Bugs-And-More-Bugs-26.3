package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomes;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TitanRhinoBeetleContent {
    public static Identifier id(String name) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name); }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("titan_rhino_beetle"));
    public static final EntityType<TitanRhinoBeetleEntity> BEETLE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("titan_rhino_beetle"),
        FabricEntityType.Builder.createMob(TitanRhinoBeetleEntity::new, MobCategory.CREATURE,
            builder -> builder.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TitanRhinoBeetleEntity::canSpawn))
            .sized(2.25F, 2.2F).build(KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("titan_rhino_beetle_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("titan_rhino_beetle_spawn_egg"),
        new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(BEETLE)));
    public static void register() {
        FabricDefaultAttributeRegistry.register(BEETLE, TitanRhinoBeetleEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        BiomeModifications.addSpawn(context -> context.canGenerateIn(ModDimensions.ELSEWHEREDIM_KEY) &&
            (context.getBiomeKey().equals(ModBiomes.PERSIMMON_WOODLANDS) || context.getBiomeKey().equals(ModBiomes.GOLDEN_MEADOWS)
             || context.getBiomeKey().equals(ModBiomes.MAPLE_FOREST) || context.getBiomeKey().equals(ModBiomes.SPARSE_GINKGO_WOODLAND)),
            MobCategory.CREATURE, BEETLE, 4, 1, 1);
    }
}
