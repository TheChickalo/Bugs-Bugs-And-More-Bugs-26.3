package net.chickalo.bugsbugsandmorebugs.datagen;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.item.ModItems;
import net.chickalo.bugsbugsandmorebugs.tags.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.crafting.CookingBookCategory;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends FabricRecipeProvider {
    public ModRecipeProvider(
            FabricPackOutput output,
            CompletableFuture<HolderLookup.Provider> registriesFuture
    ) {
        super(output, registriesFuture);
    }

    @Override
    protected RecipeProvider createRecipeProvider(
            HolderLookup.Provider registries,
            BootstrapContext<Recipe<?>> recipes,
            BootstrapContext<Advancement> advancements
    ) {
        return new RecipeProvider(recipes, advancements) {
            @Override
            public void buildRecipes() {
                // Shape variants use the same material as their full block.
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.PACKED_NEST_EARTH_SLAB, ModBlocks.PACKED_NEST_EARTH);
                stairBuilder(ModBlocks.PACKED_NEST_EARTH_STAIRS, Ingredient.of(ModBlocks.PACKED_NEST_EARTH)).unlockedBy(getHasName(ModBlocks.PACKED_NEST_EARTH), has(ModBlocks.PACKED_NEST_EARTH)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTHED_NEST_EARTH_SLAB, ModBlocks.SMOOTHED_NEST_EARTH);
                stairBuilder(ModBlocks.SMOOTHED_NEST_EARTH_STAIRS, Ingredient.of(ModBlocks.SMOOTHED_NEST_EARTH)).unlockedBy(getHasName(ModBlocks.SMOOTHED_NEST_EARTH), has(ModBlocks.SMOOTHED_NEST_EARTH)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_BRICK_SLAB, ModBlocks.NEST_BRICKS);
                stairBuilder(ModBlocks.NEST_BRICK_STAIRS, Ingredient.of(ModBlocks.NEST_BRICKS)).unlockedBy(getHasName(ModBlocks.NEST_BRICKS), has(ModBlocks.NEST_BRICKS)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_BRICK_WALL, Ingredient.of(ModBlocks.NEST_BRICKS)).unlockedBy(getHasName(ModBlocks.NEST_BRICKS), has(ModBlocks.NEST_BRICKS)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICK_SLAB, ModBlocks.MOSSY_NEST_BRICKS);
                stairBuilder(ModBlocks.MOSSY_NEST_BRICK_STAIRS, Ingredient.of(ModBlocks.MOSSY_NEST_BRICKS)).unlockedBy(getHasName(ModBlocks.MOSSY_NEST_BRICKS), has(ModBlocks.MOSSY_NEST_BRICKS)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICK_WALL, Ingredient.of(ModBlocks.MOSSY_NEST_BRICKS)).unlockedBy(getHasName(ModBlocks.MOSSY_NEST_BRICKS), has(ModBlocks.MOSSY_NEST_BRICKS)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CLAY_LINING_SLAB, ModBlocks.CLAY_LINING);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_BRICK_SLAB, ModBlocks.AMBER_BRICKS);
                stairBuilder(ModBlocks.AMBER_BRICK_STAIRS, Ingredient.of(ModBlocks.AMBER_BRICKS)).unlockedBy(getHasName(ModBlocks.AMBER_BRICKS), has(ModBlocks.AMBER_BRICKS)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_BRICK_WALL, Ingredient.of(ModBlocks.AMBER_BRICKS)).unlockedBy(getHasName(ModBlocks.AMBER_BRICKS), has(ModBlocks.AMBER_BRICKS)).save(output);
                // Myrmid regional families: red clay (Red Clay culture) and serpentinite masonry (Ash culture).
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTH_RED_CLAY_SLAB, ModBlocks.SMOOTH_RED_CLAY);
                stairBuilder(ModBlocks.SMOOTH_RED_CLAY_STAIRS, Ingredient.of(ModBlocks.SMOOTH_RED_CLAY)).unlockedBy(getHasName(ModBlocks.SMOOTH_RED_CLAY), has(ModBlocks.SMOOTH_RED_CLAY)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTH_RED_CLAY_WALL, Ingredient.of(ModBlocks.SMOOTH_RED_CLAY)).unlockedBy(getHasName(ModBlocks.SMOOTH_RED_CLAY), has(ModBlocks.SMOOTH_RED_CLAY)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICK_SLAB, ModBlocks.RED_CLAY_BRICKS);
                stairBuilder(ModBlocks.RED_CLAY_BRICK_STAIRS, Ingredient.of(ModBlocks.RED_CLAY_BRICKS)).unlockedBy(getHasName(ModBlocks.RED_CLAY_BRICKS), has(ModBlocks.RED_CLAY_BRICKS)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICK_WALL, Ingredient.of(ModBlocks.RED_CLAY_BRICKS)).unlockedBy(getHasName(ModBlocks.RED_CLAY_BRICKS), has(ModBlocks.RED_CLAY_BRICKS)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICK_SLAB, ModBlocks.SERPENTINITE_BRICKS);
                stairBuilder(ModBlocks.SERPENTINITE_BRICK_STAIRS, Ingredient.of(ModBlocks.SERPENTINITE_BRICKS)).unlockedBy(getHasName(ModBlocks.SERPENTINITE_BRICKS), has(ModBlocks.SERPENTINITE_BRICKS)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICK_WALL, Ingredient.of(ModBlocks.SERPENTINITE_BRICKS)).unlockedBy(getHasName(ModBlocks.SERPENTINITE_BRICKS), has(ModBlocks.SERPENTINITE_BRICKS)).save(output);
                polished(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTH_RED_CLAY, ModBlocks.RED_CLAY);
                polished(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICKS, ModBlocks.SMOOTH_RED_CLAY);
                polished(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICKS, ModBlocks.POLISHED_SERPENTINITE);
                chiseled(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_RED_CLAY, ModBlocks.SMOOTH_RED_CLAY_SLAB);
                chiseled(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_SERPENTINITE, ModBlocks.SERPENTINITE_BRICK_SLAB);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CARVED_NEST_STONE_SLAB, ModBlocks.CARVED_NEST_STONE);
                stairBuilder(ModBlocks.CARVED_NEST_STONE_STAIRS, Ingredient.of(ModBlocks.CARVED_NEST_STONE)).unlockedBy(getHasName(ModBlocks.CARVED_NEST_STONE), has(ModBlocks.CARVED_NEST_STONE)).save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CARVED_NEST_STONE_WALL, Ingredient.of(ModBlocks.CARVED_NEST_STONE)).unlockedBy(getHasName(ModBlocks.CARVED_NEST_STONE), has(ModBlocks.CARVED_NEST_STONE)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_MOSAIC_SLAB, ModBlocks.NEST_MOSAIC);
                woodFromLogs(ModBlocks.WISTERIA_WOOD, ModBlocks.WISTERIA_LOG);
                woodFromLogs(ModBlocks.STRIPPED_WISTERIA_WOOD, ModBlocks.STRIPPED_WISTERIA_LOG);
                planksFromLogs(ModBlocks.WISTERIA_PLANKS, ModTags.Items.WISTERIA_LOGS, 4);
                woodFromLogs(ModBlocks.WILLOW_WOOD, ModBlocks.WILLOW_LOG);
                woodFromLogs(ModBlocks.STRIPPED_WILLOW_WOOD, ModBlocks.STRIPPED_WILLOW_LOG);
                planksFromLogs(ModBlocks.WILLOW_PLANKS, ModTags.Items.WILLOW_LOGS, 4);
                woodFromLogs(ModBlocks.CEDAR_WOOD, ModBlocks.CEDAR_LOG);
                woodFromLogs(ModBlocks.STRIPPED_CEDAR_WOOD, ModBlocks.STRIPPED_CEDAR_LOG);
                planksFromLogs(ModBlocks.CEDAR_PLANKS, ModTags.Items.CEDAR_LOGS, 4);
                woodFromLogs(ModBlocks.PERSIMMON_WOOD, ModBlocks.PERSIMMON_LOG);
                woodFromLogs(ModBlocks.STRIPPED_PERSIMMON_WOOD, ModBlocks.STRIPPED_PERSIMMON_LOG);
                planksFromLogs(ModBlocks.PERSIMMON_PLANKS, ModTags.Items.PERSIMMON_LOGS, 4);
                woodFromLogs(ModBlocks.MIMOSA_WOOD, ModBlocks.MIMOSA_LOG);
                woodFromLogs(ModBlocks.STRIPPED_MIMOSA_WOOD, ModBlocks.STRIPPED_MIMOSA_LOG);
                planksFromLogs(ModBlocks.MIMOSA_PLANKS, ModTags.Items.MIMOSA_LOGS, 4);

                // Elsewhere stone building and polishing recipes
                stairBuilder(ModBlocks.DACITE_STAIRS, Ingredient.of(ModBlocks.DACITE))
                        .unlockedBy(getHasName(ModBlocks.DACITE), has(ModBlocks.DACITE)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.DACITE_SLAB, ModBlocks.DACITE);
                wall(RecipeCategory.BUILDING_BLOCKS, ModBlocks.DACITE_WALL, ModBlocks.DACITE);
                stairBuilder(ModBlocks.POLISHED_DACITE_STAIRS, Ingredient.of(ModBlocks.POLISHED_DACITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_DACITE), has(ModBlocks.POLISHED_DACITE)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE_SLAB, ModBlocks.POLISHED_DACITE);
                wall(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE_WALL, ModBlocks.POLISHED_DACITE);
                stairBuilder(ModBlocks.CHERT_STAIRS, Ingredient.of(ModBlocks.CHERT))
                        .unlockedBy(getHasName(ModBlocks.CHERT), has(ModBlocks.CHERT)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHERT_SLAB, ModBlocks.CHERT);
                wall(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHERT_WALL, ModBlocks.CHERT);
                stairBuilder(ModBlocks.POLISHED_CHERT_STAIRS, Ingredient.of(ModBlocks.POLISHED_CHERT))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_CHERT), has(ModBlocks.POLISHED_CHERT)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT_SLAB, ModBlocks.POLISHED_CHERT);
                wall(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT_WALL, ModBlocks.POLISHED_CHERT);
                stairBuilder(ModBlocks.SERPENTINITE_STAIRS, Ingredient.of(ModBlocks.SERPENTINITE))
                        .unlockedBy(getHasName(ModBlocks.SERPENTINITE), has(ModBlocks.SERPENTINITE)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_SLAB, ModBlocks.SERPENTINITE);
                wall(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_WALL, ModBlocks.SERPENTINITE);
                stairBuilder(ModBlocks.POLISHED_SERPENTINITE_STAIRS, Ingredient.of(ModBlocks.POLISHED_SERPENTINITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_SERPENTINITE), has(ModBlocks.POLISHED_SERPENTINITE)).save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE_SLAB, ModBlocks.POLISHED_SERPENTINITE);
                wall(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE_WALL, ModBlocks.POLISHED_SERPENTINITE);
                polished(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE, ModBlocks.DACITE);
                polished(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT, ModBlocks.CHERT);
                polished(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE, ModBlocks.SERPENTINITE);

                stairBuilder(ModBlocks.AMPHIBOLITE_STAIRS, Ingredient.of(ModBlocks.AMPHIBOLITE))
                        .unlockedBy(getHasName(ModBlocks.AMPHIBOLITE), has(ModBlocks.AMPHIBOLITE))
                        .group("amphibolite")
                        .save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_SLAB, ModBlocks.AMPHIBOLITE);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_WALL, Ingredient.of(ModBlocks.AMPHIBOLITE))
                        .unlockedBy(getHasName(ModBlocks.AMPHIBOLITE), has(ModBlocks.AMPHIBOLITE))
                        .group("amphibolite")
                        .save(output);
                stairBuilder(ModBlocks.POLISHED_AMPHIBOLITE_STAIRS, Ingredient.of(ModBlocks.POLISHED_AMPHIBOLITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_AMPHIBOLITE), has(ModBlocks.POLISHED_AMPHIBOLITE))
                        .group("amphibolite")
                        .save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE_SLAB, ModBlocks.POLISHED_AMPHIBOLITE);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE_WALL, Ingredient.of(ModBlocks.POLISHED_AMPHIBOLITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_AMPHIBOLITE), has(ModBlocks.POLISHED_AMPHIBOLITE))
                        .group("amphibolite")
                        .save(output);
                stairBuilder(ModBlocks.AMPHIBOLITE_BRICK_STAIRS, Ingredient.of(ModBlocks.AMPHIBOLITE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.AMPHIBOLITE_BRICKS), has(ModBlocks.AMPHIBOLITE_BRICKS))
                        .group("amphibolite")
                        .save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICK_SLAB, ModBlocks.AMPHIBOLITE_BRICKS);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICK_WALL, Ingredient.of(ModBlocks.AMPHIBOLITE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.AMPHIBOLITE_BRICKS), has(ModBlocks.AMPHIBOLITE_BRICKS))
                        .group("amphibolite")
                        .save(output);

                shaped(RecipeCategory.COMBAT, ModItems.REINFORCED_SHIELD)
                        .pattern("RRR")
                        .pattern("RSR")
                        .pattern(" R ")
                        .define('R', ModItems.EXOSKELETON)
                        .define('S', Items.SHIELD)
                        .unlockedBy(
                                getHasName(ModItems.EXOSKELETON),
                                has(ModItems.EXOSKELETON)
                        )
                        .group("combat")
                        .save(output);

                woodFromLogs(ModBlocks.GINKGO_WOOD, ModBlocks.GINKGO_LOG);
                woodFromLogs(ModBlocks.STRIPPED_GINKGO_WOOD, ModBlocks.STRIPPED_GINKGO_LOG);
                planksFromLogs(ModBlocks.GINKGO_PLANKS, ModTags.Items.GINKGO_LOGS, 4);

                doorBuilder(ModBlocks.GINKGO_DOOR, Ingredient.of(ModBlocks.GINKGO_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.GINKGO_PLANKS), has(ModBlocks.GINKGO_PLANKS))
                        .group("ginkgo")
                        .save(output);

                trapdoorBuilder(ModBlocks.GINKGO_TRAPDOOR, Ingredient.of(ModBlocks.GINKGO_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.GINKGO_PLANKS), has(ModBlocks.GINKGO_PLANKS))
                        .group("ginkgo")
                        .save(output);

                stairBuilder(ModBlocks.GINKGO_STAIRS, Ingredient.of(ModBlocks.GINKGO_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.GINKGO_PLANKS), has(ModBlocks.GINKGO_PLANKS))
                        .group("ginkgo")
                        .save(output);

                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.GINKGO_SLAB, ModBlocks.GINKGO_PLANKS);

                buttonBuilder(ModBlocks.GINKGO_BUTTON, Ingredient.of(ModBlocks.GINKGO_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.GINKGO_PLANKS), has(ModBlocks.GINKGO_PLANKS))
                        .group("ginkgo")
                        .save(output);

                pressurePlate(ModBlocks.GINKGO_PRESSURE_PLATE, ModBlocks.GINKGO_PLANKS);

                fenceBuilder(ModBlocks.GINKGO_FENCE, Ingredient.of(ModBlocks.GINKGO_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.GINKGO_PLANKS), has(ModBlocks.GINKGO_PLANKS))
                        .group("ginkgo")
                        .save(output);

                fenceGateBuilder(ModBlocks.GINKGO_FENCE_GATE, Ingredient.of(ModBlocks.GINKGO_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.GINKGO_PLANKS), has(ModBlocks.GINKGO_PLANKS))
                        .group("ginkgo")
                        .save(output);

                woodFromLogs(ModBlocks.MAPLE_WOOD, ModBlocks.MAPLE_LOG);
                woodFromLogs(ModBlocks.STRIPPED_MAPLE_WOOD, ModBlocks.STRIPPED_MAPLE_LOG);
                planksFromLogs(ModBlocks.MAPLE_PLANKS, ModTags.Items.MAPLE_LOGS, 4);

                doorBuilder(ModBlocks.MAPLE_DOOR, Ingredient.of(ModBlocks.MAPLE_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.MAPLE_PLANKS), has(ModBlocks.MAPLE_PLANKS))
                        .group("maple")
                        .save(output);

                trapdoorBuilder(ModBlocks.MAPLE_TRAPDOOR, Ingredient.of(ModBlocks.MAPLE_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.MAPLE_PLANKS), has(ModBlocks.MAPLE_PLANKS))
                        .group("maple")
                        .save(output);

                stairBuilder(ModBlocks.MAPLE_STAIRS, Ingredient.of(ModBlocks.MAPLE_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.MAPLE_PLANKS), has(ModBlocks.MAPLE_PLANKS))
                        .group("maple")
                        .save(output);

                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MAPLE_SLAB, ModBlocks.MAPLE_PLANKS);

                buttonBuilder(ModBlocks.MAPLE_BUTTON, Ingredient.of(ModBlocks.MAPLE_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.MAPLE_PLANKS), has(ModBlocks.MAPLE_PLANKS))
                        .group("maple")
                        .save(output);

                pressurePlate(ModBlocks.MAPLE_PRESSURE_PLATE, ModBlocks.MAPLE_PLANKS);

                fenceBuilder(ModBlocks.MAPLE_FENCE, Ingredient.of(ModBlocks.MAPLE_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.MAPLE_PLANKS), has(ModBlocks.MAPLE_PLANKS))
                        .group("maple")
                        .save(output);

                fenceGateBuilder(ModBlocks.MAPLE_FENCE_GATE, Ingredient.of(ModBlocks.MAPLE_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.MAPLE_PLANKS), has(ModBlocks.MAPLE_PLANKS))
                        .group("maple")
                        .save(output);

                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_WALL, Ingredient.of(ModBlocks.RHYOLITE))
                        .unlockedBy(getHasName(ModBlocks.RHYOLITE), has(ModBlocks.RHYOLITE))
                        .group("rhyolite")
                        .save(output);

                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_RHYOLITE_WALL, Ingredient.of(ModBlocks.POLISHED_RHYOLITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_RHYOLITE), has(ModBlocks.POLISHED_RHYOLITE))
                        .group("rhyolite")
                        .save(output);

                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICK_WALL, Ingredient.of(ModBlocks.RHYOLITE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.RHYOLITE_BRICKS), has(ModBlocks.RHYOLITE_BRICKS))
                        .group("rhyolite")
                        .save(output);

                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_RHYOLITE_WALL, Ingredient.of(ModBlocks.COBBLED_RHYOLITE))
                        .unlockedBy(getHasName(ModBlocks.COBBLED_RHYOLITE), has(ModBlocks.COBBLED_RHYOLITE))
                        .group("rhyolite")
                        .save(output);

                stairBuilder(ModBlocks.RHYOLITE_STAIRS, Ingredient.of(ModBlocks.RHYOLITE))
                        .unlockedBy(getHasName(ModBlocks.RHYOLITE), has(ModBlocks.RHYOLITE))
                        .group("rhyolite")
                        .save(output);


                stairBuilder(ModBlocks.POLISHED_RHYOLITE_STAIRS, Ingredient.of(ModBlocks.POLISHED_RHYOLITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_RHYOLITE), has(ModBlocks.POLISHED_RHYOLITE))
                        .group("rhyolite")
                        .save(output);

                stairBuilder(ModBlocks.RHYOLITE_BRICK_STAIRS, Ingredient.of(ModBlocks.RHYOLITE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.RHYOLITE_BRICKS), has(ModBlocks.RHYOLITE_BRICKS))
                        .group("rhyolite")
                        .save(output);

                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_SLAB, ModBlocks.RHYOLITE);

                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICK_SLAB, ModBlocks.RHYOLITE_BRICKS);

                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_RHYOLITE_SLAB, ModBlocks.POLISHED_RHYOLITE);

                stairBuilder(ModBlocks.COBBLED_RHYOLITE_STAIRS, Ingredient.of(ModBlocks.COBBLED_RHYOLITE))
                        .unlockedBy(getHasName(ModBlocks.COBBLED_RHYOLITE), has(ModBlocks.COBBLED_RHYOLITE))
                        .group("rhyolite")
                        .save(output);

                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_RHYOLITE_SLAB, ModBlocks.COBBLED_RHYOLITE);

                // Schist family
                // 4 blocks in a square create the polished and brick variants.

                SimpleCookingRecipeBuilder.smelting(
                                Ingredient.of(ModBlocks.COBBLED_SCHIST),
                                RecipeCategory.BUILDING_BLOCKS,
                                CookingBookCategory.BLOCKS,
                                ModBlocks.SCHIST,
                                0.1F,
                                200
                        )
                        .unlockedBy(
                                getHasName(ModBlocks.COBBLED_SCHIST),
                                has(ModBlocks.COBBLED_SCHIST)
                        )
                        .save(output);

                SimpleCookingRecipeBuilder.smelting(
                                Ingredient.of(ModBlocks.SCHIST_BRICKS),
                                RecipeCategory.BUILDING_BLOCKS,
                                CookingBookCategory.BLOCKS,
                                ModBlocks.CRACKED_SCHIST_BRICKS,
                                0.1F,
                                200
                        )
                        .unlockedBy(
                                getHasName(ModBlocks.SCHIST_BRICKS),
                                has(ModBlocks.SCHIST_BRICKS)
                        )
                        .save(output);
                stairBuilder(ModBlocks.SCHIST_STAIRS, Ingredient.of(ModBlocks.SCHIST))
                        .unlockedBy(getHasName(ModBlocks.SCHIST), has(ModBlocks.SCHIST))
                        .group("schist").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_SLAB, ModBlocks.SCHIST);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_WALL, Ingredient.of(ModBlocks.SCHIST))
                        .unlockedBy(getHasName(ModBlocks.SCHIST), has(ModBlocks.SCHIST))
                        .group("schist").save(output);
                stairBuilder(ModBlocks.COBBLED_SCHIST_STAIRS, Ingredient.of(ModBlocks.COBBLED_SCHIST))
                        .unlockedBy(getHasName(ModBlocks.COBBLED_SCHIST), has(ModBlocks.COBBLED_SCHIST))
                        .group("schist").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_SCHIST_SLAB, ModBlocks.COBBLED_SCHIST);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_SCHIST_WALL, Ingredient.of(ModBlocks.COBBLED_SCHIST))
                        .unlockedBy(getHasName(ModBlocks.COBBLED_SCHIST), has(ModBlocks.COBBLED_SCHIST))
                        .group("schist").save(output);
                stairBuilder(ModBlocks.POLISHED_SCHIST_STAIRS, Ingredient.of(ModBlocks.POLISHED_SCHIST))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_SCHIST), has(ModBlocks.POLISHED_SCHIST))
                        .group("schist").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST_SLAB, ModBlocks.POLISHED_SCHIST);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST_WALL, Ingredient.of(ModBlocks.POLISHED_SCHIST))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_SCHIST), has(ModBlocks.POLISHED_SCHIST))
                        .group("schist").save(output);
                stairBuilder(ModBlocks.SCHIST_BRICKS_STAIRS, Ingredient.of(ModBlocks.SCHIST_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.SCHIST_BRICKS), has(ModBlocks.SCHIST_BRICKS))
                        .group("schist").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS_SLAB, ModBlocks.SCHIST_BRICKS);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS_WALL, Ingredient.of(ModBlocks.SCHIST_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.SCHIST_BRICKS), has(ModBlocks.SCHIST_BRICKS))
                        .group("schist").save(output);

                // Elsewhere portal frame: Overworld (amethyst) + Nether (quartz, crying obsidian).
                // Nothing from the End, so Elsewhere is reachable before the dragon.
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.VEILSTONE, 4)
                        .pattern("QAQ")
                        .pattern("ACA")
                        .pattern("QAQ")
                        .define('Q', Items.QUARTZ)
                        .define('A', Items.AMETHYST_SHARD)
                        .define('C', Items.CRYING_OBSIDIAN)
                        .unlockedBy(getHasName(Items.CRYING_OBSIDIAN), has(Items.CRYING_OBSIDIAN))
                        .unlockedBy(getHasName(Items.AMETHYST_SHARD), has(Items.AMETHYST_SHARD))
                        .save(output);

                // Eclogite family
                // 4 blocks in a square create the polished and brick variants.
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE, 4)
                        .pattern("##").pattern("##").define('#', ModBlocks.COBBLED_ECLOGITE)
                        .unlockedBy(getHasName(ModBlocks.COBBLED_ECLOGITE), has(ModBlocks.COBBLED_ECLOGITE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS, 4)
                        .pattern("##").pattern("##").define('#', ModBlocks.POLISHED_ECLOGITE)
                        .unlockedBy(getHasName(ModBlocks.POLISHED_ECLOGITE), has(ModBlocks.POLISHED_ECLOGITE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_ECLOGITE)
                        .pattern("#").pattern("#").define('#', ModBlocks.ECLOGITE_BRICKS_SLAB)
                        .unlockedBy(getHasName(ModBlocks.ECLOGITE_BRICKS_SLAB), has(ModBlocks.ECLOGITE_BRICKS_SLAB)).save(output);
                SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(ModBlocks.COBBLED_ECLOGITE), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        ModBlocks.ECLOGITE, 0.1F, 200)
                        .unlockedBy(getHasName(ModBlocks.COBBLED_ECLOGITE), has(ModBlocks.COBBLED_ECLOGITE))
                        .save(output);
                SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(ModBlocks.ECLOGITE_BRICKS), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        ModBlocks.CRACKED_ECLOGITE_BRICKS, 0.1F, 200)
                        .unlockedBy(getHasName(ModBlocks.ECLOGITE_BRICKS), has(ModBlocks.ECLOGITE_BRICKS))
                        .save(output);
                stairBuilder(ModBlocks.ECLOGITE_STAIRS, Ingredient.of(ModBlocks.ECLOGITE))
                        .unlockedBy(getHasName(ModBlocks.ECLOGITE), has(ModBlocks.ECLOGITE))
                        .group("eclogite").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_SLAB, ModBlocks.ECLOGITE);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_WALL, Ingredient.of(ModBlocks.ECLOGITE))
                        .unlockedBy(getHasName(ModBlocks.ECLOGITE), has(ModBlocks.ECLOGITE))
                        .group("eclogite").save(output);
                stairBuilder(ModBlocks.COBBLED_ECLOGITE_STAIRS, Ingredient.of(ModBlocks.COBBLED_ECLOGITE))
                        .unlockedBy(getHasName(ModBlocks.COBBLED_ECLOGITE), has(ModBlocks.COBBLED_ECLOGITE))
                        .group("eclogite").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_ECLOGITE_SLAB, ModBlocks.COBBLED_ECLOGITE);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_ECLOGITE_WALL, Ingredient.of(ModBlocks.COBBLED_ECLOGITE))
                        .unlockedBy(getHasName(ModBlocks.COBBLED_ECLOGITE), has(ModBlocks.COBBLED_ECLOGITE))
                        .group("eclogite").save(output);
                stairBuilder(ModBlocks.POLISHED_ECLOGITE_STAIRS, Ingredient.of(ModBlocks.POLISHED_ECLOGITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_ECLOGITE), has(ModBlocks.POLISHED_ECLOGITE))
                        .group("eclogite").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE_SLAB, ModBlocks.POLISHED_ECLOGITE);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE_WALL, Ingredient.of(ModBlocks.POLISHED_ECLOGITE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_ECLOGITE), has(ModBlocks.POLISHED_ECLOGITE))
                        .group("eclogite").save(output);
                stairBuilder(ModBlocks.ECLOGITE_BRICKS_STAIRS, Ingredient.of(ModBlocks.ECLOGITE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.ECLOGITE_BRICKS), has(ModBlocks.ECLOGITE_BRICKS))
                        .group("eclogite").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS_SLAB, ModBlocks.ECLOGITE_BRICKS);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS_WALL, Ingredient.of(ModBlocks.ECLOGITE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.ECLOGITE_BRICKS), has(ModBlocks.ECLOGITE_BRICKS))
                        .group("eclogite").save(output);

                // lwk gonna need a custom builder for weathered and other limestone types
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_SLAB, ModBlocks.LIMESTONE);
                stairBuilder(ModBlocks.LIMESTONE_STAIRS, Ingredient.of(ModBlocks.LIMESTONE))
                        .unlockedBy(getHasName(ModBlocks.LIMESTONE), has(ModBlocks.LIMESTONE))
                        .group("limestone")
                        .save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_WALL, Ingredient.of(ModBlocks.LIMESTONE))
                        .unlockedBy(getHasName(ModBlocks.LIMESTONE), has(ModBlocks.LIMESTONE))
                        .group("limestone")
                        .save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_LIMESTONE_SLAB, ModBlocks.POLISHED_LIMESTONE);
                stairBuilder(ModBlocks.POLISHED_LIMESTONE_STAIRS, Ingredient.of(ModBlocks.POLISHED_LIMESTONE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_LIMESTONE), has(ModBlocks.POLISHED_LIMESTONE))
                        .group("limestone")
                        .save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_LIMESTONE_WALL, Ingredient.of(ModBlocks.POLISHED_LIMESTONE))
                        .unlockedBy(getHasName(ModBlocks.POLISHED_LIMESTONE), has(ModBlocks.POLISHED_LIMESTONE))
                        .group("limestone")
                        .save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICK_SLAB, ModBlocks.LIMESTONE_BRICKS);
                stairBuilder(ModBlocks.LIMESTONE_BRICK_STAIRS, Ingredient.of(ModBlocks.LIMESTONE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.LIMESTONE_BRICKS), has(ModBlocks.LIMESTONE_BRICKS))
                        .group("limestone")
                        .save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICK_WALL, Ingredient.of(ModBlocks.LIMESTONE_BRICKS))
                        .unlockedBy(getHasName(ModBlocks.LIMESTONE_BRICKS), has(ModBlocks.LIMESTONE_BRICKS))
                        .group("limestone")
                        .save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUBBLED_LIMESTONE_SLAB, ModBlocks.RUBBLED_LIMESTONE);
                stairBuilder(ModBlocks.RUBBLED_LIMESTONE_STAIRS, Ingredient.of(ModBlocks.RUBBLED_LIMESTONE))
                        .unlockedBy(getHasName(ModBlocks.RUBBLED_LIMESTONE), has(ModBlocks.RUBBLED_LIMESTONE))
                        .group("limestone")
                        .save(output);
                wallBuilder(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUBBLED_LIMESTONE_WALL, Ingredient.of(ModBlocks.RUBBLED_LIMESTONE))
                        .unlockedBy(getHasName(ModBlocks.RUBBLED_LIMESTONE), has(ModBlocks.RUBBLED_LIMESTONE))
                        .group("limestone")
                        .save(output);
                shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_LIMESTONE)
                        .requires(ModBlocks.LIMESTONE)
                        .requires(Blocks.VINE)
                        .group("limestone")
                        .unlockedBy(getHasName(Blocks.VINE), has(Blocks.VINE))
                        .save(output, getItemName(ModBlocks.MOSSY_LIMESTONE) + "_from_vine");
                shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_LIMESTONE)
                        .requires(ModBlocks.LIMESTONE)
                        .requires(Blocks.MOSS_BLOCK)
                        .group("limestone")
                        .unlockedBy(getHasName(Blocks.MOSS_BLOCK), has(Blocks.MOSS_BLOCK))
                        .save(output, getItemName(ModBlocks.MOSSY_LIMESTONE) + "_from_moss_block");


                // ---- Round 6D survival recipe audit (see docs/myrmid/ROUND6_RECIPE_AUDIT.md) ----
                // Myrmid colony materials and furniture. Supply Crates need Glowing Amber, which in survival comes
                // from aphid honeydew, so crates are an Elsewhere convenience rather than a cheaper chest. Scentnode
                // recipes do not bypass registration: a node still only registers inside an existing colony's
                // connected territory. Scentstones (colony founders) remain uncraftable.
                // Also replaces bricks/chiseled/pillar builders that were created but never saved.
                // loam tamped with clay
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.PACKED_NEST_EARTH, 4).pattern("LC").pattern("CL").define('L', ModBlocks.LOAM).define('C', Items.CLAY_BALL).unlockedBy(getHasName(ModBlocks.LOAM), has(ModBlocks.LOAM)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTHED_NEST_EARTH, 4).pattern("SS").pattern("SS").define('S', ModBlocks.PACKED_NEST_EARTH).unlockedBy(getHasName(ModBlocks.PACKED_NEST_EARTH), has(ModBlocks.PACKED_NEST_EARTH)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_BRICKS, 4).pattern("SS").pattern("SS").define('S', ModBlocks.SMOOTHED_NEST_EARTH).unlockedBy(getHasName(ModBlocks.SMOOTHED_NEST_EARTH), has(ModBlocks.SMOOTHED_NEST_EARTH)).save(output);
                SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.NEST_BRICKS), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS, ModBlocks.CRACKED_NEST_BRICKS, 0.1F, 200).unlockedBy(getHasName(ModBlocks.NEST_BRICKS), has(ModBlocks.NEST_BRICKS)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_NEST_BRICKS).pattern("#").pattern("#").define('#', ModBlocks.NEST_BRICK_SLAB).unlockedBy(getHasName(ModBlocks.NEST_BRICK_SLAB), has(ModBlocks.NEST_BRICK_SLAB)).save(output);
                shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICKS).requires(ModBlocks.NEST_BRICKS).requires(Items.VINE).unlockedBy(getHasName(Items.VINE), has(Items.VINE)).save(output, "mossy_nest_bricks_from_vine");
                shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICKS).requires(ModBlocks.NEST_BRICKS).requires(Items.MOSS_BLOCK).unlockedBy(getHasName(Items.MOSS_BLOCK), has(Items.MOSS_BLOCK)).save(output, "mossy_nest_bricks_from_moss_block");
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_PILLAR, 2).pattern("#").pattern("#").define('#', ModBlocks.NEST_BRICKS).unlockedBy(getHasName(ModBlocks.NEST_BRICKS), has(ModBlocks.NEST_BRICKS)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_MOSAIC, 4).pattern("NC").pattern("CN").define('N', ModBlocks.NEST_BRICKS).define('C', ModBlocks.CLAY_LINING).unlockedBy(getHasName(ModBlocks.NEST_BRICKS), has(ModBlocks.NEST_BRICKS)).save(output);
                SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.CARVED_NEST_STONE), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS, ModBlocks.WEATHERED_CARVED_NEST_STONE, 0.1F, 200).unlockedBy(getHasName(ModBlocks.CARVED_NEST_STONE), has(ModBlocks.CARVED_NEST_STONE)).save(output);
                // aphid honeydew set around cannel
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.GLOWING_AMBER).pattern("HHH").pattern("HCH").pattern("HHH").define('H', net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW).define('C', ModItems.CANNEL).unlockedBy(getHasName(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW), has(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_BRICKS, 4).pattern("SS").pattern("SS").define('S', ModBlocks.GLOWING_AMBER).unlockedBy(getHasName(ModBlocks.GLOWING_AMBER), has(ModBlocks.GLOWING_AMBER)).save(output);
                shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_REINFORCED_NEST_EARTH, 4).requires(ModBlocks.PACKED_NEST_EARTH).requires(ModBlocks.PACKED_NEST_EARTH).requires(ModBlocks.PACKED_NEST_EARTH).requires(ModBlocks.PACKED_NEST_EARTH).requires(ModBlocks.GLOWING_AMBER).unlockedBy(getHasName(ModBlocks.GLOWING_AMBER), has(ModBlocks.GLOWING_AMBER)).save(output);
                SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.AMBER_REINFORCED_NEST_EARTH), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS, ModBlocks.DECAYED_AMBER_REINFORCED_NEST_EARTH, 0.1F, 200).unlockedBy(getHasName(ModBlocks.AMBER_REINFORCED_NEST_EARTH), has(ModBlocks.AMBER_REINFORCED_NEST_EARTH)).save(output);
                // needs Elsewhere amber
                shaped(RecipeCategory.DECORATIONS, ModBlocks.SUPPLY_CRATE).pattern("PAP").pattern("P P").pattern("PPP").define('P', net.minecraft.tags.ItemTags.PLANKS).define('A', ModBlocks.GLOWING_AMBER).unlockedBy(getHasName(ModBlocks.GLOWING_AMBER), has(ModBlocks.GLOWING_AMBER)).save(output);
                shaped(RecipeCategory.DECORATIONS, ModBlocks.NEST_BEDDING).pattern("MMM").pattern("SSS").define('M', Items.MOSS_CARPET).define('S', net.minecraft.tags.ItemTags.WOODEN_SLABS).unlockedBy(getHasName(Items.MOSS_CARPET), has(Items.MOSS_CARPET)).save(output);
                shaped(RecipeCategory.DECORATIONS, ModBlocks.BROOD_BEDDING).pattern("N N").pattern("NMN").define('N', ModBlocks.PACKED_NEST_EARTH).define('M', Items.MOSS_BLOCK).unlockedBy(getHasName(ModBlocks.PACKED_NEST_EARTH), has(ModBlocks.PACKED_NEST_EARTH)).save(output);
                shaped(RecipeCategory.DECORATIONS, ModBlocks.BARTERING_MAT, 2).pattern("CHC").define('C', net.minecraft.tags.ItemTags.WOOL_CARPETS).define('H', net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW).unlockedBy(getHasName(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW), has(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW)).save(output);
                shaped(RecipeCategory.DECORATIONS, ModBlocks.FUNGAL_BED, 2).pattern("MMM").pattern("LLL").define('M', Items.BROWN_MUSHROOM).define('L', ModBlocks.ROOTED_LOAM).unlockedBy(getHasName(Items.BROWN_MUSHROOM), has(Items.BROWN_MUSHROOM)).save(output);
                shapeless(RecipeCategory.DECORATIONS, ModBlocks.NEST_FUNGUS).requires(Items.BROWN_MUSHROOM).requires(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW).unlockedBy(getHasName(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW), has(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW)).save(output);
                shaped(RecipeCategory.DECORATIONS, ModBlocks.HONEYDEW_TROUGH).pattern("B B").pattern("BBB").define('B', ModBlocks.AMBER_BRICKS).unlockedBy(getHasName(ModBlocks.AMBER_BRICKS), has(ModBlocks.AMBER_BRICKS)).save(output);
                // registers only inside an existing colony network
                shaped(RecipeCategory.DECORATIONS, ModBlocks.SCENTNODE).pattern("CAC").pattern("CCC").define('C', ModBlocks.CARVED_NEST_STONE).define('A', ModBlocks.GLOWING_AMBER).unlockedBy(getHasName(ModBlocks.CARVED_NEST_STONE), has(ModBlocks.CARVED_NEST_STONE)).save(output);
                // iron-rich clay
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY, 4).pattern(" C ").pattern("CFC").pattern(" C ").define('C', Items.CLAY).define('F', ModItems.RAW_FERRUM).unlockedBy(getHasName(ModItems.RAW_FERRUM), has(ModItems.RAW_FERRUM)).save(output);
                shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_LOAM, 2).requires(ModBlocks.RED_CLAY).requires(ModBlocks.LOAM).unlockedBy(getHasName(ModBlocks.RED_CLAY), has(ModBlocks.RED_CLAY)).save(output);
                SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.SERPENTINITE_BRICKS), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS, ModBlocks.CRACKED_SERPENTINITE_BRICKS, 0.1F, 200).unlockedBy(getHasName(ModBlocks.SERPENTINITE_BRICKS), has(ModBlocks.SERPENTINITE_BRICKS)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE, 4).pattern("##").pattern("##").define('#', ModBlocks.AMPHIBOLITE).unlockedBy(getHasName(ModBlocks.AMPHIBOLITE), has(ModBlocks.AMPHIBOLITE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICKS, 4).pattern("##").pattern("##").define('#', ModBlocks.POLISHED_AMPHIBOLITE).unlockedBy(getHasName(ModBlocks.POLISHED_AMPHIBOLITE), has(ModBlocks.POLISHED_AMPHIBOLITE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_AMPHIBOLITE).pattern("#").pattern("#").define('#', ModBlocks.AMPHIBOLITE_SLAB).unlockedBy(getHasName(ModBlocks.AMPHIBOLITE_SLAB), has(ModBlocks.AMPHIBOLITE_SLAB)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_AMPHIBOLITE_BRICKS).pattern("#").pattern("#").define('#', ModBlocks.AMPHIBOLITE_BRICK_SLAB).unlockedBy(getHasName(ModBlocks.AMPHIBOLITE_BRICK_SLAB), has(ModBlocks.AMPHIBOLITE_BRICK_SLAB)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_RHYOLITE).pattern("#").pattern("#").define('#', ModBlocks.RHYOLITE).unlockedBy(getHasName(ModBlocks.RHYOLITE), has(ModBlocks.RHYOLITE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICKS, 4).pattern("##").pattern("##").define('#', ModBlocks.RHYOLITE).unlockedBy(getHasName(ModBlocks.RHYOLITE), has(ModBlocks.RHYOLITE)).save(output);
                // replaces a 2x2 rhyolite recipe that collided with rhyolite bricks
                SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.RHYOLITE_BRICKS), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS, ModBlocks.CRACKED_RHYOLITE_BRICKS, 0.1F, 200).unlockedBy(getHasName(ModBlocks.RHYOLITE_BRICKS), has(ModBlocks.RHYOLITE_BRICKS)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST, 4).pattern("##").pattern("##").define('#', ModBlocks.SCHIST).unlockedBy(getHasName(ModBlocks.SCHIST), has(ModBlocks.SCHIST)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS, 4).pattern("##").pattern("##").define('#', ModBlocks.POLISHED_SCHIST).unlockedBy(getHasName(ModBlocks.POLISHED_SCHIST), has(ModBlocks.POLISHED_SCHIST)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_SCHIST).pattern("#").pattern("#").define('#', ModBlocks.SCHIST_BRICKS_SLAB).unlockedBy(getHasName(ModBlocks.SCHIST_BRICKS_SLAB), has(ModBlocks.SCHIST_BRICKS_SLAB)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICKS, 4).pattern("##").pattern("##").define('#', ModBlocks.LIMESTONE).unlockedBy(getHasName(ModBlocks.LIMESTONE), has(ModBlocks.LIMESTONE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_PILLAR, 2).pattern("#").pattern("#").define('#', ModBlocks.LIMESTONE).unlockedBy(getHasName(ModBlocks.LIMESTONE), has(ModBlocks.LIMESTONE)).save(output);
                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LITHOSOL, 4).pattern("##").pattern("##").define('#', ModBlocks.RENDZINA).unlockedBy(getHasName(ModBlocks.RENDZINA), has(ModBlocks.RENDZINA)).save(output);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_BRICK_SLAB, ModBlocks.NEST_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_BRICK_STAIRS, ModBlocks.NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_BRICK_WALL, ModBlocks.NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_NEST_BRICKS, ModBlocks.NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CARVED_NEST_STONE, ModBlocks.NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_PILLAR, ModBlocks.NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.PACKED_NEST_EARTH_SLAB, ModBlocks.PACKED_NEST_EARTH, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.PACKED_NEST_EARTH_STAIRS, ModBlocks.PACKED_NEST_EARTH);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTHED_NEST_EARTH_SLAB, ModBlocks.SMOOTHED_NEST_EARTH, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTHED_NEST_EARTH_STAIRS, ModBlocks.SMOOTHED_NEST_EARTH);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICK_SLAB, ModBlocks.MOSSY_NEST_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICK_STAIRS, ModBlocks.MOSSY_NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOSSY_NEST_BRICK_WALL, ModBlocks.MOSSY_NEST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_BRICK_SLAB, ModBlocks.AMBER_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_BRICK_STAIRS, ModBlocks.AMBER_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMBER_BRICK_WALL, ModBlocks.AMBER_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CARVED_NEST_STONE_SLAB, ModBlocks.CARVED_NEST_STONE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CARVED_NEST_STONE_STAIRS, ModBlocks.CARVED_NEST_STONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CARVED_NEST_STONE_WALL, ModBlocks.CARVED_NEST_STONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.NEST_MOSAIC_SLAB, ModBlocks.NEST_MOSAIC, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CLAY_LINING_SLAB, ModBlocks.CLAY_LINING, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_SLAB, ModBlocks.SERPENTINITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_STAIRS, ModBlocks.SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_WALL, ModBlocks.SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE, ModBlocks.SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICKS, ModBlocks.SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE_SLAB, ModBlocks.POLISHED_SERPENTINITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE_STAIRS, ModBlocks.POLISHED_SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SERPENTINITE_WALL, ModBlocks.POLISHED_SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICKS, ModBlocks.POLISHED_SERPENTINITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICK_SLAB, ModBlocks.SERPENTINITE_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICK_STAIRS, ModBlocks.SERPENTINITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SERPENTINITE_BRICK_WALL, ModBlocks.SERPENTINITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_SERPENTINITE, ModBlocks.SERPENTINITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTH_RED_CLAY_SLAB, ModBlocks.SMOOTH_RED_CLAY, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTH_RED_CLAY_STAIRS, ModBlocks.SMOOTH_RED_CLAY);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMOOTH_RED_CLAY_WALL, ModBlocks.SMOOTH_RED_CLAY);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICKS, ModBlocks.SMOOTH_RED_CLAY);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_RED_CLAY, ModBlocks.SMOOTH_RED_CLAY);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICK_SLAB, ModBlocks.RED_CLAY_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICK_STAIRS, ModBlocks.RED_CLAY_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RED_CLAY_BRICK_WALL, ModBlocks.RED_CLAY_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.DACITE_SLAB, ModBlocks.DACITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.DACITE_STAIRS, ModBlocks.DACITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.DACITE_WALL, ModBlocks.DACITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE, ModBlocks.DACITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE_SLAB, ModBlocks.POLISHED_DACITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE_STAIRS, ModBlocks.POLISHED_DACITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_DACITE_WALL, ModBlocks.POLISHED_DACITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHERT_SLAB, ModBlocks.CHERT, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHERT_STAIRS, ModBlocks.CHERT);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHERT_WALL, ModBlocks.CHERT);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT, ModBlocks.CHERT);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT_SLAB, ModBlocks.POLISHED_CHERT, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT_STAIRS, ModBlocks.POLISHED_CHERT);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_CHERT_WALL, ModBlocks.POLISHED_CHERT);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_SLAB, ModBlocks.AMPHIBOLITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_STAIRS, ModBlocks.AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_WALL, ModBlocks.AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE, ModBlocks.AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICKS, ModBlocks.AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_AMPHIBOLITE, ModBlocks.AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE_SLAB, ModBlocks.POLISHED_AMPHIBOLITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE_STAIRS, ModBlocks.POLISHED_AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_AMPHIBOLITE_WALL, ModBlocks.POLISHED_AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICKS, ModBlocks.POLISHED_AMPHIBOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICK_SLAB, ModBlocks.AMPHIBOLITE_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICK_STAIRS, ModBlocks.AMPHIBOLITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.AMPHIBOLITE_BRICK_WALL, ModBlocks.AMPHIBOLITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_AMPHIBOLITE_BRICKS, ModBlocks.AMPHIBOLITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_SLAB, ModBlocks.RHYOLITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_STAIRS, ModBlocks.RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_WALL, ModBlocks.RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_RHYOLITE, ModBlocks.RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICKS, ModBlocks.RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_RHYOLITE, ModBlocks.RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_RHYOLITE_SLAB, ModBlocks.POLISHED_RHYOLITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_RHYOLITE_STAIRS, ModBlocks.POLISHED_RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_RHYOLITE_WALL, ModBlocks.POLISHED_RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICK_SLAB, ModBlocks.RHYOLITE_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICK_STAIRS, ModBlocks.RHYOLITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RHYOLITE_BRICK_WALL, ModBlocks.RHYOLITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_RHYOLITE_SLAB, ModBlocks.COBBLED_RHYOLITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_RHYOLITE_STAIRS, ModBlocks.COBBLED_RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_RHYOLITE_WALL, ModBlocks.COBBLED_RHYOLITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_SLAB, ModBlocks.SCHIST, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_STAIRS, ModBlocks.SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_WALL, ModBlocks.SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST, ModBlocks.SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS, ModBlocks.SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_SCHIST, ModBlocks.SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST_SLAB, ModBlocks.POLISHED_SCHIST, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST_STAIRS, ModBlocks.POLISHED_SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_SCHIST_WALL, ModBlocks.POLISHED_SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS, ModBlocks.POLISHED_SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS_SLAB, ModBlocks.SCHIST_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS_STAIRS, ModBlocks.SCHIST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SCHIST_BRICKS_WALL, ModBlocks.SCHIST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_SCHIST, ModBlocks.SCHIST_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_SCHIST_SLAB, ModBlocks.COBBLED_SCHIST, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_SCHIST_STAIRS, ModBlocks.COBBLED_SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_SCHIST_WALL, ModBlocks.COBBLED_SCHIST);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_SLAB, ModBlocks.ECLOGITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_STAIRS, ModBlocks.ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_WALL, ModBlocks.ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE, ModBlocks.ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS, ModBlocks.ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_ECLOGITE, ModBlocks.ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE_SLAB, ModBlocks.POLISHED_ECLOGITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE_STAIRS, ModBlocks.POLISHED_ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_ECLOGITE_WALL, ModBlocks.POLISHED_ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS, ModBlocks.POLISHED_ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS_SLAB, ModBlocks.ECLOGITE_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS_STAIRS, ModBlocks.ECLOGITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.ECLOGITE_BRICKS_WALL, ModBlocks.ECLOGITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHISELED_ECLOGITE, ModBlocks.ECLOGITE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_ECLOGITE_SLAB, ModBlocks.COBBLED_ECLOGITE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_ECLOGITE_STAIRS, ModBlocks.COBBLED_ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.COBBLED_ECLOGITE_WALL, ModBlocks.COBBLED_ECLOGITE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_SLAB, ModBlocks.LIMESTONE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_STAIRS, ModBlocks.LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_WALL, ModBlocks.LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_LIMESTONE, ModBlocks.LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICKS, ModBlocks.LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_PILLAR, ModBlocks.LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_LIMESTONE_SLAB, ModBlocks.POLISHED_LIMESTONE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_LIMESTONE_STAIRS, ModBlocks.POLISHED_LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.POLISHED_LIMESTONE_WALL, ModBlocks.POLISHED_LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICK_SLAB, ModBlocks.LIMESTONE_BRICKS, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICK_STAIRS, ModBlocks.LIMESTONE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.LIMESTONE_BRICK_WALL, ModBlocks.LIMESTONE_BRICKS);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUBBLED_LIMESTONE_SLAB, ModBlocks.RUBBLED_LIMESTONE, 2);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUBBLED_LIMESTONE_STAIRS, ModBlocks.RUBBLED_LIMESTONE);
                stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, ModBlocks.RUBBLED_LIMESTONE_WALL, ModBlocks.RUBBLED_LIMESTONE);

                // Hinoki wood family (blocks existed without any recipe).
                woodFromLogs(ModBlocks.HINOKI_WOOD, ModBlocks.HINOKI_LOG);
                woodFromLogs(ModBlocks.STRIPPED_HINOKI_WOOD, ModBlocks.STRIPPED_HINOKI_LOG);
                planksFromLogs(ModBlocks.HINOKI_PLANKS, ModTags.Items.HINOKI_LOGS, 4);
                doorBuilder(ModBlocks.HINOKI_DOOR, Ingredient.of(ModBlocks.HINOKI_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.HINOKI_PLANKS), has(ModBlocks.HINOKI_PLANKS)).group("hinoki").save(output);
                trapdoorBuilder(ModBlocks.HINOKI_TRAPDOOR, Ingredient.of(ModBlocks.HINOKI_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.HINOKI_PLANKS), has(ModBlocks.HINOKI_PLANKS)).group("hinoki").save(output);
                stairBuilder(ModBlocks.HINOKI_STAIRS, Ingredient.of(ModBlocks.HINOKI_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.HINOKI_PLANKS), has(ModBlocks.HINOKI_PLANKS)).group("hinoki").save(output);
                slab(RecipeCategory.BUILDING_BLOCKS, ModBlocks.HINOKI_SLAB, ModBlocks.HINOKI_PLANKS);
                buttonBuilder(ModBlocks.HINOKI_BUTTON, Ingredient.of(ModBlocks.HINOKI_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.HINOKI_PLANKS), has(ModBlocks.HINOKI_PLANKS)).group("hinoki").save(output);
                pressurePlate(ModBlocks.HINOKI_PRESSURE_PLATE, ModBlocks.HINOKI_PLANKS);
                fenceBuilder(ModBlocks.HINOKI_FENCE, Ingredient.of(ModBlocks.HINOKI_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.HINOKI_PLANKS), has(ModBlocks.HINOKI_PLANKS)).group("hinoki").save(output);
                fenceGateBuilder(ModBlocks.HINOKI_FENCE_GATE, Ingredient.of(ModBlocks.HINOKI_PLANKS))
                        .unlockedBy(getHasName(ModBlocks.HINOKI_PLANKS), has(ModBlocks.HINOKI_PLANKS)).group("hinoki").save(output);
            }
        };

    }

    @Override
    public String getName() {
        return "Bugs, Bugs, and More Bugs! recipes";
    }
}