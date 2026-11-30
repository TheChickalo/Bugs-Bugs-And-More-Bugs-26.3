"""Example multilevel Myrmid settlement layouts, composed from the room templates and joined by sloping tunnels.

Each layout is machine-readable (written to data/.../myrmid_settlement_layout/<size>.json for the future colony
generator), rendered to docs/myrmid/plans/settlement_<size>.png, and validated with the recognition prototype.

Organisation rules encoded here (see the design doc):
  entrance tunnel -> bartering hall (public, shallow) -> scent chamber hub -> residential & storage branches
  -> nurseries deepest; agriculture in the large chambers off the hub; storerooms beside what they serve.
"""
import json
import os
import sys
from collections import Counter

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from blocks import PALETTE  # noqa: E402
from recognize import World, recognize_all, fixture_type  # noqa: E402
from rooms import all_templates  # noqa: E402
import export  # noqa: E402

ROOT = export.ROOT
TEMPLATES = {t.name: t for t in all_templates()}

# (room id, template, origin x, y, z). y is the floor-layer elevation; deeper = lower.
LAYOUTS = {
    "small": dict(
        rooms=[("scent", "scent_chamber_standard", 0, 0, 0),
               ("dorm", "sleeping_quarters_dormitory", 26, -3, 2),
               ("store", "storeroom_standard", 2, -3, 26),
               ("garden", "fungal_garden_standard", -24, -3, 0),
               ("nursery", "nursery_standard", 26, -6, 24)],
        tunnels=[("surface", 0, "scent", 0), ("scent", 2, "dorm", 0), ("scent", 1, "garden", 0),
                 ("scent", 0, "store", 0), ("dorm", 0, "nursery", 0)],
        surface=(7, 6, -22)),
    "established": dict(
        rooms=[("market", "bartering_hall_standard", 0, 0, -34),
               ("scent", "scent_chamber_standard", 0, -4, 0),
               ("dorm_a", "sleeping_quarters_dormitory", 28, -4, -4),
               ("dorm_b", "sleeping_quarters_alcoves", 30, -8, 20),
               ("store", "storeroom_large", 2, -8, 28),
               ("garden", "fungal_garden_standard", -26, -6, 4),
               ("pasture", "aphid_pasture_standard", -30, -8, 30),
               ("nursery_a", "nursery_standard", 56, -10, 4),
               ("nursery_b", "nursery_large", 56, -12, 30)],
        tunnels=[("surface", 0, "market", 1), ("market", 0, "scent", 0), ("scent", 2, "dorm_a", 0),
                 ("scent", 1, "garden", 0), ("scent", 0, "store", 0), ("dorm_a", 0, "dorm_b", 0),
                 ("garden", 0, "pasture", 0), ("dorm_a", 0, "nursery_a", 0), ("dorm_b", 0, "nursery_b", 0),
                 ("store", 0, "pasture", 0)],
        surface=(7, 8, -62)),
    "large": dict(
        rooms=[("market", "bartering_hall_large", 0, 0, -40),
               ("scent", "scent_chamber_grand", -2, -4, 0),
               ("dorm_a", "sleeping_quarters_alcoves", 34, -4, -8),
               ("dorm_b", "sleeping_quarters_alcoves", 36, -8, 22),
               ("dorm_c", "sleeping_quarters_dormitory", -16, -10, 44),
               ("store_food", "storeroom_large", 12, -8, 36),
               ("store_build", "storeroom_standard", 30, 0, -32),
               ("garden_a", "fungal_garden_large", -32, -6, -2),
               ("garden_b", "fungal_garden_standard", -34, -10, 28),
               ("pasture_a", "aphid_pasture_large", -64, -8, 4),
               ("pasture_b", "aphid_pasture_standard", -60, -12, 34),
               ("nursery_a", "nursery_large", 62, -10, -4),
               ("nursery_b", "nursery_standard", 62, -12, 24),
               ("nursery_c", "nursery_standard", 34, -14, 60)],
        tunnels=[("surface", 0, "market", 1), ("market", 0, "scent", 0), ("market", 1, "store_build", 0),
                 ("scent", 1, "dorm_a", 0), ("scent", 3, "garden_a", 0), ("scent", 2, "store_food", 0),
                 ("dorm_a", 0, "dorm_b", 0), ("dorm_a", 0, "nursery_a", 0), ("dorm_b", 0, "nursery_b", 0),
                 ("store_food", 0, "nursery_c", 0), ("store_food", 0, "dorm_c", 0),
                 ("garden_a", 1, "pasture_a", 0), ("garden_a", 0, "garden_b", 0), ("garden_b", 0, "pasture_b", 0)],
        surface=(7, 8, -70)),
}


STEP = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
FACINGS = ["north", "east", "south", "west"]


