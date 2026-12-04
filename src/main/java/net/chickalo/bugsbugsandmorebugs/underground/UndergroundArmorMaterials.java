package net.chickalo.bugsbugsandmorebugs.underground;

import java.util.Map;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Armor tiers for this package. Mirrors the project's own {@code ElsewhereEquipmentMaterials}
 * pattern (same repair-tag naming convention: {@code repairs_<name>_equipment}) so the two line up.
 *
 * CHITIN sits deliberately BELOW Tin: a renewable early-game sidegrade, not a replacement for
 * Ferrum/Electrum/Indium (Revision 2 #9). ISOPOD is a helmet-only tier used solely by the Isopod
 * Helm; its underwater benefits come from attribute modifiers on the item itself (see
 * {@link UndergroundItems}), not from this material's raw defense numbers, and it deliberately has
 * NO refillable air-reservoir mechanic -- that is the predator package's Shellback Diving Helmet
 * (Revision 2 #5).
 */
public final class UndergroundArmorMaterials {
    private UndergroundArmorMaterials() {}

    public static final ArmorMaterial CHITIN_ARMOR = armor("chitin", 6, 1, 2, 2, 1, 9, 0.0F, SoundEvents.ARMOR_EQUIP_GENERIC);
    public static final ArmorMaterial ISOPOD_ARMOR = armor("isopod", 9, 2, 0, 0, 0, 9, 0.0F, SoundEvents.ARMOR_EQUIP_TURTLE);

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path);
    }

    private static TagKey<Item> repair(String name) {
        return TagKey.create(Registries.ITEM, id("repairs_" + name + "_equipment"));
    }

    private static ArmorMaterial armor(String name, int durability, int helmet, int chest, int legs, int boots,
                                        int enchantability, float toughness, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> equipSound) {
        return new ArmorMaterial(durability,
                Map.of(ArmorType.HELMET, helmet, ArmorType.CHESTPLATE, chest, ArmorType.LEGGINGS, legs, ArmorType.BOOTS, boots),
                enchantability, equipSound, toughness, 0.0F,
                repair(name), ResourceKey.create(EquipmentAssets.ROOT_ID, id(name)));
    }
}
