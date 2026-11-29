package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.chickalo.bugsbugsandmorebugs.item.ModItems;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The horizon is a progression gate, not merely an incorrect-tool drop restriction. */
public final class SunderingHorizonBlock extends Block {
    public SunderingHorizonBlock(Properties properties) {
        super(properties);
    }

    private static boolean canMine(Player player) {
        // Future progression requirements (e.g. a dedicated enchantment) belong here.
        return player.isCreative() || player.getMainHandItem().is(ModItems.INDIUM_PICKAXE);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return canMine(player) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
    }

    /** Recheck the held item at actual server-side removal, including mid-break tool swaps. */
    public static void registerMiningGuard() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
                !(state.getBlock() instanceof SunderingHorizonBlock) || canMine(player));
    }
}
