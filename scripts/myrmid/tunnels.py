"""Myrmid hallways: regional passage styles, unique hallway types and walkable vertical connections.

Myrmids cannot climb walls, so every change of level is an incline a worker can walk: slab half-steps (inclines,
spirals, switchbacks) or real stair blocks (stairways). Nothing rises more than one block per horizontal step.

A hallway is carved from *segments*: each segment is one step along the centre line with its own cross-section cells,
floor height in half-blocks and headroom. Materials come from the culture's architecture profile (architecture.py),
optionally adapted to the local environment, so a tunnel keeps its culture while its geology shifts.

Recognition rule kept by every hallway: free width <= 3 (doorway throats never merge chambers). Junction knuckles are
the deliberate exception; they hold no fixtures and therefore never become rooms.
"""
import math

from architecture import PROFILE_IDS, PROFILES, Style, h01
from blocks import PALETTE, key
from finish import dangle, full_solid

DIRS = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
FACE = {v: k for k, v in DIRS.items()}

# hallway catalogue per culture (type -> description)
CATALOGUE = {
    "umber": {"winding": "Winding earthen passage: irregular width, moss and roots, small bulges.",
              "root_gallery": "Root-arched gallery: curtains of root strands, mossy floor, fungus along the edges.",
              "incline": "Earthen incline: a long slab-stepped slope that follows the rock.",
              "spiral": "Burrowed spiral: a helical earth ramp around a central earth column.",
              "spiral_stair": "Root-braced spiral stair: a tight earthen stairwell around a packed-earth newel, landings at the turns.",
              "junction": "Mossy knuckle: a rounded widening with a lit moss bed where passages meet."},
    "red_clay": {"reinforced": "Reinforced corridor: straight runs with a right-angle jog, amber-banded thick walls.",
                 "buttressed": "Buttressed corridor: pillar buttresses and chiseled lintels every few blocks, glow-amber niches.",
                 "stairway": "Protected stairway: an enclosed stair with landings, one block per step.",
                 "spiral": "Stair spiral: a tight helical ramp around a rhyolite column.",
                 "spiral_stair": "Newel stair: a compact enclosed stairwell around a rhyolite newel, one block per step.",
              "junction": "Guard court: a square widening lit in amber."},
    "ochre": {"arcade": "Ornamented arcade: arched passage with pillars in the wall line and a mosaic strip.",
              "colonnade": "Colonnade gallery: tall ribbed passage with chiseled lintels and flowstone curtains.",
              "switchback": "Switchback ramp: two slab inclines joined by a landing, climbing in a small footprint.",
              "incline": "Grand incline: a wide ceremonial slope with lintels.",
              "spiral_stair": "Carved turret stair: limestone steps winding round a pillar newel in a 5x5 shaft.",
              "junction": "Rotunda: a widening around a central limestone pillar."},
    "ash": {"crawl": "Narrow crawl: two wide, frequent single steps up and down, crystal niches.",
            "causeway": "Causeway: a raised walkway beside a still water channel.",
            "spiral": "Mineral spiral: a helical ramp around a schist column, glowworm lit.",
            "incline": "Mineral incline: a narrow slab slope.",
            "spiral_stair": "Narrow mineral stair: a cramped spiral stair around a stone newel, glowworm lit.",
              "junction": "Crystal grotto: a small cavern where passages meet, crystals in the walls."},
}


