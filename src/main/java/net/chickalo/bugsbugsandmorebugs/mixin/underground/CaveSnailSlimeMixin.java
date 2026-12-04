package net.chickalo.bugsbugsandmorebugs.mixin.underground;

import net.chickalo.bugsbugsandmorebugs.entity.snail.SnailContent;
import net.chickalo.bugsbugsandmorebugs.entity.snail.SnailEntity;
import net.chickalo.bugsbugsandmorebugs.entity.snail.SnailSlimeBlock;
import net.chickalo.bugsbugsandmorebugs.underground.UndergroundTags;
import net.chickalo.bugsbugsandmorebugs.entity.cavesnail.CaveSnailEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Revision 2 #6: SnailEntity#depositSlime (private) hardcodes a {@code #minecraft:sand} floor
 * requirement, which no cave floor (stone, deepslate, calcite, etc.) satisfies -- without this fix
 * Cave Snails would inherit fully working slime-deposit code that can simply never fire. Since the
 * method is private, it cannot be overridden; it is redirected here instead, only for instances that
 * are actually a CaveSnailEntity, so the surface SnailEntity's own sand-floor behavior is completely
 * untouched.
 *
 * NOTE: this Mixin's {@code method} target string ("depositSlime") is written to match the real method
 * signature confirmed by reading SnailEntity.java directly in this sandbox, but has NOT been verified
 * against a live Mixin transformer (no Minecraft runtime is available here) -- same caveat as
 * CaveBeetleMoltMixin.
 */
@Mixin(SnailEntity.class)
public abstract class CaveSnailSlimeMixin {
    @Shadow private BlockPos lastDeposit;

    @Inject(method = "depositSlime", at = @At("HEAD"), cancellable = true)
    private void bugs$caveFloorSlime(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof CaveSnailEntity snail)) return;
        BlockPos pos = snail.blockPosition();
        if (pos.equals(lastDeposit)
                || !level.getBlockState(pos.below()).is(UndergroundTags.CAVE_SNAIL_SLIME_SURFACES)
                || !level.getFluidState(pos).isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        BlockState existing = level.getBlockState(pos);
        boolean placed;
        if (existing.is(SnailContent.SLIME)) {
            int layers = existing.getValue(SnailSlimeBlock.LAYERS);
            placed = layers < 4 && level.setBlock(pos, existing.setValue(SnailSlimeBlock.LAYERS, layers + 1), 3);
        } else if (existing.isAir()) {
            placed = level.setBlock(pos, SnailContent.SLIME.defaultBlockState(), 3);
        } else {
            placed = false;
        }
        if (placed) {
            lastDeposit = pos.immutable();
            level.levelEvent(2001, pos, Block.getId(SnailContent.SLIME.defaultBlockState()));
        }
        cir.setReturnValue(placed);
    }
}
