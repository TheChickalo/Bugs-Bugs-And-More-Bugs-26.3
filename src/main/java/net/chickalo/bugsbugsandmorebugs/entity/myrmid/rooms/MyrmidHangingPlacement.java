package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveHangingBlock;
import net.chickalo.bugsbugsandmorebugs.block.custom.HangingAccentBlock;
import net.chickalo.bugsbugsandmorebugs.block.custom.LanternPlantBlock;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Hanging attachments are placed top-down after the structure and foliage, then their flags are derived
 * from the actual surviving neighbours. Shared by room and settlement placement. */
final class MyrmidHangingPlacement {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private MyrmidHangingPlacement() {}

    static boolean isHanging(BlockState s) {
        return s.getBlock() instanceof CaveHangingBlock || s.getBlock() instanceof HangingAccentBlock
            || s.getBlock() instanceof LanternPlantBlock;
    }

    static int place(ServerLevel level, Map<BlockPos, BlockState> pending) {
        List<BlockPos> order = new ArrayList<>(pending.keySet());
        order.sort(Comparator.comparingInt((BlockPos pos) -> pos.getY()).reversed());
        int placed = 0;
        for (BlockPos p : order) {
            BlockState s = pending.get(p);
            if (s.canSurvive(level, p)) {
                level.setBlock(p, s, FLAGS);
                placed++;
            } else {
                // This position was explicitly part of the template, not preserved surrounding terrain.
                level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        }
        for (BlockPos p : order) {
            BlockState s = level.getBlockState(p);
            if (!isHanging(s)) continue;
            BlockState above = level.getBlockState(p.above()), below = level.getBlockState(p.below());
            BlockState fixed = s;
            if (s.getBlock() instanceof CaveHangingBlock) {
                fixed = s.setValue(CaveHangingBlock.BASE, !above.is(s.getBlock()))
                         .setValue(CaveHangingBlock.TIP, !below.is(s.getBlock()));
            } else if (s.getBlock() instanceof HangingAccentBlock) {
                fixed = s.setValue(HangingAccentBlock.BASE, !above.is(s.getBlock()))
                         .setValue(HangingAccentBlock.TIP, !below.is(s.getBlock()));
            } else if (s.is(ModBlocks.LANTERN_VINE) && s.hasProperty(LanternPlantBlock.BASE)) {
                fixed = s.setValue(LanternPlantBlock.BASE, !above.is(ModBlocks.LANTERN_VINE));
            }
            if (!fixed.equals(s)) level.setBlock(p, fixed, FLAGS);
        }
        return placed;
    }
}
