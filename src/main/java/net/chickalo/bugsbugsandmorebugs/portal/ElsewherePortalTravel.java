package net.chickalo.bugsbugsandmorebugs.portal;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.ElsewherePortalBlock;
import net.chickalo.bugsbugsandmorebugs.worldgen.biome.ModBiomes;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.Optional;
import java.util.Set;

/**
 * Where an entity standing in an Elsewhere portal comes out.
 *
 * <p>Destination preparation runs during the vanilla portal warmup. Only a loaded,
 * validated exit is handed to the vanilla teleport processor.
 */
public final class ElsewherePortalTravel {
    public static final int LINK_RADIUS = 128;
    private static final int SITE_RADIUS = 8;
    public static final int GENERATED_SIZE = ElsewherePortalShape.MIN_SIZE;
    public static final int ELSEWHERE_SKY_ISLAND_FLOOR = 176;
    private static final int MAX_CANDIDATES = 4;
    private static final int MAX_PENDING = 4;
    private static final int LOAD_RADIUS = 0;
    private static final long TIMEOUT = TimeUnit.SECONDS.toNanos(120);
    private static final long RETRY_DELAY = TimeUnit.SECONDS.toNanos(5);
    private static final Map<Source, Preparation> PREPARATIONS = new HashMap<>();

    /** Relaxed pass: how many solid, natural blocks may be cut away to fit a portal. */
    private static final int MAX_CLEARED = 8;

    private ElsewherePortalTravel() {}

