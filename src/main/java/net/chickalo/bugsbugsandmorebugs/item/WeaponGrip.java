package net.chickalo.bugsbugsandmorebugs.item;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Grip is derived from the actual equipped stacks, never from a client packet. */
public final class WeaponGrip {
    private WeaponGrip() {}

    public enum Kind {
        NONE("", 0, 0, 0),
        GREATSWORD("greatsword", 20, 20, 8),
        HALBERD("halberd", 10, 9, 4);

        public final String animationName;
        public final int cooldownTicks, fullClipTicks, chainJoinTicks;
        Kind(String name, int cooldown, int full, int join) {
            animationName = name;
            cooldownTicks = cooldown;
            fullClipTicks = full;
            chainJoinTicks = join;
        }
        public int chainClipTicks() { return this == GREATSWORD ? 15 : 9; }
    }

    public static Kind kind(ItemStack stack) {
        if (stack.is(ModItems.FERRUM_BROADSWORD) || stack.is(ModItems.TIN_BROADSWORD)
                || stack.is(ModItems.ELECTRUM_BROADSWORD) || stack.is(ModItems.INDIUM_BROADSWORD))
            return Kind.GREATSWORD;
        if (stack.is(ModItems.FERRUM_HALBERD) || stack.is(ModItems.TIN_HALBERD)
                || stack.is(ModItems.ELECTRUM_HALBERD) || stack.is(ModItems.INDIUM_HALBERD))
            return Kind.HALBERD;
        return Kind.NONE;
    }

    public static boolean oneHanded(Player player) {
        return !player.getOffhandItem().isEmpty();
    }

    private static final Identifier DAMAGE = id("grip_damage");
    private static final Identifier REACH = id("grip_reach");
    private static final Identifier SWEEP = id("grip_sweep");

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", path);
    }

    public static void update(Player player) {
        Kind kind = player.isAlive() && !player.isSpectator() ? kind(player.getMainHandItem()) : Kind.NONE;
        boolean one = oneHanded(player);
        double damage = one ? switch (kind) {
            case GREATSWORD -> -0.20;
            case HALBERD -> -0.15;
            default -> 0;
        } : 0;
        double reach = kind == Kind.HALBERD ? (one ? 0.5 : 1.0) : 0;
        // Extra vanilla sweep ratio; Sweeping Edge remains additive.
        double sweep = kind == Kind.GREATSWORD ? (one ? 0.20 : 0.60) : 0;

        modifier(player, Attributes.ATTACK_DAMAGE, DAMAGE, damage, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH, reach, AttributeModifier.Operation.ADD_VALUE);
        modifier(player, Attributes.SWEEPING_DAMAGE_RATIO, SWEEP, sweep, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void modifier(Player player, Holder<Attribute> attribute, Identifier id,
                                 double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier previous = instance.getModifier(id);
        if (amount == 0) {
            if (previous != null) instance.removeModifier(id);
        } else if (previous == null || previous.amount() != amount || previous.operation() != operation) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }
}
