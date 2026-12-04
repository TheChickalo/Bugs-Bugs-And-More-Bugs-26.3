package net.chickalo.bugsbugsandmorebugs.particle;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * Particle types for the Elsewhere portal. Registered on both sides (the registry must match), but
 * only ever spawned by client code; their providers live in the client package.
 */
public final class ModParticles {
    /** Four-pointed pixel star; grows then shrinks over its life. Tinted per particle. */
    public static final SimpleParticleType RIFT_STAR = register("rift_star");
    /** One- or two-pixel sparkle. */
    public static final SimpleParticleType RIFT_SPARKLE = register("rift_sparkle");

    private ModParticles() {}

    private static SimpleParticleType register(String name) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name), FabricParticleTypes.simple());
    }

    public static void register() {}
}
