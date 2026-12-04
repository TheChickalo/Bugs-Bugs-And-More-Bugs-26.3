package net.chickalo.bugsbugsandmorebugs.entity.predator.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Buoyancy Bladder (Air Reservoir + Hydrophobic Shell + Silk Membrane): an emergency-ascent float, NOT an air supply.
 * Used while submerged it inflates and throws you upward (about 6-8 blocks through still water), cancelling most
 * horizontal drift. 6 s cooldown, 32 uses, repaired with Hydrophobic Shell. It does nothing on land.
 * Division of labour: Shellback Diving Helmet = stored air; Isopod Helm (passive package) = underwater mining and
 * modest breathing; Bladder = getting back up fast. None replaces Respiration or Water Breathing.
 */
public class BuoyancyBladderItem extends Item {
    public BuoyancyBladderItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isEyeInFluid(FluidTags.WATER)) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        Vec3 v = player.getDeltaMovement();
        // Applied on both sides: player movement is client-authoritative, the server mirrors it.
        player.setDeltaMovement(v.x * 0.3, Math.max(v.y, 0.0) + 1.15, v.z * 0.3);
        player.resetFallDistance();
        if (level instanceof ServerLevel server) {
            player.needsSync = true;
            server.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, player.getX(), player.getY() + 0.5, player.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
            server.playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 1.0F, 1.2F);
            stack.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }
}
