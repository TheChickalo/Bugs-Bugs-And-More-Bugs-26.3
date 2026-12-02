# Elsewhere Portal

Square, vertical Veilstone portal linking the Overworld and Elsewhere. Survival-obtainable, activated
with an Amethyst Shard, bidirectional, with persistent portal pairs.

## Player-facing behaviour

| | |
|---|---|
| Frame material | **Veilstone**, `QAQ / ACA / QAQ` (Q = Nether Quartz, A = Amethyst Shard, C = Crying Obsidian) → 4. Minimum frame (16 blocks) costs 16 quartz, 16 shards, 4 crying obsidian. No End materials. |
| Frame shape | Square, vertical, all four corners required. Interior 3×3, 5×5, 7×7 … 21×21 (odd only). Either horizontal orientation. |
| Activation | Right-click the **bottom-centre** frame block with an Amethyst Shard. One shard is consumed in Survival, none in Creative, none if the frame is invalid. |
| Lit portal | Frame turns to animated charged Veilstone (light 9); interior fills with `bugsbugsandmorebugs:elsewhere_portal` (light 8, no collision, no drops, no item). |
| Travel | Stand in the portal: 4 s for Survival players, ~instant for Creative players, immediate for mobs/items. Nausea wobble like the Nether portal. Overworld → Elsewhere, Elsewhere → Overworld, horizontal coordinates 1:1. |
| Breaking | Removing any frame block (or a portal block, by command or creative) collapses the portal; remaining frame reverts to dormant Veilstone. No extra drops. |
| Joke portal | `bugsbugsandmorebugs:portal` is untouched and stays in the Creative Natural Blocks tab. Its dirt recipe was already gone on `main`; no recipe JSON or advancement for it exists. |

## Architecture

```
block/custom/VeilstoneBlock          frame block, CHARGED state, fallback self-repair, collapse on removal
block/custom/ElsewherePortalBlock    portal surface; implements vanilla Portal; HORIZONTAL_AXIS
portal/ElsewherePortalShape          pure geometry + read-only validation (no writes, no level refs)
portal/ElsewherePortals              activation (UseBlockCallback), build, dismantle, update flags
portal/ElsewherePortalData           SavedData per dimension: lit portals + their pair link
portal/ElsewherePortalTravel         destination: linked portal → nearest recorded → generate safely
```

### Why a block state, not a second block

`VeilstoneBlock.CHARGED` (as requested). One registry ID, one item, one loot table (always drops
dormant Veilstone), one tag entry; pick-block and silk touch can only ever give the dormant item.
Light emission is state-dependent. A separate `charged_veilstone` block would need its own
no-item/no-drop handling and gains nothing in 26.3. This mirrors the repo's existing `Scentstone`
active/inactive pattern.

### Activation

