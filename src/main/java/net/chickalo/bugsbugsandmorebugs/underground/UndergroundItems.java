package net.chickalo.bugsbugsandmorebugs.underground;

import java.util.List;
import java.util.function.Function;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.underground.item.BottledGlowwormItem;
import net.chickalo.bugsbugsandmorebugs.underground.item.FrassItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Items owned by this package. Authoritative registration point for Chitin and Cave Snail Shell
 * (Revision 2, non-negotiable -- see UndergroundArmorMaterials and UndergroundTags for the tags
 * that reference them) plus every other shared-economy item.
 *
 * Does NOT register a redundant "silk" item: ordinary silk continues to use minecraft:string
 * (Revision 2 #3). This package IS the authoritative source of the Glowworm Silk item -- if the
 * predator package's overlay also defines bugsbugsandmorebugs:glowworm_silk, that registration must
 * be removed from the predator package during integration (see the integration script / compat
 * report) so there is exactly one definition.
 */
public final class UndergroundItems {
    private UndergroundItems() {}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path); }

    // ---- raw materials -------------------------------------------------------------------
    /** NEW, distinct from legacy EXOSKELETON (Revision 2, non-negotiable). */
    public static final Item CHITIN = register("chitin", Item::new);
    public static final Item ELASTIC_CHITIN = register("elastic_chitin", Item::new);
    public static final Item ISOPOD_PLATE = register("isopod_plate", Item::new);
    public static final Item GLOWWORM_SILK = register("glowworm_silk", Item::new);
    /** NEW, distinct from the ordinary surface snail_shell (Revision 2, non-negotiable). */
    public static final Item CAVE_SNAIL_SHELL = register("cave_snail_shell", Item::new);
    public static final Item FRASS = register("frass", p -> new FrassItem(p.component(net.minecraft.core.component.DataComponents.COMPOSTABLE,
            new net.minecraft.world.item.component.Compostable(new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(85)))));

    // ---- bottled / secreted ----------------------------------------------------------------
    public static final Item BIOLUMINESCENT_SECRETION = register("bioluminescent_secretion", Item::new);
    public static final Item DEFENSIVE_SECRETION = register("defensive_secretion", Item::new);
    /** Applies UndergroundEffects.REPELLED for UndergroundTuning.REPELLENT_DURATION on consume. */
    public static final Item REPELLENT_SALVE = register("repellent_salve", p -> new Item(p.stacksTo(16)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumables.defaultDrink()
                    .consumeSeconds(1.6F)
                    .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                            new net.minecraft.world.effect.MobEffectInstance(UndergroundEffects.REPELLED, UndergroundTuning.REPELLENT_DURATION, 0)))
                    .build())));
    public static final Item BOTTLED_GLOWWORM = register("bottled_glowworm", p -> new BottledGlowwormItem(p.stacksTo(1)));

    // ---- food ----------------------------------------------------------------------------
    public static final Item BUG_MEAT = register("bug_meat", p -> new Item(p.food(UndergroundFoods.RAW_BUG_MEAT, Consumables.DEFAULT_FOOD)));
    public static final Item COOKED_BUG_MEAT = register("cooked_bug_meat", p -> new Item(p.food(UndergroundFoods.COOKED_BUG_MEAT, Consumables.DEFAULT_FOOD)));

    // ---- equipment -------------------------------------------------------------------------
    public static final Item CHITIN_HELMET = register("chitin_helmet", p -> new Item(armor(p, UndergroundArmorMaterials.CHITIN_ARMOR, ArmorType.HELMET)));
    public static final Item CHITIN_CHESTPLATE = register("chitin_chestplate", p -> new Item(armor(p, UndergroundArmorMaterials.CHITIN_ARMOR, ArmorType.CHESTPLATE)));
    public static final Item CHITIN_LEGGINGS = register("chitin_leggings", p -> new Item(armor(p, UndergroundArmorMaterials.CHITIN_ARMOR, ArmorType.LEGGINGS)));
    public static final Item CHITIN_BOOTS = register("chitin_boots", p -> new Item(armor(p, UndergroundArmorMaterials.CHITIN_ARMOR, ArmorType.BOOTS)));
    /**
     * Passive underwater helmet (Revision 2 #5): a mild, constant OXYGEN_BONUS (breathing
     * assistance, NOT a refillable reservoir -- see the predator package's Shellback Diving Helmet
     * for that) and a partial SUBMERGED_MINING_SPEED boost (improved underwater mining, not a full
     * Aqua-Affinity-equivalent fix). Deliberately does not obsolete, and is not obsoleted by, the
     * Shellback Diving Helmet: that item is better for long dives (active air refill), this one is
     * better for underwater mining and is reachable earlier.
     */
    public static final Item ISOPOD_HELM = register("isopod_helm", p -> new Item(armor(p, UndergroundArmorMaterials.ISOPOD_ARMOR, ArmorType.HELMET)
            .attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.OXYGEN_BONUS, new AttributeModifier(id("isopod_helm_oxygen"), 0.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD)
                    .add(Attributes.SUBMERGED_MINING_SPEED, new AttributeModifier(id("isopod_helm_mining"), 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.HEAD)
                    .build())));

    public static final List<Item> UNDERGROUND_EQUIPMENT = List.of(CHITIN_HELMET, CHITIN_CHESTPLATE, CHITIN_LEGGINGS, CHITIN_BOOTS, ISOPOD_HELM);
    public static final List<Item> UNDERGROUND_MATERIALS = List.of(CHITIN, ELASTIC_CHITIN, ISOPOD_PLATE, GLOWWORM_SILK, CAVE_SNAIL_SHELL, FRASS,
            BIOLUMINESCENT_SECRETION, DEFENSIVE_SECRETION, REPELLENT_SALVE, BOTTLED_GLOWWORM);
    public static final List<Item> UNDERGROUND_FOOD = List.of(BUG_MEAT, COOKED_BUG_MEAT);

    private static Item.Properties armor(Item.Properties p, net.minecraft.world.item.equipment.ArmorMaterial material, ArmorType type) {
        return p.humanoidArmor(material, type).durability(type.getDurability(material.durability()));
    }

    private static Item register(String name, Function<Item.Properties, Item> function) {
        return Registry.register(BuiltInRegistries.ITEM, id(name),
                function.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)))));
    }

    public static void registerUndergroundItems() {
        BugsBugsAndMoreBugs.LOGGER.info("Registering underground passive-ecosystem items for " + BugsBugsAndMoreBugs.MOD_ID);

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
            UNDERGROUND_MATERIALS.forEach(output::accept);
            UNDERGROUND_FOOD.forEach(output::accept);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> UNDERGROUND_EQUIPMENT.forEach(output::accept));
    }
}
