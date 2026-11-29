# Elsewhere large mineral veins (26.3)

Uses the native `minecraft:ore_vein` material rule. Ordinary placed ore features remain untouched. Each mineral has independent broad regional noise and two intersecting ridge noises; thresholds control rarity, ridge widths control vein thickness, and richness controls ore-to-filler ratio. Material rules are applied only to original rhyolite/schist output below the preliminary surface; other materials and the Sundering Horizon are unchanged. No raw storage blocks are registered for vein generation, so raw_ore_chance is zero.

| Ore | Height (inclusive) | Region threshold | Ridge width | Richness | Filler |
|---|---:|---:|---:|---:|---|
| cannel | 18 to 96 | 0.28 | 0.15 | 0.27 | chert |
| ferrum | -42 to 56 | 0.36 | 0.19 | 0.31 | amphibolite |
| tin | 6 to 84 | 0.4 | 0.16 | 0.27 | dacite |
| electrum | -45 to 24 | 0.5 | 0.13 | 0.2 | serpentinite |
| corundum | -55 to 12 | 0.46 | 0.14 | 0.25 | amphibolite |
| indium | -56 to -12 | 0.6 | 0.11 | 0.16 | schist |

These settings are starting values, not empirically measured encounter rates or ore counts. Validate on a new world or newly generated chunks. Run `runDatagen` and a development server; verify registry loading, sample several seeds, inspect veins in spectator mode at each height, and verify that unrelated terrain and the Overworld are unchanged. Adjust each mineral's density function and material rule independently after measuring sample abundance.
