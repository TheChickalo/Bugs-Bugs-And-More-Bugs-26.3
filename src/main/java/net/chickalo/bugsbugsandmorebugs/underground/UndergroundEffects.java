package net.chickalo.bugsbugsandmorebugs.underground;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.underground.effect.RepelledMobEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class UndergroundEffects {
    private UndergroundEffects() {}

    public static final Holder<MobEffect> REPELLED = register("repelled", new RepelledMobEffect(MobEffectCategory.BENEFICIAL, 0x8FA868));

    private static Holder<MobEffect> register(String name, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, name), effect);
    }

    public static void registerUndergroundEffects() {
        BugsBugsAndMoreBugs.LOGGER.info("Registering underground passive-ecosystem effects for " + BugsBugsAndMoreBugs.MOD_ID);
    }
}
