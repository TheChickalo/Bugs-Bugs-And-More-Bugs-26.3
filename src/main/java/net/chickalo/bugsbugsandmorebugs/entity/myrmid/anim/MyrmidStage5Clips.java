package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

/**
 * Names of the Stage 5 clips (assets/bugsbugsandmorebugs/animations/myrmid_worker.animations.json)
 * and small, system-agnostic selection helpers. How to play each kind:
 *   EMOTION_*, PERSONALITY overlays  -> animator.setEmotion(name, weight)   (additive loops, layer freely)
 *   loops / holds (marked "state")   -> animator.setState(name) ... setState(null)
 *   everything else                  -> animator.play(name)                (one-shots, fade in/out)
 */
public final class MyrmidStage5Clips {
    private MyrmidStage5Clips() {}

    // ---- emotions (additive loops) -------------------------------------------------------------
    public static final String EMOTION_NEUTRAL = "myrmid.emotion.neutral", EMOTION_HAPPY = "myrmid.emotion.happy",
            EMOTION_CURIOUS = "myrmid.emotion.curious", EMOTION_CONFUSED = "myrmid.emotion.confused",
            EMOTION_EXCITED = "myrmid.emotion.excited", EMOTION_CONTENT = "myrmid.emotion.content",
            EMOTION_SUSPICIOUS = "myrmid.emotion.suspicious", EMOTION_NERVOUS = "myrmid.emotion.nervous",
            EMOTION_FRIGHTENED = "myrmid.emotion.frightened", EMOTION_IRRITATED = "myrmid.emotion.irritated",
            EMOTION_DISAPPOINTED = "myrmid.emotion.disappointed", EMOTION_EMBARRASSED = "myrmid.emotion.embarrassed",
            EMOTION_THOUGHTFUL = "myrmid.emotion.thoughtful", EMOTION_EXHAUSTED = "myrmid.emotion.exhausted",
            EMOTION_DEFENSIVE = "myrmid.emotion.defensive", EMOTION_AFFECTIONATE = "myrmid.emotion.affectionate";
    public static final String[] EMOTIONS = {EMOTION_NEUTRAL, EMOTION_HAPPY, EMOTION_CURIOUS, EMOTION_CONFUSED, EMOTION_EXCITED,
            EMOTION_CONTENT, EMOTION_SUSPICIOUS, EMOTION_NERVOUS, EMOTION_FRIGHTENED, EMOTION_IRRITATED, EMOTION_DISAPPOINTED,
            EMOTION_EMBARRASSED, EMOTION_THOUGHTFUL, EMOTION_EXHAUSTED, EMOTION_DEFENSIVE, EMOTION_AFFECTIONATE};

    // ---- conversation ----------------------------------------------------------------------------
    public static final String TALK_CASUAL = "myrmid.talk.casual", TALK_CASUAL_B = "myrmid.talk.casual_b",   // state
            LISTEN = "myrmid.talk.listen", LISTEN_B = "myrmid.talk.listen_b",                               // state
            TALK_ENTHUSIASTIC = "myrmid.talk.enthusiastic", TALK_HESITANT = "myrmid.talk.hesitant",          // state
            PAUSE = "myrmid.talk.pause", AGREE = "myrmid.talk.agree", DISAGREE = "myrmid.talk.disagree",
            CONFUSED_RESPONSE = "myrmid.talk.confused", CONCLUDE = "myrmid.talk.conclude";

    // ---- friendship ------------------------------------------------------------------------------
    public static final String FRIEND_GREET = "myrmid.friend.greet", FRIEND_RECOGNIZE = "myrmid.friend.recognize",
            ANTENNA_TOUCH = "myrmid.friend.antenna_touch", GIFT_OFFER = "myrmid.friend.gift_offer",
            GIFT_RECEIVE = "myrmid.trade.receive",  // Stage 4 clip reused
            GIFT_APPRECIATE = "myrmid.friend.gift_appreciate", GIFT_INDIFFERENT = "myrmid.friend.gift_indifferent",
            GIFT_DISLIKE = "myrmid.friend.gift_dislike";

