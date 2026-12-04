package net.chickalo.bugsbugsandmorebugs.entity.predator.lair;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Dimension-local, persistent registry of structure-owned predator encounters ("a Silk Den", "a Proving Ground room").
 * Bounded population (maxAlive at once, optional maxTotal over the encounter's life), membership by UUID (so it survives
 * chunk unloads and restarts), dormancy -> activity -> completion, and a Sundering Horizon guard.
 *
 * The structures package registers an encounter when it places a structure (or lazily: a lair/predator carrying an
 * unknown encounter id registers a default one around itself). Membership is updated automatically for predators of
 * this package; other mobs (e.g. the future minibosses) can {@link #enlist} and must call {@link #memberGone} themselves.
 */
public final class PredatorEncounters extends SavedData {
    public enum State { DORMANT, ACTIVE, COMPLETED }

    public static final class Encounter {
        public final String id;
        public final BoundingBox bounds;
        public final int maxAlive, maxTotal;
        public final boolean allowBelowHorizon;
        State state;
        final Set<UUID> alive;
        int spawned, defeated;

        Encounter(String id, BoundingBox bounds, int maxAlive, int maxTotal, boolean allowBelowHorizon,
                  State state, List<UUID> alive, int spawned, int defeated) {
            this.id = id; this.bounds = bounds; this.maxAlive = Math.max(1, maxAlive); this.maxTotal = Math.max(0, maxTotal);
            this.allowBelowHorizon = allowBelowHorizon; this.state = state; this.alive = new LinkedHashSet<>(alive);
            this.spawned = spawned; this.defeated = defeated;
        }

        public State state() { return state; }
        public int aliveCount() { return alive.size(); }
        public int spawned() { return spawned; }
        public int defeated() { return defeated; }
        public boolean isMember(UUID uuid) { return alive.contains(uuid); }

        static final Codec<Encounter> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(e -> e.id),
            BoundingBox.CODEC.fieldOf("bounds").forGetter(e -> e.bounds),
            Codec.INT.fieldOf("max_alive").forGetter(e -> e.maxAlive),
            Codec.INT.optionalFieldOf("max_total", 0).forGetter(e -> e.maxTotal),
            Codec.BOOL.optionalFieldOf("allow_below_horizon", false).forGetter(e -> e.allowBelowHorizon),
            Codec.STRING.xmap(s -> { try { return State.valueOf(s); } catch (IllegalArgumentException x) { return State.DORMANT; } }, State::name)
                .fieldOf("state").forGetter(e -> e.state),
            UUIDUtil.CODEC.listOf().optionalFieldOf("alive", List.of()).forGetter(e -> new ArrayList<>(e.alive)),
            Codec.INT.optionalFieldOf("spawned", 0).forGetter(e -> e.spawned),
            Codec.INT.optionalFieldOf("defeated", 0).forGetter(e -> e.defeated)
        ).apply(i, Encounter::new));
    }

    private final Map<String, Encounter> encounters = new LinkedHashMap<>();
    private static final Codec<PredatorEncounters> CODEC = Encounter.CODEC.listOf().xmap(PredatorEncounters::new,
        data -> new ArrayList<>(data.encounters.values()));
    private static final SavedDataType<PredatorEncounters> TYPE = new SavedDataType<>(
        PredatorContent.id("predator_encounters"), PredatorEncounters::new, CODEC, null);

    public PredatorEncounters() {}
    private PredatorEncounters(List<Encounter> saved) { for (Encounter e : saved) encounters.putIfAbsent(e.id, e); }

    public static PredatorEncounters get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

    /** Idempotent: returns the existing encounter if the id is already registered. */
    public Encounter register(String id, BoundingBox bounds, int maxAlive, int maxTotal, boolean allowBelowHorizon) {
        Encounter existing = encounters.get(id);
        if (existing != null) return existing;
        Encounter e = new Encounter(id, bounds, maxAlive, maxTotal, allowBelowHorizon, State.DORMANT, List.of(), 0, 0);
        encounters.put(id, e);
        setDirty();
        return e;
    }

    /** Default encounter for an id first seen on a lair or a template-placed predator: 16-block box, 4 alive, no total cap. */
    public Encounter registerDefault(String id, BlockPos around) {
        return register(id, new BoundingBox(around).inflatedBy(16), 4, 0, false);
    }

    public Optional<Encounter> get(String id) { return Optional.ofNullable(encounters.get(id)); }

    public boolean canSpawnMember(String id, BlockPos at) {
        Encounter e = encounters.get(id);
        if (e == null || e.state == State.COMPLETED) return false;
        if (!e.allowBelowHorizon && at.getY() <= PredatorLairs.SUNDERING_TOP) return false;
        return e.alive.size() < e.maxAlive && (e.maxTotal == 0 || e.spawned < e.maxTotal);
    }

    public void enlist(ServerLevel level, String id, Entity member) {
        Encounter e = encounters.get(id);
        if (e == null || e.state == State.COMPLETED || !e.alive.add(member.getUUID())) return;
        e.spawned++;
        boolean activated = e.state == State.DORMANT;
        e.state = State.ACTIVE;
        setDirty();
        if (activated) PredatorEncounterEvents.ACTIVATED.invoker().onActivated(level, e);
    }

    /** A member left for good: {@code defeated} = it died; false = discarded/removed by other means. */
    public void memberGone(ServerLevel level, String id, Entity member, boolean defeated) {
        Encounter e = encounters.get(id);
        if (e == null || !e.alive.remove(member.getUUID())) return;
        if (defeated) {
            e.defeated++;
            PredatorEncounterEvents.MEMBER_DEFEATED.invoker().onDefeated(level, e, member);
        }
        setDirty();
        checkCompletion(level, id);
    }

    /** Completes when active, nobody alive, and no dormant lair of this encounter remains loaded in its bounds. */
    public void checkCompletion(ServerLevel level, String id) {
        Encounter e = encounters.get(id);
        if (e == null || e.state != State.ACTIVE || !e.alive.isEmpty()) return;
        if (PredatorLairIndex.hasDormantLair(level, id, e.bounds)) return;
        complete(level, id);
    }

    /** Scripted completion (e.g. the miniboss package ending a Proving Ground). */
    public void complete(ServerLevel level, String id) {
        Encounter e = encounters.get(id);
        if (e == null || e.state == State.COMPLETED) return;
        e.state = State.COMPLETED;
        setDirty();
        PredatorEncounterEvents.COMPLETED.invoker().onCompleted(level, e);
    }
}
