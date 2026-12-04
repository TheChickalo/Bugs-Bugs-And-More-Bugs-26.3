package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.Set;
import java.util.function.Function;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Burrow, pit and component blocks. Block items are registered in {@link PredatorItems}. */
public final class PredatorBlocks {
    private PredatorBlocks() {}

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, PredatorContent.id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(BlockBehaviour.Properties.of().setId(key)));
    }

    public static final Block SPIDER_BURROW = register("spider_burrow", p -> new SpiderBurrowBlock(p.mapColor(MapColor.DIRT)
        .strength(0.6F).sound(SoundType.ROOTED_DIRT).randomTicks()));
    public static final Block SILK_TRIPLINE = register("silk_tripline", p -> new SilkTriplineBlock(p.mapColor(MapColor.WOOL)
        .noCollision().noOcclusion().instabreak().sound(SoundType.WOOL).pushReaction(PushReaction.POPPED)));
    public static final Block ANTLION_PIT = register("antlion_pit", p -> new AntlionPitBlock(p.mapColor(MapColor.SAND)
        .strength(0.5F).sound(SoundType.SAND).noOcclusion()));
    public static final Block ANTLION_COCOON = register("antlion_cocoon", p -> new AntlionCocoonBlock(p.mapColor(MapColor.SAND)
        .strength(0.3F).sound(SoundType.WOOL).noOcclusion().randomTicks().pushReaction(PushReaction.POPPED)));
    public static final Block FILAMENT_SEISMOGRAPH = register("filament_seismograph", p -> new FilamentSeismographBlock(p.mapColor(MapColor.COLOR_BLUE)
        .strength(0.8F).sound(SoundType.STONE).noOcclusion().noCollision()));
    public static final Block FILAMENT_PROXIMITY_SENSOR = register("filament_proximity_sensor", p -> new FilamentProximitySensorBlock(p.mapColor(MapColor.COLOR_BLUE)
        .strength(0.8F).sound(SoundType.STONE).noOcclusion().noCollision()));
    public static final Block FILAMENT_VANE = register("filament_vane", p -> new FilamentVaneBlock(p.mapColor(MapColor.COLOR_BLUE)
        .strength(0.8F).sound(SoundType.STONE).noOcclusion().noCollision()));
    public static final Block CENTIPEDE_TROPHY = register("centipede_trophy", p -> new CentipedeTrophyBlock(p.mapColor(MapColor.STONE)
        .strength(1.0F).sound(SoundType.STONE).noOcclusion().noCollision()));
    public static final Block COMPACTED_SEDIMENT = register("compacted_sediment", p -> new Block(p.mapColor(MapColor.SAND)
        .strength(0.9F).sound(SoundType.GRAVEL)));
    public static final Block SEDIMENT_BRICKS = register("sediment_bricks", p -> new Block(p.mapColor(MapColor.SAND)
        .strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block SEDIMENT_BRICK_SLAB = register("sediment_brick_slab", p -> new SlabBlock(p.mapColor(MapColor.SAND)
        .strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block SEDIMENT_BRICK_STAIRS = register("sediment_brick_stairs", p -> new StairBlock(SEDIMENT_BRICKS.defaultBlockState(),
        p.mapColor(MapColor.SAND).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block SEDIMENT_BRICK_WALL = register("sediment_brick_wall", p -> new WallBlock(p.mapColor(MapColor.SAND)
        .strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().forceSolidOn()));
    public static final Block CHISELED_SEDIMENT_BRICKS = register("chiseled_sediment_bricks", p -> new Block(p.mapColor(MapColor.SAND)
        .strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    /** Hydrophobic-shell-sealed tiles: the water-resistant construction block of the sediment family (higher blast resistance). */
    public static final Block SEALED_SEDIMENT_TILES = register("sealed_sediment_tiles", p -> new Block(p.mapColor(MapColor.TERRACOTTA_CYAN)
        .strength(2.0F, 9.0F).sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));

    public static final BlockEntityType<PredatorLairBlockEntity> LAIR_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        PredatorContent.id("predator_lair"), new BlockEntityType<>(PredatorLairBlockEntity::new, Set.of(SPIDER_BURROW, ANTLION_PIT)));

    public static void register() {}
}
