package net.chickalo.bugsbugsandmorebugs.entity.aphid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sound / particle / resource markers for aphid animations. GENERATED.
 * Vanilla AnimationDefinition has no event track, so entity code polls {@link #forEachCrossed}
 * once per tick with the previous and current elapsed seconds of a running animation.
 * Sound ids are proposals: register them (or remap) before use.
 */
public final class AphidAnimationEvents {
    public record Event(float time, String type, String id, String bone) {}

    private static final Map<AphidAnimation, List<Event>> EVENTS = new EnumMap<>(AphidAnimation.class);
    static {
        add(AphidAnimation.WALK, 0.0F, "sound", "bugsbugsandmorebugs:entity.aphid.step", "right_middle_leg_lower");
        add(AphidAnimation.WALK, 0.5F, "sound", "bugsbugsandmorebugs:entity.aphid.step", "left_middle_leg_lower");
        add(AphidAnimation.SCURRY, 0.0F, "sound", "bugsbugsandmorebugs:entity.aphid.scurry_step", "right_middle_leg_lower");
        add(AphidAnimation.SCURRY, 0.31F, "sound", "bugsbugsandmorebugs:entity.aphid.scurry_step", "left_middle_leg_lower");
        add(AphidAnimation.INVESTIGATE_PLANT, 0.45F, "sound", "bugsbugsandmorebugs:entity.aphid.sniff", null);
        add(AphidAnimation.INVESTIGATE_PLANT, 0.95F, "sound", "bugsbugsandmorebugs:entity.aphid.step", "right_front_leg_lower");
        add(AphidAnimation.FEED_END, 0.4F, "sound", "bugsbugsandmorebugs:entity.aphid.feed_end", null);
        add(AphidAnimation.PRODUCE_HONEYDEW, 0.92F, "particle", "bugsbugsandmorebugs:honeydew_drop", "honeydew_effect_anchor");
        add(AphidAnimation.PRODUCE_HONEYDEW, 0.92F, "resource", "bugsbugsandmorebugs:honeydew_ready", "honeydew_effect_anchor");
        add(AphidAnimation.PRODUCE_HONEYDEW, 0.95F, "sound", "bugsbugsandmorebugs:entity.aphid.honeydew", null);
        add(AphidAnimation.BEING_TENDED, 0.55F, "sound", "bugsbugsandmorebugs:entity.aphid.content_soft", null);
        add(AphidAnimation.CONTENT, 0.3F, "sound", "bugsbugsandmorebugs:entity.aphid.content", null);
        add(AphidAnimation.GROOM, 0.7F, "sound", "bugsbugsandmorebugs:entity.aphid.groom", null);
        add(AphidAnimation.GROOM, 1.3F, "sound", "bugsbugsandmorebugs:entity.aphid.groom", null);
        add(AphidAnimation.STARTLED, 0.0F, "sound", "bugsbugsandmorebugs:entity.aphid.startled", null);
        add(AphidAnimation.LAND, 0.0F, "sound", "bugsbugsandmorebugs:entity.aphid.land", null);
        add(AphidAnimation.HURT, 0.0F, "sound", "bugsbugsandmorebugs:entity.aphid.hurt", null);
        add(AphidAnimation.DEATH, 0.0F, "sound", "bugsbugsandmorebugs:entity.aphid.death", null);
    }

    private AphidAnimationEvents() {}

    private static void add(AphidAnimation a, float t, String type, String id, String bone) {
        EVENTS.computeIfAbsent(a, k -> new ArrayList<>()).add(new Event(t, type, id, bone));
    }

    public static List<Event> get(AphidAnimation a) {
        return EVENTS.getOrDefault(a, Collections.emptyList());
    }

    /** Fires every event with prevSeconds < time <= nowSeconds (wrapping for looping animations). */
    public static void forEachCrossed(AphidAnimation a, float prevSeconds, float nowSeconds, Consumer<Event> sink) {
        List<Event> list = get(a);
        if (list.isEmpty() || nowSeconds <= prevSeconds) return;
        if (a.looping) {
            float len = a.lengthSeconds;
            int loops = (int) Math.floor(prevSeconds / len);
            float p = prevSeconds - loops * len;
            float n = nowSeconds - loops * len;
            while (n > 0.0F) {
                for (Event e : list) if (e.time() > p && e.time() <= n) sink.accept(e);
                n -= len;
                p = -1.0E-4F;
                if (n <= 0.0F) break;
            }
        } else {
            for (Event e : list) if (e.time() > prevSeconds && e.time() <= nowSeconds) sink.accept(e);
        }
    }
}
