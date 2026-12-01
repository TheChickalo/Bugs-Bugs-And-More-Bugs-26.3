"""Regional Myrmid room templates.

Every room = shared Myrmid fixtures and recognition rules + a regional *arrangement* chosen by the architecture
profile (data/bugsbugsandmorebugs/myrmid_architecture/*.json). Arrangements differ in geometry (footprint, ceiling,
terraces, mezzanines, water), furniture organisation, entrances, ornament and growth, so cultures are told apart in
plan and section, not just by material.

Templates use local coordinates: x east, y up, z south; y=0 is the main floor layer, the walkable interior starts at
y=1. Cells absent from the grid are left untouched when placed (surrounding geology).

Design rules the recognizer relies on (enforced by test_recognition.py for every profile and seed):
  doorway throats <= 3 wide, interiors >= 4 across, fixtures reachable from a walkable cell, alcoves <= 2 deep,
  free-standing pillars single-width (thin-pillar tolerance) or >= 4 apart.
"""
import math
from dataclasses import dataclass, field

from architecture import PROFILES, PROFILE_IDS, Style, h01
from blocks import PALETTE, key

ROOM_TYPES = ("scent_chamber", "nursery", "sleeping_quarters", "storeroom", "fungal_garden", "bartering_hall",
              "aphid_pasture")
VARIANTS = {"scent_chamber": ("standard", "grand")}
BASE = {  # (w, d) per variant before the culture's size factor
    ("scent_chamber", "standard"): (11, 11), ("scent_chamber", "grand"): (15, 15),
    # Nests read taller than wide: footprint pulled in to about 3/4 of the old width/depth, made up for (and then
    # some) by a much taller chamber - see the height bump in nursery() below.
    ("nursery", "standard"): (7, 8), ("nursery", "large"): (8, 9),
    ("sleeping_quarters", "standard"): (9, 10), ("sleeping_quarters", "large"): (11, 13),
    ("storeroom", "standard"): (7, 9), ("storeroom", "large"): (9, 12),
    ("fungal_garden", "standard"): (11, 13), ("fungal_garden", "large"): (15, 15),
    ("bartering_hall", "standard"): (11, 13), ("bartering_hall", "large"): (13, 16),
    ("aphid_pasture", "standard"): (13, 15), ("aphid_pasture", "large"): (17, 17),
}
FACING = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}
INWARD = {(1, 0): "W", (-1, 0): "E", (0, 1): "N", (0, -1): "S"}


@dataclass
class Template:
    name: str
    room_type: str
    variant: str
    grid: dict = field(default_factory=dict)          # (x,y,z) -> palette key
    connectors: list = field(default_factory=list)    # [(x,y,z,facing)] tunnel stub ends
    notes: str = ""
    profile: str = ""

    def bounds(self):
        xs, ys, zs = zip(*self.grid)
        return (min(xs), min(ys), min(zs)), (max(xs), max(ys), max(zs))

    def normalized(self):
        (x0, y0, z0), _ = self.bounds()
        t = Template(self.name, self.room_type, self.variant, notes=self.notes, profile=self.profile)
        t.grid = {(x - x0, y - y0, z - z0): k for (x, y, z), k in self.grid.items()}
        t.connectors = [(x - x0, y - y0, z - z0, f) for x, y, z, f in self.connectors]
        return t

    def rotated(self, quarter_turns):
        """Clockwise (seen from above) rotation by 90-degree steps; facing-dependent states rotate too."""
        k = quarter_turns % 4
        if k == 0:
            return self
        names = ["north", "east", "south", "west"]

        def rot_state_key(kk):
            st = PALETTE[kk]
            if k % 2 and ("axis=x" in st or "axis=z" in st):  # horizontal logs/pillars swap axis on quarter turns
                return key(st.replace("axis=x", "axis=#").replace("axis=z", "axis=x").replace("axis=#", "axis=z"))
            if "facing=" not in st:
                return kk
            f = st.split("facing=")[1].split(",")[0].split("]")[0]
            if f not in names:
                return kk
            return key(st.replace("facing=" + f, "facing=" + names[(names.index(f) + k) % 4]))

        def rot_pos(x, z):
            for _ in range(k):
                x, z = -z, x
            return x, z
        t = Template(self.name, self.room_type, self.variant, notes=self.notes, profile=self.profile)
        for (x, y, z), kk in self.grid.items():
            nx, nz = rot_pos(x, z)
            t.grid[(nx, y, nz)] = rot_state_key(kk)
        for x, y, z, f in self.connectors:
            nx, nz = rot_pos(x, z)
            t.connectors.append((nx, y, nz, names[(names.index(f) + k) % 4]))
        return t.normalized()


