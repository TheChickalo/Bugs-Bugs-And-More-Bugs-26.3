# Draft 6 display-basis and return-to-vanilla correction

This change concerns the appearance of the Minecraft item sprites and avatar poses only. It does not change gameplay, attack timing, reach, item stats, or any authored animation asset.

## Third person
The supplied 32x32 held sprites run from bottom right to top left. With the actual Minecraft 26.3 held item layer's two pre-rotations, the model must use a -45 degree sprite-plane rotation (mirrored for the left-hand context), not -135. The model translation now compensates the centered sprite's grip along the correct local axis. Depth stays at 0.85. A client-side bone adapter converts the authored rig rotation into PAL's actual item rotation order and adjusts the item origin to the rig's reference point. Arm position X is converted from the rig convention to the player model convention.

The offline matrix check covered all item rotation keys in the four Draft 6 clips for both handedness settings (944 comparisons). Matrix error was below 2e-15 in double precision. The centered model grip evaluates to the origin for both model scales. These checks validate the assumed transform chain, not an actual Minecraft render.

## First person
Use the vanilla 26.3 spear model's display orientation and placement as the reference instead of the previous estimated camera tilt. Keep existing thin extrusion; use planar scale 1.15 for greatsword and 1.22 for halberd. These are provisional visual sizes. The authored first-person animation data is untouched, so the existing relative movement now uses this resting display pose.

## Grip transitions
When switching to a non-custom item, the controller previously stopped and became inactive before the blend could render. Keep it in the animation stack for the release interval, interpolate both arms from the last rendered pose to the current lower-priority/vanilla pose, then release control. Also blend from the current pose on one/two-handed changes and on switches between custom items. Never blend the old custom model pose into a newly equipped different item. No additional controls.

## Test locally
- Compile and launch on Java 25. Check right and left hands with every material.
- Compare first-person idle with vanilla spear, then check the authored motion.
- Check third-person idle from front, side and rear. Verify sprite grip alignment.
- Switch to an unrelated hotbar item, then switch back; equip/remove an offhand item and use it; verify a visible release and restoration without delay to vanilla input.
- Repeat while moving and in multiplayer. In-game render and build verification have not been run in this environment.

References: Minecraft 26.3 ItemInHandLayer source, Player Animation Library v1.2.8+26.3 ItemInHandLayerMixin, and Minecraft 26.3-snapshot-2 spear_in_hand model.
