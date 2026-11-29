package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

import net.minecraft.util.RandomSource;

/**
 * Personality parameters that shape how the same clips are performed.
 * personalSpace is for AI (approach distance), the rest drive animation.
 */
public record MyrmidPersonality(
        float gestureAmplitude,   // scales action poses (not body/legs)
        float gestureSpeed,       // playback speed of actions / conversation
        float antennaActivity,    // procedural antenna motion
        float idleVariation,      // idle playback speed
        float reactionIntensity,  // startle / hurt scaling (Stage 6)
        float headTiltAmplitude,  // look-at and head channels of actions
        float hesitation,         // seconds of stillness before an action starts
        float postureLean,        // degrees, + leans forward
        float personalSpace) {    // blocks

    public static final MyrmidPersonality NEUTRAL = new MyrmidPersonality(1F, 1F, 1F, 1F, 1F, 1F, 0F, 0F, 1.5F);
    public static final MyrmidPersonality FRIENDLY = new MyrmidPersonality(1.15F, 1.1F, 1.3F, 1F, 1F, 1.2F, 0F, 1F, 1F);
    public static final MyrmidPersonality SECRETIVE = new MyrmidPersonality(0.6F, 0.85F, 0.6F, 1F, 1F, 0.6F, 0.35F, -2.5F, 2.5F);
    public static final MyrmidPersonality CONFIDENT_MERCHANT = new MyrmidPersonality(1.1F, 1.15F, 0.9F, 1F, 1F, 1F, 0F, -1F, 1.5F);
    public static final MyrmidPersonality INEXPERIENCED_MERCHANT = new MyrmidPersonality(0.85F, 0.9F, 1.4F, 1F, 1F, 1F, 0.5F, 2F, 1.5F);

    /** Small per-individual variation around a base personality, stable for a given seed. */
    public static MyrmidPersonality varied(MyrmidPersonality base, long seed) {
        RandomSource r = RandomSource.create(seed);
        float j = 0.08F;
        return new MyrmidPersonality(
                base.gestureAmplitude * (1 + (r.nextFloat() - 0.5F) * 2 * j),
                base.gestureSpeed * (1 + (r.nextFloat() - 0.5F) * 2 * j),
                base.antennaActivity * (1 + (r.nextFloat() - 0.5F) * 4 * j),
                base.idleVariation * (1 + (r.nextFloat() - 0.5F) * 2 * j),
                base.reactionIntensity, base.headTiltAmplitude, base.hesitation,
                base.postureLean + (r.nextFloat() - 0.5F) * 1.5F, base.personalSpace);
    }
}
