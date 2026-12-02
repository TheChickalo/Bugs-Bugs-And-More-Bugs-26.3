# Corundum immediate-update regression

Normal placement, removal and neighbor changes must update the affected Corundum network in the same server tick. A one-tick repair remains only for shape-only changes that bypass normal notifications, and for ticks already saved in older worlds.

## Manual checks
1. In a fresh local world, build two equal 15-dust runs: a vanilla floor run and a Corundum wall run. Place/remove the appropriate storage block at an endpoint. Compare model/power changes frame by frame. Allow for ordinary client/server packet latency.
2. Place/remove dust in the middle of a powered run. Both separated ends must recalculate immediately. No visible wave down the line.
3. Verify strengths 15 through 1, then 0 at the sixteenth dust. A second source must keep its strongest contribution after removal of the first.
4. Test cycles, branches, a wall step, and outside corners. Disconnect the backing block or block the step. Shapes and strength should settle together.
5. Build a wire grid extending more than 15 links in every direction. Toggle a source near the middle; unrelated sources outside the affected region must remain powered. Check for lag when editing long runs.
6. Check a loaded chunk boundary, and save/reload. Unloaded chunks are not forced to load; preexisting cached boundary power is assumed settled.
7. Check vanilla redstone remains electrically isolated. No placement, ore lighting, asset or signal-strength changes are part of this PR.

## Build
Run `gradlew runDatagen` and `gradlew build` (separately if Gradle reports an implicit task dependency). Check the current CI run; earlier worldgen assertions have blocked compilation.

The bounded region uses at most fourteen wire edges beyond all local seed wires, then computes strongest-first power from direct Corundum sources and unchanged outside boundary wires. Writes are batched and surrounding devices are notified after final states are published. This does not reproduce vanilla's exact neighbor notification ordering and is not yet measured against vanilla performance.
