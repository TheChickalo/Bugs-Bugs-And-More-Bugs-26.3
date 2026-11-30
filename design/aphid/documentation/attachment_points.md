# Attachment points

Rest-pose positions in entity-local display space (x = entity left/right as rendered, y up from feet, z negative = in front of the aphid). All anchors are empty bones inside the animated hierarchy, so `AphidModel.translateToAttachment(name, poseStack)` returns the live animated transform.

| Anchor | Bone path | px | blocks |
|---|---|---|---|
| `honeydew_effect_anchor` | `root > body > thorax > abdomen > honeydew_effect_anchor` | (-0.00, 2.50, 5.30) | (-0.000, 0.156, 0.331) |
| `tending_interaction_anchor` | `root > body > thorax > abdomen > tending_interaction_anchor` | (-0.00, 7.00, 1.50) | (-0.000, 0.438, 0.094) |
| `feeding_contact_anchor` | `root > body > thorax > head > feeding_mouthpart > feeding_contact_anchor` | (-0.00, 1.19, -3.77) | (-0.000, 0.074, -0.236) |

## honeydew_effect_anchor
Child of `abdomen`, just behind and below the rear cap (the cauda/anus position), **not** on the cornicles. `aphid.produce_honeydew` fires `particle bugsbugsandmorebugs:honeydew_drop` and `resource bugsbugsandmorebugs:honeydew_ready` at 0.92 s on this bone. Spawn the drop particle (`textures/particle/honeydew_drop_0..2.png`) here with a small downward velocity; the third frame is a ground splat.

## tending_interaction_anchor
Child of `abdomen`, 1 px above the dorsal surface at mid-abdomen. This is where a Myrmid's antennae drum.

**Validated alignment with the actual Myrmid worker model** (`myrmid.tend_aphid` clip, `animations/myrmid_tend_aphid.clip.json`):

- Myrmid stands still facing the aphid; the aphid is side-on to it (aphid yaw = Myrmid yaw + 90°).
- Aphid origin relative to Myrmid origin, in the Myrmid's local frame (x right-as-rendered, z forward negative): **(-0.111, 0, -0.863) blocks** — i.e. about 0.86 blocks in front of the Myrmid.
- Antenna-tip distance to the anchor at the tap-down frame: 0.279, 0.282 blocks (tips stop just above the abdomen surface).
- Clipping check: 12 frames across the 2.4 s loop, every cuboid corner of each model tested against every cuboid of the other — **0 penetrations**.
- AI suggestion: path the Myrmid to `aphid.position() + rotate(aphidYaw - 90°, (0, 0, 0.863))`, face the aphid, then start both loops. Loop lengths match (2.4 s).

## feeding_contact_anchor
Tip of `feeding_mouthpart`. In `aphid.feed` it sits about 1 px above the ground in front of the head; place the aphid so a plant's stem is ~0.45–0.6 blocks in front of its origin (investigate_plant ends with the body shifted 0.3 px forward). Useful for leaf-damage particles (none recommended: aphids drink sap).

## Future surface-relative rotation
`root` sits at the feet (y = 24, the ground plane) and contains everything, so a future climbing system can rotate `root` (or the PoseStack before rendering) about the contact point without touching animations.
