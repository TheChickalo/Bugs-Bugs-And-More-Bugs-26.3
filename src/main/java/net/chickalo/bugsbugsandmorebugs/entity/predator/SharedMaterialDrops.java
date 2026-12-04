package net.chickalo.bugsbugsandmorebugs.entity.predator;

import java.util.Map;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Chitin ({@code bugsbugsandmorebugs:chitin}) is owned and registered by the passive ecosystem package. This package
 * never registers it (no duplicate). At loot-table load, every arthropod in this package gets a Chitin pool appended
 * to its built-in loot table - but only if the Chitin item exists, so nothing is added and nothing fails before the
 * passive package is installed. Ordinary silk is vanilla String and is written directly in the JSON loot tables.
 *
 * Each roll is {@code itemWeight : emptyWeight} between Chitin and nothing.
 */
public final class SharedMaterialDrops {
    private SharedMaterialDrops() {}

    public static final Identifier CHITIN = PredatorContent.id("chitin");

    private record Rule(int rolls, int itemWeight, int emptyWeight) {}

    private static ResourceKey<LootTable> table(String entity) {
        return ResourceKey.create(Registries.LOOT_TABLE, PredatorContent.id("entities/" + entity));
    }

    /** Arthropod -> chitin. Average yield: centipede 0.5 (Rhyolite and Schist alike), spider 0.5, whip 1.0, beetle 0.67, larva 0.5, adult 0.25. */
    private static final Map<ResourceKey<LootTable>, Rule> RULES = Map.of(
        table("cave_centipede"), new Rule(1, 1, 1),
        table("burrow_spider"), new Rule(1, 1, 1),
        table("giant_whip_scorpion"), new Rule(2, 1, 1),
        table("giant_diving_beetle"), new Rule(1, 2, 1),
        table("antlion_larva"), new Rule(1, 1, 1),
        table("antlion"), new Rule(1, 1, 3));

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) return;
            Rule rule = RULES.get(key);
            if (rule == null) return;
            BuiltInRegistries.ITEM.getOptional(CHITIN).ifPresent(item -> tableBuilder.withPool(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(rule.rolls()))
                .add(LootItem.lootTableItem(item).setWeight(rule.itemWeight()))
                .add(EmptyLootItem.emptyItem().setWeight(rule.emptyWeight()))));
        });
    }
}
