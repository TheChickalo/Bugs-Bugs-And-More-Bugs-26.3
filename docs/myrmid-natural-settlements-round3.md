# Round 3 — natural Myrmid settlements

Development branch: feature/myrmid-natural-settlements-round3.

## Architecture
- One Minecraft structure type, saved piece type and random-spread set. Candidate
  spacing 64 chunks, separation 32; centre each baked footprint within vanilla's
  eight-chunk reference radius. The surface biome tag excludes ocean, river,
  flooded/sky and deep biomes. Conservative candidate height 65–181, bounded
  generator-side column probes, all-size bottom >= -57.
- Baked layouts retain their culture-specific architecture and manual commands.
  Natural pieces use the existing 16 layouts, immutable row indexes, an opened
  northern entrance, and precomputed additional relay/resident sites. No density
  functions or other Elsewhere systems are changed. Selection before terrain
  rejection: 65/27/7.5/0.5% size; preferred culture 70%, alternatives 10% each.
- Worldgen writes only the current chunk and a persistent chunk attachment. Server
  work starts only in entity-ticking chunks (two jobs per level tick), with a
  persistent founding ledger and completed work/resident positions. Missing
  dependencies wait on chunk readiness events; no chunk tickets/forced loads.
  The existing colony data, recognition, personal inventory and social AI are
  reused. Added relay nodes have explicit ownership and existing connectivity
  rules, and crates receive starter supplies once. Resident IDs are deterministic.
- A normal save and reload should preserve progress; abrupt power loss between
  independent chunk/entity/SavedData writes is not an atomic transaction.
- Existing occupied-colony predator exclusion is reused; its initial snapshot
  sentinel overflow is corrected. Manual placements retain their original behavior.

## Verification
Run:
    python scripts/myrmid/test_natural_layouts.py
    python scripts/myrmid/test_natural_sites.py
    ./gradlew compileJava runDatagen build

Dedicated server smoke (disposable checkout, Gradle 26.3, JDK 25):
    python scripts/myrmid/smoke_natural_server.py
This exercises real locate, generation, inhabitants, save and restart for seeds
42, 314159 and 987654321. It is not a complete all-variant runtime test.
A full performance comparison must use matching seeds, pregeneration footprint,
server JVM settings and hardware against integration/elsewhere-stability-and-art;
record chunk generation latency, TPS/MSPT, JFR allocation and peak memory.
Do not infer runtime performance from compilation or headless layout checks.

No predator dungeons, Proving Grounds or minibosses are included.