    // ---- feuds -----------------------------------------------------------------------------------
    public static final String FEUD_MILD = "myrmid.feud.mild_disagree", FEUD_IRRITATED_TALK = "myrmid.feud.irritated_talk", // state
            FEUD_DISAPPROVE = "myrmid.feud.disapprove", FEUD_TURN_AWAY = "myrmid.feud.turn_away",                       // hold
            FEUD_REFUSE = "myrmid.feud.refuse", FEUD_RELUCTANT_APPROACH = "myrmid.feud.reluctant_approach",            // state, walk-safe
            RECONCILE_OFFER = "myrmid.feud.reconcile_offer", RECONCILE_CONSIDER = "myrmid.feud.reconcile_consider",    // consider: state
            RECONCILE_ACCEPT = "myrmid.feud.reconcile_accept", RECONCILE_REJECT = "myrmid.feud.reconcile_reject",
            MAKE_UP = "myrmid.feud.make_up";

    // ---- colony ----------------------------------------------------------------------------------
    public static final String COLONY_RECOGNIZE = "myrmid.colony.recognize_member", COLONY_INVESTIGATE = "myrmid.colony.investigate_stranger",
            COLONY_ANTENNA_INSPECT = "myrmid.colony.antenna_inspect", COLONY_WATCH = "myrmid.colony.suspicious_watch", // states
            COLONY_WARNING = "myrmid.colony.warning", COLONY_RAISE_GASTER = "myrmid.colony.raise_gaster",              // raise: state
            COLONY_WITHDRAW = "myrmid.colony.withdraw", COLONY_RELAX = "myrmid.colony.relax";

    // ---- bartering (Stage 4 clips are reused where they fit) -------------------------------------
    public static final String EXAMINE_CAREFUL = "myrmid.trade.examine_careful", EXAMINE_QUICK = "myrmid.trade.examine_quick",
            INTEREST = "myrmid.trade.interest", DISINTEREST = "myrmid.trade.disinterest",
            CONSIDER = "myrmid.trade.consider", HESITATE = "myrmid.trade.hesitate",                 // states
            COUNTEROFFER = "myrmid.trade.counteroffer", ACCEPT_RELUCTANT = "myrmid.trade.accept_reluctant",
            ACCEPT_EAGER = "myrmid.trade.accept_eager", REJECT_POLITE = "myrmid.trade.reject", REJECT_FIRM = "myrmid.trade.reject_firm",
            COMPLETE = "myrmid.trade.complete";

    // ---- nursery -----------------------------------------------------------------------------------
    public static final String INSPECT_BROOD = "myrmid.nursery.inspect_brood", FEED_LARVA = "myrmid.nursery.feed_larva", // feed: state
            TEND_BROOD = "myrmid.nursery.tend_brood", CHECK_BEDDING = "myrmid.nursery.check_bedding";                    // tend: state

    // ---- lazy rest -----------------------------------------------------------------------------------
    public static final String REST_LAZY = "myrmid.rest.lazy", REST_RELUCTANT_START = "myrmid.rest.reluctant_start";

    /** Gift reaction from MyrmidTraits#preference: 2 favourite, 0 ordinary, -1 disliked. */
    public static String giftReaction(int preference) {
        return preference >= 2 ? GIFT_APPRECIATE : preference >= 0 ? GIFT_INDIFFERENT : GIFT_DISLIKE;
    }

    /** Knowledgeable merchants glance; inexperienced ones (or unfamiliar items) examine at length (state). */
    public static String examine(int bargaining, boolean familiarItem) {
        return familiarItem && bargaining >= 50 ? EXAMINE_QUICK : EXAMINE_CAREFUL;
    }

    /** Reaction to an offer: how much the Myrmid values it (-1..1) and how sure it is (bargaining 0..100). */
    public static String offerReaction(float valuation, int bargaining) {
        if (valuation > 0.6F) return ACCEPT_EAGER;
        if (valuation > 0.15F) return bargaining >= 60 ? COUNTEROFFER : ACCEPT_RELUCTANT;
        if (valuation > -0.4F) return bargaining >= 50 ? REJECT_POLITE : HESITATE;
        return REJECT_FIRM;
    }

    /** Pick the A or B conversation variant so two partners never move in lockstep. */
    public static String talk(int seed) { return (seed & 1) == 0 ? TALK_CASUAL : TALK_CASUAL_B; }
    public static String listen(int seed) { return (seed & 1) == 0 ? LISTEN : LISTEN_B; }
}