# ---------------------------------------------------------------------------------------------------------------
# Geometry
# ---------------------------------------------------------------------------------------------------------------
class Chamber:
    """Organic chamber carved from a superellipse footprint with a seeded wobble and a culture-specific ceiling."""

    def __init__(self, st, w, d, height=None, dome=None, ceiling=None, seed=0):
        g = st.geo
        self.st = st
        self.w, self.d = w, d
        self.cx, self.cz = (w - 1) / 2, (d - 1) / 2
        self.rx, self.rz = w / 2, d / 2
        p, wob = g["roundness"], g["wobble"]
        height = g["height"] if height is None else height
        dome = g["dome"] if dome is None else dome
        style = ceiling or g["ceiling"]
        self.cells, self.fy, self.deck = {}, {}, {}
        self.water, self.bridge = set(), set()
        self.fixed_out, self.doors, self.reserved = {}, [], set()
        self.steps = set()  # terrace half-steps (slabs): floor, never furniture
        ph = [h01(seed, "ph", i) * 2 * math.pi for i in range(3)]
        for x in range(w):
            for z in range(d):
                dx, dz = (x - self.cx) / self.rx, (z - self.cz) / self.rz
                ang = math.atan2(dz, dx)
                r = (abs(dx) ** p + abs(dz) ** p) ** (1 / p)
                limit = 1 + wob * (math.sin(2 * ang + ph[0]) + 0.6 * math.sin(3 * ang + ph[1])
                                   + 0.4 * math.sin(5 * ang + ph[2])) / 2
                if r <= limit * 0.999 + 0.02:
                    self.cells[(x, z)] = height + self._ceil(style, dome, dx, dz, r)
        self.style = style
        self.seed = seed
        # imperfect ceilings: shallow pockets where the earth or stone came away (never lowers headroom)
        self.rough = g.get("roughness", 0.2)
        for (x, z) in list(self.cells):
            if self.rnorm(x, z) < 0.9 and h01(seed, "cpocket", x, z) < self.rough * 0.3:
                self.cells[(x, z)] += 1

    def _ceil(self, style, dome, dx, dz, r):
        if style == "vault":  # barrel vault along the long axis
            c = abs(dx) if self.w <= self.d else abs(dz)
            return round(dome * max(0.0, 1 - c * c))
        if style == "stepped":
            return 2 if r < 0.42 else 1 if r < 0.72 else 0
        if style == "low":
            return 1 if (dome and r < 0.35) else 0
        return round(dome * max(0.0, 1 - r * r))

    # -- helpers -------------------------------------------------------------------------------------------
    def rnorm(self, x, z):
        return math.hypot((x - self.cx) / self.rx, (z - self.cz) / self.rz)

    def angle(self, x, z):
        return math.degrees(math.atan2(z - self.cz, x - self.cx)) % 360

    def perimeter(self):
        out = [c for c in self.cells if any((c[0] + dx, c[1] + dz) not in self.cells
                                            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        return sorted(out, key=lambda c: self.angle(*c))

    def at_angle(self, deg, cells=None):
        cells = cells or self.perimeter()
        return min(cells, key=lambda c: (abs((self.angle(*c) - deg + 180) % 360 - 180), -self.rnorm(*c)))

    def outward(self, c):
        if c in self.fixed_out:
            return self.fixed_out[c]
        opts = [(dx, dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (c[0] + dx, c[1] + dz) not in self.cells]
        if not opts:
            return (0, 0)
        ang = math.atan2(c[1] - self.cz, c[0] - self.cx)
        return max(opts, key=lambda o: o[0] * math.cos(ang) + o[1] * math.sin(ang))

    def level(self, c):
        """y of the walkable cell above the floor at column c."""
        return self.fy.get(c, 0) + 1

    def alcove(self, c, depth=1, height=3, width=1):
        ox, oz = self.outward(c)
        if (ox, oz) == (0, 0):
            return []
        self.fixed_out[c] = (ox, oz)
        px, pz = -oz, ox
        inner = []
        for k in range(1, depth + 1):
            for wv in range(-(width // 2), width - width // 2):
                cell = (c[0] + ox * k + px * wv, c[1] + oz * k + pz * wv)
                if cell not in self.cells:
                    self.cells[cell] = self.fy.get(c, 0) + height
                    if c in self.fy:
                        self.fy[cell] = self.fy[c]
                if k == depth:
                    inner.append(cell)
        return inner

    def doorway(self, c, width=3, length=3, height=3):
        ox, oz = self.outward(c)
        self.fixed_out[c] = (ox, oz)
        px, pz = -oz, ox
        stub = []
        for k in range(0, length + 1):
            for wv in range(-(width // 2), width - width // 2):
                cell = (c[0] + ox * k + px * wv, c[1] + oz * k + pz * wv)
                if k > 0:
                    self.cells[cell] = height
                    self.fy.pop(cell, None)
                stub.append(cell)
        # keep the approach clear of furniture and decoration
        for k in range(-2, 1):
            for wv in range(-(width // 2) - 1, width - width // 2 + 1):
                self.reserved.add((c[0] + ox * k + px * wv, c[1] + oz * k + pz * wv))
        self.reserved.update(stub)
        end = (c[0] + ox * length, 1, c[1] + oz * length)
        self.doors.append((c, (ox, oz), width, length, height))
        return (end[0], end[1], end[2], FACING[(ox, oz)])

    def terrace(self, r_from, rise=1):
        """Raise the outer ring of the floor (r >= r_from) by `rise`, keeping headroom >= 3."""
        for c in list(self.cells):
            if self.rnorm(*c) >= r_from and c not in self.reserved:
                self.fy[c] = self.fy.get(c, 0) + rise
                self.cells[c] = max(self.cells[c], self.fy[c] + 3)

    # -- realisation ---------------------------------------------------------------------------------------
    def step_cells(self):
        out = set()
        for (x, z) in self.cells:
            f = self.fy.get((x, z), 0)
            if (x, z) in self.water:
                continue
            if any(self.fy.get((x + dx, z + dz), 0) == f + 1 and (x + dx, z + dz) in self.cells
                   for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.add((x, z))
        return out

    def build(self):
        st = self.st
        shell_w = st.geo.get("shell", 1)
        grid = {}
        # headroom: three full blocks above every floor, including above a terrace half-step (no 2.5-high spots)
        for c in self.cells:
            self.cells[c] = max(self.cells[c], self.fy.get(c, 0) + 3)
        for c in self.step_cells():
            self.cells[c] = max(self.cells[c], self.fy.get(c, 0) + 4)
        for (x, z), h in self.cells.items():
            fy = self.fy.get((x, z), 0)
            for y in range(0, fy + 1):
                grid[(x, y, z)] = st.floor(x, z)
            if (x, z) in self.water:
                grid[(x, -1, z)] = st.floor(x, z)
                grid[(x, 0, z)] = st.slab("top") if (x, z) in self.bridge else key("minecraft:water")
            for y in range(fy + 1, h + 1):
                grid[(x, y, z)] = "."
            if (x, z) in self.deck:
                grid[(x, self.deck[(x, z)], z)] = st.floor(x, z)
            grid[(x, h + 1, z)] = st.ceiling(x, z, h + 1)
        shell = {}
        for (x, z), h in self.cells.items():
            for dx in range(-shell_w, shell_w + 1):
                for dz in range(-shell_w, shell_w + 1):
                    n = (x + dx, z + dz)
                    if n not in self.cells:
                        shell[n] = max(shell.get(n, 0), h)
        for (x, z), h in shell.items():
            low = -1 if any((x + dx, z + dz) in self.water for dx in (-1, 0, 1) for dz in (-1, 0, 1)) else 0
            for y in range(low, h + 2):
                grid[(x, y, z)] = st.wall(x, y, z)
        # imperfect walls: head-height notches cut back into the wall, and stone "drips" along tall ceiling edges
        for c in self.perimeter():
            if c in self.reserved or c in self.water:
                continue
            o = self.outward(c)
            if o == (0, 0):
                continue
            w = (c[0] + o[0], c[1] + o[1])
            lv, top = self.level(c), self.cells[c]
            u = h01(self.seed, "notch", *c)
            if w not in self.cells and u < self.rough * 0.35 and top >= lv + 2:
                grid[(w[0], lv + 2, w[1])] = "."
                if u < self.rough * 0.12 and top >= lv + 3:
                    grid[(w[0], lv + 3, w[1])] = "."
            elif u > 1 - self.rough * 0.4 and top - self.fy.get(c, 0) >= 5:
                grid[(c[0], top, c[1])] = st.ceiling(c[0], c[1], top)
                self.cells[c] = top - 1
        # terrace edges: a slab half-step on the lower side so the rise is walked, never jumped
        for (x, z) in self.cells:
            f = self.fy.get((x, z), 0)
            if (x, z) in self.water:
                continue
            if any(self.fy.get((x + dx, z + dz), 0) == f + 1 and (x + dx, z + dz) in self.cells
                   for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                if grid.get((x, f + 1, z)) == ".":
                    grid[(x, f + 1, z)] = st.slab("bottom")
                    self.steps.add((x, z))
        return grid


def free(grid, ch, c, y=None):
    y = ch.level(c) if y is None else y
    return grid.get((c[0], y, c[1])) == "." and c not in ch.reserved and c not in ch.steps


def put(grid, ch, c, k, dy=0):
    if c in ch.steps and dy == 0:
        return  # terrace half-steps stay walkable floor
    grid[(c[0], ch.level(c) + dy, c[1])] = k


def hang(grid, ch, c, k, longest=5):
    """Hang k from the ceiling over column c; roots, glowworm threads and curtains form seeded-length chains that
    stop at least two blocks above the floor."""
    from finish import CHAIN, LANTERNS, LANTERN_BULB, LANTERN_VINE, chain_length
    top = ch.cells[c]
    block = PALETTE[k].split("[")[0]
    n = chain_length(ch.seed, *c, longest=longest) if block in CHAIN | LANTERNS else 1
    positions = []
    for i in range(n):
        y = top - i
        if grid.get((c[0], y, c[1])) != "." or y < ch.level(c) + 2:
            break
        positions.append((c[0], y, c[1]))
    for i, pos in enumerate(positions):
        grid[pos] = key(LANTERN_BULB if i == len(positions) - 1 else LANTERN_VINE) if block in LANTERNS else k


def ring_cells(ch, rn, count, phase=0.0, cells=None):
    cells = [c for c in (cells or ch.cells) if c not in ch.reserved]
    out = []
    for i in range(count):
        a = phase + 2 * math.pi * i / count
        tx, tz = ch.cx + rn * ch.rx * math.cos(a), ch.cz + rn * ch.rz * math.sin(a)
        best = min(cells, key=lambda c: (c[0] - tx) ** 2 + (c[1] - tz) ** 2)
        if best not in out:
            out.append(best)
    return out


def perimeter_alcoves(ch, n, depth, width=1, height=3, start=0, span=360, min_gap=2):
    """n alcoves spread over [start, start+span) degrees, avoiding doorways; returns [(inner_cells, mouth, out)]."""
    per = ch.perimeter()
    out, used = [], []
    for i in range(n):
        a = start + span * (i + 0.5) / n
        c = ch.at_angle(a, per)
        if c in ch.reserved or any(abs(c[0] - u[0]) + abs(c[1] - u[1]) < min_gap + width - 1 for u in used):
            continue
        o = ch.outward(c)
        if o == (0, 0):
            continue
        inner = ch.alcove(c, depth=depth, height=height, width=width)
        if inner:
            used.append(c)
            out.append((inner, c, o))
    return out


def door_set(ch, st, angles, width=None, length=None, height=None):
    g = st.geo
    style = g["entrance"]
    width = width or {"root": 3, "recessed": 2, "arched": 3, "slot": 2}[style]
    length = length or max(3, g.get("entrance_depth", 2) + g.get("shell", 1))
    height = height or (4 if style in ("arched", "recessed") else 3)  # lintels sit above 3 clear blocks
    per = ch.perimeter()
    conns = [ch.doorway(ch.at_angle(a, per), width=width, length=length, height=height) for a in angles]
    return conns


def dress_doors(grid, ch, st):
    """Regional entrance transitions."""
    style = st.geo["entrance"]
    for (c, (ox, oz), width, length, height) in ch.doors:
        px, pz = -oz, ox
        half = width // 2
        if style == "arched":
            for s in (-half - 1, width - half):  # pillars flanking the portal, inside the room wall line
                cell = (c[0] + px * s - ox, c[1] + pz * s - oz)
                if cell in ch.cells and cell not in ch.reserved:
                    for y in range(ch.level(cell), ch.cells[cell] + 1):
                        grid[(cell[0], y, cell[1])] = key(st.p["materials"]["pillar"])
            for wv in range(-half - 1, width - half + 1):
                grid[(c[0] + ox + px * wv, height + 1, c[1] + oz + pz * wv)] = st.pick("trim", wv, 0, 0, fallback="ornament")
            for wv in (-half, width - half - 1):  # arch shoulders: upside-down stairs in the top corners
                cell = (c[0] + ox + px * wv, c[1] + oz + pz * wv)
                facing = FACING[(px, pz)] if wv < 0 else FACING[(-px, -pz)]
                grid[(cell[0], height, cell[1])] = st.stairs(facing, "top")
        elif style == "recessed":
            for k in range(1, length + 1):  # reinforced reveal, stepped angular lintel
                for wv in (-half - 1, width - half):
                    grid[(c[0] + ox * k + px * wv, 1, c[1] + oz * k + pz * wv)] = st.pick("reinforcement", k, wv, 0)
                    grid[(c[0] + ox * k + px * wv, 2, c[1] + oz * k + pz * wv)] = st.pick("reinforcement", k, wv, 1)
            for wv in range(-half, width - half):
                cell = (c[0] + ox * 1 + px * wv, c[1] + oz * 1 + pz * wv)
                grid[(cell[0], height, cell[1])] = st.stairs(FACING[(ox, oz)], "top")
                grid[(cell[0], height + 1, cell[1])] = st.pick("trim", wv, 9, 0, fallback="ornament")
        elif style == "root":
            for k in range(1, length + 1):
                for wv in range(-half, width - half):
                    cell = (c[0] + ox * k + px * wv, c[1] + oz * k + pz * wv)
                    if h01(st.seed, "rootdoor", cell) < 0.55:
                        grid[(cell[0], height, cell[1])] = key("bugsbugsandmorebugs:cave_root_strands")
                    if h01(st.seed, "rootmoss", cell) < 0.4:
                        grid[(cell[0], 1, cell[1])] = key("minecraft:moss_carpet")
        elif style == "slot":
            for wv in (-half - 1, width - half):  # crystal niches flanking the slot
                cell = (c[0] + ox * 2 + px * wv, c[1] + oz * 2 + pz * wv)
                grid[(cell[0], 2, cell[1])] = key("bugsbugsandmorebugs:crystal_cluster")
                grid[(cell[0], 1, cell[1])] = st.pick("wall_base", 0, 0, 0)


def lights(grid, ch, st, spacing=None, agricultural=False, bright=1.0):
    """Culture lighting: embedded amber niches, hung bulbs or glowworms, accents — never over a walkable approach."""
    lp = st.p["lighting"]
    spacing = max(3, int((spacing or lp.get("spacing", 6)) / bright))
    cells = sorted(ch.cells, key=lambda c: (c[0], c[1]))
    for c in cells:
        if (c[0] * 7 + c[1] * 13 + st.seed) % (spacing * spacing // 2 + 1):
            continue
        h = ch.cells[c]
        if grid.get((c[0], h, c[1])) != "." or h - ch.level(c) < 3:
            continue
        hang(grid, ch, c, st.light("hanging"))
    # embedded lights in the wall at shoulder height, every `spacing` perimeter cells
    for i, c in enumerate(ch.perimeter()):
        if i % spacing or c in ch.reserved:
            continue
        o = ch.outward(c)
        if o == (0, 0) or not st.embedded_ok(*c):
            continue
        w = (c[0] + o[0], c[1] + o[1])
        if w in ch.cells:
            continue
        y = ch.level(c) + 1
        if lp.get("tone") == "cool":
            grid[(w[0], y, w[1])] = "."  # recessed crystal niche
            grid[(w[0], y - 1, w[1])] = st.pick("wall_base", *w)
            grid[(w[0], y, w[1])] = st.light("niche")
        else:
            grid[(w[0], y, w[1])] = st.light("embedded")


def growth(grid, ch, st, agricultural=False, scale=1.0):
    for c, h in ch.cells.items():
        top = (c[0], h, c[1])
        if grid.get(top) == "." and h - ch.level(c) >= 3:
            v = st.veg("hanging", *c, agricultural=agricultural, scale=scale)
            if v:
                hang(grid, ch, c, v)
        floor = (c[0], ch.level(c), c[1])
        if grid.get(floor) == "." and c not in ch.reserved and c not in ch.water:
            v = st.veg("ground", *c, agricultural=agricultural, scale=scale)
            if v:
                grid[floor] = v


def accent_floor(grid, ch, st, pred):
    for c in ch.cells:
        if pred(c) and c not in ch.water:
            grid[(c[0], ch.fy.get(c, 0), c[1])] = st.pick("floor_accent", c[0], 0, c[1], fallback="floor")


def pillar_column(grid, ch, st, c, cap=True):
    for y in range(ch.level(c), ch.cells[c] + 1):
        grid[(c[0], y, c[1])] = key(st.p["materials"]["pillar"])
    if cap:
        grid[(c[0], ch.cells[c], c[1])] = st.pick("trim", *c, fallback="ornament")


def walkable_at(grid, p):
    """Grid-level standing place next to furniture: open floor (air or a carpet) with headroom and solid support.
    Stricter than the recognizer's walkable test on purpose: decorative low blocks (crystal clusters, slabs) do not
    count, so a fixture is never left reachable only across decoration."""
    from blocks import collision
    k = grid.get(p)
    if k is None or collision(PALETTE[k]) > 0.07:
        return False
    above = grid.get((p[0], p[1] + 1, p[2]))
    below = grid.get((p[0], p[1] - 1, p[2]))
    return (above is not None and collision(PALETTE[above]) == 0
            and below is not None and 0.5 < collision(PALETTE[below]) <= 1.0)


def ensure_access(grid, ch, keys, replace="."):
    """Fixtures (palette keys in `keys`) with no walkable side are replaced — decoration never blocks furniture."""
    changed = True
    while changed:
        changed = False
        for p, k in list(grid.items()):
            if k not in keys:
                continue
            x, y, z = p
            if not any(walkable_at(grid, (x + dx, y + dy, z + dz)) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                       for dy in (0, -1)):
                grid[p] = replace
                changed = True


def water_channel(ch, cells, bridges_every=4):
    for i, c in enumerate(sorted(cells)):
        ch.water.add(c)
        if i % bridges_every == 0:
            ch.bridge.add(c)


# ---------------------------------------------------------------------------------------------------------------
# Fixtures
# ---------------------------------------------------------------------------------------------------------------
def bed(o):
    return "n" + INWARD.get(o, "N")


def crate(o):
    return "c" + INWARD.get(o, "N")


GOODS = ("1", "2", "3")
STAGES = "fgfhjfgf"


def dims(room, variant, st, seed):
    w, d = BASE[(room, variant)]
    s = st.geo["size"] * st.p["rooms"].get(room, {}).get("size", 1.0)
    jw = round((h01(seed, room, variant, "w") - 0.5) * 2)
    jd = round((h01(seed, room, variant, "d") - 0.5) * 2)
    return max(7, round(w * s) + jw), max(7, round(d * s) + jd)


# ---------------------------------------------------------------------------------------------------------------
# Arrangements (room x culture)
# ---------------------------------------------------------------------------------------------------------------
def scent_chamber(st, variant, seed):
    arr = st.p["rooms"]["scent_chamber"]["arrangement"]
    grand = variant == "grand"
    w, d = dims("scent_chamber", variant, st, seed)
    w = d = max(w, d) | 1  # odd and square-ish so the Scentstone has a true centre
    extra = 1 if grand else 0
    ch = Chamber(st, w, d, height=st.geo["height"] + extra, seed=seed)
    rot = h01(seed, "scent_rot") * 40 - 20
    angles = {"root_hall": (80, 200, 320), "monumental": (90, 270), "vaulted_sanctuary": (0, 90, 180, 270),
              "crystal_hall": (90, 230, 330)}[arr]
    if grand and len(angles) < 4:
        for cand in (0, 180, 45, 135, 225, 315):
            if all(abs((cand - a + 180) % 360 - 180) >= 60 for a in angles):
                angles = angles + (cand,)
                break
    if arr == "vaulted_sanctuary":
        ch.terrace(0.78)
    conns = door_set(ch, st, [a + rot for a in angles])
    cx, cz = int(ch.cx), int(ch.cz)
    ch.reserved.update({(cx + dx, cz + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)})
    if arr == "crystal_hall":  # stillwater arc along the far wall, bridged
        water_channel(ch, [c for c in ch.cells if ch.rnorm(*c) > 0.78 and ch.angle(*c) < 160 and c not in ch.reserved], 3)
    grid = ch.build()
    accent_floor(grid, ch, st, lambda c: math.hypot(c[0] - cx, c[1] - cz) < (2.6 if not grand else 3.6)
                 or (arr != "root_hall" and (c[0] == cx or c[1] == cz) and ch.rnorm(*c) < 0.7))
    if arr == "monumental":  # engaged pillars stepping around the walls
        for i, c in enumerate(ch.perimeter()):
            if i % 4 == 0 and c not in ch.reserved:
                pillar_column(grid, ch, st, c)
    elif arr == "vaulted_sanctuary":  # free colonnade ring (single-width pillars) and flowstone curtains
        for c in ring_cells(ch, 0.5, 8 if grand else 6, phase=math.pi / 8):
            if c not in ch.reserved:
                pillar_column(grid, ch, st, c)
        for c in ch.cells:
            top = (c[0], ch.cells[c], c[1])
            if grid.get(top) == "." and ch.rnorm(*c) < 0.75 and h01(seed, "curtain", c) < 0.12:
                grid[top] = key("bugsbugsandmorebugs:flowstone_curtain")
    elif arr == "root_hall":  # moss ring around the stone, roots overhead (growth below)
        for c in ch.cells:
            if 2.5 < math.hypot(c[0] - cx, c[1] - cz) < 4.0 and c not in ch.reserved:
                grid[(c[0], 1, c[1])] = key("minecraft:moss_carpet")
    elif arr == "crystal_hall":
        for c in ch.perimeter():
            if h01(seed, "crys", c) < 0.3 and c not in ch.reserved and c not in ch.water:
                put(grid, ch, c, key("bugsbugsandmorebugs:crystal_cluster"))
    lights(grid, ch, st, bright=1.2)
    growth(grid, ch, st, scale=2.5 if arr == "root_hall" else 1.0)
    dress_doors(grid, ch, st)
    grid[(cx, 1, cz)] = "@"
    return grid, conns, {
        "root_hall": "Root-covered communal hall: domed earth, hanging roots and moss around the Scentstone, root-framed entrances.",
        "monumental": "Reinforced monumental chamber: thick rhyolite walls, stepped ceiling, ring of engaged pillars, deep recessed portals.",
        "vaulted_sanctuary": "Ornate vaulted sanctuary: barrel vault with flowstone curtains, terrace ring, free colonnade, mosaic cross and medallion.",
        "crystal_hall": "Crystal-lined hall: low schist vault, crystal clusters along the walls, bridged stillwater arc, glowworm light.",
    }[arr]


def nursery(st, variant, seed):
    arr = st.p["rooms"]["nursery"]["arrangement"]
    large = variant == "large"
    w, d = dims("nursery", variant, st, seed)
    # Narrower than the old footprint (see BASE above) but noticeably taller: a nest reads as a vertical shaft of
    # brood cells, not a wide flat room.
    tall = 6 if arr == "low_sheltered" else 8
    ch = Chamber(st, w, d, height=tall, dome=0,
                 ceiling="low" if arr != "stone_niches" else "dome", seed=seed)
    conns = door_set(ch, st, [90 + h01(seed, "nd") * 20 - 10])
    n = 8 if large else 6
    depth = {"mossy_alcoves": 1, "insulated_compartments": 2, "stone_niches": 1, "low_sheltered": 2}[arr]
    alc = perimeter_alcoves(ch, n, depth, height=min(5, tall - 2), start=135 + h01(seed, "na") * 20, span=270)
    grid = ch.build()
    for inner, mouth, o in alc:
        for cell in inner:
            put(grid, ch, cell, "o")
        if arr == "mossy_alcoves":
            put(grid, ch, mouth, key("minecraft:moss_carpet"))
        elif arr == "insulated_compartments":  # clay-lined compartment walls
            px, pz = -o[1], o[0]
            for cell in inner:
                for s in (-1, 1):
                    side = (cell[0] + px * s, cell[1] + pz * s)
                    if side not in ch.cells:
                        for y in (1, 2):
                            grid[(side[0], y, side[1])] = st.pick("lining", *side, fallback="wall")
        elif arr == "stone_niches":  # arched niche: trim above the opening
            grid[(mouth[0] + o[0], ch.cells.get(inner[0], 3) + 1, mouth[1] + o[1])] = st.pick("trim", *mouth, fallback="ornament")
    door_c, (ox, oz) = ch.doors[0][0], ch.doors[0][1]
    for s in (-2, 2):  # supplies by the door (auxiliary fixtures of the nursery)
        c = (door_c[0] - ox + (-oz) * s, door_c[1] - oz + ox * s)
        if c in ch.cells and grid.get((c[0], 1, c[1])) == "." and (c[0] - ox, c[1] - oz) in ch.cells:
            grid[(c[0], 1, c[1])] = crate((ox, oz))
    lights(grid, ch, st, bright=0.6)
    if arr == "mossy_alcoves":
        growth(grid, ch, st, scale=1.5)
    dress_doors(grid, ch, st)
    return grid, conns, {
        "mossy_alcoves": "Soft mossy alcoves: brood bedding in rounded earth recesses, moss at every nurse's standing place.",
        "insulated_compartments": "Insulated compartments: two-deep clay-lined brood cells behind a reinforced recessed door, amber light.",
        "stone_niches": "Carved stone niches: limestone brood niches with chiseled lintels around a domed room.",
        "low_sheltered": "Sheltered low chamber: flat low ceiling, deep recesses, minimal cool light.",
    }[arr]


def sleeping_quarters(st, variant, seed):
    arr = st.p["rooms"]["sleeping_quarters"]["arrangement"]
    large = variant == "large"
    w, d = dims("sleeping_quarters", variant, st, seed)
    deck_y = 4
    if arr == "stacked":
        w, d = max(w, 9), max(d, 11)
        ch = Chamber(st, w, d, height=7, dome=0, ceiling="low", seed=seed)
    elif arr == "terraced_alcoves":
        ch = Chamber(st, w, d, height=st.geo["height"], seed=seed)
        ch.terrace(0.7)
    else:
        ch = Chamber(st, w, d, height=3 if arr == "compact_dorm" else 4, seed=seed)
    conns = door_set(ch, st, [90 + h01(seed, "sd") * 20 - 10])
    beds = []
    cut = None
    if arr == "bedding_circles":  # beds in a ring facing the centre, a second ring in the large variant
        for c in ring_cells(ch, 0.55, 8 if large else 6, phase=h01(seed, "bc") * math.pi):
            beds.append((c, None))
        if large:
            for c in ring_cells(ch, 0.2, 3, phase=0.3):
                beds.append((c, None))
    elif arr == "compact_dorm":
        xs = sorted({c[0] for c in ch.cells})
        for z in sorted({c[1] for c in ch.cells}):
            for x in ((xs[1], xs[-2]) if len(xs) > 4 else ()):
                c = (x, z)
                if c in ch.cells and c not in ch.reserved and z % 2 == 0:
                    beds.append((c, (1 if x == xs[-2] else -1, 0)))
    elif arr == "terraced_alcoves":
        for inner, mouth, o in perimeter_alcoves(ch, 10 if large else 6, 1, height=3, start=135, span=270):
            beds += [(cell, o) for cell in inner]
    elif arr == "stacked":  # mezzanine deck over the west part of the room
        xs = sorted({c[0] for c in ch.cells})
        cut = xs[0] + (xs[-1] - xs[0]) // 2 - 1
        for c in ch.cells:
            if c[0] <= cut and c not in ch.reserved:
                ch.deck[c] = deck_y
    grid = ch.build()
    if arr == "stacked":
        deck_cells = sorted(ch.deck)
        x_min = min(x for x, _ in deck_cells)
        zs = sorted({z for _, z in ch.cells})
        for c in deck_cells:
            if c[0] == x_min + 1 and c[1] % 2 == 0 and (c[0] - 1, c[1]) in ch.deck:
                grid[(c[0], deck_y + 1, c[1])] = bed((-1, 0))
            if c[0] == x_min + 1 and c[1] % 2 == 1 and (c[0] + 1, c[1]) in ch.cells:
                grid[(c[0], 1, c[1])] = bed((-1, 0))
        # slab ramp along the north wall from the lower floor up to the deck (half a block per step)
        zr = zs[1] if len(zs) > 2 else zs[0]
        run = sorted([c for c in ch.cells if c[1] == zr and c[0] > cut], key=lambda c: -c[0])
        rise = 0.0
        for c in run[:2 * deck_y]:
            rise += 0.5
            full = int(rise)
            for y in range(1, full + 1):
                grid[(c[0], y, c[1])] = st.floor(*c)
            if rise - full:
                grid[(c[0], full + 1, c[1])] = st.slab("bottom")
            ch.reserved.add(c)
        for c in [c for c in ch.cells if c[0] > cut + 1 and c[1] == zs[-2] and c not in ch.reserved]:
            if h01(seed, "lb", c) < 0.6 and grid.get((c[0], 1, c[1])) == ".":
                grid[(c[0], 1, c[1])] = bed((0, 1))
    for c, o in beds:
        if c in ch.reserved:
            continue
        if o is None:
            dx, dz = c[0] - ch.cx, c[1] - ch.cz
            o = (1 if dx > 0 else -1, 0) if abs(dx) > abs(dz) else (0, 1 if dz > 0 else -1)
        put(grid, ch, c, bed(o))
    lights(grid, ch, st, bright=0.7)
    growth(grid, ch, st, scale=1.0 if arr == "bedding_circles" else 0.5)
    dress_doors(grid, ch, st)
    return grid, conns, {
        "bedding_circles": "Communal bedding circles: nest bedding in a ring around a mossy hearth, rounded earth room.",
        "compact_dorm": "Compact dormitory: rows of bedding along thick reinforced walls under a low stepped ceiling.",
        "terraced_alcoves": "Terraced sleeping alcoves: a raised terrace ring with bedding in carved alcoves above a sunken commons.",
        "stacked": "Stacked residential chamber: a mezzanine deck of bedding over a lower sleeping floor, joined by a slab ramp.",
    }[arr]


def storeroom(st, variant, seed):
    arr = st.p["rooms"]["storeroom"]["arrangement"]
    large = variant == "large"
    w, d = dims("storeroom", variant, st, seed)
    if arr == "pillared_gallery":
        w, d = max(w, 9), max(d, 12)
    ch = Chamber(st, w, d, height=4, dome=0 if arr != "pillared_gallery" else 2,
                 ceiling="vault" if arr == "pillared_gallery" else None, seed=seed)
    conns = door_set(ch, st, [90 + h01(seed, "stdoor") * 16 - 8])
    crates = []
    if arr == "supply_vaults":
        for inner, mouth, o in perimeter_alcoves(ch, 5 if large else 3, 2, width=3, height=3, start=150, span=240, min_gap=4):
            crates += [(cell, o) for cell in inner]
    elif arr == "compact_niches":
        for inner, mouth, o in perimeter_alcoves(ch, 9 if large else 6, 2, height=3, start=140, span=260):
            crates += [(cell, o) for cell in inner]
    else:
        for inner, mouth, o in perimeter_alcoves(ch, 10 if large else 7, 1, height=3, start=135, span=270,
                                                 min_gap=2 if arr == "earthen_recesses" else 3):
            crates += [(cell, o) for cell in inner]
    grid = ch.build()
    for c, o in crates:
        put(grid, ch, c, crate(o))
    if arr == "pillared_gallery":  # two rows of single-width pillars down the gallery, 3 apart
        cx = int(ch.cx)
        for z in sorted({c[1] for c in ch.cells}):
            if (z - int(ch.cz)) % 3 == 0:
                for x in (cx - 2, cx + 2):
                    c = (x, z)
                    if c in ch.cells and c not in ch.reserved and ch.rnorm(*c) < 0.8:
                        pillar_column(grid, ch, st, c)
        accent_floor(grid, ch, st, lambda c: abs(c[0] - cx) == 0)
    lights(grid, ch, st)
    growth(grid, ch, st, scale=0.6)
    dress_doors(grid, ch, st)
    return grid, conns, {
        "earthen_recesses": "Earthen storage recesses: crates tucked into irregular earth recesses around a rounded room.",
        "supply_vaults": "Reinforced supply vaults: three-wide, two-deep vault bays of crates behind thick walls.",
        "pillared_gallery": "Pillared storage gallery: a vaulted gallery with two colonnades and crates between the bays.",
        "compact_niches": "Compact storage niches: deep one-crate niches in a small low schist room.",
    }[arr]


def fungal_garden(st, variant, seed):
    arr = st.p["rooms"]["fungal_garden"]["arrangement"]
    large = variant == "large"
    w, d = dims("fungal_garden", variant, st, seed)
    ch = Chamber(st, w, d, height=st.geo["height"] + (1 if arr != "protected_bays" else 0), seed=seed)
    if arr == "terraced_beds":
        ch.terrace(0.62)
    conns = door_set(ch, st, [90] + ([300] if large else []))
    cx, cz = int(ch.cx), int(ch.cz)
    beds = []
    if arr == "organic_groves":
        islands = [(-3, -3, 2, 3), (1, -4, 2, 2), (2, 0, 2, 3), (-3, 1, 2, 2), (-1, 4, 3, 1)]
        if large:
            islands += [(-6, -1, 2, 2), (5, -3, 2, 2), (4, 4, 2, 1)]
        jitter = round(h01(seed, "fg") * 2 - 1)
        for ix, iz, iw, idp in islands:
            for a in range(iw):
                for b in range(idp):
                    beds.append((cx + ix + a + jitter, cz + iz + b))
    elif arr == "protected_bays":
        for inner, mouth, o in perimeter_alcoves(ch, 5 if large else 3, 2, width=3, height=3, start=150, span=240, min_gap=4):
            beds += inner
    elif arr == "terraced_beds":
        for c in ch.cells:
            r = ch.rnorm(*c)
            if (0.66 < r < 0.74 or 0.30 < r < 0.38) and c not in ch.reserved:
                beds.append(c)
    elif arr == "luminous_beds":
        for i in range(-cx, cx + 1):
            for j in range(-cz, cz + 1):
                if (i % 4 in (1, 2)) and (j % 5 in (1, 2, 3)):
                    beds.append((cx + i, cz + j))
        water_channel(ch, [c for c in ch.cells if (c[0] - cx) % 4 == 0 and abs(c[1] - cz) <= 2 and c not in ch.reserved], 2)
    grid = ch.build()
    for i, c in enumerate(beds):
        if c in ch.cells and c not in ch.reserved and c not in ch.water and free(grid, ch, c):
            put(grid, ch, c, STAGES[(i + seed) % len(STAGES)])
    ensure_access(grid, ch, set(STAGES))
    lights(grid, ch, st, agricultural=True)
    growth(grid, ch, st, agricultural=True, scale=2.0)
    dress_doors(grid, ch, st)
    return grid, conns, {
        "organic_groves": "Organic fungal groves: irregular two-wide islands of fungal beds under roots and moss.",
        "protected_bays": "Protected cultivation chamber: fungal beds sheltered in reinforced bays, a clear central floor.",
        "terraced_beds": "Terraced cultivation: rings of fungal beds on a raised terrace and around a sunken centre.",
        "luminous_beds": "Bioluminescent garden: raised bed strips between bridged water channels under glowworms.",
    }[arr]


def bartering_hall(st, variant, seed):
    arr = st.p["rooms"]["bartering_hall"]["arrangement"]
    large = variant == "large"
    w, d = dims("bartering_hall", variant, st, seed)
    if arr == "grand_bazaar":
        w, d = max(w, 13), max(d, 15)
    ch = Chamber(st, w, d, height=st.geo["height"] + (1 if arr == "grand_bazaar" else 0), seed=seed)
    conns = door_set(ch, st, [90, 270])
    cx, cz = int(ch.cx), int(ch.cz)
    mats = []
    if arr == "informal_clusters":
        n = 4 if large else 3
        for k in range(n):
            a = 2 * math.pi * (k + h01(seed, "ic", k) * 0.4) / n
            ox, oz = round(cx + 0.45 * ch.rx * math.cos(a)), round(cz + 0.45 * ch.rz * math.sin(a))
            for dx, dz, g in ((0, 0, "t"), (1, 0, "1"), (0, 1, "2"), (1, 1, "3")):
                mats.append(((ox + dx, oz + dz), g))
    else:
        depth = 2 if arr != "grand_bazaar" else 1
        width = 1 if arr != "grand_bazaar" else 3
        for i, (inner, mouth, o) in enumerate(perimeter_alcoves(ch, 8 if large else 6, depth, width=width,
                                                                 height=3 if arr != "grand_bazaar" else 4,
                                                                 start=120, span=300, min_gap=3)):
            mats.append((inner[len(inner) // 2], GOODS[i % 3]))
            mats.append((mouth, "t"))
    grid = ch.build()
    for c, g in mats:
        if c in ch.cells and c not in ch.reserved and free(grid, ch, c):
            put(grid, ch, c, g)
    if arr == "grand_bazaar":
        for z in sorted({c[1] for c in ch.cells}):
            if (z - cz) % 3 == 0:
                for x in (cx - 3, cx + 3):
                    c = (x, z)
                    if c in ch.cells and c not in ch.reserved and ch.rnorm(*c) < 0.85 and free(grid, ch, c):
                        pillar_column(grid, ch, st, c)
        accent_floor(grid, ch, st, lambda c: abs(c[0] - cx) <= 1)
        for dz in (-1, 1):
            put(grid, ch, (cx, cz + dz), "3" if dz < 0 else "1")
    elif arr == "trading_court":
        accent_floor(grid, ch, st, lambda c: abs(c[0] - cx) + abs(c[1] - cz) <= 2)
    lights(grid, ch, st, bright=1.5)
    growth(grid, ch, st, scale=0.8)
    dress_doors(grid, ch, st)
    return grid, conns, {
        "informal_clusters": "Informal communal marketplace: small clusters of mats around open earth, no stalls.",
        "trading_court": "Compact trading court: deep one-wide trade recesses around a reinforced court.",
        "grand_bazaar": "Grand decorated bazaar: vaulted hall, colonnades, mosaic processional and three-wide stalls.",
        "recessed_stalls": "Intimate recessed stalls: two-deep stalls cut into a low schist hall.",
    }[arr]


def aphid_pasture(st, variant, seed):
    arr = st.p["rooms"]["aphid_pasture"]["arrangement"]
    large = variant == "large"
    w, d = dims("aphid_pasture", variant, st, seed)
    w, d = max(w, 13), max(d, 13)
    ch = Chamber(st, w, d, height=max(4, st.geo["height"]) + (1 if arr != "enclosed_fields" else 0), seed=seed)
    conns = door_set(ch, st, [90], width=2)
    if arr == "stepped_garden":
        ch.terrace(0.55)
        ch.terrace(0.8)
    station = ch.at_angle(0)
    so = ch.outward(station)
    st_cells = ch.alcove(station, depth=2, height=3, width=3)
    cx, cz = int(ch.cx), int(ch.cz)
    if arr == "sheltered_garden":
        water_channel(ch, [c for c in ch.cells if c[1] == cz and abs(c[0] - cx) < ch.rx * 0.7
                           and c not in ch.reserved], 3)
    grid = ch.build()

    def plant(c, k_hedge=None):
        y = ch.level(c)
        grid[(c[0], y - 1, c[1])] = key("bugsbugsandmorebugs:loam")
        grid[(c[0], y, c[1])] = k_hedge or (("z" if (c[0] + c[1]) % 4 == 0 else "z2") if (c[0] + c[1]) % 2 == 0 else "w")

    patches = {
        "root_meadow": [(-3, -3, 2), (3, -2, 2), (-2, 3, 2)] + ([(4, 3, 2), (0, 0, 1)] if large else []),
        "enclosed_fields": [(-3, -3, 2), (3, -3, 2), (-3, 3, 2), (3, 3, 2)],
        "stepped_garden": [],
        "sheltered_garden": [(-3, -3, 2), (3, -3, 2), (-3, 3, 2), (3, 3, 2)],
    }[arr]
    for i, (px, pz, rad) in enumerate(patches):
        for x in range(-rad, rad + 1):
            for z in range(-rad, rad + 1):
                c = (cx + px + x, cz + pz + z)
                if c not in ch.cells or c in ch.reserved or c in ch.water or ch.rnorm(*c) > 0.85:
                    continue
                if arr != "enclosed_fields" and math.hypot(x, z) > rad + 0.3:
                    continue
                edge = (max(abs(x), abs(z)) == rad) if arr == "enclosed_fields" else (math.hypot(x, z) > rad - 0.7)
                gap = (x == 0 and z == rad)
                if edge and not gap:
                    plant(c, "a" if (x + z + i) % 3 else "A")
                elif not edge:
                    plant(c)
    if arr == "stepped_garden":
        for c in ch.cells:  # planting strips along the front of each terrace step, a hedge ring around the lawn
            r = ch.rnorm(*c)
            if c in ch.reserved:
                continue
            if (0.58 < r < 0.66 or 0.83 < r < 0.9) and h01(seed, "sg", c) < 0.7:
                plant(c)
            elif 0.36 < r < 0.42 and h01(seed, "sgh", c) < 0.6:
                plant(c, "a")
    ensure_access(grid, ch, {"a", "A"}, replace="w")
    for i, c in enumerate(st_cells):
        put(grid, ch, c, "H" if i == 1 else crate(so))
    grid[(station[0] + 3 * so[0], ch.level(station) + 1, station[1] + 3 * so[1])] = st.light("embedded")
    lights(grid, ch, st, agricultural=True)
    growth(grid, ch, st, agricultural=True, scale=2.5 if arr == "root_meadow" else 1.0)
    dress_doors(grid, ch, st)
    return grid, conns, {
        "root_meadow": "Root-filled underground meadow: moss and loam ground, hedged flower islands, roots overhead, trough station.",
        "enclosed_fields": "Enclosed agricultural chamber: square hedged fields on a reinforced floor, amber light, trough station.",
        "stepped_garden": "Stepped botanical garden: two terrace rings planted along each step around a central lawn.",
        "sheltered_garden": "Sheltered bioluminescent garden: hedged islands beside a bridged water channel under glowworms.",
    }[arr]


BUILDERS = {"scent_chamber": scent_chamber, "nursery": nursery, "sleeping_quarters": sleeping_quarters,
            "storeroom": storeroom, "fungal_garden": fungal_garden, "bartering_hall": bartering_hall,
            "aphid_pasture": aphid_pasture}


def clear_access(grid):
    """Final pass: a fixture whose every side is blocked by low decoration gets that decoration cleared."""
    from blocks import collision
    from recognize import fixture_type
    for p, k in list(grid.items()):
        if not fixture_type(PALETTE[k]):
            continue
        x, y, z = p
        sides = [(x + dx, y, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        if any(walkable_at(grid, (q[0], q[1] + dy, q[2])) for q in sides for dy in (0, -1)):
            continue
        for q in sides:
            kq = grid.get(q)
            if kq is not None and 0.07 < collision(PALETTE[kq]) <= 0.5 and not fixture_type(PALETTE[kq]) \
                    and walkable_at({**grid, q: "."}, q):
                grid[q] = "."
                break


def mouths(conns, half_width=2, height=4):
    """Cells just outside each doorway: never sealed (that is where the tunnel continues)."""
    out = set()
    step = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
    for x, y, z, f in conns:
        dx, dz = step[f]
        px, pz = -dz, dx
        for k in (1, 2):
            for wv in range(-half_width, half_width + 1):
                for dy in range(-1, height + 1):
                    out.add((x + dx * k + px * wv, y + dy, z + dz * k + pz * wv))
    return frozenset(out)


def build(room, variant, pid, seed=0, environment=None, env_strength=0.0):
    st = Style(pid, seed, environment, env_strength)
    grid, conns, notes = BUILDERS[room](st, variant, seed)
    clear_access(grid)
    from finish import finish_grid
    finish_grid(grid, st, exempt=mouths(conns))
    clear_access(grid)
    name = f"{room}_{variant}_{pid}" if seed == 0 else f"{room}_{variant}_{pid}_s{seed}"
    t = Template(name, room, variant, grid, conns, notes=f"{PROFILES[pid]['name']}: {notes}", profile=pid)
    return t.normalized()


def variants(room):
    return VARIANTS.get(room, ("standard", "large"))


def room_templates(seed=0, profiles=PROFILE_IDS):
    return [build(room, v, pid, seed) for pid in profiles for room in ROOM_TYPES for v in variants(room)]


def all_templates(seed=0, profiles=PROFILE_IDS):
    import tunnels
    return room_templates(seed, profiles) + tunnels.hallway_templates(seed, profiles)
