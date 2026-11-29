# Draft 6 held-item rendering

The four existing third-person animation files have matching keyframe counts and numeric checksums with the Draft 6 archive; their data and timings are untouched. Draft 6's first-person pose values and resting transforms are used for both grips. The existing parent model is retained so there is no unexpected inheritance change. The first-person depth scale is .75, and the third-person depth scale remains .85 from PR #83.

Third-person models use a local plane rotation of -135 degrees (right) and 135 (left), and a translation calculated by placing the authored grip point at the display transform origin, instead of centering the sprite on the hand. The offsets (model pixels) are 7.6442 and 8.0283 along local Z for the greatsword and halberd. These depend on the current held-item layer's transform convention and need visual calibration in Minecraft.

On changes to offhand occupancy, stop the current cosmetic chain and crossfade from the currently displayed pose to the new grip over four ticks (one if actively using an item). The other arm returns to vanilla control; do not change the offhand inventory, cooldown, or damage timing.

First-person uses the same clip clock as the third-person controller and the authored 0.1-second early-chain blend. Only the main-hand item draw receives the custom transform while a move or transition is playing. The first-person render mixin targets FirstPersonHandsAndItemsRenderer (as used by PAL 1.2.8+26.3), with optional injection points so vanilla is the fallback if a renderer target changes. It restores the pose stack around the custom draw; no camera or offhand transforms are edited.

## Test before release
- Java 25 Gradle build, runClient, resource reload and dedicated server startup without PAL.
- Compare idle screenshots against the previous version, both grips, four tiers, classic/slim skins, left/right main hand. Adjust third-person display translation if the vanilla hand-layer origin differs.
- Swap a shield or torch into and out of the offhand at idle and mid-chain, use offhand items immediately, verify no reset of cooldown.
- Test first person at rest and in a move, both handedness settings, rapid slot switching, eating, blocking, and multiplayer. Check no duplicate vanilla motion or misplaced offhand.
- If first-person injection does not apply, vanilla renderer remains the fallback. This PR is source-level only; the actual Minecraft render target and visual results are not yet verified in-game.
