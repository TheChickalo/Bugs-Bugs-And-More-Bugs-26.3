package net.chickalo.bugsbugsandmorebugs.portal;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.ElsewherePortalBlock;
import net.chickalo.bugsbugsandmorebugs.block.custom.VeilstoneBlock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;

/**
 * Activation and deactivation of Elsewhere portals. Everything that writes portal blocks lives here,
 * so the rules about update flags and re-entrancy are in one place.
 *
 * <p>All bulk writes use {@link #QUIET}: clients are told about the change, but neighbouring blocks
 * are not asked to re-check their shape. Without that, half-built or half-removed portals would see
 * missing neighbours mid-operation and start tearing themselves down (vanilla's nether portal builder
 * uses the same flags for the same reason).
 */
public final class ElsewherePortals {
    /** Send to clients, skip neighbour shape updates. */
    public static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Set while this class is removing blocks itself, so removal hooks don't re-enter it. */
    private static boolean dismantling;

    private ElsewherePortals() {}

    public static void register() {
        ElsewherePortalTravel.register();
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(Items.AMETHYST_SHARD)) return InteractionResult.PASS;

            // Like a Nether portal: any frame block, or anything inside the opening, will do.
            // Both sides validate. The client needs a SUCCESS to send the use packet and swing the
            // arm; the server re-validates against its own world and is the only side that writes.
            Optional<ElsewherePortalShape> shape =
                    ElsewherePortalShape.findDormantAround(level, hit.getBlockPos(), hit.getDirection());
            if (shape.isEmpty()) return InteractionResult.PASS;   // nothing consumed

            if (level instanceof ServerLevel server) {
                activate(server, shape.get());
                if (!player.isCreative()) stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        });
    }

    /** Lights a validated dormant frame. Server only. */
    public static void activate(ServerLevel level, ElsewherePortalShape shape) {
        // Frame first, then interior, so every portal block is born next to a charged frame.
        for (BlockPos p : shape.frameInChargeOrder()) {
            BlockState s = level.getBlockState(p);
            if (VeilstoneBlock.isDormant(s)) level.setBlock(p, s.setValue(VeilstoneBlock.CHARGED, true), QUIET);
        }
        BlockState portal = ModBlocks.ELSEWHERE_PORTAL.defaultBlockState()
                .setValue(ElsewherePortalBlock.AXIS, shape.axis());
        for (BlockPos p : shape.interior()) level.setBlock(p, portal, QUIET);

        ElsewherePortalData data = ElsewherePortalData.get(level);
        data.remove(shape.base());
        data.put(new ElsewherePortalData.PortalRecord(shape.base(), shape.axis(), shape.size(), Optional.empty()));

        BlockPos centre = shape.base().above(shape.half() + 1);
        level.playSound(null, centre, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.4F, 0.6F);
        level.playSound(null, centre, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.3F);
    }

    /**
     * Collapses every recorded portal whose plane contains {@code pos}: interior portal blocks become
     * air and surviving charged frame blocks return to dormant Veilstone. No drops are produced
     * (portal blocks have none, and frame blocks stay in the world). Server only; safe to call from
     * block removal hooks.
     *
     * <p>If no record covers {@code pos} (a command-placed or legacy portal), the shape is rebuilt
     * from neighbouring portal blocks where possible; otherwise the vanilla-style
     * {@code updateShape} cascade in {@link ElsewherePortalBlock} clears the rest.
     */
    public static void dismantleAt(ServerLevel level, BlockPos pos) {
        if (dismantling) return;
        dismantling = true;
        try {
            ElsewherePortalData data = ElsewherePortalData.get(level);
            List<ElsewherePortalData.PortalRecord> hits = data.containing(pos);
            if (hits.isEmpty()) {
                for (var d : net.minecraft.core.Direction.values()) {
                    Optional<ElsewherePortalShape> found = ElsewherePortalShape.fromPortalBlock(level, pos.relative(d));
                    if (found.isPresent()) {
                        clear(level, found.get());
                        break;
                    }
                }
                return;
            }
            for (ElsewherePortalData.PortalRecord r : hits) {
                data.remove(r.base());
                clear(level, r.shape());
            }
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.5F);
        } finally {
            dismantling = false;
        }
    }

    private static void clear(ServerLevel level, ElsewherePortalShape shape) {
        for (BlockPos p : shape.interior()) {
            if (level.getBlockState(p).is(ModBlocks.ELSEWHERE_PORTAL)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
        for (BlockPos p : shape.frameInChargeOrder()) {
            BlockState s = level.getBlockState(p);
            if (VeilstoneBlock.isCharged(s)) level.setBlock(p, s.setValue(VeilstoneBlock.CHARGED, false), QUIET);
        }
    }

    public static boolean isDismantling() {
        return dismantling;
    }

    /**
     * Builds and lights a brand new portal (used for generated destination portals). The caller has
     * already prepared a clear, supported site. Returns the record that was stored.
     */
    public static ElsewherePortalData.PortalRecord build(ServerLevel level, ElsewherePortalShape shape) {
        BlockState frame = ModBlocks.VEILSTONE.defaultBlockState();
        for (BlockPos p : shape.frameInChargeOrder()) level.setBlock(p, frame, QUIET);
        activate(level, shape);
        BugsBugsAndMoreBugs.LOGGER.debug("Generated Elsewhere portal at {} in {}", shape.base(), level.dimension());
        return ElsewherePortalData.get(level).byBase(shape.base()).orElseThrow();
    }
}