    public static ResourceKey<Level> targetDimension(ServerLevel from) {
        return from.dimension() == ModDimensions.ELSEWHEREDIM_LEVEL_KEY ? Level.OVERWORLD : ModDimensions.ELSEWHEREDIM_LEVEL_KEY;
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = System.nanoTime();
            PREPARATIONS.entrySet().removeIf(e -> e.getKey().level().getServer() == server
                    && now - e.getValue().lastUse >= RETRY_DELAY);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server ->
                PREPARATIONS.keySet().removeIf(key -> key.level().getServer() == server));
    }

    private record Source(ServerLevel level, BlockPos base) {}

    private static final class Preparation {
        final long started = System.nanoTime();
        final List<BlockPos> candidates;
        final BlockPos aim;
        long lastUse = started;
        long failedAt;
        long ticketTick;
        int nextCandidate;
        Set<ChunkPos> chunks;
        ChunkPos sendChunk;
        CompletableFuture<?> loading;
        ElsewherePortalData.PortalRecord exit;

        Preparation(ServerLevel target, ElsewherePortalData.PortalRecord entry) {
            ElsewherePortalData data = ElsewherePortalData.get(target);
            aim = clampToWorld(target, entry.base());
            candidates = new ArrayList<>();
            entry.link().filter(base -> data.byBase(base).isPresent()).ifPresent(candidates::add);
            data.near(aim, LINK_RADIUS).stream().map(ElsewherePortalData.PortalRecord::base)
                    .filter(base -> !candidates.contains(base)).limit(MAX_CANDIDATES).forEach(candidates::add);
        }
    }

    public static boolean prepare(ServerLevel level, Entity entity, BlockPos portalPos) {
        ServerLevel target = level.getServer().getLevel(targetDimension(level));
        if (target == null) return false;
        ElsewherePortalData here = ElsewherePortalData.get(level);
        var entry = sourceRecord(level, here, portalPos);
        Source key = new Source(level, entry.base());
        long now = System.nanoTime();
        Preparation work = PREPARATIONS.get(key);
        if (work == null || (work.failedAt != 0 && now - work.failedAt >= RETRY_DELAY)) {
            long pending = PREPARATIONS.values().stream().filter(p -> p.exit == null && p.failedAt == 0).count();
            if (pending >= MAX_PENDING) return false;
            work = new Preparation(target, entry);
            PREPARATIONS.put(key, work);
        }
        work.lastUse = now;
        if (work.failedAt != 0) {
            entity.setPortalCooldown(100);
            return false;
        }
        if (work.exit != null) {
            if (loaded(target, work.chunks) && work.exit.shape().isActive(target)) {
                refreshTicket(target, work);
                return readyForTravel(target, work, entity, entry.base());
            }
            PREPARATIONS.remove(key);
            return false;
        }
        if (now - work.started >= TIMEOUT) return fail(work, entity, entry.base(), "terrain loading timed out");

        boolean generate = work.nextCandidate == work.candidates.size();
        BlockPos base = generate ? work.aim : work.candidates.get(work.nextCandidate);
        if (work.loading == null) {
            work.chunks = generate ? Set.of(ChunkPos.containing(base))
                    : targetChunks(target, base);
            if (carriesPlayer(entity)) requestSendChunk(target, work, ChunkPos.containing(base));
            work.loading = CompletableFuture.allOf(work.chunks.stream().map(chunk ->
                    target.getChunkSource().addTicketAndLoadWithRadius(TicketType.PORTAL, chunk, LOAD_RADIUS)
                            .thenAccept(value -> {
                                if (!(value instanceof ChunkResult<?> result) || !result.isSuccess()) {
                                    throw new IllegalStateException("Portal chunk could not be loaded: " + chunk);
                                }
                            })).toArray(CompletableFuture<?>[]::new));
            work.ticketTick = target.getGameTime();
        }
        refreshTicket(target, work);
        if (!work.loading.isDone()) return false;
        if (work.loading.isCompletedExceptionally()) {
            return fail(work, entity, entry.base(), "terrain loading failed");
        }
        if (!loaded(target, work.chunks)) return false;

        ElsewherePortalData there = ElsewherePortalData.get(target);
        if (generate) {
            ElsewherePortalShape site = findSite(target, work.aim, entry.axis(), work.chunks.iterator().next());
            if (site == null) return fail(work, entity, entry.base(), "no safe site within the loaded terrain");
            work.exit = ElsewherePortals.build(target, site);
        } else {
            var candidate = there.byBase(base).orElse(null);
            if (candidate != null && candidate.shape().isActive(target)) {
                if (landing(target, entity, candidate.shape()) != null) work.exit = candidate;
            } else {
                there.remove(base);
            }
            if (work.exit == null) {
                work.loading = null;
                work.nextCandidate++;
                return false;
            }
        }
        pair(level, here, entry, here.byBase(entry.base()).isPresent(), there, work.exit);
        BugsBugsAndMoreBugs.LOGGER.debug("Prepared Elsewhere portal at {} in {} ms",
                entry.base(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - work.started));
        return readyForTravel(target, work, entity, entry.base());
    }

    private static boolean carriesPlayer(Entity entity) {
        return entity instanceof ServerPlayer || (entity.isVehicle() && entity.countPlayerPassengers() > 0);
    }

    private static boolean readyForTravel(ServerLevel level, Preparation work, Entity entity, BlockPos source) {
        Vec3 at = landing(level, entity, work.exit.shape());
        if (at == null) return fail(work, entity, source, "there is no supported landing with enough clearance");
        if (!carriesPlayer(entity)) return true;

        ChunkPos chunk = ChunkPos.containing(BlockPos.containing(at));
        requestSendChunk(level, work, chunk);
        if (level.getChunkSource().chunkMap.getChunkToSend(chunk.pack()) != null) return true;
        if (System.nanoTime() - work.started >= TIMEOUT) {
            return fail(work, entity, source, "destination lighting or chunk delivery timed out");
        }
        return false;
    }

    private static void requestSendChunk(ServerLevel level, Preparation work, ChunkPos chunk) {
        if (!chunk.equals(work.sendChunk)) {
            work.sendChunk = chunk;
            level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, 1);
        }
    }

    private static boolean fail(Preparation work, Entity entity, BlockPos base, String reason) {
        work.failedAt = System.nanoTime();
        entity.setPortalCooldown(100);
        work.loading = null;
        BugsBugsAndMoreBugs.LOGGER.warn("Elsewhere portal at {}: {}", base, reason);
        if (entity instanceof ServerPlayer player) {
            player.sendOverlayMessage(Component.translatable("message.bugsbugsandmorebugs.portal_wait_failed"));
        }
        return false;
    }

    private static void refreshTicket(ServerLevel target, Preparation work) {
        long tick = target.getGameTime();
        if (tick - work.ticketTick >= 100) {
            for (ChunkPos chunk : work.chunks) {
                target.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, LOAD_RADIUS);
            }
            if (work.sendChunk != null) target.getChunkSource().addTicketWithRadius(TicketType.PORTAL, work.sendChunk, 1);
            work.ticketTick = tick;
        }
    }

    private static Set<ChunkPos> targetChunks(ServerLevel target, BlockPos base) {
        var candidate = ElsewherePortalData.get(target).byBase(base);
        if (candidate.isEmpty()) return Set.of(ChunkPos.containing(base));

        Footprint footprint = Footprint.of(candidate.get().shape());
        Set<ChunkPos> chunks = new HashSet<>();
        ChunkPos min = ChunkPos.containing(footprint.min());
        ChunkPos max = ChunkPos.containing(footprint.max());
        for (int x = min.x(); x <= max.x(); x++) {
            for (int z = min.z(); z <= max.z(); z++) chunks.add(new ChunkPos(x, z));
        }
        return chunks;
    }

    private static boolean loaded(ServerLevel level, Set<ChunkPos> chunks) {
        for (ChunkPos chunk : chunks) {
            if (level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null) return false;
        }
        return true;
    }

    private static boolean loadedRectangle(ServerLevel level, ChunkPos min, ChunkPos max) {
        for (int x = min.x(); x <= max.x(); x++) {
            for (int z = min.z(); z <= max.z(); z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) return false;
            }
        }
        return true;
    }

    public static @Nullable TeleportTransition destinationFor(ServerLevel level, Entity entity, BlockPos portalPos) {
        var entry = sourceRecord(level, ElsewherePortalData.get(level), portalPos);
        Preparation work = PREPARATIONS.get(new Source(level, entry.base()));
        ServerLevel target = level.getServer().getLevel(targetDimension(level));
        if (target == null || work == null || work.exit == null || !loaded(target, work.chunks)) return null;
        Vec3 landing = landing(target, entity, work.exit.shape());
        if (landing == null) return null;
        if (carriesPlayer(entity) &&
                target.getChunkSource().chunkMap.getChunkToSend(ChunkPos.containing(BlockPos.containing(landing)).pack()) == null) {
            return null;
        }
        float yaw = entry.axis() == work.exit.axis() ? 0.0F : 90.0F;
        return new TeleportTransition(target, landing, Vec3.ZERO, yaw, 0.0F, Relative.ROTATION,
                TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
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
     * The whole footprint stays within the preloaded chunk neighborhood.
     */
    private static @Nullable ElsewherePortalShape findSite(ServerLevel level, BlockPos aim,
                                                            Direction.Axis preferred, ChunkPos chunk) {
        Direction.Axis other = preferred == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        int n = GENERATED_SIZE;

        Map<BlockPos, Integer> heights = new HashMap<>();
        Direction.Axis[] axes = {preferred, other};
        for (int pass = 0; pass < 2; pass++) {
            boolean relaxed = pass == 1;
            for (int r = 0; r <= SITE_RADIUS; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;   // ring only
                        int x = aim.getX() + dx, z = aim.getZ() + dz;
                        if ((x >> 4) != chunk.x() || (z >> 4) != chunk.z()) continue;
                        BlockPos column = new BlockPos(x, 0, z);
                        int floor = heights.computeIfAbsent(column, p -> floorY(level, p.getX(), p.getZ(), n));
                        if (floor == Integer.MIN_VALUE) continue;
                        for (Direction.Axis axis : axes) {
                            ElsewherePortalShape s = new ElsewherePortalShape(new BlockPos(x, floor - 1, z), axis, n);
                            if (prepareIfSuitable(level, s, relaxed, chunk)) return s;
                        }
                    }
                }
            }
        }

        // Forced: build at the aim column regardless, clamped into the buildable range.
        int x = Math.clamp(aim.getX(), chunk.getMinBlockX() + 3, chunk.getMaxBlockX() - 3);
        int z = Math.clamp(aim.getZ(), chunk.getMinBlockZ() + 3, chunk.getMaxBlockZ() - 3);
        int floor = floorY(level, x, z, n);
        if (floor == Integer.MIN_VALUE) floor = aim.getY();
        floor = Math.max(level.getMinY() + 8, Math.min(level.getMaxY() - n - 8, floor));
        BlockPos base = new BlockPos(x, floor - 1, z);
        if (!level.getWorldBorder().isWithinBounds(base)) {
            BugsBugsAndMoreBugs.LOGGER.warn("No room for an Elsewhere portal near {} in {}", aim, level.dimension());
            return null;
        }
        ElsewherePortalShape forced = new ElsewherePortalShape(base, preferred, n);
        Footprint footprint = Footprint.of(forced);
        if (!footprint.inBounds(level) || !footprint.withinChunk(chunk)) return null;
        for (Set<BlockPos> blocks : List.of(footprint.space(), footprint.floor(), footprint.baseRow())) {
            for (BlockPos pos : blocks) {
                BlockState state = level.getBlockState(pos);
                if (state.hasBlockEntity() || state.is(ModBlocks.VEILSTONE) || state.getDestroySpeed(level, pos) < 0) {
                    return null;
                }
            }
        }
        for (BlockPos pos : footprint.ring()) {
            if (isHazard(level.getBlockState(pos)) || isHazard(level.getBlockState(pos.above()))) return null;
        }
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
    private static boolean prepareIfSuitable(ServerLevel level, ElsewherePortalShape s, boolean relaxed, ChunkPos chunk) {
        Footprint f = Footprint.of(s);
        if (!f.inBounds(level) || !f.withinChunk(chunk)) return false;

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
            BlockPos lo = s.base().relative(along, -h - 1).relative(normal, -2).below();
            BlockPos hi = s.base().relative(along, h + 1).relative(normal, 2).above(top);
            return new Footprint(space, floor, baseRow, ring, lo, hi);
        }

        boolean withinChunk(ChunkPos chunk) {
            return chunk.equals(ChunkPos.containing(min)) && chunk.equals(ChunkPos.containing(max));
        }

        boolean inBounds(ServerLevel level) {
            return min.getY() > level.getMinY() + 1 && max.getY() < level.getMaxY() - 1
                    && level.getWorldBorder().isWithinBounds(min) && level.getWorldBorder().isWithinBounds(max);
        }
    }

    // ------------------------------------------------------------------ arrival

    /** Land on the lowest portal row with a dry, supported collision box. */
    private static @Nullable Vec3 landing(ServerLevel target, Entity entity, ElsewherePortalShape exit) {
        EntityDimensions size = entity.getDimensions(entity.getPose());
        if (size.width() > exit.size() || size.height() > exit.size()) return null;
        for (int i = 0; i < exit.size(); i++) {
            int offset = (i + 1) / 2 * (i % 2 == 0 ? 1 : -1);
            if (Math.abs(offset) + size.width() / 2 > exit.size() / 2.0) continue;
            BlockPos feet = exit.interiorBottomCentre().relative(exit.along(), offset);
            Vec3 at = Vec3.atBottomCenterOf(feet);
            var box = size.makeBoundingBox(at);
            if (!target.getWorldBorder().isWithinBounds(box) || target.isOutsideBuildHeight(feet)) continue;
            ChunkPos min = ChunkPos.containing(BlockPos.containing(box.minX, box.minY, box.minZ));
            ChunkPos max = ChunkPos.containing(BlockPos.containing(box.maxX, box.minY, box.maxZ));
            if (!loadedRectangle(target, min, max)) continue;
            BlockPos floor = feet.below();
            BlockState ground = target.getBlockState(floor);
            if (!ground.isFaceSturdy(target, floor, Direction.UP) || isHazard(ground)) continue;
            if (target.noBlockCollision(entity, box) && !target.containsAnyLiquid(box)) return at;
        }
        return null;
    }
}
