# Round 3: natural settlement placement foundation (partial)

This commit is intentionally **not** a live structure generator. It adds immutable,
chunk-indexed placement plans, a thread-safe loader for the existing 16 baked
variants, deferred activation states/marker coordinates, weighted selection helpers,
vertical protection and a standalone regression harness. Existing runtime behavior,
manual settlement commands, density functions and colony AI are unchanged.

Run the layout regression harness from the repo root:

    python scripts/myrmid/test_natural_layouts.py

It requires Python 3 and JDK 21 or later. It uses the actual baked resources and
compiles the independent Java core without Minecraft. This is not a substitute
for compileJava, runDatagen, build, dedicated-server tests, or profiling.

Remaining integration gates:

- Register a native structure and piece type; a common structure set must enforce
  spacing using the maximum bounds, and only Elsewhere land biomes may start one.
- Fit entrances/terrain using bounded generator-side probes, checking floor and
  roof across the whole footprint; do not obtain/generate neighboring chunks.
  Some Umber entrances are not literal air at the nominal origin: inspect their
  walking surface before committing to any terrain alignment.
- Place only the chunk's returned rows; perform support/attachment handling safely,
  and never call the existing synchronous creative placement path in worldgen.
- Persist a chunk-readiness/activation ledger; do not force-load or repeatedly
  tick absent chunks. Scentstones are initially inactive, Scentnodes unregistered.
  Persist colony culture independently of biome palette, then initialize existing
  room recognition, network, workers and supplies exactly once.
- Reuse existing predator territory exclusion; check inhabited state and unloaded
  colony behavior. Verify seeds, all variants, locate, terrain, connectivity and
  save/reload on a dedicated server; profile against the stability baseline.
- No predator dungeons, Proving Grounds, or minibosses in this round.

Selection helpers currently choose 65/27/7.5/0.5 percent by size and 70 percent
preferred culture, 10 percent each alternative. They are proposed pre-rejection
weights, not measured world frequencies. The vertical cutoff (-57 inclusive)
matches the manual Grand guard and is applied to every layout size. Neither the
helpers nor the loader are wired into the game yet.
