package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import java.util.UUID;
import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorBlocks;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorEncounters;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorLairIndex;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorLairs;
import net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorOrigin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Lair bookkeeping for spider burrows and antlion pit centres (the structure-facing half of the lair API):
 *  - OCCUPIED with no occupant = DORMANT (what structures place; also what an adult antlion's egg is). When a player
 *    comes within {@link PredatorLairs#ACTIVATION_RADIUS} it spawns its predator bound to the lair;
 *  - optional {@code Encounter} id (template NBT or {@link PredatorLairs#markDormantLair}): activation then respects
 *    the encounter's bounded population and the occupant is enlisted;
 *  - never activates at or below the Sundering Horizon unless its encounter explicitly allows it;
 *  - an occupant not seen for 5 minutes of loaded time releases the lair (covers deaths while unloaded and the
 *    reload window where block entities tick before entities load);
 *  - registers itself in {@link PredatorLairIndex} while loaded.
 */
public class PredatorLairBlockEntity extends BlockEntity {
    private static final int CHECK_INTERVAL = 40;
    private static final long RELEASE_AFTER = 6000;
    private @Nullable UUID occupant;
    private @Nullable String encounterId;
    private long lastSeen;
    private int clock;

    public PredatorLairBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlocks.LAIR_BLOCK_ENTITY, pos, state);
    }

    public void setOccupant(@Nullable Entity entity) {
        occupant = entity == null ? null : entity.getUUID();
        if (level != null) lastSeen = level.getGameTime();
        setChanged();
    }

    public @Nullable UUID occupant() { return occupant; }
    public @Nullable String encounterId() { return encounterId; }

    public boolean isOccupied() {
        return getBlockState().getBlock() instanceof LairBlock block && block.isOccupied(getBlockState());
    }

    public boolean isDormant() { return isOccupied() && occupant == null; }

    /** Structure API: occupied, no occupant yet, optionally owned by an encounter. */
    public void makeDormant(@Nullable String encounter) {
        occupant = null;
        encounterId = encounter;
        if (level instanceof ServerLevel server && getBlockState().getBlock() instanceof LairBlock block) block.occupy(server, worldPosition);
        setChanged();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        PredatorLairIndex.add(this);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PredatorLairIndex.add(this);
    }

    @Override
    public void setRemoved() {
        PredatorLairIndex.remove(this);
        super.setRemoved();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PredatorLairBlockEntity lair) {
        if (!(level instanceof ServerLevel server) || ++lair.clock < CHECK_INTERVAL) return;
        lair.clock = 0;
        if (!(state.getBlock() instanceof LairBlock block) || !block.isOccupied(state)) return;
        long now = server.getGameTime();
        if (lair.occupant == null) {
            lair.tryActivate(server, block);
            return;
        }
        Entity e = server.getEntity(lair.occupant);
        if (e != null && e.isAlive()) {
            lair.lastSeen = now;
        } else if (now - lair.lastSeen > RELEASE_AFTER) {
            lair.occupant = null;
            lair.setChanged();
            block.release(server, pos);
        }
    }

    private void tryActivate(ServerLevel server, LairBlock block) {
        BlockPos pos = worldPosition;
        if (server.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, PredatorLairs.ACTIVATION_RADIUS, false) == null) return;
        PredatorEncounters encounters = PredatorEncounters.get(server);
        if (encounterId != null) {
            if (encounters.get(encounterId).isEmpty()) encounters.registerDefault(encounterId, pos);
            if (!encounters.canSpawnMember(encounterId, pos)) {
                // A completed encounter never refills its lairs.
                encounters.get(encounterId).filter(e -> e.state() == PredatorEncounters.State.COMPLETED).ifPresent(e -> block.release(server, pos));
                return;
            }
        } else if (!PredatorLairs.aboveHorizon(pos)) {
            return;
        }
        AbstractPredator spawned = block.occupantType().create(server, EntitySpawnReason.STRUCTURE);
        if (spawned == null) return;
        spawned.snapTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, server.getRandom().nextFloat() * 360F, 0);
        spawned.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
        spawned.bindToDen(pos, encounterId != null ? PredatorOrigin.ENCOUNTER : PredatorOrigin.LAIR);
        if (encounterId != null) spawned.setEncounter(encounterId);
        server.addFreshEntityWithPassengers(spawned);
        block.onOccupantArrived(server, pos, spawned);
        setOccupant(spawned);
        if (encounterId != null) encounters.enlist(server, encounterId, spawned);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (occupant != null) out.store("Occupant", UUIDUtil.CODEC, occupant);
        if (encounterId != null) out.putString("Encounter", encounterId);
        out.putLong("LastSeen", lastSeen);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        occupant = in.read("Occupant", UUIDUtil.CODEC).orElse(null);
        encounterId = in.getString("Encounter").orElse(null);
        lastSeen = in.getLongOr("LastSeen", 0L);
    }

    /** Implemented by burrow and pit blocks. */
    public interface LairBlock {
        boolean isOccupied(BlockState state);
        EntityType<? extends AbstractPredator> occupantType();
        void onOccupantArrived(ServerLevel level, BlockPos pos, AbstractPredator predator);
        void release(ServerLevel level, BlockPos pos);
        /** Mark the lair block itself occupied (used when a structure makes a lair dormant). */
        void occupy(ServerLevel level, BlockPos pos);
    }
}
