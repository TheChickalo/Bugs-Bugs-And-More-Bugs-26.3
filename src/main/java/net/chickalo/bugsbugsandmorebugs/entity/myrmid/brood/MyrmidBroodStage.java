package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood;

/**
 * Brood stage shown by MyrmidBroodModel. Carry data (GENERATED values from
 * design/myrmid_brood/carry/brood_carry_attachment.json; keep in sync with the nursery clips):
 *   gripDy      px the claws hold above the brood's bounds-centre (centre = claw midpoint + gripDy down)
 *   centre      bounds-centre of the stage's geometry in brood model px (root at y = 24)
 *   carryClip   brood clip to play while carried, restClip on bedding.
 */
public enum MyrmidBroodStage {
    NONE(null, null, null, 0F, 0F, 0F, 0F),
    EGG("egg", "myrmid.egg.carried", "myrmid.egg.rest", 0.600F, 0.000F, 23.000F, -0.000F),
    EGG_CLUSTER("egg_cluster", "myrmid.egg_cluster.rest", "myrmid.egg_cluster.rest", 0.000F, 0.388F, 21.937F, 0.048F),
    LARVA("larva", "myrmid.larva.carried", "myrmid.larva.idle", 0.900F, 0.000F, 21.953F, 0.199F),
    PUPA("pupa", "myrmid.pupa.carried", "myrmid.pupa.rest", 0.800F, 0.000F, 21.924F, -0.118F);

    public final String modelRoot, carryClip, restClip;
    public final float gripDy, centreX, centreY, centreZ;

    MyrmidBroodStage(String modelRoot, String carryClip, String restClip, float gripDy, float cx, float cy, float cz) {
        this.modelRoot = modelRoot; this.carryClip = carryClip; this.restClip = restClip;
        this.gripDy = gripDy; this.centreX = cx; this.centreY = cy; this.centreZ = cz;
    }

    /** Nursery clip names for this stage (null for NONE / EGG_CLUSTER, which is not carried as a unit). */
    public String pickupClip() { return name0("myrmid.nursery.pickup_"); }
    public String carryStateClip() { return name0("myrmid.nursery.carry_"); }
    public String placeClip() { return name0("myrmid.nursery.place_"); }
    private String name0(String prefix) {
        return this == EGG || this == LARVA || this == PUPA ? prefix + modelRoot : null;
    }
}
