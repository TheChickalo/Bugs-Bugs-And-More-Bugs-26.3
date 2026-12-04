package net.chickalo.bugsbugsandmorebugs.underground;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.entity.cavesnail.CaveSnailContent;
import net.chickalo.bugsbugsandmorebugs.entity.glowworm.GlowwormContent;
import net.chickalo.bugsbugsandmorebugs.entity.springtail.GiantSpringtailContent;
import net.chickalo.bugsbugsandmorebugs.entity.caveisopod.CaveIsopodContent;
import net.chickalo.bugsbugsandmorebugs.entity.millipede.GiantMillipedeContent;

/**
 * Single entry point for the whole passive-underground-ecosystem package. The integration script
 * adds exactly one line calling {@link #init()} to {@code BugsBugsAndMoreBugs.onInitialize()}
 * (after the existing AphidContent.register() call, since UndergroundSpawns reads AphidContent.APHID) --
 * every other registration in this package is reached from here, so no other existing file needs a
 * second edit as this package grows.
 */
public final class UndergroundContent {
    private UndergroundContent() {}

    public static void init() {
        BugsBugsAndMoreBugs.LOGGER.info("Initializing underground passive ecosystem (" + BugsBugsAndMoreBugs.MOD_ID + ")");
        UndergroundEffects.registerUndergroundEffects();
        UndergroundItems.registerUndergroundItems();
        UndergroundBlocks.registerUndergroundBlocks();
        CaveSnailContent.register();
        GlowwormContent.register();
        GiantSpringtailContent.register();
        CaveIsopodContent.register();
        GiantMillipedeContent.register();
        UndergroundSpawns.registerUndergroundSpawns();
    }
}