Fabric `UseBlockCallback` (the same hook `ModPaddyTilling` uses) rather than overriding
`useItemOn`. Both sides validate; only the server writes. Writes use
`UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE` so a half-built portal never sees "missing" neighbours and
tears itself down mid-build (vanilla's nether portal builder does the same).

`ElsewherePortalShape.frameInChargeOrder()` lists frame blocks from the clicked base outward and
up to the top centre. Activation applies them all in one tick today; a staged charging animation can
walk that list over time (e.g. a scheduled tick or a small server ticker) without touching
validation.

### Deactivation

Two independent mechanisms, so nothing is orphaned:

1. **Explicit**: `affectNeighborsAfterRemoval` on a charged frame block or a portal block calls
   `ElsewherePortals.dismantleAt`, which finds the record(s) covering that position, removes them,
   clears the interior and reverts the frame — quietly, with a re-entrancy guard.
2. **Fallback (vanilla-style)**: a portal block whose in-plane neighbour is neither a portal block
   (same axis) nor charged Veilstone turns to air (cascades); a charged Veilstone block not touching a
   portal (directly, or as a corner via a charged neighbour that does) reverts. These rules only
   change the block being updated, so they cannot loop.

### Travel

`entityInside` → `Entity.canUsePortal(false)` → `setAsInsidePortal` (vanilla portal processor:
delay, nausea, cooldown, passengers/vehicles). When the delay completes vanilla calls
`getPortalDestination`, which resolves:

1. the portal this one is **linked** to, if still intact (its chunk is loaded with a portal ticket
   only if needed);
2. the **nearest recorded** intact portal within 128 blocks of the 1:1 target (in-memory list; at
   most 4 candidates verified);
3. a **generated** 3×3 portal (5×5 frame) at the safest site within 24 blocks:
   * strict pass: flat, fully supported, nothing to cut, no fluids, no lava/fire/magma/etc. within
     one block;
   * relaxed pass: may cut up to 8 natural blocks (never block entities or unbreakables, never
     Veilstone) and fill up to a third of the floor;
   * forced pass: at the target column, clamped inside height limits and the world border, with a
     platform (Cobbled Rhyolite in Elsewhere, Cobblestone elsewhere) and cleared space.
   The frame's bottom row is sunk into the ground so the interior is flush with the floor.
   In Elsewhere, if the surface biome is a sky-island biome (Cloudcedar Forest, Windcarved Crags,
   Mistfall Gardens, Vermilion Isles) above Y176, the ground beneath the island is used instead.

Pairs are written both ways on first use (Overworld ↔ Elsewhere), so the same portal keeps leading
to the same place. A portal re-lit at the same base re-pairs automatically. A trip from a third
dimension (e.g. a portal built in the Nether) goes to Elsewhere but never becomes the return
destination of an Elsewhere portal. Arrival is inside the destination portal on vanilla portal
cooldown, which vanilla re-arms while the entity stays there, so arrivals never bounce back.
Missing target dimension → `null` (vanilla: no trip), logged once per attempt.

## 26.3 API verification

No Minecraft 26.3 jars were available while writing this (no network for Gradle). Every vanilla API
below was matched against code that already compiles in this repo or in a public Fabric 26.3 portal
mod (`7starsseeker/pairedportals`) or 26.3 bytecode notes. Items marked **unverified** are the first
place to look if the build fails.

| API | Source |
|---|---|
| `Portal.getPortalDestination(ServerLevel, Entity, BlockPos)`, `TeleportTransition(...)`, `PLAY_PORTAL_SOUND.then(PLACE_PORTAL_TICKET)` | TempPortal.java, pairedportals |
| `entityInside(BlockState, Level, BlockPos, Entity, InsideBlockEffectApplier, boolean)` | 1.21.10+ signature; 26.3 Fabric mod source |
| `Entity.canUsePortal(boolean)`, `setAsInsidePortal(Portal, BlockPos)` | 26.3 bytecode notes |
| `getRelativePortalPosition`, `BlockUtil.FoundRectangle`, `PortalShape.findCollisionFreePosition`, `ChunkPos.containing(..).x()/z()`, `TicketType.PORTAL`, `PortalForcer.TICKET_RADIUS` | pairedportals (26.3) |
| `updateShape(... ScheduledTickAccess ...)`, `affectNeighborsAfterRemoval`, `onPlace`, `getShape`, `getCloneItemStack`, `animateTick`, `UseBlockCallback`, `SavedDataType`, `Heightmap`, `getMinY/getMaxY` | this repo |
| `Portal.getPortalTransitionTime(ServerLevel, Entity)`, `Portal.getLocalTransition()` / `Portal.Transition.CONFUSION` | **unverified** (1.21.x names) |
| `WorldBorder.isWithinBounds(BlockPos)`, `clampToBounds(double,double,double)` | **unverified** (1.21.x names) |
| `SoundEvents.AMETHYST_BLOCK_RESONATE / BEACON_ACTIVATE / AMETHYST_BLOCK_BREAK` as plain `SoundEvent` | **unverified**; if 26.3 made them `Holder`s, add `.value()` |
| `Block.UPDATE_CLIENTS`, `Block.UPDATE_KNOWN_SHAPE` | **unverified** (long-standing constants) |

## Textures

The models reference:

```
textures/block/veilstone.png                    dormant, 16×16
textures/block/veilstone_charged.png + .mcmeta  animated vertical strip
textures/block/elsewhere_portal.png + .mcmeta   animated vertical strip
textures/particle/<rift star>.png               optional, kept for the future VFX pass
```

Install the "Elsewhere Portal Textures 16×16 v2" pack with:

```
python scripts/install_elsewhere_portal_textures.py path/to/pack.zip --dry-run
python scripts/install_elsewhere_portal_textures.py path/to/pack.zip
python scripts/install_elsewhere_portal_textures.py --check
```

It matches files by name (override with `--map "zip/path.png=veilstone_charged"`), refuses anything
that isn't 16 px wide frames, re-stacks horizontal strips into vertical ones, writes a minimal
`.mcmeta` for animated strips that lack one, and rejects `.mcmeta` frame indices beyond the strip.
It never resamples or recolours pixels. Until the pack is installed the blocks render with the
missing-texture checkerboard.

## In-game test checklist

Nothing below has been run in-game yet.

1. Craft Veilstone (4) from quartz/amethyst/crying obsidian; recipe appears in the book after picking up crying obsidian or an amethyst shard.
2. Joke portal: present in Creative, no recipe.
3. 5×5 Veilstone frame + shard on bottom centre → lights; shard consumed (Survival only).
4. 5×7 / 7×5 frame → no activation, no shard used.
5. Frame missing a corner → no activation.
6. Build along X and along Z; both light and render the surface in the right plane.
7. Frame animates (charged); surface animates.
8. Survival player waits ~4 s → arrives in Elsewhere inside a generated portal, on solid ground.
9. Step out, step back in → returns to the original Overworld portal.
10. Try an ocean, a mountainside, under a sky island, near lava.
11. Break one frame block → interior vanishes, rest reverts; no extra drops; no leftover portal blocks.
12. Save, quit, reload → portal still lit; travel still goes to the same partner.
13. Two portal pairs >128 blocks apart stay independent.
14. Two players, same portal, same time; a pig; a dropped item; a horse with a rider; a boat.
15. Dedicated server: `runServer` starts, players travel both ways.

## Future visual effects (plan only)

Kept out of this pass on purpose; nothing above depends on them.

* **Hook points.** Everything visual is client-only and can key off two cheap facts: block state
  (`elsewhere_portal` with `axis`, charged Veilstone) and distance to the nearest portal block. A
  client tick handler (like the Stone Forest mist in `BugsBugsandMoreBugsClient`) can sample nearby
  portal blocks every few ticks and publish a single `portalProximity ∈ [0,1]` plus a facing factor
  (`dot(look, portal normal)`). Every effect reads that value; none touches common code.
* **Distance bands** (from the brief): 12–8 blocks ambient stars and shimmer; 8–4 weak chromatic
  separation and edge glimmers; 4–1 stronger distortion, more stars, small glitch fragments; inside:
  a short transition pulse driven by the vanilla portal-process progress the client already has.
* **Chromatic aberration / glitches.** A Fabric post-processing pass (26.3 post-effect pipeline;
  confirm the current API at implementation time) with uniforms for proximity, facing and a seeded
  glitch timer. Clamp intensity and glitch frequency; respect the vanilla "distortion effects" and
  "hide lightning flashes" accessibility options.
* **Four-pointed stars.** A custom particle type using the rift-star sprites already staged under
  `textures/particle/`; spawn rate scales with proximity; a few screen-space glimmers via HUD render
  callback at close range.
* **Parallax surface.** Replace the animated model with a block entity renderer or custom render type
  that samples layered star/wisp textures with view-dependent offsets (End-portal style). Requires the
  portal block to gain a block entity; the axis property already gives the plane. Activation, travel
  and teardown are unaffected because they only check block identity and axis.
* **Charging animation.** Walk `ElsewherePortalShape.frameInChargeOrder()` a few blocks per tick on
  the server, then fill the interior; validation stays as-is.
