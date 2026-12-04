package net.chickalo.bugsbugsandmorebugs.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Marker block entity for Elsewhere portal surface blocks. It stores nothing and never ticks; it
 * exists only so the client can attach the parallax rift renderer. Gameplay (travel, teardown,
 * linking) never reads it, so a portal without one still works and simply shows the plain
 * animated texture.
 */
public class ElsewherePortalBlockEntity extends BlockEntity {
    public ElsewherePortalBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewherePortalBlockEntities.ELSEWHERE_PORTAL, pos, state);
    }
}