def oriented(layout):
    """Rotates each room so the connector used by its parent tunnel faces the parent (a generator would do this)."""
    pos = {rid: (x, y, z) for rid, _, x, y, z in layout["rooms"]}
    sizes = {rid: TEMPLATES[t].bounds()[1] for rid, t, *_ in layout["rooms"]}
    centre = {rid: (pos[rid][0] + sizes[rid][0] / 2, pos[rid][2] + sizes[rid][2] / 2) for rid in pos}
    centre["surface"] = (layout["surface"][0], layout["surface"][2])
    out = {}
    for rid, tname, x, y, z in layout["rooms"]:
        t = TEMPLATES[tname]
        parent = next(((a, bi) for a, ai, b, bi in layout["tunnels"] if b == rid), None)
        k = 0
        if parent:
            px, pz = centre[parent[0]]
            dx, dz = px - centre[rid][0], pz - centre[rid][1]
            want = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
            have = t.connectors[parent[1]][3]
            k = (FACINGS.index(want) - FACINGS.index(have)) % 4
        out[rid] = (t.rotated(k), (x, y, z), k)
    return out


def connector_world(name, placed):
    t, (x, y, z), _ = placed[name]
    return [(cx + x, cy + y, cz + z, f) for cx, cy, cz, f in t.connectors]


def astar(start, goal, blocked, limit=200000):
    import heapq
    openq = [(0, start)]
    came, cost = {start: None}, {start: 0}
    while openq and len(came) < limit:
        _, cur = heapq.heappop(openq)
        if cur == goal:
            break
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (cur[0] + dx, cur[1] + dz)
            if n in blocked and n != goal:
                continue
            prev = came[cur]
            turn = prev is not None and (cur[0] - prev[0], cur[1] - prev[1]) != (dx, dz)
            c = cost[cur] + 1 + (0.6 if turn else 0)
            if c < cost.get(n, 1e9):
                cost[n], came[n] = c, cur
                heapq.heappush(openq, (c + abs(n[0] - goal[0]) + abs(n[1] - goal[1]), n))
    if goal not in came:
        return None
    path, c = [], goal
    while c is not None:
        path.append(c)
        c = came[c]
    return path[::-1]


def profile_for(a, b, length):
    """District-appropriate tunnel: public galleries, agricultural root runs, quiet nursery passages."""
    ends = (a, b)
    if "surface" in ends or {"market", "scent"} <= set(ends):
        return "gallery"
    if any(e.startswith("nursery") for e in ends):
        return "nursery"
    if any(e.startswith(("garden", "pasture")) for e in ends):
        return "root"
    if "scent" in ends or "market" in ends:
        return "hubway"
    if length > 45:
        return "old"
    return "residential"


