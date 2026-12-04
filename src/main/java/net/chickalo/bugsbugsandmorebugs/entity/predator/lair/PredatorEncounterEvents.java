package net.chickalo.bugsbugsandmorebugs.entity.predator.lair;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Hooks for the structures package (Silk Dens, Crawling Warrens, Sediment Nests, Sunken Brood Chambers, Echoing Roosts,
 * Infested Storerooms, Proving Grounds) and the future miniboss package. Fired on the server only.
 */
public final class PredatorEncounterEvents {
    private PredatorEncounterEvents() {}

    @FunctionalInterface public interface Activated { void onActivated(ServerLevel level, PredatorEncounters.Encounter encounter); }
    @FunctionalInterface public interface MemberDefeated { void onDefeated(ServerLevel level, PredatorEncounters.Encounter encounter, Entity member); }
    @FunctionalInterface public interface Completed { void onCompleted(ServerLevel level, PredatorEncounters.Encounter encounter); }

    /** First member spawned or enlisted (dormant -> active). */
    public static final Event<Activated> ACTIVATED = EventFactory.createArrayBacked(Activated.class,
        listeners -> (level, enc) -> { for (Activated l : listeners) l.onActivated(level, enc); });

    /** A member died (not unloaded, not discarded). */
    public static final Event<MemberDefeated> MEMBER_DEFEATED = EventFactory.createArrayBacked(MemberDefeated.class,
        listeners -> (level, enc, member) -> { for (MemberDefeated l : listeners) l.onDefeated(level, enc, member); });

    /** Active encounter with no living members and no dormant lairs left in its bounds, or completed by script. */
    public static final Event<Completed> COMPLETED = EventFactory.createArrayBacked(Completed.class,
        listeners -> (level, enc) -> { for (Completed l : listeners) l.onCompleted(level, enc); });
}
