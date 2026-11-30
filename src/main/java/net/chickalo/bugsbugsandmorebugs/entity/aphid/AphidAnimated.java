package net.chickalo.bugsbugsandmorebugs.entity.aphid;

import net.minecraft.world.entity.AnimationState;

/**
 * Implemented by the (future) aphid entity so the client renderer can read animation state
 * without depending on gameplay code. Mirrors the MyrmidAnimated pattern in this repo.
 * No AI or registration is included in this asset delivery.
 */
public interface AphidAnimated {
    /** One AnimationState per animation id; start/stop them on the client (synced data or entity events). */
    AnimationState aphidAnimationState(AphidAnimation animation);

    /**
     * 0..1 fade for STATE loops (feed, being_tended, rest, alert, airborne), lerped with partialTick.
     * Recommended: move toward 1 or 0 by 1/6 per tick (1/10 for rest). Default: hard on/off.
     */
    default float aphidBlend(AphidAnimation animation, float partialTick) {
        return aphidAnimationState(animation).isStarted() ? 1.0F : 0.0F;
    }

    default boolean aphidScurrying() {
        return false;
    }

    /** Index into AphidRenderer.VARIANTS. */
    default int aphidVariant() {
        return 0;
    }
}