def carve_tunnel(world, a, b, blocked, names=("", ""), seed=0):
    """Leaves each connector straight for 3 blocks, A*-routes around other chambers, slopes evenly in y,
    then carves the route with the profile for the districts it joins (tunnels.py)."""
    import tunnels
    ax, ay, az, af = a
    bx, by, bz, bf = b
    ux, uz = STEP[af]
    vx, vz = STEP[bf]
    head = [(ax + ux * k, az + uz * k) for k in range(0, 4)]
    tail = [(bx + vx * k, bz + vz * k) for k in range(3, -1, -1)]
    mid = astar(head[-1], tail[0], blocked - set(head) - set(tail))
    if mid is None:
        raise RuntimeError(f"no tunnel route {a} -> {b}")
    pts = head[:-1] + mid + tail[1:]
    n = len(pts)
    path = [(x, round(ay + (by - ay) * i / max(1, n - 1)), z) for i, (x, z) in enumerate(pts)]
    prof = profile_for(names[0], names[1], n)
    tunnels.carve(world, path, tunnels.PROFILES[prof], seed=seed)
    if n > 40 and prof not in ("nursery",):
        tunnels.waystation(world, path[n // 2], seed=seed)
    return path, prof


def build(size):
    lay = LAYOUTS[size]
    placed = oriented(lay)
    w = World()
    blocked = set()
    for rid, (t, (x, y, z), k) in placed.items():
        for (tx, ty, tz), key in t.grid.items():
            w.blocks[(tx + x, ty + y, tz + z)] = PALETTE[key]
        (x0, _, z0), (x1, _, z1) = t.bounds()
        for tx in range(x0 - 2, x1 + 3):
            for tz in range(z0 - 2, z1 + 3):
                blocked.add((tx + x, tz + z))
    paths = []
    sx, sy, sz = lay["surface"]
    for a, ai, b, bi in lay["tunnels"]:
        A = (sx, sy, sz, "south") if a == "surface" else connector_world(a, placed)[ai]
        B = connector_world(b, placed)[bi]
        path, prof = carve_tunnel(w, A, B, blocked, names=(a, b), seed=len(paths) * 31 + 7)
        paths.append(((a, b), path, prof))
    return w, paths, placed


def render(size, w, paths, placed, scale=8):
    """Top-down view of the actual composed world: each column shows its floor-level block (or what stands on it),
    walls darkened, depth tinted. Tunnel materials therefore show exactly as carved."""
    lay = LAYOUTS[size]
    cols = {}
    for (x, y, z), st in w.blocks.items():
        cols.setdefault((x, z), []).append((y, st))
    xs = [c[0] for c in cols]
    zs = [c[1] for c in cols]
    x0, z0 = min(xs) - 2, min(zs) - 2
    W, D = max(xs) - x0 + 3, max(zs) - z0 + 3
    img = Image.new("RGBA", (W * scale, D * scale), (30, 27, 25, 255))
    draw = ImageDraw.Draw(img)
    air = PALETTE["."]
    ys_all = [r[3] for r in lay["rooms"]] + [lay["surface"][1]]
    ymin, ymax = min(ys_all) - 2, max(ys_all) + 2
    for (x, z), col in cols.items():
        col.sort()
        # floor-level cell: lowest non-solid cell sitting on something solid
        pick, wall = None, None
        cells = dict(col)
        for y, st in col:
            if export.collision(st) < 1.0 or st == air:
                below = cells.get(y - 1)
                if below is not None and export.collision(below) >= 0.5 and below != air:
                    pick = (y, st if st != air else below)
                    break
        if pick is None:
            wall = next((st for y, st in reversed(col) if st != air), None)
            if wall is None:
                continue
            t = export.tex(export.base_id(wall))
            tile = Image.blend(t.resize((scale, scale), Image.NEAREST), Image.new("RGBA", (scale, scale), (16, 13, 11, 255)), 0.62)
            img.paste(tile, ((x - x0) * scale, (z - z0) * scale))
            continue
        y, st = pick
        t = export.tex(export.base_id(st))
        tile = t.resize((scale, scale), Image.NEAREST)
        depth = (ymax - y) / max(1, ymax - ymin)
        tile = Image.blend(tile, Image.new("RGBA", (scale, scale), (10, 18, 40, 255)), 0.35 * depth)
        img.paste(tile, ((x - x0) * scale, (z - z0) * scale))
    for rid, (t, (x, y, z), k) in placed.items():
        draw.text(((x - x0) * scale + 4, (z - z0) * scale + 2), f"{rid}  y{y}", fill=(255, 255, 255),
                  stroke_width=2, stroke_fill=(0, 0, 0))
    for (a, b), path, prof in paths:
        mx, my, mz = path[len(path) // 3]
        draw.text(((mx - x0) * scale + 6, (mz - z0) * scale - 4), prof, fill=(255, 226, 150),
                  stroke_width=2, stroke_fill=(0, 0, 0))
    sx, sy, sz = lay["surface"]
    draw.text(((sx - x0) * scale - 10, (sz - z0) * scale - 14), f"surface y{sy}", fill=(150, 230, 255),
              stroke_width=2, stroke_fill=(0, 0, 0))
    return img


def main():
    out_dir = os.path.join(ROOT, "src/main/resources/data/bugsbugsandmorebugs/myrmid_settlement_layout")
    os.makedirs(out_dir, exist_ok=True)
    fails = 0
    for size, lay in LAYOUTS.items():
        w, paths, placed = build(size)
        render(size, w, paths, placed).save(os.path.join(export.OUT_PNG, f"settlement_{size}.png"))
        fx = [p for p, s in w.blocks.items() if fixture_type(s)]
        rooms, st = recognize_all(w, fx)
        got = Counter(r["type"] for r in rooms)
        want = Counter(TEMPLATES[t].room_type for _, t, *_ in lay["rooms"])
        ok = got == want
        fails += not ok
        print(f"{size:12} rooms {sum(want.values()):2}  recognised {dict(got)}  {'OK' if ok else 'MISMATCH ' + str(dict(want))}")
        with open(os.path.join(out_dir, f"{size}.json"), "w") as f:
            json.dump({
                "size": size,
                "rooms": [{"id": rid, "template": TEMPLATES[t].name, "origin": [x, y, z], "rotation": placed[rid][2] * 90}
                          for rid, t, x, y, z in lay["rooms"]],
                "surface_entrance": list(lay["surface"]),
                "tunnels": [{"from": a, "from_connector": ai, "to": b, "to_connector": bi, "profile": prof}
                            for (a, ai, b, bi), (_, _, prof) in zip(lay["tunnels"], paths)],
                "notes": "Origins are the rotated template's min corner; y is its floor layer; rotation is clockwise degrees. Tunnels use the named profile (scripts/myrmid/tunnels.py), are A*-routed around chambers and slope evenly with stair steps.",
            }, f, indent=1)
    return 1 if fails else 0


if __name__ == "__main__":
    sys.exit(main())
