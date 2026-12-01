"""Regional Myrmid settlements: small / established / large colonies for each culture (Umber, Red Clay, Ochre, Ash).

Composition is modular, the way a future generator would work:
  1. organisation graph (which rooms, which district, which tier, which links)        -> SIZES, PARENT, LINKS
  2. culture placement (where each room goes, how deep)                                -> place_<culture>()
  3. seeded rooms from the culture's arrangements                                      -> rooms.build()
  4. district passages from the culture's hallway types, vertical modules for drops     -> tunnels.build_hallway/route
  5. local adaptation zone: walls and geology drift toward the local stone near it     -> Style(environment)

Outputs per culture and size:
  data/bugsbugsandmorebugs/myrmid_settlement_layout/<culture>_<size>.json  organisation + placements (generator input)
  data/bugsbugsandmorebugs/myrmid_settlement/<culture>_<size>.json         baked blocks for /myrmid settlement place
  docs/myrmid/plans/settlement_<culture>_<size>.png                        top-down render (depth tinted)
and every settlement is validated: each room recognised exactly once, no merged chambers, and every room's
interaction cells reachable on foot from the surface entrance without climbing more than half a block at a time.
"""
import heapq
import json
import math
import os
import sys
from collections import Counter, deque

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
import export  # noqa: E402
import tunnels  # noqa: E402
from architecture import PROFILE_IDS, PROFILES, h01  # noqa: E402
from blocks import PALETTE, collision, key  # noqa: E402
from recognize import Analyzer, World, fixture_type, recognize_all  # noqa: E402
from rooms import build, ROOM_TYPES  # noqa: E402

ROOT = export.ROOT
SIZES = {
    "small": [("scent", "scent_chamber", "standard"), ("dorm", "sleeping_quarters", "standard"),
              ("store", "storeroom", "standard"), ("garden", "fungal_garden", "standard"),
              ("nursery", "nursery", "standard")],
    "established": [("market", "bartering_hall", "standard"), ("scent", "scent_chamber", "standard"),
                    ("dorm_a", "sleeping_quarters", "standard"), ("dorm_b", "sleeping_quarters", "large"),
                    ("store", "storeroom", "large"), ("garden", "fungal_garden", "standard"),
                    ("pasture", "aphid_pasture", "standard"), ("nursery_a", "nursery", "standard"),
                    ("nursery_b", "nursery", "large")],
    "large": [("market", "bartering_hall", "large"), ("scent", "scent_chamber", "grand"),
              ("dorm_a", "sleeping_quarters", "large"), ("dorm_b", "sleeping_quarters", "large"),
              ("dorm_c", "sleeping_quarters", "standard"), ("store_food", "storeroom", "large"),
              ("store_build", "storeroom", "standard"), ("garden_a", "fungal_garden", "large"),
              ("garden_b", "fungal_garden", "standard"), ("pasture_a", "aphid_pasture", "large"),
              ("pasture_b", "aphid_pasture", "standard"), ("nursery_a", "nursery", "large"),
              ("nursery_b", "nursery", "standard"), ("nursery_c", "nursery", "standard")],
}
DISTRICT = {"market": "public", "scent": "public", "store": "residential", "store_food": "residential",
            "store_build": "public", "dorm": "residential", "garden": "agricultural", "pasture": "agricultural",
            "nursery": "nursery"}
TIER = {"public": 0, "residential": 1, "agricultural": 1, "nursery": 2}


def district(rid):
    for k in sorted(DISTRICT, key=len, reverse=True):
        if rid.startswith(k):
            return DISTRICT[k]
    return "residential"


def tier(rid):
    if rid == "market":
        return 0
    if rid == "scent":
        return 1
    return 1 + TIER[district(rid)] + (1 if rid.endswith(("_b", "_c")) else 0)


def parent(rid, ids):
    if rid == "market":
        return "surface"
    if rid == "scent":
        return "market" if "market" in ids else "surface"
    base = rid.split("_")[0]
    if base == "nursery":
        dorms = sorted(i for i in ids if i.startswith("dorm"))
        idx = "abc".find(rid[-1]) if "_" in rid else 0
        return dorms[min(idx, len(dorms) - 1)] if dorms else "scent"
    if base == "pasture":
        gardens = sorted(i for i in ids if i.startswith("garden"))
        idx = "ab".find(rid[-1]) if "_" in rid else 0
        return gardens[min(max(idx, 0), len(gardens) - 1)] if gardens else "scent"
    if rid == "dorm_b":
        return "dorm_a"
    if rid == "dorm_c":
        return "scent"
    if rid == "garden_b":
        return "garden_a"
    if rid == "store_build":
        return "market"
    return "scent"


