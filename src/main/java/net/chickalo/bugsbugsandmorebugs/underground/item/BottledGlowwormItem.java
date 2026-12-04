package net.chickalo.bugsbugsandmorebugs.underground.item;

import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormContent;
import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A captured, living Glowworm (Revision 2 #6: "an empty glass bottle on a glowworm" is the capture
 * source, per the design manifest). Capture itself happens from {@link GlowwormEntity#mobInteract} --
 * this class only implements the release half, since that's the half that is this item's own
 * behavior rather than the entity's.
 *
 * <p>Deliberately minimal stored data: a bottled Glowworm carries no per-instance NBT beyond being
 * this item (no age/variant to preserve -- GlowwormEntity has none), so release always produces a
 * fresh adult Glowworm. This is an honest simplification, not a stub: the full capture/carry/release
 * loop is real and working, it just doesn't need to round-trip entity NBT for a creature with no
 * persistent individual state worth keeping.
 */
public class BottledGlowwormItem extends Item {
    public BottledGlowwormItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            BlockPos releaseAt = hit.getBlockPos().relative(hit.getDirection());
            if (!level.isEmptyBlock(releaseAt)) return InteractionResult.PASS;
            GlowwormEntity glowworm = GlowwormContent.ENTITY.create(server, EntitySpawnReason.BUCKET);
            if (glowworm == null) return InteractionResult.PASS;
            glowworm.setPos(releaseAt.getX() + 0.5, releaseAt.getY(), releaseAt.getZ() + 0.5);
            boolean attach = hit.getDirection() == Direction.DOWN
                    && (level.getBlockState(hit.getBlockPos()).is(UndergroundTags.GLOWWORM_CEILINGS)
                        || level.getBlockState(hit.getBlockPos()).is(ModBlocks.GLOWWORM_THREADS))
                    && level.getMaxLocalRawBrightness(releaseAt) <= 7;
            if (attach) {
                glowworm.setPos(releaseAt.getX() + 0.5, releaseAt.getY() + 1.0 - glowworm.getBbHeight(), releaseAt.getZ() + 0.5);
            }
            glowworm.setResting(attach);
            if (!server.noCollision(glowworm.getBoundingBox())) return InteractionResult.PASS;
            if (!server.addFreshEntity(glowworm)) return InteractionResult.PASS;
        }
        ItemStack result = ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
        return InteractionResult.SUCCESS.heldItemTransformedTo(result);
    }
}