# ---------------------------------------------------------------------------------------------------------------
# Segment generators (pure geometry). A segment: dict(c=(x,z), hh=half-block floor height, cross=[(x,z)], h=headroom)
# ---------------------------------------------------------------------------------------------------------------
def straight(start, facing, length, width=3, h=3, hh0=0, rise_every=0, rise=1, meander=0.0, seed=0, widths=None):
    """Straight-ish run. rise_every=n changes the floor by `rise` half-blocks every n steps (n=1: slab incline)."""
    dx, dz = DIRS[facing]
    px, pz = -dz, dx
    x, z = start
    segs, hh = [], hh0
    for i in range(length):
        off = round(meander * math.sin(i * 0.55 + h01(seed, "mea") * 6)) if meander else 0
        wdt = widths[i % len(widths)] if widths else width
        c = (x + dx * i + px * off, z + dz * i + pz * off)
        cross = [(c[0] + px * o, c[1] + pz * o) for o in range(-(wdt // 2), wdt - wdt // 2)]
        if rise_every and i and i % rise_every == 0:
            hh += rise
        segs.append(dict(c=c, hh=hh, cross=cross, h=h, d=(dx, dz)))
    return segs


def spiral(centre, hh0=0, turns=1.0, h=3, clockwise=True, rise=1):
    """Helical ramp around a 1x1 core: path on the ring at Chebyshev distance 2 plus the inner ring cell (width 2),
    one half-block per step (16 steps = 8 blocks per turn, leaving rock between turns)."""
    cx, cz = centre
    ring = [(i, -2) for i in range(-2, 2)] + [(2, i) for i in range(-2, 2)] + \
           [(i, 2) for i in range(2, -2, -1)] + [(-2, i) for i in range(2, -2, -1)]
    if not clockwise:
        ring = ring[::-1]
    segs = []
    n = int(round(len(ring) * turns)) + 1  # n cells climb exactly n-1 half-blocks
    for i in range(n):
        rx, rz = ring[i % len(ring)]
        c = (cx + rx, cz + rz)
        ix = cx + (int(math.copysign(1, rx)) if abs(rx) == 2 else rx)
        iz = cz + (int(math.copysign(1, rz)) if abs(rz) == 2 else rz)
        cross = [c] + ([(ix, iz)] if (ix, iz) != (cx, cz) else [])
        nx, nz = ring[(i + 1) % len(ring)]
        segs.append(dict(c=c, hh=hh0 + i * rise, cross=cross, h=h, d=(nx - rx, nz - rz), core=(cx, cz)))
    return segs


def spiral_stair(start, facing, blocks, hh0=0, sign=1, h=3):
    """Compact spiral staircase: a one-wide ring around a 1x1 newel (5x5 shaft with its walls). Stairs sit on the
    ring's edge cells, landings on the corners, so each quarter turn climbs one block and a full turn four - three full
    blocks of headroom under the turn above. Enters straight along `facing`, leaves outward from an edge cell."""
    dx, dz = DIRS[facing]
    px, pz = -dz, dx
    cx, cz = start[0] + dx * 3, start[1] + dz * 3         # newel centre
    entry = (-dx, -dz)                                     # entry edge cell, relative to the newel
    # walk the ring starting at the entry edge, turning toward +p first
    order = [entry, (entry[0] + px, entry[1] + pz)]
    # build the 8-cell loop by stepping around the square
    loop = [(i, j) for i, j in ((-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0))]
    k0 = loop.index(entry)
    nxt = loop[(k0 + 1) % 8]
    direction = 1 if nxt == order[1] else -1
    seq = [loop[(k0 + direction * i) % 8] for i in range(2 * abs(blocks) + 16)]
    n_blocks = max(1, abs(blocks))
    # cells: entry edge (level 0), then (corner, edge) pairs; the edge after a corner is a stair up one block
    cells, levels = [seq[0]], [0]
    lvl, i = 0, 1
    while lvl < n_blocks:
        cells.append(seq[i]); levels.append(lvl)          # corner landing
        lvl += 1
        cells.append(seq[i + 1]); levels.append(lvl)      # edge: stair up one block
        i += 2
    # exit: never straight above the entry on its own side unless a full storey clears it
    exit_side = cells[-1]
    if exit_side == entry and n_blocks < 4:
        cells += [seq[i], seq[i + 1]]; levels += [lvl, lvl]
    out = (cells[-1][0], cells[-1][1])
    lead = [(start[0] + dx * k, start[1] + dz * k) for k in range(2)]
    segs = [dict(c=c, hh=hh0, cross=[c], h=h, d=(dx, dz)) for c in lead]
    ring = []
    for (rx, rz), lv in zip(cells, levels):
        c = (cx + rx, cz + rz)
        ring.append(dict(c=c, hh=hh0 + 2 * lv, cross=[c], h=h, d=(0, 0), core=(cx, cz)))
    for a, b in zip(ring, ring[1:]):
        a["d"] = (b["c"][0] - a["c"][0], b["c"][1] - a["c"][1])
    exit_cells = [(cx + out[0] * k, cz + out[1] * k) for k in (2, 3)]
    ring[-1]["d"] = out
    tail = [dict(c=c, hh=ring[-1]["hh"], cross=[c], h=h, d=out) for c in exit_cells]
    segs += ring + tail
    if sign < 0:  # descend: same stairwell, levels mirrored downward from hh0
        top = segs[-1]["hh"]
        for sg in segs:
            sg["hh"] = hh0 - (sg["hh"] - hh0)
    return segs


def switchback(start, facing, total=10, h=3, width=2, hh0=0, rise=1):
    """Two slab inclines in opposite directions joined by a landing; climbs exactly `total` half-blocks."""
    dx, dz = DIRS[facing]
    px, pz = -dz, dx
    run = total // 2 + 1          # first leg: run cells, run-1 half-steps
    run_b = total - run + 1       # second leg starts one half-step on, ends exactly at hh0 + total
    a = straight(start, facing, run, width=width, h=h, hh0=hh0, rise_every=1, rise=rise)
    end = a[-1]["c"]
    landing = []
    for k in range(0, width + 2):
        c = (end[0] + dx + px * k, end[1] + dz + pz * k)
        landing.append(dict(c=c, hh=a[-1]["hh"], cross=[c, (c[0] - dx, c[1] - dz)], h=h, d=(px, pz)))
    back_start = (end[0] + px * (width + 2), end[1] + pz * (width + 2))
    b = straight(back_start, FACE[(-dx, -dz)], run_b, width=width, h=h, hh0=a[-1]["hh"] + rise, rise_every=1, rise=rise)
    return a + landing + b


def junction(centre, hh=0, radius=2, h=4):
    cx, cz = centre
    segs = []
    for x in range(-radius, radius + 1):
        for z in range(-radius, radius + 1):
            if abs(x) == radius and abs(z) == radius:
                continue
            segs.append(dict(c=(cx + x, cz + z), hh=hh, cross=[(cx + x, cz + z)],
                             h=h if max(abs(x), abs(z)) < radius else h - 1, d=(1, 0), knuckle=True))
    return segs


# ---------------------------------------------------------------------------------------------------------------
# Carving
# ---------------------------------------------------------------------------------------------------------------
def _fixture(state):
    from recognize import fixture_type
    return state is not None and fixture_type(state) is not None


def _plantable(v, below):
    st = PALETTE.get(v, "")
    if any(f in st for f in ("anemone", "bellflower", "clover", "violet")):
        return below is not None and "loam" in below
    return True


class Carver:
    def __init__(self, world, pid, seed=0, env_at=None, y0=1):
        self.w = world
        self.pid = pid
        self.seed = seed
        self.env_at = env_at or (lambda x, z: (None, 0.0))
        self.y0 = y0  # walk level of hh=0
        self._styles = {}
        self.free = set()

    def style(self, x, z):
        env, s = self.env_at(x, z)
        k = (env, round(s, 1))
        if k not in self._styles:
            self._styles[k] = Style(self.pid, self.seed, env, s)
        return self._styles[k]

    def put(self, p, k):
        self.w.blocks[p] = PALETTE[k]

    def get(self, p):
        return self.w.blocks.get(p)

    def is_rock(self, p):
        st = self.get(p)
        return st is None or st == "minecraft:stone"

    def solid_shell(self, p):
        """A solid, non-functional block another tunnel or this one placed: the only thing decoration may replace
        (never air, never fixtures, never another passage's walkway)."""
        from blocks import collision
        st = self.get(p)
        return st is not None and st != "minecraft:stone" and collision(st) >= 1.0 and not _fixture(st) \
            and "stairs" not in st and "slab" not in st

    def carve(self, segs, arch=False, stairs=False, rough=None):
        """stairs=True: every full-block rise gets a stair block; otherwise half-steps use slabs.
        Headroom is never under three full blocks above the walking surface (half-steps and stairs included), and on
        a slope each column's ceiling is lifted to its higher neighbour's, so stairs never pass under a 2-high lip.
        rough: imperfection (ceiling pockets, head-height notches); defaults to the culture's geometry roughness."""
        air = PALETTE["."]
        if rough is None:
            rough = PROFILES[self.pid]["geometry"].get("roughness", 0.2)
        tops = []
        for i, s in enumerate(segs):
            full, half = divmod(s["hh"], 2)
            wy = self.y0 + full
            top = wy + s["h"] - 1
            if half:
                top = max(top, wy + 3)  # standing on a half-step: three full blocks above the slab
            tops.append(top)
        smooth = list(tops)
        for i in range(len(segs)):  # a slope's ceiling follows its higher side
            for j in (i - 1, i + 1):
                if 0 <= j < len(segs) and segs[j]["hh"] != segs[i]["hh"] and "core" not in segs[i] and \
                        abs(segs[j]["c"][0] - segs[i]["c"][0]) + abs(segs[j]["c"][1] - segs[i]["c"][1]) <= 1:
                    smooth[i] = max(smooth[i], tops[j])
        cells = []
        for s, top in zip(segs, smooth):
            full, half = divmod(s["hh"], 2)
            for c in s["cross"]:
                cells.append((c, self.y0 + full, half, s, top))
        new_free = set()
        for c, wy, half, s, top in cells:
            walk = wy + (1 if half else 0)
            if arch and len(s["cross"]) >= 3 and c != s["c"] and top - 1 >= walk + 2:
                top -= 1
            if not s.get("knuckle") and "core" not in s and h01(self.seed, "pocket", *c) < rough * 0.25:
                top += 1  # imperfect ceiling: a shallow pocket
            for y in range(walk, top + 1):
                new_free.add((c[0], y, c[1]))
        # imperfect walls: head-height notches cut a block back into solid rock (never through to anything else)
        for s in segs:
            if s.get("knuckle") or "core" in s or len(s["cross"]) < 2:
                continue
            px, pz, lo, hi = self._side(s)
            wy = self.y0 + s["hh"] // 2 + (1 if s["hh"] % 2 else 0)
            for side in (lo, hi):
                q = (s["c"][0] + px * side, wy + 1, s["c"][1] + pz * side)
                if h01(self.seed, "notch", *q) >= rough * 0.3 or q in new_free or q in self.free:
                    continue
                sgn = 1 if side > 0 else -1
                dx, dz = s["d"]
                nbrs = [(q[0] + px * sgn, q[1], q[2] + pz * sgn), (q[0], q[1] + 1, q[2]), (q[0], q[1] - 1, q[2]),
                        (q[0] + dx, q[1], q[2] + dz), (q[0] - dx, q[1], q[2] - dz)]
                if self.is_rock(q) and all(n in new_free or (self.is_rock(n) and n not in self.free) for n in nbrs):
                    new_free.add(q)
        self.free |= new_free
        slab_rows = set()
        for c, wy, half, s, _top in cells:
            st = self.style(*c)
            fl = (c[0], wy - 1, c[1])
            if fl not in self.free:
                self.put(fl, st.floor(*c))
            if half and (c[0], wy, c[1]) not in self.free:
                self.put((c[0], wy, c[1]), st.slab("bottom"))
                slab_rows.add((c[0], wy, c[1]))
        for p in new_free:
            if self.get(p) != air and not _fixture(self.get(p)):
                self.put(p, ".")

        def wall_fill(cells):
            for (x, y, z) in cells:
                for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0), (0, -1, 0)):
                    q = (x + dx, y + dy, z + dz)
                    if q in self.free or not self.is_rock(q):
                        continue
                    st = self.style(q[0], q[2])
                    self.put(q, st.ceiling(q[0], q[2], q[1]) if dy == 1 else
                             st.floor(q[0], q[2]) if dy == -1 else st.wall(*q))

        wall_fill(new_free)
        if slab_rows:
            # Half-step slab rows sit one below new_free's own floor and are never full-solid, so - like the
            # stair-transition row below - they need the same explicit neighbour fill; otherwise a slab at the
            # edge of the passage can leave its flanking side wall unchecked and open.
            self.free |= slab_rows
            wall_fill(slab_rows)
        if stairs:
            pairs = [(a, b) for a, b in zip(segs, segs[1:])]
            for a, b in pairs:
                if abs(b["hh"] - a["hh"]) != 2:
                    continue
                lo, hi = (a, b) if b["hh"] > a["hh"] else (b, a)
                d = (hi["c"][0] - lo["c"][0], hi["c"][1] - lo["c"][1])
                if d not in FACE:
                    continue
                # This step's row sits one block below `hi`'s own floor - a seam between the two segments'
                # carved columns that `new_free` never covered, so without this it never got the same
                # neighbour wall/ceiling/floor fill as everything else, leaving a hole beside the stairs.
                row = [(c[0], self.y0 + lo["hh"] // 2, c[1]) for c in hi["cross"]]
                for c, p in zip(hi["cross"], row):
                    if p not in self.free:
                        self.put(p, self.style(*c).stairs(FACE[d], "bottom"))
                self.free |= set(row)
                wall_fill(row)
        return new_free

    # -- decoration ---------------------------------------------------------------------------------------
    def _side(self, s):
        dx, dz = s["d"]
        px, pz = -dz, dx
        xs = [(c[0] - s["c"][0]) * px + (c[1] - s["c"][1]) * pz for c in s["cross"]]
        return px, pz, min(xs) - 1, max(xs) + 1

    def ribs(self, segs, every, lintel=True):
        for i, s in enumerate(segs):
            if not every or i % every != 2 or s.get("knuckle") or "core" in s:
                continue
            px, pz, lo, hi = self._side(s)
            wy = self.y0 + s["hh"] // 2 + (1 if s["hh"] % 2 else 0)
            st = self.style(*s["c"])
            for side in (lo, hi):
                for k in range(s["h"]):
                    q = (s["c"][0] + px * side, wy + k, s["c"][1] + pz * side)
                    if q not in self.free and self.solid_shell(q):
                        self.put(q, key(st.p["materials"]["pillar"]))
            if lintel:
                for o in range(lo, hi + 1):
                    q = (s["c"][0] + px * o, self.y0 + s["hh"] // 2 + s["h"], s["c"][1] + pz * o)
                    if q not in self.free and (self.is_rock(q) or self.solid_shell(q)):
                        self.put(q, st.pick("trim", *q, fallback="ornament"))

    def lights(self, segs, every):
        air = PALETTE["."]
        if not every:
            return
        for w in range(len(segs) // every + 1):
            # A natural hanging light (lantern/glowworm/strands - these read as living plant growth, not
            # fixtures) never lands on a perfectly periodic, dead-centre grid: each window gets a jittered
            # offset along the corridor and sideways, and is sometimes skipped outright. The embedded wall
            # sconce branch below is a built fixture, so it keeps its regular rhythm.
            i = w * every + int(h01(self.seed, "lightjit", w) * every)
            if i >= len(segs):
                continue
            s = segs[i]
            st = self.style(*s["c"])
            lp = st.p["lighting"]
            wy = self.y0 + s["hh"] // 2
            if lp.get("tone") == "cool" or w % 2:
                if h01(self.seed, "lightskip", w) < 0.15:
                    continue
                px, pz, lo, hi = self._side(s)
                lat = 0
                if hi - lo > 2:
                    lat = lo + 1 + int(h01(self.seed, "lightlat", w) * (hi - lo - 1))
                top = (s["c"][0] + px * lat, wy + s["h"] - 1, s["c"][1] + pz * lat)
                if top in self.free and self.get(top) == air and full_solid(self.get((top[0], top[1] + 1, top[2]))):
                    dangle(self.w.blocks, top, PALETTE[st.light("hanging")], self.seed, floor_gap=2,
                           free=lambda q: q in self.free and self.get(q) == air)
                continue
            px, pz, lo, hi = self._side(s)
            q = (s["c"][0] + px * hi, wy + 1, s["c"][1] + pz * hi)
            if q not in self.free and self.solid_shell(q):
                self.put(q, st.light("embedded"))

    def growth(self, scale=1.0, agricultural=False):
        air = PALETTE["."]
        for (x, y, z) in sorted(self.free):
            if self.get((x, y, z)) != air:
                continue
            st = self.style(x, z)
            above, below = (x, y + 1, z) not in self.free, (x, y - 1, z) not in self.free
            if above and not below:
                v = st.veg("hanging", x, y, z, agricultural=agricultural, scale=scale)
                if v and full_solid(self.get((x, y + 1, z))):
                    dangle(self.w.blocks, (x, y, z), PALETTE[v], self.seed, floor_gap=2,
                           free=lambda q: q in self.free and self.get(q) == air)
            elif below and not above and (x, y + 2, z) in self.free:
                edge = any((x + dx, y, z + dz) not in self.free for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                under = self.get((x, y - 1, z))
                if edge and full_solid(under):
                    v = st.veg("ground", x, y, z, agricultural=agricultural, scale=scale)
                    if v and _plantable(v, under):
                        self.put((x, y, z), v)

    def core(self, segs):
        """Central column of a spiral."""
        cs = [s for s in segs if "core" in s]
        if not cs:
            return
        cx, cz = cs[0]["core"]
        lo = self.y0 + min(s["hh"] for s in cs) // 2 - 1
        hi = self.y0 + max(s["hh"] for s in cs) // 2 + cs[0]["h"]
        st = self.style(cx, cz)
        for y in range(lo, hi + 1):
            if (cx, y, cz) not in self.free and (self.is_rock((cx, y, cz)) or self.solid_shell((cx, y, cz))):
                self.put((cx, y, cz), key(st.p["materials"]["pillar"]))

    def niches(self, segs, every, block):
        for i, s in enumerate(segs):
            if i % every != 1:
                continue
            px, pz, lo, hi = self._side(s)
            side = hi if i % 2 else lo
            wy = self.y0 + s["hh"] // 2
            q = (s["c"][0] + px * side, wy + 1, s["c"][1] + pz * side)
            if q not in self.free and self.solid_shell(q):
                self.put(q, block)

    def water(self, segs):
        """Still water channel along the far side, one block below the walkway."""
        walk = set()  # the walkway of every segment: water never goes there (corners overlap other segments' far side)
        for s in segs:
            px, pz, lo, hi = self._side(s)
            far = (s["c"][0] + px * (hi - 1), s["c"][1] + pz * (hi - 1))
            walk |= {c for c in s["cross"] if c != far}
        for s in segs:
            px, pz, lo, hi = self._side(s)
            far = hi - 1
            wy = self.y0 + s["hh"] // 2
            q = (s["c"][0] + px * far, wy - 1, s["c"][1] + pz * far)
            if (q[0], q[2]) in walk or len(s["cross"]) < 3:
                continue
            if (q[0], wy, q[2]) in self.free and s["hh"] % 2 == 0:
                self.put(q, key("minecraft:water"))
                self.put((q[0], wy - 2, q[2]), self.style(q[0], q[2]).floor(q[0], q[2]))
                for nx, nz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    n = (q[0] + nx, wy - 1, q[2] + nz)
                    if n not in self.free and self.is_rock(n):
                        self.put(n, self.style(n[0], n[2]).wall(*n))


# ---------------------------------------------------------------------------------------------------------------
# Hallway builders (culture x type)
# ---------------------------------------------------------------------------------------------------------------
def build_hallway(world, pid, kind, start, facing, length=14, hh0=0, seed=0, env_at=None, y0=1, rise_half=0):
    """Carves one hallway; returns (segments, carver). rise_half: total climb in half-blocks (negative = descend)."""
    tp = PROFILES[pid]["tunnels"]
    cv = Carver(world, pid, seed, env_at, y0)
    w0, w1 = tp["width"]
    h0, h1 = tp["height"]
    sign = 1 if rise_half >= 0 else -1
    every = max(1, length // abs(rise_half)) if rise_half else 0
    if kind in ("winding", "root_gallery", "reinforced", "buttressed", "arcade", "colonnade", "crawl", "causeway"):
        widths, meander, h = None, 0.0, h1
        if kind == "winding":
            widths, meander = [w0, w1, w1, w0, w1], tp["curvature"] * 1.2
        elif kind == "root_gallery":
            widths, meander, h = [3, 3, 2, 3], tp["curvature"], 4
        elif kind == "crawl":
            widths = [2]
        elif kind == "colonnade":
            h = h1 + 1
        elif kind == "causeway":
            widths = [3]
        segs = straight(start, facing, length, width=w1 if kind != "causeway" else 3, h=h, hh0=hh0,
                        rise_every=every, rise=sign, meander=meander, seed=seed, widths=widths)
        stairs = False
        if kind == "crawl":  # frequent single steps up and down (multilevel), net climb preserved
            for i, s in enumerate(segs):
                s["hh"] = hh0 + 2 * ((i // 3) % 2) + (s["hh"] - hh0) // 2 * 2
            stairs = True
        if kind == "reinforced" and length > 8:  # right-angle jog halfway
            mid = length // 2
            dx, dz = DIRS[facing]
            side = FACE[(-dz, dx)]
            jog = straight((segs[mid]["c"][0] - dz, segs[mid]["c"][1] + dx), side, 3, width=w1, h=h, hh0=segs[mid]["hh"])
            jog_end = jog[-1]["c"]
            tail = straight((jog_end[0] + dx, jog_end[1] + dz), facing, length - mid - 1, width=w1, h=h,
                            hh0=jog[-1]["hh"], rise_every=every, rise=sign)
            segs = segs[:mid + 1] + jog + tail
        cv.carve(segs, arch=tp.get("arch", False) and kind not in ("crawl", "causeway"), stairs=stairs)
        if kind in ("buttressed", "arcade", "colonnade"):
            cv.ribs(segs, 4 if kind != "colonnade" else 3)
        if kind == "arcade":
            for s in segs:
                p = (s["c"][0], y0 + s["hh"] // 2 - 1, s["c"][1])
                if (p[0], p[1] + 1, p[2]) in cv.free and s["hh"] % 2 == 0:
                    cv.put(p, cv.style(*s["c"]).pick("floor_accent", *s["c"]))
        if kind == "crawl":
            cv.niches(segs, 3, key("bugsbugsandmorebugs:crystal_cluster"))
        if kind == "causeway":
            cv.water(segs)
        if kind == "colonnade":
            for s in segs[1::4]:
                q = (s["c"][0], y0 + s["hh"] // 2 + s["h"] - 1, s["c"][1])
                if q in cv.free:
                    cv.put(q, key("bugsbugsandmorebugs:flowstone_curtain"))
        cv.lights(segs, tp["light_every"])
        cv.growth(scale=3.0 if kind == "root_gallery" else 1.0)
        return segs, cv
    if kind == "incline":
        width = 3 if pid == "ochre" else 2 if pid == "ash" else w1
        n = max(length, abs(rise_half) + 2)
        segs = straight(start, facing, n, width=width, h=h1, hh0=hh0, rise_every=1, rise=sign)
        top = hh0 + sign * abs(rise_half or n)
        for s in segs:  # stop climbing once the target is reached
            s["hh"] = max(min(s["hh"], max(hh0, top)), min(hh0, top))
        cv.carve(segs)
        if pid == "ochre":
            cv.ribs(segs, 4)
        cv.lights(segs, tp["light_every"])
        cv.growth()
        return segs, cv
    if kind == "stairway":
        steps = abs(rise_half or 8) // 2
        n = max(length, steps + steps // 4 + 3)
        segs = straight(start, facing, n, width=2, h=3, hh0=hh0)
        k = 0
        for i, s in enumerate(segs):  # one block per step, a landing every 5th step
            s["hh"] = hh0 + 2 * k * sign
            if i >= 1 and i % 5 != 0 and k < steps:
                k += 1
        cv.carve(segs, stairs=True)
        cv.ribs(segs, 5, lintel=False)
        cv.lights(segs, tp["light_every"])
        return segs, cv
    if kind == "spiral":
        turns = abs(rise_half or 16) / 16
        dx, dz = DIRS[facing]
        lead = straight(start, facing, 2, width=2, h=3, hh0=hh0)
        centre = (start[0] + dx * 4 - dz * 2, start[1] + dz * 4 + dx * 2)
        helix = spiral(centre, hh0=hh0, turns=turns, h=3, rise=sign)
        segs = lead + helix
        cv.carve(segs)
        cv.core(segs)
        cv.lights(segs, max(4, tp["light_every"]))
        cv.growth(scale=0.8)
        return segs, cv
    if kind == "spiral_stair":
        blocks = max(1, abs(rise_half or 8) // 2)
        segs = spiral_stair(start, facing, blocks, hh0=hh0, sign=sign)
        cv.carve(segs, stairs=True)
        cv.core(segs)
        cv.lights(segs, max(5, tp["light_every"]))
        cv.growth(scale=0.6)
        return segs, cv
    if kind == "switchback":
        segs = switchback(start, facing, total=max(6, abs(rise_half or 10)), width=2, hh0=hh0, rise=sign)
        cv.carve(segs)
        cv.ribs(segs, 4)
        cv.lights(segs, 5)
        return segs, cv
    if kind == "junction":
        segs = junction(start, hh=hh0, radius=2, h=4)
        cv.carve(segs)
        cx, cz = start
        st = cv.style(cx, cz)
        wy = y0 + hh0 // 2
        if pid == "ochre":
            for y in range(wy, wy + 4):
                cv.put((cx, y, cz), key(st.p["materials"]["pillar"]))
                cv.free.discard((cx, y, cz))
        elif pid == "ash":
            for q in ((cx - 2, wy + 1, cz), (cx + 2, wy + 1, cz)):
                cv.put(q, key("bugsbugsandmorebugs:crystal_cluster"))
            dangle(cv.w.blocks, (cx, wy + 3, cz), "bugsbugsandmorebugs:glowworm_threads", cv.seed, floor_gap=2,
                   free=lambda q: q in cv.free and cv.get(q) == PALETTE["."])
        elif pid == "umber":
            for q in ((cx - 1, wy, cz - 1), (cx + 1, wy, cz + 1), (cx, wy, cz)):
                cv.put(q, key("minecraft:moss_carpet"))
        if pid != "ash":
            cv.put((cx, wy + 4, cz), st.light("embedded"))
        cv.growth()
        return segs, cv
    raise ValueError(kind)


def district_kind(pid, district):
    """Passage type a culture uses for a district."""
    table = {
        "umber": {"public": "root_gallery", "residential": "winding", "agricultural": "root_gallery", "nursery": "winding", "old": "winding"},
        "red_clay": {"public": "buttressed", "residential": "reinforced", "agricultural": "reinforced", "nursery": "reinforced", "old": "reinforced"},
        "ochre": {"public": "colonnade", "residential": "arcade", "agricultural": "arcade", "nursery": "arcade", "old": "arcade"},
        "ash": {"public": "causeway", "residential": "crawl", "agricultural": "causeway", "nursery": "crawl", "old": "crawl"},
    }
    return table[pid][district]


def vertical_kind(pid):
    return {"umber": "incline", "red_clay": "stairway", "ochre": "switchback", "ash": "spiral"}[pid]


# ---------------------------------------------------------------------------------------------------------------
# Hallway templates (one sample of every type for every culture)
# ---------------------------------------------------------------------------------------------------------------
def hallway_templates(seed=0, profiles=PROFILE_IDS):
    from recognize import World
    from rooms import Template
    out = []
    for pid in profiles:
        for kind, note in CATALOGUE[pid].items():
            w = World(default=None)
            rise = {"incline": 8, "stairway": 8, "spiral": 12, "switchback": 10, "spiral_stair": 12}.get(kind, 0)
            start = (0, 0) if kind != "junction" else (4, 4)
            segs, cv = build_hallway(w, pid, kind, start, "east", length=14, seed=seed, rise_half=rise)
            first, last = segs[0], segs[-1]
            conns = [(first["c"][0], cv.y0 + first["hh"] // 2, first["c"][1], "west"),
                     (last["c"][0], cv.y0 + last["hh"] // 2, last["c"][1], FACE.get(last["d"], "east"))]
            from finish import finish_states, style_fill
            from rooms import mouths
            finish_states(w.blocks, style_fill(Style(pid, seed)), exempt=mouths(conns))
            inv = {v: k for k, v in PALETTE.items()}
            grid = {p: (inv.get(s) or key(s)) for p, s in w.blocks.items() if s is not None}
            t = Template(f"hallway_{kind}_{pid}", "hallway", kind, grid, conns,
                         notes=f"{PROFILES[pid]['name']}: {note}", profile=pid)
            out.append(t.normalized())
    return out
