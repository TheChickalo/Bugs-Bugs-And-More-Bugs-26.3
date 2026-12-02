package net.chickalo.bugsbugsandmorebugs.portal;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.ElsewherePortalBlock;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomes;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalForcer;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Where an entity standing in an Elsewhere portal comes out.
 *
 * <p>Vanilla does the rest: {@code ElsewherePortalBlock.entityInside} hands the entity to the vanilla
 * portal processor (eligibility, delay, nausea, cooldown, passengers and vehicles), which calls
 * {@link #destinationFor} once when the delay completes. Arrival puts the entity inside the paired
 * portal already on portal cooldown, which vanilla keeps re-arming while it stays there, so arrivals
 * never bounce straight back.
 *
 * <p>Resolution order:
 * <ol>
 *   <li>the portal this one is already linked to, if it is still intact;</li>
 *   <li>the nearest recorded, intact portal within {@link #LINK_RADIUS} of the 1:1 target;</li>
 *   <li>a newly generated 3x3 portal at the safest site near the target.</li>
 * </ol>
 * Only the destination chunk being verified is loaded; the search over candidates is in memory.
 */
public final class ElsewherePortalTravel {
    /** How far from the 1:1 target an existing portal may be and still be reused. */
    public static final int LINK_RADIUS = 128;
    /** How far from the target the generator looks for a natural site before forcing one. */
    public static final int SITE_RADIUS = 24;
    /** Generated portals use the minimum interior. */
    public static final int GENERATED_SIZE = ElsewherePortalShape.MIN_SIZE;
    /** In Elsewhere, surfaces above this are sky islands; prefer the ground beneath them. */
    public static final int ELSEWHERE_SKY_ISLAND_FLOOR = 176;
    /** At most this many existing candidates are verified (each may load one chunk). */
    private static final int MAX_CANDIDATES = 4;
    /** Relaxed pass: how many solid, natural blocks may be cut away to fit a portal. */
    private static final int MAX_CLEARED = 8;

    private ElsewherePortalTravel() {}

    public static ResourceKey<Level> targetDimension(ServerLevel from) {
        return from.dimension() == ModDimensions.ELSEWHEREDIM_LEVEL_KEY ? Level.OVERWORLD : ModDimensions.ELSEWHEREDIM_LEVEL_KEY;
    }

    public static @Nullable TeleportTransition destinationFor(ServerLevel level, Entity entity, BlockPos portalPos) {
        ServerLevel target = level.getServer().getLevel(targetDimension(level));
        if (target == null) {
            BugsBugsAndMoreBugs.LOGGER.warn("Elsewhere portal at {}: target dimension {} is not loaded",
                    portalPos, targetDimension(level));
            return null;   // vanilla treats null as "no trip this tick"
        }

        ElsewherePortalData here = ElsewherePortalData.get(level);
        ElsewherePortalData.PortalRecord entry = sourceRecord(level, here, portalPos);
        ElsewherePortalData.PortalRecord exit = resolveExit(level, target, here, entry);
        if (exit == null) return null;

        return transition(target, entity, entry.shape(), exit.shape());
    }

    // ------------------------------------------------------------------ source

    /** The record for the portal being used, creating one for unrecorded (legacy/command) portals. */
    private static ElsewherePortalData.PortalRecord sourceRecord(ServerLevel level, ElsewherePortalData data, BlockPos pos) {
        for (var r : data.containing(pos)) return r;
        Optional<ElsewherePortalShape> found = ElsewherePortalShape.fromPortalBlock(level, pos);
        if (found.isPresent()) {
            ElsewherePortalShape s = found.get();
            var r = new ElsewherePortalData.PortalRecord(s.base(), s.axis(), s.size(), Optional.empty());
            data.put(r);
            return r;
        }
        // A lone or malformed portal surface: travel from it, but don't record it.
        BlockState here = level.getBlockState(pos);
        Direction.Axis axis = here.is(ModBlocks.ELSEWHERE_PORTAL) ? here.getValue(ElsewherePortalBlock.AXIS) : Direction.Axis.X;
        return new ElsewherePortalData.PortalRecord(pos.below(), axis, 1, Optional.empty());
    }

    // ------------------------------------------------------------------ destination

    private static ElsewherePortalData.@Nullable PortalRecord resolveExit(ServerLevel from, ServerLevel to,
                                                                          ElsewherePortalData fromData,
                                                                          ElsewherePortalData.PortalRecord entry) {
        ElsewherePortalData toData = ElsewherePortalData.get(to);
        boolean recorded = fromData.byBase(entry.base()).isPresent();

        // 1. Existing link.
        if (entry.link().isPresent()) {
            Optional<ElsewherePortalData.PortalRecord> linked = toData.byBase(entry.link().get());
            if (linked.isPresent() && verify(to, toData, linked.get())) return linked.get();
            if (recorded) fromData.setLink(entry.base(), null);
        }

        BlockPos aim = clampToWorld(to, entry.base());

        // 2. Nearest intact recorded portal.
        int checked = 0;
        for (var candidate : toData.near(aim, LINK_RADIUS)) {
            if (checked++ >= MAX_CANDIDATES) break;
            if (verify(to, toData, candidate)) {
                pair(from, fromData, entry, recorded, toData, candidate);
                return candidate;
            }
        }

        // 3. Generate.
        Direction.Axis axis = entry.axis();
        ElsewherePortalShape site = findSite(to, aim, axis);
        if (site == null) return null;
        var created = ElsewherePortals.build(to, site);
        pair(from, fromData, entry, recorded, toData, created);
        return toData.byBase(created.base()).orElse(created);
    }

    /**
     * Links entry -> exit. The exit links back only if it has no link yet and the entry is in the
     * dimension the exit's links point to (so a portal in, say, the Nether never becomes the
     * "home" of an Elsewhere portal whose return trip goes to the Overworld).
     */
    private static void pair(ServerLevel from, ElsewherePortalData fromData, ElsewherePortalData.PortalRecord entry,
                             boolean recorded, ElsewherePortalData toData, ElsewherePortalData.PortalRecord exit) {
        if (recorded) fromData.setLink(entry.base(), exit.base());
        boolean backLinkable = from.dimension() == Level.OVERWORLD
                || from.dimension() == ModDimensions.ELSEWHEREDIM_LEVEL_KEY;
        if (recorded && backLinkable && exit.link().isEmpty()) toData.setLink(exit.base(), entry.base());
    }

    /** Loads the candidate's chunk if needed and checks the portal is still whole; drops it if not. */
    private static boolean verify(ServerLevel level, ElsewherePortalData data, ElsewherePortalData.PortalRecord r) {
        ensureChunk(level, r.base());
        if (r.shape().isActive(level)) return true;
        data.remove(r.base());
        return false;
    }

    private static void ensureChunk(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            ChunkPos chunk = ChunkPos.containing(pos);
            level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, PortalForcer.TICKET_RADIUS);
            level.getChunk(chunk.x(), chunk.z());
        }
    }

    private static BlockPos clampToWorld(ServerLevel level, BlockPos pos) {
        BlockPos inside = level.getWorldBorder().clampToBounds(pos.getX(), pos.getY(), pos.getZ());
        int y = Math.max(level.getMinY() + 8, Math.min(level.getMaxY() - 8, inside.getY()));
        return new BlockPos(inside.getX(), y, inside.getZ());
    }

    // ------------------------------------------------------------------ site selection

    /**
     * Finds (and if needed prepares) a place for a new portal near {@code aim}. Three passes over the
     * same nearest-first spiral of columns:
     * <ol>
     *   <li>strict: flat, fully supported ground, nothing to clear, no hazards;</li>
     *   <li>relaxed: a few natural blocks may be cut and a few missing floor blocks filled;</li>
     *   <li>forced: at the aim column itself, building a platform and clearing the space.</li>
     * </ol>
     * Only the chunks under the spiral are loaded, and only until a site is found.
     */
    private static @Nullable ElsewherePortalShape findSite(ServerLevel level, BlockPos aim, Direction.Axis preferred) {
        Direction.Axis other = preferred == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        int n = GENERATED_SIZE;

        for (int pass = 0; pass < 2; pass++) {
            boolean relaxed = pass == 1;
            for (int r = 0; r <= SITE_RADIUS; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;   // ring only
                        int x = aim.getX() + dx, z = aim.getZ() + dz;
                        int floor = floorY(level, x, z, n);
                        if (floor == Integer.MIN_VALUE) continue;
                        for (Direction.Axis axis : new Direction.Axis[]{preferred, other}) {
                            ElsewherePortalShape s = new ElsewherePortalShape(new BlockPos(x, floor - 1, z), axis, n);
                            if (prepareIfSuitable(level, s, relaxed)) return s;
                        }
                    }
                }
            }
        }

        // Forced: build at the aim column regardless, clamped into the buildable range.
        int floor = floorY(level, aim.getX(), aim.getZ(), n);
        if (floor == Integer.MIN_VALUE) floor = aim.getY();
        floor = Math.max(level.getMinY() + 8, Math.min(level.getMaxY() - n - 8, floor));
        BlockPos base = new BlockPos(aim.getX(), floor - 1, aim.getZ());
        if (!level.getWorldBorder().isWithinBounds(base)) {
            BugsBugsAndMoreBugs.LOGGER.warn("No room for an Elsewhere portal near {} in {}", aim, level.dimension());
            return null;
        }
        ElsewherePortalShape forced = new ElsewherePortalShape(base, preferred, n);
        clearAndSupport(level, forced, true);
        return forced;
    }

    /**
     * The y of the first open block above the ground at (x, z). In Elsewhere, a surface that belongs
     * to a sky island is skipped in favour of the ground below it, when there is one with enough
     * headroom. Returns {@code Integer.MIN_VALUE} for columns with no usable surface (void).
     */
    private static int floorY(ServerLevel level, int x, int z, int size) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (top <= level.getMinY() + 1) return Integer.MIN_VALUE;
        if (level.dimension() != ModDimensions.ELSEWHEREDIM_LEVEL_KEY || top <= ELSEWHERE_SKY_ISLAND_FLOOR) return top;
        // Only skip surfaces that really are sky islands; a tall mountain keeps its summit
        // rather than having a cave beneath it chosen instead.
        var surfaceBiome = level.getBiome(new BlockPos(x, top, z));
        if (!(surfaceBiome.is(ModBiomes.CLOUDCEDAR_FOREST) || surfaceBiome.is(ModBiomes.WINDCARVED_CRAGS)
                || surfaceBiome.is(ModBiomes.MISTFALL_GARDENS) || surfaceBiome.is(ModBiomes.VERMILION_ISLES))) {
            return top;
        }

        int headroom = size + 3;
        int open = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top - 1, z);
        for (int y = top - 1; y > level.getMinY() + 1; y--) {
            p.setY(y);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) {
                open++;
                continue;
            }
            if (y < ELSEWHERE_SKY_ISLAND_FLOOR && open >= headroom) return y + 1;
            open = 0;
        }
        return top;   // no ground under the island: fall back to the island surface
    }

    /** Checks a candidate site; for the relaxed pass also prepares it. */
    private static boolean prepareIfSuitable(ServerLevel level, ElsewherePortalShape s, boolean relaxed) {
        Footprint f = Footprint.of(s);
        if (!f.inBounds(level)) return false;

        int toClear = 0;
        for (BlockPos p : f.space) {
            BlockState st = level.getBlockState(p);
            if (isHazard(st)) return false;
            if (!st.getFluidState().isEmpty()) return false;         // no submerged portals
            if (st.isAir() || st.canBeReplaced()) continue;
            if (!relaxed || !isClearable(level, p, st)) return false;
            if (++toClear > MAX_CLEARED) return false;
        }

        int unsupported = 0;
        for (BlockPos p : f.floor) {
            BlockState st = level.getBlockState(p);
            if (isHazard(st) || isHazard(level.getBlockState(p.below()))) return false;
            if (!st.isFaceSturdy(level, p, Direction.UP) || !st.getFluidState().isEmpty()) {
                if (!relaxed) return false;
                unsupported++;
            }
        }
        if (unsupported > f.floor.size() / 3) return false;          // mostly floating: reject

        for (BlockPos p : f.baseRow) {                                 // ground the frame will replace
            BlockState st = level.getBlockState(p);
            if (isHazard(st) || st.hasBlockEntity() || st.getDestroySpeed(level, p) < 0) return false;
        }

        // A ring of hazard checks one block out from the floor, so we don't land beside lava.
        for (BlockPos p : f.ring) {
            if (isHazard(level.getBlockState(p)) || isHazard(level.getBlockState(p.above()))) return false;
        }

        if (relaxed) clearAndSupport(level, s, false);
        return true;
    }

    /** Clears the portal space and fills the floor under it. {@code force} also removes fluids. */
    private static void clearAndSupport(ServerLevel level, ElsewherePortalShape s, boolean force) {
        Footprint f = Footprint.of(s);
        BlockState platform = (level.dimension() == ModDimensions.ELSEWHEREDIM_LEVEL_KEY
                ? ModBlocks.COBBLED_RHYOLITE : Blocks.COBBLESTONE).defaultBlockState();
        for (BlockPos p : f.space) {
            BlockState st = level.getBlockState(p);
            if (st.isAir()) continue;
            if (!force && !st.canBeReplaced() && !isClearable(level, p, st)) continue;
            if (st.getDestroySpeed(level, p) < 0 && !st.canBeReplaced()) continue;   // never bedrock etc.
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (BlockPos p : f.floor) {
            BlockState st = level.getBlockState(p);
            boolean solid = st.isFaceSturdy(level, p, Direction.UP) && st.getFluidState().isEmpty();
            if (!solid || isHazard(st)) {
                if (st.getDestroySpeed(level, p) < 0 && !st.canBeReplaced()) continue;
                level.setBlock(p, platform, Block.UPDATE_ALL);
            }
        }
    }

    /** Natural, entity-free blocks the generator may cut away to make room. */
    private static boolean isClearable(ServerLevel level, BlockPos p, BlockState st) {
        if (st.hasBlockEntity()) return false;
        if (st.getDestroySpeed(level, p) < 0) return false;
        if (st.is(ModBlocks.VEILSTONE) || st.is(ModBlocks.ELSEWHERE_PORTAL)) return false;
        return st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS) || st.is(BlockTags.DIRT)
                || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD)
                || st.is(BlockTags.MINEABLE_WITH_PICKAXE) || st.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || st.is(BlockTags.SNOW) || st.is(Blocks.GRAVEL);
    }

    private static boolean isHazard(BlockState st) {
        return st.getFluidState().is(FluidTags.LAVA)
                || st.is(BlockTags.FIRE)
                || st.is(Blocks.MAGMA_BLOCK)
                || st.is(Blocks.CAMPFIRE) || st.is(Blocks.SOUL_CAMPFIRE)
                || st.is(Blocks.POWDER_SNOW)
                || st.is(Blocks.CACTUS)
                || st.is(Blocks.SWEET_BERRY_BUSH)
                || st.is(Blocks.POINTED_DRIPSTONE);
    }

    /**
     * The blocks a portal of shape {@code s} needs: the frame-and-interior plane plus one block of
     * standing room in front and behind ({@code space}), the ground under all of that ({@code floor}),
     * and the ground ring around the floor ({@code ring}).
     */
    private record Footprint(Set<BlockPos> space, Set<BlockPos> floor, Set<BlockPos> baseRow, Set<BlockPos> ring,
                             BlockPos min, BlockPos max) {
        /**
         * The frame's bottom row is sunk into the ground (base.y is the ground layer), so the
         * interior's lowest row is flush with the surrounding floor and arrivals step straight out.
         */
        static Footprint of(ElsewherePortalShape s) {
            Direction along = s.along();
            Direction normal = s.axis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
            int h = s.half() + 1;
            int top = s.size() + 1;
            Set<BlockPos> space = new HashSet<>(), floor = new HashSet<>(), baseRow = new HashSet<>(), ring = new HashSet<>();
            for (int i = -h; i <= h; i++) {
                for (int d = -1; d <= 1; d++) {
                    BlockPos column = s.base().relative(along, i).relative(normal, d);
                    for (int y = 1; y <= top; y++) space.add(column.above(y));
                    if (d == 0) {
                        baseRow.add(column);          // replaced by the frame's bottom row
                        floor.add(column.below());    // holds the frame up
                    } else {
                        floor.add(column);            // standing ground in front of / behind the portal
                    }
                }
            }
            for (int i = -h - 1; i <= h + 1; i++) {
                for (int d = -2; d <= 2; d++) {
                    if (Math.abs(i) <= h && Math.abs(d) <= 1) continue;
                    ring.add(s.base().relative(along, i).relative(normal, d));
                }
            }
            BlockPos lo = s.base().relative(along, -h).relative(normal, -1).below();
            BlockPos hi = s.base().relative(along, h).relative(normal, 1).above(top);
            return new Footprint(space, floor, baseRow, ring, lo, hi);
        }

        boolean inBounds(ServerLevel level) {
            return min.getY() > level.getMinY() + 1 && max.getY() < level.getMaxY() - 1
                    && level.getWorldBorder().isWithinBounds(min) && level.getWorldBorder().isWithinBounds(max);
        }
    }

    // ------------------------------------------------------------------ arrival

    /**
     * Maps the entity's relative position in the entry portal onto the exit portal (same rule as
     * vanilla's nether portal), then lets vanilla nudge it to a collision-free spot. Rotation is
     * relative: 0 when both portals share an axis, 90 when they are perpendicular, so the traveller
     * keeps walking "through" the portal.
     */
    private static TeleportTransition transition(ServerLevel target, Entity entity,
                                                 ElsewherePortalShape entry, ElsewherePortalShape exit) {
        EntityDimensions dims = entity.getDimensions(entity.getPose());
        Vec3 relative;
        if (entry.isValidSize()) {
            BlockUtil.FoundRectangle from = new BlockUtil.FoundRectangle(entry.interiorCorner(), entry.size(), entry.size());
            relative = entity.getRelativePortalPosition(entry.axis(), from);
        } else {
            relative = new Vec3(0.5, 0.0, 0.0);
        }

        boolean exitAlongX = exit.axis() == Direction.Axis.X;
        double span = exit.size();
        double lateral = dims.width() / 2.0 + Math.max(0.0, span - dims.width()) * clamp01(relative.x());
        double vertical = Math.max(0.0, span - dims.height()) * clamp01(relative.y());
        double through = 0.5 + Math.max(-0.4, Math.min(0.4, relative.z()));

        BlockPos corner = exit.interiorCorner();
        Vec3 aim = new Vec3(
                corner.getX() + (exitAlongX ? lateral : through),
                corner.getY() + vertical,
                corner.getZ() + (exitAlongX ? through : lateral));
        Vec3 landing = PortalShape.findCollisionFreePosition(aim, target, entity, dims);

        float yaw = entry.axis() == exit.axis() ? 0.0F : 90.0F;
        return new TeleportTransition(
                target, landing, Vec3.ZERO, yaw, 0.0F,
                Relative.union(Relative.DELTA, Relative.ROTATION),
                TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }
}
