package net.chickalo.bugsbugsandmorebugs.entity.predator;

import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.function.Function;
import net.chickalo.bugsbugsandmorebugs.entity.predator.item.BuoyancyBladderItem;
import net.chickalo.bugsbugsandmorebugs.entity.predator.item.DivingHelmetItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

/**
 * Predator drops and the equipment built from them. Chitin and basic Silk are NOT registered here:
 * they belong to the passive ecosystem package (bugsbugsandmorebugs:chitin / :silk). Their drops are
 * separate loot tables guarded by Fabric load conditions, so they activate when those items exist.
 */
public final class PredatorItems {
    private PredatorItems() {}

    /** Diving helmet air store (ticks of breath). Persistent and synced. */
    public static final DataComponentType<Integer> AIR_CHARGE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        PredatorContent.id("air_charge"),
        DataComponentType.<Integer>builder().persistent(Codec.intRange(0, DivingHelmetItem.CAPACITY)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private static TagKey<Item> repair(String name) { return TagKey.create(Registries.ITEM, PredatorContent.id("repairs_" + name + "_equipment")); }

    public static final ToolMaterial FANG = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 190, 5.0F, 1.0F, 15, repair("fang"));
    public static final ToolMaterial MANDIBLE = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 280, 7.0F, 1.5F, 12, repair("mandible"));
    public static final ArmorMaterial DIVING = new ArmorMaterial(12,
        Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 3, ArmorType.LEGGINGS, 2, ArmorType.BOOTS, 1),
        10, SoundEvents.ARMOR_EQUIP_TURTLE, 0.0F, 0.0F, repair("diving"),
        ResourceKey.create(EquipmentAssets.ROOT_ID, PredatorContent.id("shellback")));

    private static Item register(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, PredatorContent.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static Item block(String name, Block block) {
        return register(name, p -> new BlockItem(block, p.useBlockDescriptionPrefix()));
    }

    // --- drops
    public static final Item CENTIPEDE_FANG = register("centipede_fang", Item::new);
    public static final Item VENOM_GLAND = register("venom_gland", Item::new);
    public static final Item REINFORCED_SILK = register("reinforced_silk", Item::new);
    public static final Item SPIDER_FANG = register("spider_fang", Item::new);
    public static final Item SILK_MEMBRANE = register("silk_membrane", Item::new);
    public static final Item SENSORY_FILAMENT = register("sensory_filament", Item::new);
    public static final Item PEDIPALP_FRAGMENT = register("pedipalp_fragment", Item::new);
    public static final Item HYDROPHOBIC_SHELL = register("hydrophobic_shell", Item::new);
    public static final Item AIR_RESERVOIR = register("air_reservoir", Item::new);
    public static final Item ANTLION_MANDIBLE = register("antlion_mandible", Item::new);

    // --- equipment
    public static final Item FANG_KNIFE = register("fang_knife", p -> new Item(p.sword(FANG, 1.5F, -1.8F)));
    public static final Item PEDIPALP_SHEARS = register("pedipalp_shears",
        p -> new ShearsItem(p.durability(476).repairable(repair("pedipalp")).component(DataComponents.TOOL, ShearsItem.createToolProperties())));
    public static final Item MANDIBLE_SPADE = register("mandible_spade", p -> new Item(p.shovel(MANDIBLE, 1.5F, -3.0F)));
    public static final Item DIVING_HELMET = register("shellback_diving_helmet",
        p -> new DivingHelmetItem(p.humanoidArmor(DIVING, ArmorType.HELMET).durability(ArmorType.HELMET.getDurability(DIVING.durability()))));

    public static final Item BUOYANCY_BLADDER = register("buoyancy_bladder",
        p -> new BuoyancyBladderItem(p.durability(32).useCooldown(6.0F).repairable(repair("diving"))));

    // --- block items
    public static final Item SILK_TRIPLINE = block("silk_tripline", PredatorBlocks.SILK_TRIPLINE);
    public static final Item SPIDER_BURROW = block("spider_burrow", PredatorBlocks.SPIDER_BURROW);
    public static final Item FILAMENT_SEISMOGRAPH = block("filament_seismograph", PredatorBlocks.FILAMENT_SEISMOGRAPH);
    public static final Item FILAMENT_PROXIMITY_SENSOR = block("filament_proximity_sensor", PredatorBlocks.FILAMENT_PROXIMITY_SENSOR);
    public static final Item FILAMENT_VANE = block("filament_vane", PredatorBlocks.FILAMENT_VANE);
    public static final Item CENTIPEDE_TROPHY = block("centipede_trophy", PredatorBlocks.CENTIPEDE_TROPHY);
    public static final Item COMPACTED_SEDIMENT = block("compacted_sediment", PredatorBlocks.COMPACTED_SEDIMENT);
    public static final Item SEDIMENT_BRICKS = block("sediment_bricks", PredatorBlocks.SEDIMENT_BRICKS);
    public static final Item SEDIMENT_BRICK_SLAB = block("sediment_brick_slab", PredatorBlocks.SEDIMENT_BRICK_SLAB);
    public static final Item SEDIMENT_BRICK_STAIRS = block("sediment_brick_stairs", PredatorBlocks.SEDIMENT_BRICK_STAIRS);
    public static final Item SEDIMENT_BRICK_WALL = block("sediment_brick_wall", PredatorBlocks.SEDIMENT_BRICK_WALL);
    public static final Item CHISELED_SEDIMENT_BRICKS = block("chiseled_sediment_bricks", PredatorBlocks.CHISELED_SEDIMENT_BRICKS);
    public static final Item SEALED_SEDIMENT_TILES = block("sealed_sediment_tiles", PredatorBlocks.SEALED_SEDIMENT_TILES);
    public static final Item ANTLION_COCOON = block("antlion_cocoon", PredatorBlocks.ANTLION_COCOON);

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(out -> {
            out.accept(CENTIPEDE_FANG); out.accept(VENOM_GLAND); out.accept(REINFORCED_SILK); out.accept(SPIDER_FANG);
            out.accept(SILK_MEMBRANE); out.accept(SENSORY_FILAMENT); out.accept(PEDIPALP_FRAGMENT); out.accept(HYDROPHOBIC_SHELL);
            out.accept(AIR_RESERVOIR); out.accept(ANTLION_MANDIBLE);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> {
            out.accept(PEDIPALP_SHEARS); out.accept(MANDIBLE_SPADE); out.accept(BUOYANCY_BLADDER);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(out -> {
            out.accept(FANG_KNIFE); out.accept(DIVING_HELMET);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(out -> {
            out.accept(COMPACTED_SEDIMENT); out.accept(SEDIMENT_BRICKS); out.accept(SEDIMENT_BRICK_SLAB);
            out.accept(SEDIMENT_BRICK_STAIRS); out.accept(SEDIMENT_BRICK_WALL); out.accept(CHISELED_SEDIMENT_BRICKS); out.accept(SEALED_SEDIMENT_TILES);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(out -> {
            out.accept(SPIDER_BURROW); out.accept(SILK_TRIPLINE); out.accept(ANTLION_COCOON);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.accept(CENTIPEDE_TROPHY));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(out -> {
            out.accept(FILAMENT_SEISMOGRAPH); out.accept(FILAMENT_PROXIMITY_SENSOR); out.accept(FILAMENT_VANE);
        });
    }
}