def links(ids):
    """Extra cross-links: alternative paths and service routes (storerooms beside what they serve)."""
    out = []
    pairs = [("store", "garden"), ("store_food", "garden_a"), ("store_food", "dorm_b"), ("dorm_b", "store"),
             ("nursery_b", "nursery_a"), ("nursery_c", "store_food"), ("pasture_b", "garden_b"),
             ("dorm_c", "garden_b"), ("pasture", "store")]
    for a, b in pairs:
        if a in ids and b in ids:
            out.append((a, b))
    return out


# ---------------------------------------------------------------------------------------------------------------
# Culture placement: desired (x, z, y) per room, before overlap resolution
# ---------------------------------------------------------------------------------------------------------------
def desired(pid, rid, ids, seed):
    j = lambda tag, amp: (h01(seed, pid, rid, tag) - 0.5) * 2 * amp
    d = district(rid)
    t = tier(rid)
    idx = sorted(i for i in ids if district(i) == d and i not in ("market", "scent")).index(rid) \
        if rid not in ("market", "scent") else 0
    if pid == "umber":  # asymmetric radial branching, small level changes
        if rid == "market":
            return (j("x", 6), -38 + j("z", 4), 0)
        if rid == "scent":
            return (0, 0, -3)
        base_ang = {"residential": -20, "agricultural": 150, "nursery": 70, "public": 315}[d]
        spread = {"residential": 26, "agricultural": 24, "nursery": 22, "public": 0}[d]
        ang = math.radians(base_ang + idx * spread + j("a", 8))
        r = 30 + 14 * (t - 1) + j("r", 6)
        return (r * math.cos(ang), r * math.sin(ang), -3 - 2 * t + round(j("y", 1)))
    if pid == "red_clay":  # vertical: stacked levels, agriculture walled off in its own wing
        level_y = {0: 0, 1: -7, 2: -14, 3: -21}
        if rid == "market":
            return (0, -30, 0)
        if rid == "scent":
            return (0, 0, -7)
        if d == "public":
            return (38, -36, 0)
        col = {"residential": 40, "agricultural": -42, "nursery": 40}[d]
        row = (idx % 3) * 30 - 15
        return (col + j("x", 3), row + j("z", 3), level_y[min(3, t)])
    if pid == "ochre":  # grand axis: market -> colonnade -> sanctuary, terraced wings
        if rid == "market":
            return (0, -44, 0)
        if rid == "scent":
            return (0, 0, -4)
        if d == "public":
            return (34, -44, 0)
        side = 1 if d in ("residential", "nursery") else -1
        if d == "agricultural":
            return (-34 - 22 * (idx // 2), (idx % 2) * 30 - 8, -4 * t)
        return (side * (34 + 24 * (idx // 2)), (idx % 2) * 30 - 8 + (12 if d == "nursery" else 0), -4 * t)
    if pid == "ash":  # compact multilevel cluster around a central spiral shaft
        if rid == "market":
            return (0, -28, 0)
        if rid == "scent":
            return (0, 0, -3)
        if d == "public":
            return (26, -28, 0)
        ang = math.radians({"residential": -10, "agricultural": 195, "nursery": 125}[d] + idx * 62 + j("a", 10))
        r = 30 + 7 * (idx // 3)
        return (r * math.cos(ang), r * math.sin(ang), -3 - 3 * t - 3 * (idx % 2))
    raise ValueError(pid)


ENVIRONMENT = {  # local adaptation demo zone per culture (east edge of the large colony)
    "umber": ("limestone", 1), "red_clay": ("deep", 1), "ochre": ("earthen", 1), "ash": ("volcanic", 1)}


def env_fn(pid, size, x_edge):
    env, _ = ENVIRONMENT[pid]
    blend = PROFILES[pid]["local_adaptation"]["blend_distance"]
    if size != "large":
        return lambda x, z: (None, 0.0)
    return lambda x, z: (env, max(0.0, min(1.0, (x - x_edge) / blend))) if x > x_edge else (None, 0.0)


# ---------------------------------------------------------------------------------------------------------------
STEP = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
FACINGS = ["north", "east", "south", "west"]


def astar(start, goal, blocked, limit=60000):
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


def segs_from_path(pts, hh0, hh1, width_pattern, h, seed):
    n = len(pts)
    segs = []
    for i, (x, z) in enumerate(pts):
        a, b = pts[max(0, i - 1)], pts[min(n - 1, i + 1)]
        dx, dz = b[0] - a[0], b[1] - a[1]
        d = (1, 0) if abs(dx) >= abs(dz) else (0, 1)
        if dx < 0 and abs(dx) >= abs(dz):
            d = (-1, 0)
        if dz < 0 and abs(dz) > abs(dx):
            d = (0, -1)
        px, pz = -d[1], d[0]
        wdt = width_pattern[(i // 3) % len(width_pattern)]
        cross = [(x + px * o, z + pz * o) for o in range(-(wdt // 2), wdt - wdt // 2)]
        hh = round(hh0 + (hh1 - hh0) * i / max(1, n - 1))
        segs.append(dict(c=(x, z), hh=hh, cross=cross, h=h, d=d))
    return segs


class Settlement:
    def __init__(self, pid, size, seed=0):
        self.pid, self.size, self.seed = pid, size, seed
        self.w = World()
        self.blocked = set()
        self.rooms = {}
        self.paths = []
        self.modules = []
        self.occupied = {}  # (x, z) -> set of walk levels used by tunnels (with a one-block margin)

    # -- rooms ---------------------------------------------------------------------------------------------
    def place_rooms(self):
        spec = SIZES[self.size]
        ids = [r for r, _, _ in spec]
        boxes = []
        x_edge = 40
        envf = env_fn(self.pid, self.size, x_edge)
        for rid, room, variant in spec:
            x, z, y = desired(self.pid, rid, ids, self.seed)
            env, strength = envf(x, z)
            rseed = int(h01(self.seed, self.pid, self.size, rid) * 1e6)
            t = build(room, variant, self.pid, rseed, env, strength)
            # orient its first connector toward its parent
            par = parent(rid, ids)
            px, pz = (0, -60) if par == "surface" else desired(self.pid, par, ids, self.seed)[:2]
            dxp, dzp = px - x, pz - z
            want = ("east" if dxp > 0 else "west") if abs(dxp) > abs(dzp) else ("south" if dzp > 0 else "north")
            k = (FACINGS.index(want) - FACINGS.index(t.connectors[0][3])) % 4
            t = t.rotated(k)
            (x0, _, z0), (x1, _, z1) = t.bounds()
            ox, oz = round(x - (x1 + 1) / 2), round(z - (z1 + 1) / 2)
            # resolve overlaps by pushing away from the hub
            for _ in range(80):
                bb = (ox - 8, oz - 8, ox + x1 + 8, oz + z1 + 8)
                if not any(bb[0] <= b[2] and b[0] <= bb[2] and bb[1] <= b[3] and b[1] <= bb[3] for b in boxes):
                    break
                ang = math.atan2(oz + z1 / 2, ox + x1 / 2 + 1e-6)
                ox += round(3 * math.cos(ang)) or 1
                oz += round(3 * math.sin(ang))
            boxes.append((ox, oz, ox + x1, oz + z1))
            y = round(y)
            for (tx, ty, tz), kk in t.grid.items():
                self.w.blocks[(tx + ox, ty + y, tz + oz)] = PALETTE[kk]
            for tx in range(x0 - 2, x1 + 3):
                for tz in range(z0 - 2, z1 + 3):
                    self.blocked.add((tx + ox, tz + oz))
            conns = [(cx + ox, cy + y, cz + oz, f) for cx, cy, cz, f in t.connectors]
            self.rooms[rid] = dict(room=room, variant=variant, template=t.name, origin=(ox, y, oz), rotation=k * 90,
                                   seed=rseed, conns=conns, used=set(), env=(env, round(strength, 2)))
        self.envf = envf
        # doorway approaches stay clear: only tunnels that use that doorway may enter them
        self.approach = {}
        for r in self.rooms.values():
            for (cx, cy, cz, f) in r["conns"]:
                dx, dz = STEP[f]
                px, pz = -dz, dx
                self.approach[(cx, cy, cz, f)] = {(cx + dx * k + px * w, cz + dz * k + pz * w)
                                                  for k in range(0, 8) for w in range(-2, 3)}

    def pick_conn(self, rid, target):
        r = self.rooms[rid]
        tx, tz = target
        best = min(range(len(r["conns"])), key=lambda i: (i in r["used"],
                                                          abs(r["conns"][i][0] - tx) + abs(r["conns"][i][2] - tz)))
        r["used"].add(best)
        return r["conns"][best]

    # -- tunnels ---------------------------------------------------------------------------------------
    def route(self, a, b, kind, label, seed, mode="auto"):
        """a, b: (x, y, z, facing) connectors. Carves a district passage, inserting the culture's vertical module
        when the drop is too steep for an incline."""
        ax, ay, az, af = a
        bx, by, bz, bf = b
        ux, uz = STEP[af]
        vx, vz = STEP[bf]
        def stub(x, z, dx, dz):  # leave the doorway straight until clear of every room's footprint
            out = [(x + dx * k, z + dz * k) for k in range(0, 4)]
            k = 4
            while out[-1] in self.blocked and k < 12:
                out.append((x + dx * k, z + dz * k))
                k += 1
            return out
        head = stub(ax, az, ux, uz)
        tail = stub(bx, bz, vx, vz)[::-1]
        others = set().union(*[cells for c, cells in self.approach.items() if c not in (a, b)]) if self.approach else set()
        free = (self.avoid(ay, by) | others) - set(head) - set(tail) - self.approach.get(a, set()) - self.approach.get(b, set())
        pts = astar(head[-1], tail[0], free)
        if pts is None:
            raise RuntimeError(f"{self.pid} {self.size}: no route {label}")
        pts = head[:-1] + pts + tail[1:]
        drop = by - ay
        if abs(drop) * 2 <= len(pts) - 6 and (abs(drop) < 3 or mode == "incline"):
            return self._carve(pts, ay, by, kind, label, seed)
        if mode == "stairs":  # a stairway: one full block per step, flat landings at both doorways
            if abs(drop) > len(pts) - 8:
                raise RuntimeError(f"{self.pid} {self.size}: too short for a stairway on {label}")
            return self._carve(pts, ay, by, kind, label, seed, stairs=True)
        if mode == "incline":
            tries_modules = False
        else:
            tries_modules = True
        # vertical module part-way along the route
        primary = tunnels.vertical_kind(self.pid)
        tries = []
        for vk in (primary, "spiral") if primary != "spiral" else ("spiral",):
            for frac in (0.35, 0.5, 0.25, 0.65, 0.15, 0.8, 0.05):
                i = max(2, min(len(pts) - 4, int(len(pts) * frac)))
                d = (pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1])
                along = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[d]
                for facing in [along] + [f for f in FACINGS if f != along]:
                    tries.append((vk, i, facing))
        for vk, i, facing in (tries if tries_modules else []):
            sx, sz = pts[i]
            nx_, nz_ = STEP[facing]
            if (sx + nx_, sz + nz_) in self.blocked:
                continue
            scratch = World(default=None)
            segs, cv = tunnels.build_hallway(scratch, self.pid, vk, (sx, sz), facing, length=6, hh0=0,
                                             seed=seed, rise_half=2 * drop)
            foot = {(x, z) for (x, y, z) in scratch.blocks}
            lo_y, hi_y = min(ay, by) - 6, max(ay, by) + 6
            busy = {c for c, ys in self.occupied.items() if any(lo_y <= y <= hi_y for y in ys)}
            inbound = set(pts[:max(0, i - 1)])  # the module may only touch the last two inbound cells
            ahead = set(pts[i + 1:])             # and must not sit on the part of the route it replaces either way
            if foot & (self.blocked - set(pts[i - 1:i + 1])) or foot & self.module_cells() \
                    or foot & (busy - set(pts[i - 1:i + 1])) or foot & inbound:
                continue
            # plan the exit before carving anything (scratch geometry is identical, only shifted in y)
            end = segs[-1]
            ey = ay + end["hh"] // 2
            ex, ez = end["c"]
            exit_stub = [(ex, ez)]
            for k in range(1, 10):
                c = (ex + end["d"][0] * k, ez + end["d"][1] * k)
                exit_stub.append(c)
                if c not in foot and c not in self.blocked:
                    break
            rest = astar(exit_stub[-1], tail[0], (self.avoid(ey, by) | foot) - set(tail) - set(exit_stub))
            if rest is None:
                continue  # try the next placement; nothing has been carved yet
            out_pts = exit_stub[:-1] + rest + tail[1:]
            tunnels.build_hallway(self.w, self.pid, vk, (sx, sz), facing, length=6, hh0=0, seed=seed,
                                  rise_half=2 * drop, env_at=self.envf, y0=ay)
            self.modules.append((label, vk, foot))
            self._carve(pts[:i + 1], ay, ay, kind, label + "/in", seed)
            self._carve(out_pts, ey, by, kind, label + "/out", seed)
            self.paths.append((label, vk, [(x, ay, z) for x, z in pts[:i + 1]]))
            return
        # fallback: an inclined hallway (slab half-steps), detouring through a waypoint if the direct route is short
        if mode == "module":
            raise RuntimeError(f"{self.pid} {self.size}: no module fits on {label}")
        need = 2 * abs(drop) + 8
        if len(pts) >= need:
            return self._carve(pts, ay, by, kind, label + "/incline", seed)
        mx, mz = (head[-1][0] + tail[0][0]) / 2, (head[-1][1] + tail[0][1]) / 2
        dx, dz = tail[0][0] - head[-1][0], tail[0][1] - head[-1][1]
        norm = max(1.0, math.hypot(dx, dz))
        nx_, nz_ = -dz / norm, dx / norm
        for dist in (8, 12, 16, 20, 26, 32):
            for sgn in (1, -1):
                wp = (round(mx + nx_ * dist * sgn), round(mz + nz_ * dist * sgn))
                if wp in free:
                    continue
                p1 = astar(head[-1], wp, free)
                p2 = astar(wp, tail[0], free - set(p1 or [])) if p1 else None
                if p1 and p2:
                    full = head[:-1] + p1 + p2[1:] + tail[1:]
                    if len(full) >= need:
                        return self._carve(full, ay, by, kind, label + "/incline", seed)
        raise RuntimeError(f"{self.pid} {self.size}: no vertical connection on {label}")

    def avoid(self, level, level2=None):
        """Cells a new tunnel at `level` must avoid: rooms, vertical modules, and other tunnels at other levels
        (tunnels at the same level may cross and form a junction; tunnels 7+ blocks apart pass over each other)."""
        lv = {level} if level2 is None else {level, level2}
        lo, hi = min(lv) - 6, max(lv) + 6
        bad = {c for c, ys in self.occupied.items() if any(y not in lv and lo <= y <= hi for y in ys)}
        return self.blocked | self.module_cells() | bad

    def occupy(self, cells_levels):
        for (x, z), y in cells_levels:
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    self.occupied.setdefault((x + dx, z + dz), set()).add(y)

    def module_cells(self):
        out = set()
        for _, _, foot in self.modules:
            out |= foot
        return out

    def _carve(self, pts, ya, yb, kind, label, seed, stairs=False):
        tp = PROFILES[self.pid]["tunnels"]
        widths = {"winding": [2, 3, 3, 2], "root_gallery": [3, 3, 2], "crawl": [2], "causeway": [3]}.get(
            kind, [tp["width"][1]])
        h = tp["height"][1] + (1 if kind in ("colonnade", "root_gallery") else 0)
        segs = segs_from_path(pts, 0, 2 * (yb - ya), widths, h, seed)
        if stairs:
            n, m = len(segs), len(segs) - 8
            for i, sg in enumerate(segs):
                sg["hh"] = 2 * round((yb - ya) * min(1, max(0, (i - 4) / max(1, m))))
        cv = tunnels.Carver(self.w, self.pid, seed, self.envf, ya)
        cv.carve(segs, arch=tp.get("arch", False) and kind not in ("crawl", "causeway"), stairs=stairs)
        if kind in ("buttressed", "arcade", "colonnade"):
            cv.ribs(segs, 4 if kind != "colonnade" else 3)
        if kind == "crawl":
            cv.niches(segs, 4, key("bugsbugsandmorebugs:crystal_cluster"))
        if kind == "causeway":
            cv.water(segs)
        cv.lights(segs, tp["light_every"])
        cv.growth(scale=2.0 if kind == "root_gallery" else 1.0)
        if len(pts) > 40:  # junction knuckle part-way along long trunks
            mid = segs[len(segs) // 2]
            tunnels.build_hallway(self.w, self.pid, "junction", mid["c"], "east", hh0=mid["hh"] % 2 and mid["hh"] - 1 or mid["hh"],
                                  seed=seed, env_at=self.envf, y0=ya)
        self.paths.append((label, kind, [(x, ya + s["hh"] // 2, z) for (x, z), s in zip(pts, segs)]))
        self.occupy([(c, ya + s["hh"] // 2) for s in segs for c in s["cross"]])

    # -- transactional connection -----------------------------------------------------------------------
    def snapshot(self):
        return (dict(self.w.blocks), {k: set(v) for k, v in self.occupied.items()}, list(self.modules),
                list(self.paths), {rid: set(r["used"]) for rid, r in self.rooms.items()})

    def restore(self, snap):
        blocks, occ, mods, paths, used = snap
        self.w.blocks, self.occupied, self.modules, self.paths = dict(blocks), {k: set(v) for k, v in occ.items()}, list(mods), list(paths)
        for rid, u in used.items():
            self.rooms[rid]["used"] = set(u)

    def targets(self):
        """One walkable interaction cell set per room, taken before any tunnel is carved."""
        from recognize import analyze
        out = {}
        for rid, r in self.rooms.items():
            fx = [p for p, st in self.w.blocks.items() if fixture_type(st)
                  and r["origin"][0] <= p[0] <= r["origin"][0] + 40 and r["origin"][2] <= p[2] <= r["origin"][2] + 40]
            for f in fx:
                res = analyze(self.w, f)
                rr = [x for x in res.rooms if x["type"] == r["room"]]
                if rr:
                    out[rid] = set(map(tuple, rr[0]["interactions"]))
                    break
        return out

    def reached_rooms(self):
        a = Analyzer(self.w)
        sx, sy, sz, _ = self.surface
        start = next(((sx, sy + dy, sz) for dy in range(-3, 4) if a.walkable((sx, sy + dy, sz))), None)
        if start is None:
            return set()
        reach = reachable(self.w, start)
        return {rid for rid, cells in self._targets.items() if cells & reach}

    def attach(self, rid, par, reached, n, strict):
        """Tunnel `rid` to its parent (or, failing that, to any connected room). Returns the new reached set or None.
        strict: nothing already reachable may be cut off."""
        kind = tunnels.district_kind(self.pid, "public" if par == "surface" else district(rid))
        tx, tz = self.rooms[rid]["conns"][0][0], self.rooms[rid]["conns"][0][2]
        near = lambda c: abs(c[0] - tx) + abs(c[2] - tz)
        if par == "surface" or par not in reached:
            starts = [self.surface] if par == "surface" else []
        else:
            starts = sorted(self.rooms[par]["conns"], key=near)
        starts += sorted((c for o in reached if o != par for c in self.rooms[o]["conns"]), key=near)[:6]
        for a in starts:
            for b in self.rooms[rid]["conns"]:
                for mode in ("auto", "incline", "module", "stairs"):
                    snap = self.snapshot()
                    try:
                        self.route(a, b, kind, f"{par}->{rid}", n, mode=mode)
                    except RuntimeError:
                        self.restore(snap)
                        continue
                    now = self.reached_rooms()
                    if rid in now and (not strict or reached <= now):
                        return now
                    self.restore(snap)
        return None

    def connect(self):
        ids = list(self.rooms)
        self._targets = self.targets()
        first = self.rooms[ids[0]]
        top_z = min(r["origin"][2] for r in self.rooms.values())
        sx = first["conns"][0][0]
        sz = min(top_z, first["conns"][0][2]) - 16
        while (sx, sz) in self.blocked or (sx, sz + 1) in self.blocked:
            sz -= 2
        self.surface = (sx, first["origin"][1] + 8, sz, "south")
        reached = set()
        n = 0
        for rid in ids:
            par = parent(rid, ids)
            got = self.attach(rid, par, reached, n, strict=True)
            if got is None:
                # repair: connect this room first, then re-attach whatever its tunnel cut off
                snap = self.snapshot()
                got = self.attach(rid, par, reached, n, strict=False)
                if got is not None:
                    for lost in [o for o in ids if o in reached and o not in got]:
                        nxt = self.attach(lost, parent(lost, ids), got, n + 100, strict=True)
                        if nxt is None:
                            got = None
                            break
                        got = nxt
                if got is None or not (reached | {rid}) <= got:
                    self.restore(snap)
                    raise RuntimeError(f"{self.pid} {self.size}: could not connect {rid} walkably")
            reached = got
            n += 1
        for a_id, b_id in links(ids):  # optional alternative paths: kept only if nothing breaks
            ra, rb = self.rooms[a_id], self.rooms[b_id]
            snap = self.snapshot()
            try:
                a = self.pick_conn(a_id, (rb["origin"][0], rb["origin"][2]))
                b = self.pick_conn(b_id, (ra["origin"][0], ra["origin"][2]))
                self.route(a, b, tunnels.district_kind(self.pid, "old" if district(a_id) != district(b_id) else district(a_id)),
                           f"{a_id}~{b_id}", n)
                if not reached <= self.reached_rooms():
                    self.restore(snap)
            except RuntimeError:
                self.restore(snap)
            n += 1

    def build(self):
        self.place_rooms()
        self.connect()
        return self


# ---------------------------------------------------------------------------------------------------------------
# Validation
# ---------------------------------------------------------------------------------------------------------------
def surf(w, p):
    c = collision(w.get(p))
    return p[1] + (c if 0 < c <= 0.5 else 0)


def reachable(w, start, max_cells=400000):
    """Cells a Myrmid can walk to without climbing more than half a block (stairs allowed)."""
    a = Analyzer(w)
    seen = {start}
    q = deque([start])
    while q and len(seen) < max_cells:
        p = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (p[0] + dx, p[1] + dy, p[2] + dz)
                if n in seen or not a.walkable(n):
                    continue
                rise = surf(w, n) - surf(w, p)
                under = w.get((n[0], n[1] - 1, n[2]))
                if rise > 0.51 and not ("stairs" in under and "half=bottom" in under):
                    continue
                if dy == 1 and a.col((p[0], p[1] + 2, p[2])) != 0:
                    continue
                seen.add(n)
                q.append(n)
    return seen


def validate(s):
    fx = [p for p, st in s.w.blocks.items() if fixture_type(st)]
    rooms, statuses = recognize_all(s.w, fx)
    got = Counter(r["type"] for r in rooms)
    want = Counter(v["room"] for v in s.rooms.values())
    a = Analyzer(s.w)
    sx, sy, sz, _ = s.surface
    start = next(((sx, sy + dy, sz) for dy in range(-3, 4) if a.walkable((sx, sy + dy, sz))), None)
    reach = reachable(s.w, start) if start else set()
    unreachable = [r["type"] for r in rooms if not any(tuple(i) in reach for i in r["interactions"])]
    return got, want, unreachable


# ---------------------------------------------------------------------------------------------------------------
# Export
# ---------------------------------------------------------------------------------------------------------------
def bake(s):
    """Row-run encoding: palette + runs [y, z, x0, length, palette_index] relative to the surface entrance."""
    sx, sy, sz, _ = s.surface
    pal, idx = [], {}
    rows = {}
    for (x, y, z), st in s.w.blocks.items():
        if st not in idx:
            idx[st] = len(pal)
            pal.append(st)
        rows.setdefault((y - sy, z - sz), []).append((x - sx, idx[st]))
    runs = []
    for (y, z), cells in sorted(rows.items()):
        cells.sort()
        start, last, cur = cells[0][0], cells[0][0], cells[0][1]
        for x, i in cells[1:]:
            if x == last + 1 and i == cur:
                last = x
                continue
            runs.append([y, z, start, last - start + 1, cur])
            start, last, cur = x, x, i
        runs.append([y, z, start, last - start + 1, cur])
    return {"culture": s.pid, "size": s.size, "palette": pal, "runs": runs, "entrance": [0, 0, 0],
            "rooms": {rid: {"template": r["template"], "seed": r["seed"]} for rid, r in s.rooms.items()}}


def layout_json(s):
    sx, sy, sz, _ = s.surface
    return {
        "culture": s.pid, "size": s.size, "surface_entrance": [sx, sy, sz],
        "rooms": [{"id": rid, "room": r["room"], "variant": r["variant"], "seed": r["seed"],
                   "origin": list(r["origin"]), "rotation": r["rotation"],
                   "local_environment": r["env"][0], "adaptation": r["env"][1]} for rid, r in s.rooms.items()],
        "tunnels": [{"route": label, "type": kind, "cells": len(path)} for label, kind, path in s.paths],
        "vertical_modules": [{"route": label, "type": kind} for label, kind, _ in s.modules],
        "notes": "Organisation graph + culture placement + seeded rooms + district passages; see scripts/myrmid/settlement.py",
    }


def render(s, scale=6):
    cols = {}
    for (x, y, z), st in s.w.blocks.items():
        cols.setdefault((x, z), []).append((y, st))
    xs = [c[0] for c in cols]
    zs = [c[1] for c in cols]
    x0, z0 = min(xs) - 2, min(zs) - 2
    W, D = max(xs) - x0 + 3, max(zs) - z0 + 3
    img = Image.new("RGBA", (W * scale, D * scale), (30, 27, 25, 255))
    draw = ImageDraw.Draw(img)
    air = PALETTE["."]
    ys = [r["origin"][1] for r in s.rooms.values()]
    ymin, ymax = min(ys) - 4, max(ys) + 9
    for (x, z), col in cols.items():
        col.sort()
        cells = dict(col)
        pick = None
        for y, st in col:  # topmost walkable-ish level in this column (show the highest floor)
            if (collision(st) < 1.0 or st == air) and cells.get(y - 1) and 0.5 <= collision(cells[y - 1]) <= 1.0 \
                    and cells[y - 1] != air:
                pick = (y, st if st != air else cells[y - 1])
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
        depth = (ymax - y) / max(1, ymax - ymin)
        tile = Image.blend(t.resize((scale, scale), Image.NEAREST), Image.new("RGBA", (scale, scale), (10, 18, 40, 255)), 0.45 * depth)
        img.paste(tile, ((x - x0) * scale, (z - z0) * scale))
    for rid, r in s.rooms.items():
        ox, oy, oz = r["origin"]
        draw.text(((ox - x0) * scale + 3, (oz - z0) * scale + 2), f"{rid} y{oy}", fill=(255, 255, 255),
                  stroke_width=2, stroke_fill=(0, 0, 0))
    for label, kind, path in s.paths:
        if "/out" in label or len(path) < 6:
            continue
        mx, my, mz = path[len(path) // 3]
        draw.text(((mx - x0) * scale + 4, (mz - z0) * scale - 4), kind, fill=(255, 226, 150), stroke_width=2,
                  stroke_fill=(0, 0, 0))
    for label, kind, foot in s.modules:
        fx = min(f[0] for f in foot)
        fz = min(f[1] for f in foot)
        draw.text(((fx - x0) * scale, (fz - z0) * scale - 10), kind, fill=(150, 230, 255), stroke_width=2,
                  stroke_fill=(0, 0, 0))
    sx, sy, sz, _ = s.surface
    draw.text(((sx - x0) * scale - 10, (sz - z0) * scale - 12), f"{PROFILES[s.pid]['name']} - surface y{sy}",
              fill=(150, 230, 255), stroke_width=2, stroke_fill=(0, 0, 0))
    return img


def main():
    out_layout = os.path.join(ROOT, "src/main/resources/data/bugsbugsandmorebugs/myrmid_settlement_layout")
    out_baked = os.path.join(ROOT, "src/main/resources/data/bugsbugsandmorebugs/myrmid_settlement")
    os.makedirs(out_layout, exist_ok=True)
    os.makedirs(out_baked, exist_ok=True)
    only = [a for a in sys.argv[1:] if not a.startswith("-")]
    fails = 0
    index = []
    for pid in PROFILE_IDS:
        for size in SIZES:
            if only and f"{pid}_{size}" not in only and pid not in only:
                continue
            s = Settlement(pid, size, seed=0).build()
            got, want, unreachable = validate(s)
            ok = got == want and not unreachable
            fails += not ok
            print(f"{pid:9} {size:12} rooms {sum(want.values()):2} recognised {sum(got.values()):2} "
                  f"modules {len(s.modules)} tunnels {len(s.paths):2} {'OK' if ok else 'MISMATCH'}"
                  + ("" if got == want else f" got={dict(got)} want={dict(want)}")
                  + (f" unreachable={unreachable}" if unreachable else ""))
            with open(os.path.join(out_layout, f"{pid}_{size}.json"), "w") as f:
                json.dump(layout_json(s), f, indent=1)
            with open(os.path.join(out_baked, f"{pid}_{size}.json"), "w") as f:
                json.dump(bake(s), f, separators=(",", ":"))
            if "--no-render" not in sys.argv:
                export.save_png(render(s), os.path.join(export.OUT_PNG, f"settlement_{pid}_{size}.png"))
            index.append(f"{pid}_{size}")
    with open(os.path.join(out_baked, "index.json"), "w") as f:
        json.dump({"settlements": sorted(n[:-5] for n in os.listdir(out_baked) if n.endswith(".json") and n != "index.json")},
                  f, indent=1)
    return 1 if fails else 0


if __name__ == "__main__":
    sys.exit(main())
