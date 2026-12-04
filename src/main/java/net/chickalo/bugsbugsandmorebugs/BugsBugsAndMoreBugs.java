package net.chickalo.bugsbugsandmorebugs;

import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.entity.ModEntities;
import net.chickalo.bugsbugsandmorebugs.entity.snail.SnailContent;
import net.chickalo.bugsbugsandmorebugs.entity.custom.AntWorkerEntity;
import net.chickalo.bugsbugsandmorebugs.item.ModItems;
import net.chickalo.bugsbugsandmorebugs.registries.ModFlammableBlocks;
import net.chickalo.bugsbugsandmorebugs.registries.ModStrippableBlocks;
import net.chickalo.bugsbugsandmorebugs.registries.ModPaddyTilling;
import net.chickalo.bugsbugsandmorebugs.sound.ModSounds;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomes;
import net.chickalo.bugsbugsandmorebugs.worldgen.tree.ModFoliagePlacerTypes;
import net.chickalo.bugsbugsandmorebugs.worldgen.tree.ModTrunkPlacerTypes;
import net.chickalo.bugsbugsandmorebugs.worldgen.tree.ModTreeDecoratorTypes;
import net.chickalo.bugsbugsandmorebugs.worldgen.feature.ModFeatureTypes;
import net.chickalo.bugsbugsandmorebugs.worldgen.density.ModDensityFunctionTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import terrablender.api.TerraBlenderApi;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.chickalo.bugsbugsandmorebugs.worldgen.ModPlacedFeatures;

public class BugsBugsAndMoreBugs implements ModInitializer, TerraBlenderApi {
    public static final String MOD_ID = "bugsbugsandmorebugs";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModItems.registerModItems();
        ModBlocks.registerModBlocks();
        net.chickalo.bugsbugsandmorebugs.block.entity.ModBlockEntities.register();
        net.chickalo.bugsbugsandmorebugs.inventory.ModMenus.register();
        net.chickalo.bugsbugsandmorebugs.block.custom.SunderingHorizonBlock.registerMiningGuard();
        registerTinAliases();
        ModPaddyTilling.register();
        // Amethyst-shard activation of Veilstone portal frames.
        net.chickalo.bugsbugsandmorebugs.portal.ElsewherePortals.register();
        net.chickalo.bugsbugsandmorebugs.block.entity.ElsewherePortalBlockEntities.register();
        net.chickalo.bugsbugsandmorebugs.particle.ModParticles.register();
        ModSounds.registerSound();
        ModEntities.registerModEntities();
        // Register the snail's entity type, spawn egg, attributes, and natural spawns.
        SnailContent.register();
        net.chickalo.bugsbugsandmorebugs.entity.cavebeetle.CaveBeetleContent.register();
        net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.TitanRhinoBeetleContent.register();
        net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidContent.register();
        net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidRoomCommands.register();
        net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.register();
        net.chickalo.bugsbugsandmorebugs.underground.UndergroundContent.init();
        net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorContent.register();
        net.chickalo.bugsbugsandmorebugs.upper.UpperEnvironment.register();
        ModFlammableBlocks.registerFlammableBlocks();
        ModStrippableBlocks.registerStrippableBlocks();
        ModTrunkPlacerTypes.registerModTrunkPlacerTypes();
        ModFoliagePlacerTypes.registerModFoliagePlacerTypes();
        ModTreeDecoratorTypes.register();
        ModFeatureTypes.register();
        ModDensityFunctionTypes.register();
        net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidSettlementStructure.register();
        net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidNaturalActivation.register();
        for (var ore : ModPlacedFeatures.ELSEWHERE_BASE_ORES) {
            BiomeModifications.addFeature(context -> context.canGenerateIn(ModDimensions.ELSEWHEREDIM_KEY),
                    GenerationStep.Decoration.UNDERGROUND_ORES, ore);
        }
        for (var deposit : ModPlacedFeatures.ELSEWHERE_STONE_DEPOSITS) {
            BiomeModifications.addFeature(context -> context.canGenerateIn(ModDimensions.ELSEWHEREDIM_KEY),
                    GenerationStep.Decoration.UNDERGROUND_ORES, deposit);
        }
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(Biomes.RIVER),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.MAPLE_RIVERBED_MUD_PLACED_KEY
        );
        FabricDefaultAttributeRegistry.register(
                ModEntities.ANTWORKER,
                AntWorkerEntity.createAttributes()
        );
    }

    private static void registerTinAliases() {
        // Resolve saved block palettes and inventory stacks written before the rename.
        for (String path : java.util.List.of("rhyolite_tin_ore", "schist_tin_ore", "tin_block")) {
            var oldId = Identifier.fromNamespaceAndPath(MOD_ID, path.replace("tin", "chalcor"));
            var newId = Identifier.fromNamespaceAndPath(MOD_ID, path);
            BuiltInRegistries.BLOCK.addAlias(oldId, newId);
            BuiltInRegistries.ITEM.addAlias(oldId, newId);
        }
        for (String path : java.util.List.of("raw_tin", "tin_ingot", "tin_pickaxe", "tin_axe", "tin_shovel", "tin_hoe",
                "tin_broadsword", "tin_halberd", "tin_helmet", "tin_chestplate", "tin_leggings", "tin_boots")) {
            BuiltInRegistries.ITEM.addAlias(Identifier.fromNamespaceAndPath(MOD_ID, path.replace("tin", "chalcor")),
                    Identifier.fromNamespaceAndPath(MOD_ID, path));
        }
    }

    @Override
    public void onTerraBlenderInitialized() {
        ModBiomes.registerBiomes();
    }
}
