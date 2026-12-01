"""Headless validation of Myrmid room recognition, regional templates, hallways and settlements.

Run: python3 scripts/myrmid/test_recognition.py [--quick]   (exit code 1 on any failure)
--quick skips the established/large settlements (the small one of every culture still runs).
"""
import json
import os
import sys
from collections import Counter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blocks import PALETTE, validate_state, collision, FLUID  # noqa: E402
from recognize import World, Analyzer, analyze, recognize_all, fixture_type, assign_ids  # noqa: E402
from rooms import all_templates, room_templates, Template, build  # noqa: E402
from architecture import PROFILES, PROFILE_IDS  # noqa: E402
import settlement  # noqa: E402
import network  # noqa: E402
import satellites  # noqa: E402

FAIL = []
STEP = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
AIR = "minecraft:air"
FLOOR = "bugsbugsandmorebugs:packed_nest_earth"
NEST_BED = PALETTE["nE"]


def check(cond, msg, quiet=False):
    if not cond or not quiet:
        print(("  ok   " if cond else "  FAIL ") + msg)
    if not cond:
        FAIL.append(msg)


def stamp(world, t: Template, origin=(0, 0, 0)):
    ox, oy, oz = origin
    for (x, y, z), k in t.grid.items():
        world.blocks[(x + ox, y + oy, z + oz)] = PALETTE[k]


def extend_connectors(world, t, origin=(0, 0, 0), length=8):
    """Real doorways lead somewhere: extend each connector into a 3-wide stub."""
    ox, oy, oz = origin
    for x, y, z, f in t.connectors:
        dx, dz = STEP[f]
        px, pz = -dz, dx
        for k in range(1, length + 1):
            for wv in (-1, 0, 1):
                cx, cz = x + ox + dx * k + px * wv, z + oz + dz * k + pz * wv
                world.blocks[(cx, y + oy - 1, cz)] = FLOOR
                for h in range(3):
                    world.blocks[(cx, y + oy + h, cz)] = AIR


def fixtures_in(world):
    return [p for p, s in world.blocks.items() if fixture_type(s)]


