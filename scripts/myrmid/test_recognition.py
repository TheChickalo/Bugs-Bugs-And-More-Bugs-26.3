"""Headless validation of the room recognition algorithm against the generated templates.

Run: python3 scripts/myrmid/test_recognition.py   (exit code 1 on any failure)
"""
import sys
from collections import Counter

sys.path.insert(0, __import__("os").path.dirname(__file__))
from blocks import PALETTE, base_id  # noqa: E402
from recognize import World, recognize_all, recognize, fixture_type, OPEN_BUDGET  # noqa: E402
from rooms import all_templates, Template  # noqa: E402

FAIL = []


def check(cond, msg):
    print(("  ok   " if cond else "  FAIL ") + msg)
    if not cond:
        FAIL.append(msg)


def stamp(world, t: Template, origin=(0, 0, 0)):
    ox, oy, oz = origin
    for (x, y, z), k in t.grid.items():
        world.blocks[(x + ox, y + oy, z + oz)] = PALETTE[k]


def fixtures_in(world):
    return [p for p, s in world.blocks.items() if fixture_type(s)]


def carve_tunnel(world, a, b, width=3, height=3):
    """L-shaped tunnel between two connector points (floor at y-1)."""
    (ax, ay, az), (bx, by, bz) = a, b
    y = ay
    path = [(x, az) for x in range(min(ax, bx), max(ax, bx) + 1)] + [(bx, z) for z in range(min(az, bz), max(az, bz) + 1)]
    for x, z in path:
        for wx in range(-(width // 2), width - width // 2):
            for wz in range(-(width // 2), width - width // 2):
                world.blocks[(x + wx, y - 1, z + wz)] = PALETTE["E"]
                for h in range(height):
                    p = (x + wx, y + h, z + wz)
                    if fixture_type(world.blocks.get(p)) is None:
                        world.blocks[p] = "minecraft:air"


def main():
    temps = {t.name: t for t in all_templates()}
    expected = {
        "scent_chamber": "scent_chamber", "nursery": "nursery", "sleeping_quarters": "sleeping_quarters",
        "storeroom": "storeroom", "fungal_garden": "fungal_garden", "bartering_hall": "bartering_hall",
        "aphid_pasture": "aphid_pasture",
    }
    print("== 1. Every template is recognised as exactly one room of its type, using all its fixtures")
    for name, t in temps.items():
        if t.room_type == "tunnel":
            continue
        w = World()
        stamp(w, t)
        for x, y, z, f in t.connectors:  # real tunnels lead somewhere: extend each stub 8 blocks
            dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[f]
            px, pz = -dz, dx
            for k in range(1, 9):
                for wv in (-1, 0, 1):
                    cx, cz = x + dx * k + px * wv, z + dz * k + pz * wv
                    w.blocks[(cx, y - 1, cz)] = PALETTE["E"]
                    for h in range(3):
                        w.blocks[(cx, y + h, cz)] = "minecraft:air"
        fx = fixtures_in(w)
        rooms, st = recognize_all(w, fx)
        kinds = Counter(r["type"] for r in rooms)
        main_type = expected[t.room_type]
        prim = [r for r in rooms if r["type"] == main_type]
        own = [f for f in fx if fixture_type(w.blocks[f]) == main_type
               and True]
        detail = (f"{name}: rooms={dict(kinds)} cap={[r['capacity'] for r in prim]} "
                  f"fixtures={[len(r['fixtures']) for r in prim]}/{len(own)} floor={[r['floor'] for r in prim]} "
                  f"entrances={[len(r['entrances']) for r in prim]} conns={len(t.connectors)} status={Counter(st.values())}")
        check(len(prim) == 1 and len(prim[0]["fixtures"]) == len(own) and len(rooms) == 1, detail)
        if prim:
            check(len(prim[0]["entrances"]) == len(t.connectors),
                  f"{name}: entrances found {len(prim[0]['entrances'])} == connectors {len(t.connectors)}")

    print("== 2. Settlement: rooms joined by 3-wide tunnels stay separate")
    w = World()
    layout = [("bartering_hall_standard", (0, 0, 0)), ("scent_chamber_standard", (30, 0, 0)),
              ("storeroom_standard", (30, 0, 26)), ("nursery_standard", (55, 0, 0)),
              ("fungal_garden_standard", (0, 0, 28)), ("sleeping_quarters_dormitory", (56, 0, 26)),
              ("aphid_pasture_standard", (-26, 0, 26))]
    conns = []
    for name, o in layout:
        stamp(w, temps[name], o)
        conns += [(name, (x + o[0], y + o[1], z + o[2])) for x, y, z, _ in temps[name].connectors]
    # chain connectors: each template's first connector to the next template's first connector
    firsts = {}
    for name, c in conns:
        firsts.setdefault(name, []).append(c)
    order = [n for n, _ in layout]
    for a, b in zip(order, order[1:]):
        carve_tunnel(w, firsts[a][-1], firsts[b][0])
    fx = fixtures_in(w)
    rooms, st = recognize_all(w, fx)
    kinds = Counter(r["type"] for r in rooms)
    print("   ", dict(kinds), Counter(st.values()))
    for name, _ in layout:
        tp = temps[name].room_type
        check(kinds[tp] == 1, f"settlement has exactly one {tp}")
    check(sum(kinds.values()) == len(layout), f"no extra rooms ({sum(kinds.values())} rooms for {len(layout)} chambers)")

    print("== 3. Opening a room into a huge cave makes it unbounded (no unlimited scan)")
    w = World()
    stamp(w, temps["storeroom_standard"])
    # dig a 40x40x4 cave next to the room and break a 6-wide hole between them
    for x in range(-45, -5):
        for z in range(-15, 25):
            w.blocks[(x, 0, z)] = PALETTE["E"]
            for y in range(1, 5):
                w.blocks[(x, y, z)] = "minecraft:air"
    for x in range(-6, 3):
        for z in range(2, 8):
            for y in range(1, 4):
                if fixture_type(w.blocks.get((x, y, z))) is None:
                    w.blocks[(x, y, z)] = "minecraft:air"
            w.blocks[(x, 0, z)] = PALETTE["E"]
    w.reads = 0
    rooms, st = recognize_all(w, fixtures_in(w))
    check(not rooms and "unbounded" in st.values(), f"cave-merged storeroom rejected: {Counter(st.values())}")
    check(w.reads < 120_000, f"bounded work: {w.reads} block reads")

    print("== 4. Irregular player-built room (L-shape, no template), arbitrary materials")
    w = World()
    for x in range(0, 9):
        for z in range(0, 9):
            if x > 4 and z > 4:
                continue  # L-shape
            w.blocks[(x, 0, z)] = "bugsbugsandmorebugs:hinoki_planks"
            for y in (1, 2, 3):
                w.blocks[(x, y, z)] = "minecraft:air"
    for x, z in ((0, 0), (0, 2), (2, 0), (8, 0), (8, 2), (0, 8)):
        w.blocks[(x, 1, z)] = PALETTE["nE"]
    rooms, st = recognize_all(w, fixtures_in(w))
    check(len(rooms) == 1 and rooms[0]["type"] == "sleeping_quarters" and rooms[0]["capacity"] == 6,
          f"L-shaped dorm: {[(r['type'], r['capacity']) for r in rooms]} {st}")

    print("== 5. Dynamic changes: removing / adding infrastructure")
    w = World()
    stamp(w, temps["nursery_standard"])
    fx = [f for f in fixtures_in(w) if fixture_type(w.blocks[f]) == "nursery"]
    cap0 = recognize_all(w, fixtures_in(w))[0]
    cap0 = [r["capacity"] for r in cap0 if r["type"] == "nursery"][0]
    w.blocks[fx[0]] = PALETTE["C"]  # brood alcove filled in
    r1 = [r for r in recognize_all(w, fixtures_in(w))[0] if r["type"] == "nursery"]
    check(r1 and r1[0]["capacity"] == cap0 - 4, f"capacity {cap0} -> {r1[0]['capacity'] if r1 else None} after removing one bed")
    for f in fx:
        w.blocks[f] = PALETTE["C"]
    r2 = [r for r in recognize_all(w, fixtures_in(w))[0] if r["type"] == "nursery"]
    check(not r2, "nursery loses recognition when all brood bedding is removed")

    print("== 6. Two dormitories side by side sharing one wall with a 2-wide doorway stay separate")
    w = World()
    t = temps["sleeping_quarters_dormitory"]
    stamp(w, t, (0, 0, 0))
    (x0, _, z0), (x1, _, z1) = t.bounds()
    stamp(w, t, (x1 - 1, 0, 0))
    midz = (z0 + z1) // 2
    for z in (midz, midz + 1):
        for y in (1, 2):
            w.blocks[(x1 - 1, y, z)] = "minecraft:air"
            w.blocks[(x1, y, z)] = "minecraft:air"
    rooms, st = recognize_all(w, fixtures_in(w))
    check(sum(r["type"] == "sleeping_quarters" for r in rooms) == 2, f"two dorms: {[r['capacity'] for r in rooms]}")

    print("== 7. Unloaded chunk -> deferred, not destroyed")
    w = World(loaded=lambda p: p[0] < 6)
    stamp(w, temps["storeroom_standard"])
    _, st = recognize_all(w, fixtures_in(w))
    check("deferred" in st.values(), f"statuses {Counter(st.values())}")

    print("== 8. A pasture needs a reachable honeydew trough")
    w = World()
    stamp(w, temps["aphid_pasture_standard"])
    for p, st in list(w.blocks.items()):
        if "honeydew_trough" in st:
            w.blocks[p] = PALETTE["E"]
    rooms, st = recognize_all(w, fixtures_in(w))
    check(not any(r["type"] == "aphid_pasture" for r in rooms), f"trough removed -> no pasture: {[r['type'] for r in rooms]}")

    print("== 9. Templates use Elsewhere blocks only")
    bad = sorted({PALETTE[k] for t in temps.values() for k in t.grid.values()
                  if PALETTE[k].startswith("minecraft:") and PALETTE[k] != "minecraft:air"})
    check(not bad, f"non-Elsewhere blocks: {bad}")

    print("\n%d failure(s)" % len(FAIL))
    return 1 if FAIL else 0


if __name__ == "__main__":
    sys.exit(main())
