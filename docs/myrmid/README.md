# Myrmid rooms and architecture

Full design package (palette, regional profiles, room designs with plans and sections, hallways, settlements,
recognition design and validation status): https://claude.ai/artifact/4beHVBbJoefWSvXWLQyaSq

## Where things live
- `src/main/java/.../entity/myrmid/rooms/` — room types, chamber analyzer, persistent room data, templates,
  architecture profiles (`MyrmidArchitecture`), baked settlements (`MyrmidSettlements`), debug + `/myrmid` commands
- `src/main/java/.../entity/myrmid/MyrmidRooms.java` — per-colony scheduler, room identity across rescans, AI API
- `data/bugsbugsandmorebugs/myrmid_architecture/{umber,red_clay,ochre,ash}.json` — regional profiles (data-driven:
  materials, geometry, vegetation, lighting, tunnels, verticality, weathering, room arrangements, local adaptation)
- `data/bugsbugsandmorebugs/tags/block/myrmid_room/*.json` — which blocks count as each room's fixtures
- `data/bugsbugsandmorebugs/myrmid_room_template/*.json` — 56 regional room templates + 20 hallways (generated)
- `data/bugsbugsandmorebugs/myrmid_settlement/*.json` — 12 baked settlements, culture x size (generated)
- `data/bugsbugsandmorebugs/myrmid_settlement_layout/*.json` — their layouts: rooms, rotations, hallway kinds
- `docs/myrmid/plans/` — textured plans, cross-sections, settlement renders (generated)
- `scripts/myrmid/` — profiles (`architecture.py`), rooms (`rooms.py`), hallways (`tunnels.py`), settlements
  (`settlement.py`), reference recognizer (`recognize.py`), textures (`texgen.py`), tests and audits

## Cultures
| Palette | Culture | Founding biomes (from the profile's `habitats`) |
|---|---|---|
| 0 | Umber (earthen) | everything not listed below, incl. lantern meadows, fungal grotto, rooted hollows |
| 1 | Red Clay (volcanic) | volcanic peak, ashen foothills, rhyolite caverns |
| 2 | Ochre (limestone) | limestone terraces/scrubland, highland karst, stone forest |
| 3 | Ash (deep mineral) | mineral galleries, stillwater caverns, schist chasms, glowworm caverns |

Cultures differ in materials, geometry, plants, light and layout only. Recognition, capacity and behaviour are the
same for every culture.

## Workflow
```
python3 scripts/myrmid/test_recognition.py   # recognition, templates x rotations, hallways, settlements (CI)
python3 scripts/myrmid/audit_collision.py    # Java VoxelShapes vs block models vs Python collision (CI)
python3 scripts/myrmid/export.py             # templates JSON + plan/section PNGs (needs Pillow)
python3 scripts/myrmid/settlement.py         # settlements: bake, layout JSON, renders, validation
python3 scripts/myrmid/texgen.py --check     # regenerate textures, check against vanilla-measured statistics
```
Keep `recognize.py` and `MyrmidChamberAnalyzer.java` in sync (constants, space/walkable rules, thin pillars,
overlooks, pockets), and `assign_ids` in sync with `MyrmidRooms.toRoom`.

## In game (creative or console)
- Sneak + empty hand on any Myrmid functional block: evaluates its room now (or explains why it is not one).
- `/myrmid show` — chamber boundary (sparks), entrances (end rods), standing places (green), unreachable fixtures (angry clouds).
- `/myrmid rooms`, `/myrmid rescan`, `/myrmid culture`
- `/myrmid template list`, `/myrmid template place <name> [0|90|180|270] [auto|umber|red_clay|ochre|ash]`
  e.g. `/myrmid template place nursery_standard 0 umber`, `/myrmid template place hallway_spiral 0 ash`
- `/myrmid settlement list`, `/myrmid settlement place <auto|culture> <small|established|large>` — entrance at your
  feet, extends south and down; its Scentstone is activated so the colony registers immediately.
- `/myrmid network` — the colony's Scentnode network: anchor (orange flame), connected nodes (green), isolated/
  abandoned nodes (angry clouds), and any recognised rooms currently outside territory (grey smoke).

## Round 5: physical colony network (Scentnodes + satellite chambers)
Territory is no longer one fixed radius around the Scentstone. A colony's territory is now the union of cylindrical
coverage (horizontal `R=32`, vertical `V=48`, both well past the old `+-16`) around the founding anchor and every
*connected* Scentnode — a small, squat relative of Scentstone with four states (`unregistered` / `active` /
`isolated` / `abandoned`). Scentnodes only register when placed inside already-connected territory; they never found
a colony on their own, and a node cut off from the anchor goes `isolated` (keeping its colony id) rather than being
silently reassigned or forgotten. Recruitment, fixture ownership and a worker's return-home navigation all go through
the network (`MyrmidNetwork.java`, mirrored by `scripts/myrmid/network.py`), so a worker now heads for its nearest
connected section instead of always the original Scentstone.

Settlement generation (`settlement.py`'s `place_network()`) plans the smallest node set that reaches every room,
strongly preferring to host a node inside an existing room over carving a new satellite chamber (`satellites.py`:
~6x6x4 throughway/alcove/junction chambers, regional variants). Across all 12 baked settlements this preference alone
was always enough — no satellite chambers were needed in the shipped data, though the carver is exercised directly
by `test_recognition.py`. A room genuinely out of reach is reported (`Settlement.uncovered`) rather than forced into
coverage or silently dropped; this is also what `/myrmid network` shows in a live world.

Other round 5 changes: nests (`nursery`) are now taller than wide — footprint pulled in to ~3/4 of the old
width/depth, with a much taller chamber (6-8 blocks) to compensate; the settlement-wide `SPREAD` compaction that an
interrupted earlier pass had set to `0.6` was reverted to `1.0` after it was found to break walkable routing for
several ochre/ash rooms — the "taller, not wider" request is delivered at the individual nest's geometry instead,
which doesn't carry that regression risk; and "resin" is renamed to "amber" throughout (old block/item ids kept as
registry aliases for save compatibility).

### Round 5.1: stair/slab wall gaps, hanging-light variety, crystal hitbox
- `Carver.carve()`'s half-step slab row and stairway-transition row sat one block below `new_free`'s own floor, a
  seam the standard neighbour wall/ceiling/floor fill never covered (it only runs against `new_free` cells). A stair
  or slab placed at the edge of a passage could leave its flanking side wall unchecked and open. Both rows are now
  folded into `self.free` and given the same neighbour fill as everything else.
- `lights()` placed hanging lanterns/glowworms at an exactly periodic, dead-centre position down every corridor -
  a visibly man-made, ruler-straight line for something meant to read as living growth. Hanging lights (not the
  embedded wall sconce branch, which is a built fixture and keeps its rhythm) now get a seeded window jitter, an
  occasional skip, and lateral offset within the passage.
- `LanternPlantBlock`'s vine segment gained a `base` state (mirroring the `base`/`tip` pattern `CaveHangingBlock`
  and `HangingAccentBlock` already used): the segment actually gripping the ceiling now gets a distinct root-tuft
  texture instead of every vine segment in every chain reusing one identical strand texture.
- `CRYSTAL_CLUSTER` had no collision at all; it now uses a small amethyst-cluster-style hitbox
  (`Block.box(4,0,4,12,7,12)`) via a new `CrystalClusterBlock`, while the other `CaveClusterBlock` plants
  (glowshroom, ferns, cave lily) stay walk-through.
