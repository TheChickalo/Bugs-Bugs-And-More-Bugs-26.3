package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood;

import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidBroodAnimator;

/** Implemented by whatever represents brood lying on bedding (entity or block entity) so it can be rendered. */
public interface MyrmidBroodAnimated {
    MyrmidBroodStage broodStage();
    /** Client-side animator; create lazily and tick it every client tick. */
    MyrmidBroodAnimator broodAnimator();
    /** Late pupae show pigmented eyes (myrmid_brood_pigmented.png). */
    default boolean broodPigmented() { return false; }
}
