package net.chickalo.bugsbugsandmorebugs.client.portal;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * A small four-pointed pixel star drifting out of the rift. The sprite set holds growth frames;
 * the star plays them up and back down over its life (brighten, then fade), with a smooth alpha
 * envelope, a slight independent flicker and an occasional quarter-turn. Colour is chosen per star:
 * white, pale cyan or lavender, sometimes dimmed. Velocity comes from the spawner.
 */
@Environment(EnvType.CLIENT)
public class RiftStarParticle extends SingleQuadParticle {
    private static final float[][] TINTS = {
            {1.00F, 1.00F, 1.00F},   // white
            {0.72F, 0.97F, 0.97F},   // pale cyan
            {0.82F, 0.74F, 1.00F},   // lavender
    };

    protected final SpriteSet sprites;
    private final float peakAlpha;
    private final float flickerPhase;
    private final float flickerRate;
    private final boolean spins;

    protected RiftStarParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                               SpriteSet sprites, float baseSize) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.96F;
        RandomSource r = this.random;
        this.lifetime = 28 + r.nextInt(40);
        this.quadSize = baseSize * (0.75F + r.nextFloat() * 0.5F);
        float[] tint = TINTS[r.nextFloat() < 0.45F ? 0 : (r.nextBoolean() ? 1 : 2)];
        this.setColor(tint[0], tint[1], tint[2]);
        this.peakAlpha = r.nextFloat() < 0.3F ? 0.35F + r.nextFloat() * 0.2F : 0.8F + r.nextFloat() * 0.2F;
        this.flickerPhase = r.nextFloat() * Mth.TWO_PI;
        this.flickerRate = 0.25F + r.nextFloat() * 0.45F;
        this.spins = !RiftVisualConfig.reducedMotion && r.nextFloat() < 0.25F;
        this.roll = this.oRoll = r.nextBoolean() ? 0.0F : Mth.HALF_PI;
        this.setAlpha(0.0F);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) return;
        float life = (float) this.age / this.lifetime;                 // 0..1
        float grow = 1.0F - Math.abs(life * 2.0F - 1.0F);                // 0 -> 1 -> 0
        int frames = 4;
        this.setSprite(this.sprites.get(Math.round(grow * (frames - 1)), frames - 1));
        float envelope = Mth.clamp(grow * 1.6F, 0.0F, 1.0F);             // smooth fade in and out
        float flicker = RiftVisualConfig.reducedMotion ? 1.0F
                : 0.82F + 0.18F * Mth.sin(this.age * this.flickerRate + this.flickerPhase);
        this.setAlpha(this.peakAlpha * envelope * flicker);
        this.oRoll = this.roll;
        if (this.spins && this.random.nextInt(18) == 0) this.roll += Mth.HALF_PI;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    public int getLightCoords(float partialTicks) {
        return 15728880;
    }

    /** Four-pointed star. */
    @Environment(EnvType.CLIENT)
    public static class StarProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public StarProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new RiftStarParticle(level, x, y, z, xd, yd, zd, this.sprites, 0.11F);
        }
    }

    /** One- or two-pixel sparkle: same behaviour, smaller. */
    @Environment(EnvType.CLIENT)
    public static class SparkleProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public SparkleProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new SparkleParticle(level, x, y, z, xd, yd, zd, this.sprites);
        }
    }

    @Environment(EnvType.CLIENT)
    static class SparkleParticle extends RiftStarParticle {
        SparkleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, xd, yd, zd, sprites, 0.06F);
            this.lifetime = 14 + this.random.nextInt(20);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.removed) this.setSprite(this.sprites.get(this.random.nextInt(8) == 0 ? 1 : 0, 1));
        }
    }
}