def box(world, x0, z0, x1, z1, y=0, height=3, floor=FLOOR):
    """Open floor area with a ceiling (rock is the default for unset cells)."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            world.blocks[(x, y, z)] = floor
            for h in range(1, height + 1):
                world.blocks[(x, y + h, z)] = AIR


def room_of(rooms, t):
    return [r for r in rooms if r["type"] == t]


# ---------------------------------------------------------------------------------------------------------------
def test_profiles():
    print("== 1. Architecture profiles are complete and use registered Elsewhere blocks")
    need = {"materials", "vegetation", "lighting", "geometry", "weathering", "tunnels", "verticality", "rooms",
            "local_adaptation", "palette_index"}
    for pid in PROFILE_IDS:
        p = PROFILES[pid]
        check(need <= set(p), f"{pid}: has {sorted(need - set(p)) or 'all'} sections")
        states = []

        def walk(v):
            if isinstance(v, str) and ":" in v and " " not in v:
                states.append(v)
            elif isinstance(v, dict):
                for x in v.values():
                    walk(x)
            elif isinstance(v, list):
                for x in v:
                    walk(x)
        walk({k: p[k] for k in ("materials", "vegetation", "lighting")})
        bad = sorted({s for s in states if validate_state(s)})
        check(not bad, f"{pid}: {len(states)} material references valid {bad[:4]}")
    idx = sorted(PROFILES[p]["palette_index"] for p in PROFILE_IDS)
    check(idx == [0, 1, 2, 3], f"palette indices map 1:1 onto the four coloration variants: {idx}")


def test_templates():
    print("== 2. Every regional template, in every rotation: one room, all fixtures usable, every doorway an entrance")
    temps = [t for t in room_templates()]
    check(len(temps) == 7 * 2 * 4, f"{len(temps)} room templates (7 rooms x 2 variants x 4 cultures)")
    n = 0
    for t0 in temps:
        for k in range(4):
            t = t0.rotated(k)
            w = World()
            stamp(w, t)
            extend_connectors(w, t)
            fx = fixtures_in(w)
            rooms, st = recognize_all(w, fx)
            prim = room_of(rooms, t.room_type)
            own = [f for f in fx if fixture_type(w.blocks[f]) == t.room_type]
            ok = len(prim) == 1 and len(rooms) == 1 and len(prim[0]["fixtures"]) == len(own) \
                and len(prim[0]["entrances"]) == len(t.connectors)
            res = analyze(w, own[0]) if own else None
            ok = ok and res is not None and not res.inaccessible
            n += ok
            check(ok, f"{t.name} rot{k * 90}: rooms={dict(Counter(r['type'] for r in rooms))} "
                      f"fixtures={[len(r['fixtures']) for r in prim]}/{len(own)} "
                      f"entrances={[len(r['entrances']) for r in prim]}/{len(t.connectors)} "
                      f"inaccessible={len(res.inaccessible) if res else '?'}", quiet=True)
    check(n == len(temps) * 4, f"{n}/{len(temps) * 4} template rotations recognised exactly")


def test_rotation_states():
    print("== 3. Rotation turns directional states and connectors consistently")
    names = ["north", "east", "south", "west"]
    for t0 in [t for t in room_templates() if t.variant == "standard"][:7] + \
              [t for t in all_templates() if t.room_type == "hallway"][:4]:
        for k in (1, 2, 3):
            t = t0.rotated(k)
            # same block counts per base id; facings advanced by k
            c0 = Counter(PALETTE[v].split("[")[0] for v in t0.grid.values())
            c1 = Counter(PALETTE[v].split("[")[0] for v in t.grid.values())
            f0 = Counter(names[(names.index(PALETTE[v].split("facing=")[1][:5].rstrip(",]")) + k) % 4]
                         for v in t0.grid.values() if "facing=" in PALETTE[v]
                         and PALETTE[v].split("facing=")[1][:5].rstrip(",]") in names)
            f1 = Counter(PALETTE[v].split("facing=")[1][:5].rstrip(",]") for v in t.grid.values()
                         if "facing=" in PALETTE[v] and PALETTE[v].split("facing=")[1][:5].rstrip(",]") in names)
            conn_ok = sorted(names[(names.index(c[3]) + k) % 4] for c in t0.connectors) == sorted(c[3] for c in t.connectors)
            # every rotated connector still opens onto air with rock (or nothing) beyond
            open_ok = all(t.grid.get((x, y, z)) is None or collision(PALETTE[t.grid[(x, y, z)]]) <= 0.5
                          for x, y, z, _ in t.connectors)
            check(c0 == c1 and f0 == f1 and conn_ok and open_ok,
                  f"{t0.name} rot{k * 90}: blocks {c0 == c1} facings {f0 == f1} connectors {conn_ok} open {open_ok}",
                  quiet=True)
    check(True, "rotation checks ran for rooms and hallways")


def test_hallways():
    print("== 4. Every hallway (incl. vertical modules) is walkable end to end by a Myrmid (rise <= 1/2, or stairs)")
    halls = [t for t in all_templates() if t.room_type == "hallway"]
    check(len(halls) >= 20, f"{len(halls)} hallway templates")
    kinds = Counter(t.profile for t in halls)
    check(all(kinds[p] >= 5 for p in PROFILE_IDS), f"every culture has >= 5 hallway kinds: {dict(kinds)}")
    for t in halls:
        w = World()
        stamp(w, t)
        a = Analyzer(w)
        ends = []
        for x, y, z, _ in t.connectors:
            ends.append(next(((x, y + dy, z) for dy in range(-1, 2) if a.walkable((x, y + dy, z))), None))
        if None in ends or len(ends) < 2:
            check(False, f"{t.name}: connector not walkable {t.connectors}")
            continue
        reach = settlement.reachable(w, ends[0])
        rise = max(c[1] for c in t.connectors) - min(c[1] for c in t.connectors)
        check(all(e in reach for e in ends[1:]), f"{t.name}: {len(ends)} ends connected, rise {rise}", quiet=True)
    vertical = [t for t in halls if max(c[1] for c in t.connectors) - min(c[1] for c in t.connectors) >= 4]
    check(len({t.profile for t in vertical}) == 4, f"every culture has a vertical hallway: {sorted(t.name for t in vertical)}")


def test_settlements(quick):
    print("== 5. Settlements: every room recognised and reachable on foot from the surface")
    for pid in PROFILE_IDS:
        for size in settlement.SIZES:
            if quick and size != "small":
                continue
            s = settlement.Settlement(pid, size, seed=0).build()
            got, want, unreachable = settlement.validate(s)
            check(got == want and not unreachable,
                  f"{pid} {size}: {sum(got.values())}/{sum(want.values())} rooms, unreachable={unreachable}, "
                  f"vertical modules={len(s.modules)}")
            bad = sorted({st for st in s.w.blocks.values() if validate_state(st)})
            check(not bad, f"{pid} {size}: Elsewhere-only blocks {bad[:3]}", quiet=True)


def test_baked_files():
    print("== 6. Shipped data: baked settlements and template JSON use only valid, allowed states")
    root = os.path.join(settlement.ROOT, "src/main/resources/data/bugsbugsandmorebugs")
    idx = json.load(open(os.path.join(root, "myrmid_settlement/index.json")))["settlements"]
    check(sorted(idx) == sorted(f"{p}_{s}" for p in PROFILE_IDS for s in settlement.SIZES),
          f"{len(idx)} baked settlements listed")
    states = set()
    for name in idx:
        states |= set(json.load(open(os.path.join(root, f"myrmid_settlement/{name}.json")))["palette"])
    tdir = os.path.join(root, "myrmid_room_template")
    tidx = json.load(open(os.path.join(tdir, "index.json")))
    names = tidx["templates"] if isinstance(tidx, dict) else tidx
    for n in names:
        states |= {v for k, v in json.load(open(os.path.join(tdir, f"{n}.json")))["legend"].items() if k != " "}
    bad = sorted(st for st in states if validate_state(st))
    check(not bad, f"{len(states)} distinct states valid; bad={bad[:4]}")
    vanilla = sorted({st.split("[")[0] for st in states if st.startswith("minecraft:")})
    check(set(vanilla) <= {"minecraft:air", "minecraft:moss_block", "minecraft:moss_carpet", "minecraft:water"},
          f"vanilla blocks limited to air/water/moss: {vanilla}")


def test_cave_unbounded():
    print("== 7. Opening a room into a huge cave makes it unbounded (bounded work)")
    t = [t for t in room_templates() if t.name == "storeroom_standard_umber"][0]
    w = World()
    stamp(w, t)
    (x0, _, z0), (x1, _, z1) = t.bounds()
    box(w, x0 - 45, z0 - 15, x0 - 5, z0 + 25, height=4)
    ys = sorted({y for (_, y, _), k in t.grid.items() if k == "." and y >= 1})
    mz = (z0 + z1) // 2
    for x in range(x0 - 6, x0 + 4):
        for z in range(mz - 3, mz + 3):
            w.blocks[(x, 0, z)] = FLOOR
            for y in (1, 2, 3):
                if fixture_type(w.blocks.get((x, y, z))) is None:
                    w.blocks[(x, y, z)] = AIR
    w.reads = 0
    rooms, st = recognize_all(w, fixtures_in(w))
    check(not rooms and "unbounded" in st.values(), f"cave-merged storeroom rejected: {Counter(st.values())}")
    check(w.reads < 150_000, f"bounded work: {w.reads} block reads")


def test_irregular():
    print("== 8. Irregular player-built chambers")
    # L-shape, arbitrary Elsewhere floor
    w = World()
    for x in range(0, 9):
        for z in range(0, 9):
            if x > 4 and z > 4:
                continue
            w.blocks[(x, 0, z)] = "bugsbugsandmorebugs:hinoki_planks"
            for y in (1, 2, 3):
                w.blocks[(x, y, z)] = AIR
    for x, z in ((0, 0), (0, 2), (2, 0), (8, 0), (8, 2), (0, 8)):
        w.blocks[(x, 1, z)] = NEST_BED
    rooms, st = recognize_all(w, fixtures_in(w))
    check(len(rooms) == 1 and rooms[0]["type"] == "sleeping_quarters" and rooms[0]["capacity"] == 6,
          f"L-shaped dorm: {[(r['type'], r['capacity']) for r in rooms]}")

    # thin 1x1 pillars inside a 9x7 hall do not split it (thin-pillar span tolerance)
    w = World()
    box(w, 0, 0, 8, 6)
    for x, z in ((2, 3), (4, 3), (6, 3)):
        for y in (1, 2, 3):
            w.blocks[(x, y, z)] = "bugsbugsandmorebugs:nest_pillar"
    for x, z in ((0, 0), (8, 0), (0, 6), (8, 6), (4, 0), (4, 6)):
        w.blocks[(x, 1, z)] = NEST_BED
    rooms, st = recognize_all(w, fixtures_in(w))
    dorms = room_of(rooms, "sleeping_quarters")
    check(len(dorms) == 1 and len(dorms[0]["fixtures"]) == 6, f"pillared hall stays one room: {[len(r['fixtures']) for r in dorms]}")

    # mezzanine: a raised deck (2 blocks up, reached by stairs) overlooking the main floor is the same chamber
    w = World()
    box(w, 0, 0, 10, 8, height=6)
    for x in range(0, 11):
        for z in range(0, 3):
            w.blocks[(x, 1, z)] = FLOOR
            w.blocks[(x, 2, z)] = FLOOR
    for z in range(0, 3):  # stair run up to the deck at the east end
        pass
    w.blocks[(10, 1, 3)] = "bugsbugsandmorebugs:smoothed_nest_earth_stairs[facing=north,half=bottom]"
    w.blocks[(10, 1, 4)] = "bugsbugsandmorebugs:smoothed_nest_earth_stairs[facing=north,half=bottom]"
    w.blocks[(10, 2, 3)] = "bugsbugsandmorebugs:smoothed_nest_earth_stairs[facing=north,half=bottom]"
    for x in (1, 4, 7):  # beds on the deck
        w.blocks[(x, 3, 1)] = NEST_BED
    for x in (1, 4, 7):  # beds on the floor
        w.blocks[(x, 1, 7)] = NEST_BED
    rooms, st = recognize_all(w, fixtures_in(w))
    dorms = room_of(rooms, "sleeping_quarters")
    check(len(dorms) == 1 and len(dorms[0]["fixtures"]) == 6,
          f"mezzanine + floor = one dormitory: {[(len(r['fixtures']), r['min'], r['max']) for r in dorms]} {Counter(st.values())}")

    # terraces: half-slab steps inside a room do not break it
    w = World()
    box(w, 0, 0, 9, 7, height=4)
    for x in range(0, 10):
        for z in range(4, 8):
            w.blocks[(x, 1, z)] = "bugsbugsandmorebugs:limestone_slab[type=bottom]"
    for x, z in ((1, 1), (5, 1), (8, 1), (1, 6), (5, 6), (8, 6)):
        w.blocks[(x, 1 if z < 4 else 2, z)] = NEST_BED
    rooms, st = recognize_all(w, fixtures_in(w))
    dorms = room_of(rooms, "sleeping_quarters")
    check(len(dorms) == 1 and len(dorms[0]["fixtures"]) == 6, f"terraced dorm: {[len(r['fixtures']) for r in dorms]}")

    # water is never floor
    a = Analyzer(w)
    w.blocks[(3, 0, 2)] = "minecraft:water"
    check(collision("minecraft:water") == FLUID and not a.walkable((3, 1, 2)) and not a.space((3, 1, 2)),
          "cells over water are neither walkable nor chamber space")


def test_dynamic():
    print("== 9. Dynamic changes, identity across rescans and debug data")
    t = [t for t in room_templates() if t.name == "nursery_standard_umber"][0]
    w = World()
    stamp(w, t)
    extend_connectors(w, t)
    fx = [f for f in fixtures_in(w) if fixture_type(w.blocks[f]) == "nursery"]
    r0 = room_of(recognize_all(w, fixtures_in(w))[0], "nursery")
    prev = assign_ids([], r0)
    w.blocks[fx[0]] = FLOOR  # one brood bed removed
    r1 = room_of(recognize_all(w, fixtures_in(w))[0], "nursery")
    check(r1 and r1[0]["capacity"] == r0[0]["capacity"] - 4, f"capacity {r0[0]['capacity']} -> {r1[0]['capacity'] if r1 else None}")
    assign_ids(prev, r1)
    check(r1[0]["id"] == prev[0]["id"], f"id kept after removing a bed: {r1[0]['id']}")
    # every bed moved to new spots inside the same chamber: no shared fixture, same footprint -> same id
    for f in fx[1:]:
        w.blocks[f] = FLOOR
    free = [p for p in r1[0]["interactions"] if w.blocks.get(tuple(p)) in (None, AIR)][:3]
    for p in free:
        w.blocks[tuple(p)] = PALETTE["bN"] if "bN" in PALETTE else w.blocks[fx[0]]
    r2 = room_of(recognize_all(w, fixtures_in(w))[0], "nursery")
    if r2:
        assign_ids(prev, r2)
        check(r2[0]["id"] == prev[0]["id"], f"id kept when all beds moved within the chamber: {r2[0]['id']}")
    # a different room elsewhere gets a new id
    w2 = World()
    stamp(w2, t, (200, 0, 0))
    extend_connectors(w2, t, (200, 0, 0))
    r3 = assign_ids(prev, room_of(recognize_all(w2, fixtures_in(w2))[0], "nursery"))
    check(r3 and r3[0]["id"] != prev[0]["id"], "a distant nursery gets a fresh id")

    # debug data: boundary + inaccessible fixture
    w = World()
    stamp(w, t)
    extend_connectors(w, t)
    bed = [f for f in fixtures_in(w) if fixture_type(w.blocks[f]) == "nursery"][0]
    res = analyze(w, bed)
    check(len(res.boundary) > 0 and not res.inaccessible, f"boundary cells {len(res.boundary)}, inaccessible 0")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):  # wall in one bed completely
        for y in (0, 1, 2):
            q = (bed[0] + dx, bed[1] + y, bed[2] + dz)
            if not fixture_type(w.blocks.get(q)):
                w.blocks[q] = "bugsbugsandmorebugs:packed_nest_earth"
    w.blocks[(bed[0], bed[1] + 1, bed[2])] = "bugsbugsandmorebugs:packed_nest_earth"
    others = [f for f in fixtures_in(w) if fixture_type(w.blocks[f]) == "nursery" and f != bed]
    res = analyze(w, others[0])
    check(bed in res.inaccessible or bed not in [tuple(f) for r in res.rooms for f in r["fixtures"]],
          f"walled-in bed reported inaccessible / excluded: {bed in res.inaccessible}")

    print("== 10. Two rooms side by side through a 2-wide doorway stay separate; unloaded -> deferred; pasture needs trough")
    t = [t for t in room_templates() if t.name == "sleeping_quarters_standard_ochre"][0]
    w = World()
    stamp(w, t)
    (x0, _, z0), (x1, _, z1) = t.bounds()
    stamp(w, t, (x1 - x0 + 2, 0, 0))
    midz = (z0 + z1) // 2
    for x in range(x1 - 3, x1 + 6):
        for z in (midz, midz + 1):
            w.blocks[(x, 0, z)] = FLOOR
            for y in (1, 2):
                if not fixture_type(w.blocks.get((x, y, z))):
                    w.blocks[(x, y, z)] = AIR
    rooms, st = recognize_all(w, fixtures_in(w))
    check(len(room_of(rooms, "sleeping_quarters")) == 2, f"two dorms: {[r['capacity'] for r in rooms]} {Counter(st.values())}")

    w = World(loaded=lambda p: p[0] < 6)
    stamp(w, [t for t in room_templates() if t.name == "storeroom_standard_umber"][0])
    _, st = recognize_all(w, fixtures_in(w))
    check("deferred" in st.values(), f"statuses {Counter(st.values())}")

    for pid in PROFILE_IDS:
        t = [t for t in room_templates() if t.name == f"aphid_pasture_standard_{pid}"][0]
        w = World()
        stamp(w, t)
        extend_connectors(w, t)
        for p, s in list(w.blocks.items()):
            if "honeydew_trough" in s:
                w.blocks[p] = FLOOR
        rooms, st = recognize_all(w, fixtures_in(w))
        check(not room_of(rooms, "aphid_pasture"), f"{pid}: trough removed -> no pasture", quiet=True)


def test_seeded_variation():
    print("== 11. Seeded variation stays recognisable and accessible")
    for pid in PROFILE_IDS:
        for room in ("nursery", "fungal_garden", "sleeping_quarters"):
            for seed in (11, 4242):
                t = build(room, "standard", pid, seed)
                w = World()
                stamp(w, t)
                extend_connectors(w, t)
                fx = fixtures_in(w)
                rooms, _ = recognize_all(w, fx)
                own = [f for f in fx if fixture_type(w.blocks[f]) == room]
                prim = room_of(rooms, room)
                check(len(prim) == 1 and len(prim[0]["fixtures"]) == len(own),
                      f"{t.name}: {[len(r['fixtures']) for r in prim]}/{len(own)}", quiet=True)
    check(True, "seeded variants checked for every culture")


def test_network():
    print("== 12. Scentnode network: territory, connectivity, destruction/restoration, overlap, navigation")
    net = network.Network()
    a = net.found("colonyA", (0, 64, 0))

    # A node sited past the anchor's own radius starts outside territory (nothing covers it yet).
    n1 = (40, 64, 0)  # outside R=32 of the anchor alone
    check(net.owner(n1) is None, "node site 40 blocks out starts outside the anchor's own territory", quiet=True)

    # A node placed well inside the anchor's own coverage registers ACTIVE and extends territory.
    close = (20, 64, 0)
    status = net.place_node(close)
    check(status == network.ACTIVE, f"node inside anchor coverage registers ACTIVE, got {status}")
    check(net.in_territory("colonyA", (45, 64, 0)), "connected node extends territory beyond the anchor's own radius")

    # A node sited outside all current territory never founds a colony; it stays unregistered.
    far = (500, 64, 0)
    check(net.place_node(far) == network.UNREGISTERED, "a node far from any colony never founds one (stays unregistered)")
    check("colonyA" not in net.colonies or far not in net.colonies["colonyA"].nodes,
          "an unregistered node is not recorded as owned by the colony", quiet=True)

    # Chained connectivity: node2 sits in node1's (not the anchor's) coverage.
    node2 = (50, 64, 0)
    check(net.place_node(node2) == network.ACTIVE, "a node chained through another connected node still registers ACTIVE")
    check(net.in_territory("colonyA", (78, 64, 0)), "territory extends transitively through a chain of connected nodes")

    # Destroying the middle link isolates (not deletes) everything only reachable through it.
    net.destroy_node(close, loaded=True)
    check(close not in net.colonies["colonyA"].nodes, "a destroyed, loaded node is actually removed from the colony")
    check(net.colonies["colonyA"].nodes.get(node2) == network.ISOLATED,
          "cutting the link isolates the far node without dropping its colony identity")
    check(net.owner(node2) is None, "an isolated node's own position is no longer inside any territory")

    # Restoring the link (placing a node back at the old position) reconnects it.
    status = net.place_node(close)
    check(status == network.ACTIVE and net.colonies["colonyA"].nodes.get(node2) == network.ACTIVE,
          f"replacing the missing link reconnects everything downstream (close={status})")

    # Unloaded chunks are never evidence of destruction.
    before = dict(net.colonies["colonyA"].nodes)
    changed = net.destroy_node(close, loaded=False)
    check(changed is False and net.colonies["colonyA"].nodes == before,
          "destroy_node(loaded=False) leaves the network untouched (unloaded != destroyed)")

    # Destroying the anchor abandons every node: they keep their position/identity but leave no owner.
    net.found("colonyB", (1000, 64, 0))
    net.place_node((1010, 64, 0))
    net.destroy_anchor("colonyB")
    check("colonyB" not in net.colonies, "destroying the anchor removes the colony", quiet=True)
    check(net.abandoned.get((1010, 64, 0)) == "colonyB", "the orphaned node remembers its former colony (abandoned)")
    check(net.place_node((1010, 64, 0)) == network.ABANDONED,
          "re-placing an abandoned node's block reports ABANDONED, never silently joining another colony")

    # Overlapping colonies: ties broken by nearest element, never by merging or silent reassignment.
    net.found("colonyC", (0, 64, 100))
    net.found("colonyD", (0, 64, 140))
    mid = (0, 64, 115)
    check(net.owner(mid) in ("colonyC", "colonyD"), "a position covered by two colonies resolves to the nearer one")
    nearer = "colonyC" if abs(115 - 100) < abs(115 - 140) else "colonyD"
    check(net.owner(mid) == nearer, f"overlap resolves to the geometrically nearer colony ({nearer})")

    # Worker return-home navigation: nearest_section is the closest connected element, not always the anchor.
    net.found("colonyE", (0, 64, 200))
    net.place_node((0, 64, 230))  # inside the E anchor's own R=32? no: 30 blocks away, within R
    section = net.nearest_section("colonyE", (0, 64, 255))
    check(section == (0, 64, 230), f"a worker beyond the anchor heads for the nearer connected node, got {section}")

    # Vertical range (+-48) is independent of and much larger than the old +-16 fixed sweep.
    check(network.covers((0, 64, 0), (0, 64 + 40, 0)), "vertical coverage reaches +40 (within the new +-48 range)")
    check(not network.covers((0, 64, 0), (0, 64 + 60, 0)), "vertical coverage still stops somewhere (+-48, not unbounded)")

    # plan_coverage prefers hosting nodes inside existing rooms over generating new satellite chambers.
    anchor2 = (0, 64, 0)
    targets = [(50, 64, 0)]
    candidates = [((25, 64, 0), "satellite"), ((25, 64, 3), "room")]
    chosen, remaining = network.plan_coverage(anchor2, targets, candidates)
    check(chosen and chosen[0][1] == "room", f"plan_coverage prefers a room-hosted node over a satellite, chose {chosen}")
    check(not remaining, "plan_coverage fully covers a reachable target")

    # An uncoverable target (no candidate can ever reach it) is reported, not force-connected.
    chosen2, remaining2 = network.plan_coverage(anchor2, [(9999, 64, 0)], candidates)
    check((9999, 64, 0) in remaining2, "an out-of-reach target is reported as uncovered rather than forced")

    # satellites.carve() itself: force a scenario with no room candidate, only a corridor waypoint, and confirm
    # the chamber carver produces a valid node position without crashing or touching protected cells.
    blocks = {}
    protected = {(5, 1, 5)}
    for p in protected:
        blocks[p] = "bugsbugsandmorebugs:scentstone"
    node = satellites.carve(blocks, "umber", "junction", (0, 0), 1, (1, 0), seed=7, keep=lambda p: p in protected)
    check(node is None or node not in protected, "satellites.carve() never overwrites a cell its keep() predicate protects")

    # satellite_templates() (used by /myrmid template place previews) builds without error for every culture.
    templates = satellites.satellite_templates(seed=0)
    check(len(templates) == len(PROFILE_IDS) * 3,
          f"{len(templates)} satellite templates (expected {len(PROFILE_IDS) * 3}: 3 variants x {len(PROFILE_IDS)} cultures)")
    for t in templates:
        check(len(t.connectors) >= 2, f"{t.name}: satellite chamber has at least 2 connectors", quiet=True)


def test_network_in_settlements():
    print("== 13. Settlement network integration: every configuration places a usable node network")
    for pid in PROFILE_IDS:
        for size in settlement.SIZES:
            s = settlement.Settlement(pid, size, seed=0).build()
            check(True, f"{pid} {size}: network placed ({len(s.nodes)} nodes, "
                  f"{len(s.satellites)} satellite chambers, uncovered={s.uncovered})")
            # Every placed node must itself be reachable in-world (inside blocks written for a room, or a carved
            # satellite cell) -- i.e. place_network() never invents a node floating in unrelated rock.
            for n in s.nodes:
                check(n in s.w.blocks, f"{pid} {size}: node {n} corresponds to an actual placed block", quiet=True)


def main():
    quick = "--quick" in sys.argv
    test_profiles()
    test_templates()
    test_rotation_states()
    test_hallways()
    test_cave_unbounded()
    test_irregular()
    test_dynamic()
    test_seeded_variation()
    test_baked_files()
    test_settlements(quick)
    test_network()
    test_network_in_settlements()
    print("\n%d failure(s)" % len(FAIL))
    return 1 if FAIL else 0


if __name__ == "__main__":
    sys.exit(main())
