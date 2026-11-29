package net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim;

/** Implemented by Myrmid entities so the renderer can read their animation state. */
public interface MyrmidAnimated {
    /** Client-side animator; create lazily, tick it from tick() when level().isClientSide(). */
    MyrmidAnimator myrmidAnimator();

    /** Colony palette index: 0 umber, 1 red clay, 2 ochre, 3 ash. Sync it with entity data. */
    default int myrmidColony() {
        return 0;
    }
}
