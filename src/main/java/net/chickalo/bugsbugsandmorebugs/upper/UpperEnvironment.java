package net.chickalo.bugsbugsandmorebugs.upper;

import java.util.*;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveClusterBlock;

public final class UpperEnvironment {
    public static final String NS = "bugsbugsandmorebugs";
    static final ResourceKey<LootTable> FOSSIL_LOOT = ResourceKey.create(Registries.LOOT_TABLE, id("archaeology/elsewhere_fossils"));
    private static final List<String> FOSSILS = List.of(
            "fossilized_trilobite", "fossilized_wing", "fossilized_mandible", "fossilized_exoskeleton",
            "relict_silverfish_fossil", "ancient_myrmid_impression", "unidentified_fossil");
    private static final Map<String,Block> BLOCKS = new LinkedHashMap<>();
    private UpperEnvironment() {}
    public static Identifier id(String s) { return Identifier.fromNamespaceAndPath(NS,s); }
    public static Block block(String name) { return Objects.requireNonNull(BLOCKS.get(name),name); }
    private static void add(String name, Function<BlockBehaviour.Properties,Block> factory) {
        Block b = factory.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,id(name))));
        Registry.register(BuiltInRegistries.BLOCK,id(name),b);
        Item.Properties item = new Item.Properties().useBlockDescriptionPrefix()
                .setId(ResourceKey.create(Registries.ITEM, id(name)));
        Registry.register(BuiltInRegistries.ITEM, id(name), b instanceof UpperDecor.Lotus
                ? new PlaceOnWaterBlockItem(b, item) : new BlockItem(b, item));
        BLOCKS.put(name,b);
    }
    private static void registerFossilHost(String name, Block host) {
        add(name, ignored -> new FossilBearingBlock(host, BlockBehaviour.Properties.ofFullCopy(host)
                .setId(ResourceKey.create(Registries.BLOCK, id(name))).noLootTable()));
        ((FabricBlockEntityType) BlockEntityTypes.BRUSHABLE_BLOCK).addValidBlock(block(name));
    }

    private static BlockBehaviour.Properties crystalProperties(BlockBehaviour.Properties properties) {
        return properties.noOcclusion().strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE);
    }

    public static void register() {
        add("schist_spire",p -> new UpperDecor.Spire(p.noOcclusion().strength(1.5F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
        add("schist_fragments",p -> new UpperDecor.Floor(p.noCollision().noOcclusion().strength(0.2F).sound(SoundType.STONE),2));
        for (String color : List.of("pale","green","rust")) add(color+"_mineral_crust",p -> new UpperDecor.Crust(p.noCollision().noOcclusion().strength(0.6F).sound(SoundType.STONE)));
        add("geothermal_vent",p -> new UpperDecor.Vent(p.strength(2F).requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s->s.getValue(UpperDecor.Vent.ACTIVE)?5:0)));
        for (String color : List.of("cream","ochre","rust")) add(color+"_mineral_sediment",p -> new Block(p.strength(0.6F).sound(SoundType.GRAVEL)));
        registerFossilHost("fossil_bearing_rhyolite", ModBlocks.RHYOLITE);
        registerFossilHost("fossil_bearing_schist", ModBlocks.SCHIST);
        registerFossilHost("fossil_bearing_sediment", block("cream_mineral_sediment"));
        List<Item> discoveries = new ArrayList<>();
        for (String fossil : FOSSILS) {
            discoveries.add(Registry.register(BuiltInRegistries.ITEM, id(fossil),
                    new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(fossil))))));
        }
        add("amber_nodule",p -> new UpperDecor.Nodule(p.noCollision().noOcclusion().strength(0.8F).sound(SoundType.STONE)));
        add("amber_bearing_rhyolite",p -> new Block(p.strength(3F,6F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
        add("submerged_roots",p -> new UpperDecor.LegacyRoots(p.noOcclusion().strength(0.2F).sound(SoundType.MANGROVE_ROOTS)));
        add("exposed_submerged_roots",p -> new UpperDecor.Roots(p.noOcclusion().strength(0.2F).sound(SoundType.MANGROVE_ROOTS)));
        add("cave_reed",p -> new UpperDecor.Floor(p.noCollision().noOcclusion().instabreak().sound(SoundType.GRASS),14));
        add("tall_cave_reed",p -> new UpperDecor.Reed(p.noCollision().noOcclusion().instabreak().sound(SoundType.GRASS)));
        for (String name : List.of("cave_lotus","pale_blue_cave_lotus","cream_cave_lotus")) add(name,p -> new UpperDecor.Lotus(p.noCollision().noOcclusion().instabreak().sound(SoundType.GRASS).randomTicks()));
        for (String name : List.of("pale_fungus","pale_fungus_cluster")) add(name,p -> new CaveClusterBlock(p.noCollision().noOcclusion().instabreak().sound(SoundType.FUNGUS)));
        for (String name : List.of("pale_fungus_cap","pale_fungus_stem")) add(name,p -> new HugeMushroomBlock(p.strength(0.3F).sound(SoundType.WOOD)));
        for (String name : List.of("fossil_impression","fossil_impression_rare","myrmid_geode_lining")) add(name,p -> new Block(p.strength(1.5F,6F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
        add("myrmid_geode_crystal_0", p -> new UpperDecor.GeodeCrystal(crystalProperties(p), 1.7, 14.3, 13));
        add("myrmid_geode_crystal_1", p -> new UpperDecor.GeodeCrystal(crystalProperties(p), 0.8, 15.2, 15));
        add("myrmid_geode_crystal_2", p -> new UpperDecor.GeodeCrystal(crystalProperties(p), 0.8, 15.2, 9));
        Registry.register(BuiltInRegistries.ITEM,id("fossil_fragment"),new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id("fossil_fragment")))));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(out -> {
            BLOCKS.forEach((name, block) -> {
                if (!name.startsWith("fossil_impression")) out.accept(block);
            });
            discoveries.forEach(out::accept);
        });
        Registry.register(BuiltInRegistries.FEATURE_TYPE,id("upper_decor"),UpperDecorFeature.CODEC);
    }
}
