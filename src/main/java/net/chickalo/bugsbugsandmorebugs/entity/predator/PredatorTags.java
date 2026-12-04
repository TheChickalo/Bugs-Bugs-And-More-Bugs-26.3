package net.chickalo.bugsbugsandmorebugs.entity.predator;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/** Every gameplay list is a data-pack tag so modpacks (and the passive ecosystem package) can extend it. */
public final class PredatorTags {
    private PredatorTags() {}

    private static TagKey<EntityType<?>> entity(String path) { return TagKey.create(Registries.ENTITY_TYPE, PredatorContent.id(path)); }
    private static TagKey<Block> block(String path) { return TagKey.create(Registries.BLOCK, PredatorContent.id(path)); }
    private static TagKey<Item> item(String path) { return TagKey.create(Registries.ITEM, PredatorContent.id(path)); }
    private static TagKey<Biome> biome(String path) { return TagKey.create(Registries.BIOME, PredatorContent.id(path)); }

    /** All hostile predators in this package; used by the shared density cap. */
    public static final TagKey<EntityType<?>> PREDATORS = entity("predators");
    public static final TagKey<EntityType<?>> CENTIPEDE_PREY = entity("predator_prey/cave_centipede");
    public static final TagKey<EntityType<?>> SPIDER_PREY = entity("predator_prey/burrow_spider");
    public static final TagKey<EntityType<?>> WHIP_SCORPION_PREY = entity("predator_prey/giant_whip_scorpion");
    public static final TagKey<EntityType<?>> DIVING_BEETLE_PREY = entity("predator_prey/giant_diving_beetle");
    public static final TagKey<EntityType<?>> ANTLION_PREY = entity("predator_prey/antlion_larva");
    /** Never hunted, never targeted unprovoked (Myrmids, tamed/named animals are handled in code). */
    public static final TagKey<EntityType<?>> PREDATOR_SAFE = entity("predator_safe");
    /** Hostile types that keep spawning naturally inside occupied Myrmid settlements (empty by default). */
    public static final TagKey<EntityType<?>> IGNORES_MYRMID_SPAWN_PROTECTION = entity("ignores_myrmid_spawn_protection");

    public static final TagKey<Block> BURROWABLE_SOIL = block("burrowable_soil");
    public static final TagKey<Block> ANTLION_SEDIMENT = block("antlion_sediment");

    public static final TagKey<Item> SILK_HARVESTING_TOOLS = item("silk_harvesting_tools");
    public static final TagKey<Item> PREDATOR_FANGS = item("predator_fangs");

    public static final TagKey<Biome> CENTIPEDE_HABITAT = biome("predator_habitat/cave_centipede");
    public static final TagKey<Biome> SPIDER_HABITAT = biome("predator_habitat/burrow_spider");
    public static final TagKey<Biome> WHIP_SCORPION_HABITAT = biome("predator_habitat/giant_whip_scorpion");
    public static final TagKey<Biome> WHIP_SCORPION_RARE_HABITAT = biome("predator_habitat/giant_whip_scorpion_rare");
    public static final TagKey<Biome> DIVING_BEETLE_HABITAT = biome("predator_habitat/giant_diving_beetle");
    public static final TagKey<Biome> ANTLION_HABITAT = biome("predator_habitat/antlion");
    /** Never receives natural predator spawns (Lantern Meadows, Eclogite Depths). */
    public static final TagKey<Biome> PREDATOR_EXCLUDED = biome("predator_excluded");
}
