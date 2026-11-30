package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

/**
 * Stage 5 personality variations. A personality is NOT a separate animation set: it is
 *   1) a MyrmidPersonality (timing, intensity, hesitation, posture, antenna activity) that changes how
 *      every clip is performed, plus
 *   2) one subtle additive overlay loop (myrmid.personality.*) set with MyrmidAnimator#setEmotion.
 * Nothing here decides who is lazy or friendly; MyrmidTraits (or a future system) does.
 */
public final class MyrmidPersonalityPresets {
    private MyrmidPersonalityPresets() {}

    //                                                    amp    speed  antenna idle   react  head   hesit  lean   space
    public static final MyrmidPersonality INDUSTRIOUS   = new MyrmidPersonality(1.05F, 1.20F, 1.15F, 1.15F, 1.00F, 0.95F, 0.00F, 1.0F, 1.4F);
    public static final MyrmidPersonality LAZY          = new MyrmidPersonality(0.75F, 0.75F, 0.55F, 0.70F, 0.80F, 0.80F, 0.60F, 2.5F, 1.6F);
    public static final MyrmidPersonality FRIENDLY      = MyrmidPersonality.FRIENDLY;
    public static final MyrmidPersonality SHY           = new MyrmidPersonality(0.60F, 0.85F, 0.70F, 0.95F, 1.20F, 0.70F, 0.45F, 1.5F, 2.6F);
    public static final MyrmidPersonality CURIOUS       = new MyrmidPersonality(1.05F, 1.05F, 1.40F, 1.00F, 1.00F, 1.40F, 0.05F, 1.5F, 1.2F);
    public static final MyrmidPersonality IRRITABLE     = new MyrmidPersonality(1.15F, 1.30F, 1.20F, 1.10F, 1.30F, 1.00F, 0.00F, -1.0F, 2.0F);
    public static final MyrmidPersonality CONFIDENT     = MyrmidPersonality.CONFIDENT_MERCHANT;
    public static final MyrmidPersonality INEXPERIENCED = MyrmidPersonality.INEXPERIENCED_MERCHANT;

    public enum Kind {
        INDUSTRIOUS(MyrmidPersonalityPresets.INDUSTRIOUS, "myrmid.personality.industrious"),
        LAZY(MyrmidPersonalityPresets.LAZY, "myrmid.personality.lazy"),
        FRIENDLY(MyrmidPersonalityPresets.FRIENDLY, "myrmid.personality.friendly"),
        SHY(MyrmidPersonalityPresets.SHY, "myrmid.personality.shy"),
        CURIOUS(MyrmidPersonalityPresets.CURIOUS, "myrmid.personality.curious"),
        IRRITABLE(MyrmidPersonalityPresets.IRRITABLE, "myrmid.personality.irritable"),
        CONFIDENT(MyrmidPersonalityPresets.CONFIDENT, "myrmid.personality.confident"),
        INEXPERIENCED(MyrmidPersonalityPresets.INEXPERIENCED, "myrmid.personality.inexperienced");

        public final MyrmidPersonality profile;
        public final String overlayClip;
        Kind(MyrmidPersonality profile, String overlayClip) { this.profile = profile; this.overlayClip = overlayClip; }
    }

    /** Linear mix of two profiles (w = 0 -> a, 1 -> b); e.g. mix(traits.animation(), LAZY, 0.6F). */
    public static MyrmidPersonality mix(MyrmidPersonality a, MyrmidPersonality b, float w) {
        return new MyrmidPersonality(
                l(a.gestureAmplitude(), b.gestureAmplitude(), w), l(a.gestureSpeed(), b.gestureSpeed(), w),
                l(a.antennaActivity(), b.antennaActivity(), w), l(a.idleVariation(), b.idleVariation(), w),
                l(a.reactionIntensity(), b.reactionIntensity(), w), l(a.headTiltAmplitude(), b.headTiltAmplitude(), w),
                l(a.hesitation(), b.hesitation(), w), l(a.postureLean(), b.postureLean(), w), l(a.personalSpace(), b.personalSpace(), w));
    }

    /**
     * Applies a personality to an animator: sets the profile and fades the overlay in at the given
     * strength (0..1, 0.6-0.8 recommended so emotions stay readable on top). Fades other overlays out.
     */
    public static void apply(MyrmidAnimator animator, Kind kind, float strength) {
        animator.personality = kind.profile;
        for (Kind k : Kind.values()) animator.setEmotion(k.overlayClip, k == kind ? strength : 0.0F);
    }

    private static float l(float a, float b, float w) { return a + (b - a) * w; }
}
