package net.chickalo.bugsbugsandmorebugs.underground;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/** Data-pack tags that drive the passive ecosystem; all lists are editable without code. */
public final class UndergroundTags {
    private UndergroundTags() {}
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path); }
    private static TagKey<Item> item(String p) { return TagKey.create(Registries.ITEM, id(p)); }
    private static TagKey<Block> block(String p) { return TagKey.create(Registries.BLOCK, id(p)); }
    private static TagKey<EntityType<?>> entity(String p) { return TagKey.create(Registries.ENTITY_TYPE, id(p)); }
    private static TagKey<Biome> biome(String p) { return TagKey.create(Registries.BIOME, id(p)); }

    // items
    public static final TagKey<Item> BAIT = item("bait");
    public static final TagKey<Item> CAVE_SNAIL_FOOD = item("cave_snail_food");
    public static final TagKey<Item> GLOWWORM_FOOD = item("glowworm_food");
    public static final TagKey<Item> SPRINGTAIL_FOOD = item("springtail_food");
    public static final TagKey<Item> MILLIPEDE_FOOD = item("millipede_food");
    public static final TagKey<Item> ISOPOD_FOOD = item("isopod_food");
    public static final TagKey<Item> REPAIRS_CHITIN = item("repairs_chitin_equipment");
    public static final TagKey<Item> REPAIRS_ISOPOD = item("repairs_isopod_equipment");

    // blocks
    public static final TagKey<Block> ROPES = block("ropes");
    public static final TagKey<Block> CAVE_SNAIL_GRAZING = block("cave_snail_grazing");
    public static final TagKey<Block> CAVE_SNAIL_SLIME_SURFACES = block("cave_snail_slime_surfaces");
    public static final TagKey<Block> GLOWWORM_CEILINGS = block("glowworm_ceilings");
    public static final TagKey<Block> MILLIPEDE_LITTER = block("millipede_litter");
    public static final TagKey<Block> MILLIPEDE_ENRICHABLE = block("millipede_enrichable");
    public static final TagKey<Block> CAVE_FLOOR_SOILS = block("cave_floor_soils");
    public static final TagKey<Block> APHID_HOST_PLANTS = block("aphid_host_plants");

    // entities
    public static final TagKey<EntityType<?>> SPRINGTAIL_PREDATORS = entity("springtail_predators");
    public static final TagKey<EntityType<?>> ISOPOD_PREDATORS = entity("isopod_predators");
    public static final TagKey<EntityType<?>> GLOWWORM_THREATS = entity("glowworm_threats");
    public static final TagKey<EntityType<?>> REPELLED_BY_SALVE = entity("repelled_by_salve");

    // biomes (pending biomes are optional entries in the JSON)
    public static final TagKey<Biome> CAVE_SNAIL_HABITAT = biome("underground_habitat/cave_snail");
    public static final TagKey<Biome> GLOWWORM_HABITAT = biome("underground_habitat/glowworm");
    public static final TagKey<Biome> GLOWWORM_STRONGHOLD = biome("underground_habitat/glowworm_stronghold");
    public static final TagKey<Biome> SPRINGTAIL_HABITAT = biome("underground_habitat/giant_springtail");
    public static final TagKey<Biome> ISOPOD_HABITAT = biome("underground_habitat/cave_isopod");
    public static final TagKey<Biome> MILLIPEDE_HABITAT = biome("underground_habitat/giant_millipede");
    public static final TagKey<Biome> APHID_HABITAT = biome("underground_habitat/aphid");
    public static final TagKey<Biome> HUMID_CAVES = biome("underground_habitat/humid_caves");
}
