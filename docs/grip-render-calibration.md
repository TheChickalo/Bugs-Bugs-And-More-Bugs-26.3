# Grip release and held-model visual calibration

- Corrects third-person roll with a 90-degree rotation about the existing display Y axis. The sprite's longitudinal diagonal maps to this axis under the existing Z rotation. The calibrated translation and depth scales remain unchanged.
- First-person poses are tilted 12 degrees toward vertical in the display plane, raised 0.85 model pixels and enlarged from .9 to 1.0 in X/Y; depth is unchanged.
- The grip controller remembers actual rendered arm and item poses and blends from those into the new grip over six ticks (two while an item is in use). In one-handed mode the supporting arm's target is the live incoming vanilla pose, not a missing animation track or a zeroed rotation. Old PAL fade modifiers are removed on grip transitions; ordinary attack fades remain intact.
- The same gameplay grip rules and animation assets are retained. No changes to item IDs, recipes, cooldowns, reach, damage or inventory.

These are visual calibration candidates based on the screenshots. Verify third-person front/side views, left-handed mode, offhand swap with shield/torch and removal, mid-animation transitions, first-person idle and motion. The actual Minecraft build and renderer behavior have not been verified in this environment.
