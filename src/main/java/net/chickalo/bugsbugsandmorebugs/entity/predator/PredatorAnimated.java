package net.chickalo.bugsbugsandmorebugs.entity.predator;

import net.minecraft.world.entity.AnimationState;

/** What the shared predator renderer reads from an entity (hostile predators and the passive adult antlion). */
public interface PredatorAnimated {
    AnimationState[] poseStates();
    PredatorPose predatorPose();
    PredatorGait gait();
    int variant();
}
