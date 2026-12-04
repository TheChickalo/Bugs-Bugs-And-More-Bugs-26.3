package net.chickalo.bugsbugsandmorebugs.entity.predator.lair;

import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.block.PredatorLairBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

/**
 * Public API for structures (and later the miniboss package). Block ownership stays with this package: structures
 * place the existing {@code spider_burrow}, {@code silk_tripline}, {@code antlion_pit} and {@code antlion_cocoon}
 * blocks rather than defining their own. Summary:
 *  - {@link #assignToLair}   bind a predator to a burrow / pit (home, persistence, lair occupancy)
 *  - {@link #setHome}        persistent home + territory tether for any predator
 *  - {@link #spawnOwned}     structure-owned spawn into an encounter (bounded, persistent, Sundering-guarded)
 *  - {@link #markDormantLair} make a lair dormant and owned by an encounter (activates when a player comes within 24)
 *  - {@link PredatorEncounters} bounded population, completion, events ({@link PredatorEncounterEvents})
 * Everything persists through chunk reloads (entity NBT, lair block entity NBT, encounter SavedData).
 */
public final class PredatorLairs {
    private PredatorLairs() {}

    /** Highest Y of the Sundering band (-68..-60). Nothing in this package spawns or activates at or below it by default. */
    public static final int SUNDERING_TOP = -60;
    public static final int ACTIVATION_RADIUS = 24;

    public static boolean aboveHorizon(BlockPos pos) { return pos.getY() > SUNDERING_TOP; }

    public static boolean assignToLair(ServerLevel level, AbstractPredator predator, BlockPos lair) {
        if (!(level.getBlockState(lair).getBlock() instanceof PredatorLairBlockEntity.LairBlock block)) return false;
        predator.bindToDen(lair, PredatorOrigin.LAIR);
        block.onOccupantArrived(level, lair, predator);
        if (level.getBlockEntity(lair) instanceof PredatorLairBlockEntity be) be.setOccupant(predator);
        return true;
    }

    public static void setHome(AbstractPredator predator, BlockPos home, boolean persistent) {
        predator.setHome(home);
        if (persistent) predator.bindToDen(home, predator.origin());
    }

    /**
     * Spawn a predator owned by an encounter (registering a default encounter around {@code pos} if the id is new).
     * Returns null when the encounter is full/completed or the position is at/below the Sundering Horizon
     * (unless the encounter explicitly allows it).
     */
    public static <T extends AbstractPredator> @Nullable T spawnOwned(ServerLevel level, EntityType<T> type, BlockPos pos, String encounterId) {
        PredatorEncounters enc = PredatorEncounters.get(level);
        if (enc.get(encounterId).isEmpty()) enc.registerDefault(encounterId, pos);
        if (!enc.canSpawnMember(encounterId, pos)) return null;
        T mob = type.create(level, EntitySpawnReason.STRUCTURE);
        if (mob == null) return null;
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360F, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
        mob.bindToDen(pos, PredatorOrigin.ENCOUNTER);
        mob.setEncounter(encounterId);
        level.addFreshEntityWithPassengers(mob);
        enc.enlist(level, encounterId, mob);
        return mob;
    }

    /** Structure post-processing: mark an occupied lair as dormant and owned by an encounter. */
    public static void markDormantLair(ServerLevel level, BlockPos lair, @Nullable String encounterId) {
        if (level.getBlockEntity(lair) instanceof PredatorLairBlockEntity be) be.makeDormant(encounterId);
    }
}
