package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood;

/**
 * Implemented by a Myrmid that can carry brood. The renderer copies these into MyrmidRenderState and
 * MyrmidCarriedBroodLayer draws the brood between the claws. Return NONE when not carrying.
 * Switch to the carried stage on the nursery clip's "brood/attach" event and back to NONE on
 * "brood/release" (see MyrmidAnimator#drainEvents).
 */
public interface MyrmidBroodCarrier {
    MyrmidBroodStage carriedBrood();
    default boolean carriedBroodPigmented() { return false; }
}
