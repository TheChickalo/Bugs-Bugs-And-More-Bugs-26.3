package net.chickalo.bugsbugsandmorebugs.underground;

import java.util.function.Function;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.underground.block.EnrichedLoamBlock;
import net.chickalo.bugsbugsandmorebugs.underground.block.GlowwormLanternBlock;
import net.chickalo.bugsbugsandmorebugs.underground.block.RopeBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

/** Blocks owned by this package. Chitin Tiles/slab/stairs are built from the new Chitin item (Revision 2). */
public final class UndergroundBlocks {
    private UndergroundBlocks() {}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path); }

    public static final Block ENRICHED_LOAM = registerBlock("enriched_loam",
            p -> new EnrichedLoamBlock(p.strength(0.6F).sound(SoundType.ROOTED_DIRT).randomTicks()));

    public static final Block CLIMBING_ROPE = registerBlock("climbing_rope",
            p -> new RopeBlock(RopeBlock.RopeSettings.PLAIN, p.noCollision().noOcclusion().instabreak().sound(SoundType.WOOL)));
    public static final Block LUMINOUS_CLIMBING_ROPE = registerBlock("luminous_climbing_rope",
            p -> new RopeBlock(RopeBlock.RopeSettings.LUMINOUS, p.noCollision().noOcclusion().instabreak().sound(SoundType.WOOL).lightLevel(s -> 7)));

    public static final Block GLOWWORM_LANTERN = registerBlock("glowworm_lantern",
            p -> new GlowwormLanternBlock(p.noOcclusion().strength(3.5F).sound(SoundType.LANTERN).lightLevel(s -> 13)));

    public static final Block CHITIN_TILES = registerBlock("chitin_tiles",
            p -> new Block(p.strength(2.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block CHITIN_TILE_SLAB = registerBlock("chitin_tile_slab",
            p -> new SlabBlock(p.strength(2.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block CHITIN_TILE_STAIRS = registerBlock("chitin_tile_stairs",
            p -> new StairBlock(CHITIN_TILES_STATE(), p.strength(2.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final Block ISOPOD_PLATING = registerBlock("isopod_plating",
            p -> new Block(p.strength(2.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    // StairBlock needs a base BlockState at construction time; CHITIN_TILES is registered first above,
    // so its default state is already available when CHITIN_TILE_STAIRS is built.
    private static net.minecraft.world.level.block.state.BlockState CHITIN_TILES_STATE() { return CHITIN_TILES.defaultBlockState(); }

    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> function) {
        Block block = function.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name))));
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        Registry.register(BuiltInRegistries.ITEM, id(name), new BlockItem(block,
                new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, id(name)))));
        return block;
    }

    public static void registerUndergroundBlocks() {
        BugsBugsAndMoreBugs.LOGGER.info("Registering underground passive-ecosystem blocks for " + BugsBugsAndMoreBugs.MOD_ID);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
            output.accept(ENRICHED_LOAM);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.accept(CLIMBING_ROPE);
            output.accept(LUMINOUS_CLIMBING_ROPE);
            output.accept(GLOWWORM_LANTERN);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> {
            output.accept(CHITIN_TILES);
            output.accept(CHITIN_TILE_SLAB);
            output.accept(CHITIN_TILE_STAIRS);
            output.accept(ISOPOD_PLATING);
        });
    }
}
