package net.chickalo.bugsbugsandmorebugs.entity.predator.item;

import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Shellback Diving Helmet (Hydrophobic Shell + Air Reservoir + Silk Membrane seal).
 *
 * Early-game, reusable: holds 15 s of air (300 ticks). Underwater it tops up your breath from the
 * reservoir before your own air bar drains; out of water it refills in ~1.5 s. It stacks with
 * Respiration and with Water Breathing potions rather than replacing them: Respiration III alone is
 * about +45 s per dive and a potion is 3-8 minutes, so both stay worth getting. Armour value is
 * leather-cap level (2) so it is not a combat helmet.
 */
public class DivingHelmetItem extends Item {
    public static final int CAPACITY = 300;
    private static final int REFILL_PER_TICK = 10;

    public DivingHelmetItem(Properties properties) { super(properties); }

    public static int charge(ItemStack stack) { return stack.getOrDefault(PredatorItems.AIR_CHARGE, CAPACITY); }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (slot != EquipmentSlot.HEAD || !(owner instanceof LivingEntity wearer)) return;
        int charge = charge(stack);
        if (wearer.isEyeInFluid(FluidTags.WATER)) {
            int air = wearer.getAirSupply();
            int max = wearer.getMaxAirSupply();
            if (charge > 0 && air < max) {
                // Cancel this tick's drain (and a little more) while the reservoir lasts.
                int give = Math.min(Math.min(2, charge), max - air);
                wearer.setAirSupply(air + give);
                charge -= give;
                if (level.getGameTime() % 20 == 0) {
                    level.sendParticles(ParticleTypes.BUBBLE, wearer.getX(), wearer.getEyeY(), wearer.getZ(), 2, 0.15, 0.1, 0.15, 0.02);
                }
            }
        } else if (charge < CAPACITY) {
            charge = Math.min(CAPACITY, charge + REFILL_PER_TICK);
        }
        if (charge != charge(stack)) stack.set(PredatorItems.AIR_CHARGE, charge);
    }

    // While the reservoir is not full the bar shows air; otherwise it falls back to normal durability.
    @Override public boolean isBarVisible(ItemStack stack) { return charge(stack) < CAPACITY || super.isBarVisible(stack); }
    @Override public int getBarWidth(ItemStack stack) {
        return charge(stack) < CAPACITY ? Math.round(13.0F * charge(stack) / CAPACITY) : super.getBarWidth(stack);
    }
    @Override public int getBarColor(ItemStack stack) { return charge(stack) < CAPACITY ? 0x6FC3E8 : super.getBarColor(stack); }
}
