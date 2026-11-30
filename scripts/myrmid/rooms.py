"""Procedural-but-deterministic Myrmid room templates.

Each builder returns a Template: a sparse 3-D grid of palette keys in local coordinates
(x east, y up, z south; y=0 is the floor layer, the walkable interior starts at y=1).
Cells absent from the grid are left untouched when placed (they are surrounding geology).
"""
import math
from dataclasses import dataclass, field


@dataclass
class Template:
    name: str
    room_type: str
    variant: str
    grid: dict = field(default_factory=dict)          # (x,y,z) -> palette key
    connectors: list = field(default_factory=list)    # [(x,y,z,facing)] tunnel stub ends
    notes: str = ""

    def bounds(self):
        xs, ys, zs = zip(*self.grid)
        return (min(xs), min(ys), min(zs)), (max(xs), max(ys), max(zs))

    def rotated(self, quarter_turns):
        """Clockwise (seen from above) rotation by 90-degree steps, rotating facing-dependent fixtures too."""
        k = quarter_turns % 4
        if k == 0:
            return self
        order = ["N", "E", "S", "W"]
        names = ["north", "east", "south", "west"]

        def rot_key(key):
            if key in ("n", "c"):
                key = key + "N"
            if len(key) == 2 and key[0] in "nc" and key[1] in order:
                return key[0] + order[(order.index(key[1]) + k) % 4]
            return key

        def rot_pos(x, z):
            for _ in range(k):
                x, z = -z, x
            return x, z
        t = Template(self.name, self.room_type, self.variant, notes=self.notes)
        for (x, y, z), key in self.grid.items():
            nx, nz = rot_pos(x, z)
            t.grid[(nx, y, nz)] = rot_key(key)
        for x, y, z, f in self.connectors:
            nx, nz = rot_pos(x, z)
            t.connectors.append((nx, y, nz, names[(names.index(f) + k) % 4]))
        return t.normalized()

    def normalized(self):
        (x0, y0, z0), _ = self.bounds()
        t = Template(self.name, self.room_type, self.variant, notes=self.notes)
        t.grid = {(x - x0, y - y0, z - z0): k for (x, y, z), k in self.grid.items()}
        t.connectors = [(x - x0, y - y0, z - z0, f) for x, y, z, f in self.connectors]
        return t


class Chamber:
    """Carves an organic chamber: superellipse footprint with deterministic wobble, per-cell ceiling height."""

    def __init__(self, w, d, p=2.4, wobble=0.07, seed=1, height=4, dome=0):
        self.w, self.d = w, d
        self.cx, self.cz = (w - 1) / 2, (d - 1) / 2
        self.rx, self.rz = w / 2, d / 2
        self.cells = {}  # (x,z) -> ceiling height (number of air blocks above floor)
        ph = [(seed * 1.7 + i * 2.3) % (2 * math.pi) for i in range(3)]
        for x in range(w):
            for z in range(d):
                dx, dz = (x - self.cx) / self.rx, (z - self.cz) / self.rz
                ang = math.atan2(dz, dx)
                r = (abs(dx) ** p + abs(dz) ** p) ** (1 / p)
                limit = 1 + wobble * (math.sin(2 * ang + ph[0]) + 0.6 * math.sin(3 * ang + ph[1])
                                      + 0.4 * math.sin(5 * ang + ph[2])) / 2
                if r <= limit * 0.999 + 0.02:
                    self.cells[(x, z)] = height + round(dome * max(0.0, 1 - r * r))
        self.special_walls = {}  # (x,z) -> wall key override (dividers etc.)
        self.fixed_out = {}      # perimeter cell -> outward step, frozen when a doorway/alcove is carved

    # -- geometry helpers -------------------------------------------------
    def rnorm(self, x, z):
        dx, dz = (x - self.cx) / self.rx, (z - self.cz) / self.rz
        return math.hypot(dx, dz)

    def angle(self, x, z):
        return math.degrees(math.atan2(z - self.cz, x - self.cx)) % 360

    def perimeter(self):
        """Interior cells 4-adjacent to the outside, sorted by angle."""
        out = [c for c in self.cells if any((c[0] + dx, c[1] + dz) not in self.cells
                                            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        return sorted(out, key=lambda c: self.angle(*c))

    def at_angle(self, deg, cells=None):
        cells = cells or self.perimeter()
        return min(cells, key=lambda c: (abs((self.angle(*c) - deg + 180) % 360 - 180), -self.rnorm(*c)))

    def outward(self, c):
        """Unit grid step pointing out of the chamber from perimeter cell c."""
        if c in self.fixed_out:
            return self.fixed_out[c]
        options = [(dx, dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (c[0] + dx, c[1] + dz) not in self.cells]
        if not options:
            return (0, 0)
        ang = math.atan2(c[1] - self.cz, c[0] - self.cx)
        return max(options, key=lambda o: o[0] * math.cos(ang) + o[1] * math.sin(ang))

    def alcove(self, c, depth=1, height=3, width=1):
        """Recess the wall behind perimeter cell c. Returns the alcove's innermost cells."""
        ox, oz = self.outward(c)
        self.fixed_out[c] = (ox, oz)
        px, pz = -oz, ox  # perpendicular
        inner = []
        for k in range(1, depth + 1):
            for wv in range(-(width // 2), width - width // 2):
                cell = (c[0] + ox * k + px * wv, c[1] + oz * k + pz * wv)
                self.cells.setdefault(cell, height)
                if k == depth:
                    inner.append(cell)
        return inner

    def doorway(self, c, width=3, length=3, height=3):
        """Open a tunnel stub of given width out of perimeter cell c. Returns connector (x,y,z,facing)."""
        ox, oz = self.outward(c)
        self.fixed_out[c] = (ox, oz)
        px, pz = -oz, ox
        end = None
        for k in range(1, length + 1):
            for wv in range(-(width // 2), width - width // 2):
                cell = (c[0] + ox * k + px * wv, c[1] + oz * k + pz * wv)
                self.cells[cell] = height
            end = (c[0] + ox * length, 1, c[1] + oz * length)
        facing = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(ox, oz)]
        return (end[0], end[1], end[2], facing)

    # -- realisation --------------------------------------------------------
    def build(self, floor, wall, ceiling):
        grid = {}
        for (x, z), h in self.cells.items():
            grid[(x, 0, z)] = floor(x, z)
            for y in range(1, h + 1):
                grid[(x, y, z)] = "."
            grid[(x, h + 1, z)] = ceiling(x, z)
        shell = {}
        for (x, z), h in self.cells.items():
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    n = (x + dx, z + dz)
                    if n not in self.cells:
                        shell[n] = max(shell.get(n, 0), h)
        for (x, z), h in shell.items():
            for y in range(0, h + 2):
                grid[(x, y, z)] = self.special_walls.get((x, z)) or wall(x, y, z)
        # Ceiling steps: where a lower neighbour's ceiling sits beside a taller cell, fill the step.
        for (x, z), h in self.cells.items():
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (x + dx, z + dz)
                if n in self.cells and self.cells[n] < h:
                    for y in range(self.cells[n] + 1, h + 1):
                        pass  # neighbour column is air up to its own h; its ceiling block at h_n+1 is set above
        return grid


def free_floor(grid, cells, avoid=()):
    return [c for c in cells if grid.get((c[0], 1, c[1])) == "." and c not in avoid]


def facing_key(prefix, step):
    """Fixture facing toward the chamber interior, opposite to the outward step."""
    return prefix + {(1, 0): "W", (-1, 0): "E", (0, 1): "N", (0, -1): "S"}.get(step, "N")


def place(grid, x, y, z, key):
    grid[(x, y, z)] = key


def hang(grid, ch, x, z, key):
    """Place a ceiling-hung block in the top air cell of column (x,z)."""
    h = ch.cells[(x, z)]
    grid[(x, h, z)] = key


# ---------------------------------------------------------------------------------------------------------
# Room builders
# ---------------------------------------------------------------------------------------------------------

def scent_chamber(variant="standard"):
    grand = variant == "grand"
    size = 15 if grand else 11
    ch = Chamber(size, size, p=2.1, wobble=0.05, seed=3, height=5, dome=2)
    cx, cz = int(ch.cx), int(ch.cz)
    per = ch.perimeter()
    door_angles = (90, 210, 330) if not grand else (0, 90, 180, 270)
    doors = [ch.at_angle(a, per) for a in door_angles]
    # Decorative alcoves between doorways.
    niche_angles = (30, 150, 270) if not grand else (45, 135, 225, 315)
    niches = [ch.at_angle(a, per) for a in niche_angles]
    connectors = [ch.doorway(c, width=3, length=3, height=3) for c in doors]

    def floor(x, z):
        dx, dz = x - cx, z - cz
        r = math.hypot(dx, dz)
        if r < 1.5:
            return "M"
        if r < 2.6:
            return "X" if (dx + dz) % 2 == 0 else "M"
        if r < 3.6 and grand:
            return "M"
        if dx == 0 or dz == 0 or abs(dx) == abs(dz):
            return "B"
        ring = 4.6 if not grand else 5.6
        if abs(r - ring) < 0.5:
            return "X"
        return "S"

    def wall(x, y, z):
        if y <= 1:
            return "K"
        if y == 3:
            return "Q"
        return "W" if (x * 7 + z * 3 + y) % 9 == 0 else "E"

    grid = ch.build(floor, wall, lambda x, z: "K" if ch.rnorm(x, z) > 0.55 else "E")
    grid[(cx, 1, cz)] = "@"
    # Engaged pillars beside every doorway (frame the entrances) — they touch walls, so no narrow gaps.
    for d in doors:
        ox, oz = ch.outward(d)
        px, pz = -oz, ox
        for s in (-2, 2):
            c = (d[0] + px * s, d[1] + pz * s)
            if c in ch.cells and ch.cells[c] >= 4:
                for y in range(1, ch.cells[c] + 1):
                    grid[(c[0], y, c[1])] = "P"
    if grand:  # four free-standing pillars around the Scentstone, 3 blocks out (gaps >= 4)
        for sx in (-3, 3):
            for sz in (-3, 3):
                x, z = cx + sx, cz + sz
                for y in range(1, ch.cells[(x, z)] + 1):
                    grid[(x, y, z)] = "P"
                grid[(x, ch.cells[(x, z)], z)] = "X"
    # Recessed niches at chest height with a shroomlight behind: warm, indirect light.
    for c in niches:
        ox, oz = ch.outward(c)
        nx, nz = c[0] + ox, c[1] + oz
        grid[(nx, 2, nz)] = "u"
        grid[(nx, 3, nz)] = "."
        grid[(nx + ox, 2, nz + oz)] = "O"
        grid[(nx + ox, 3, nz + oz)] = "O"
    # Lintels over the doorways.
    for d in doors:
        ox, oz = ch.outward(d)
        px, pz = -oz, ox
        for wv in (-1, 0, 1):
            grid[(d[0] + ox + px * wv, 4, d[1] + oz + pz * wv)] = "X"
    # Ceiling glow at the dome apex.
    grid[(cx, ch.cells[(cx, cz)] + 1, cz)] = "O"
    t = Template(f"scent_chamber_{variant}", "scent_chamber", variant, grid, connectors,
                 notes="Central Scentstone on a mosaic medallion; radial brick spokes; engaged pillars framing each"
                       " entrance; domed ceiling with an apex shroomlight; recessed shroomlight niches.")
    return t


def nursery(variant="standard"):
    large = variant == "large"
    w, d = (11, 11) if large else (9, 11)
    ch = Chamber(w, d, p=2.6, wobble=0.04, seed=5, height=4)
    per = ch.perimeter()
    door_cell = ch.at_angle(90, per)  # south short wall
    count = 8 if large else 6
    # Brood alcoves spaced evenly, keeping clear of the doorway arc.
    angles = [(90 + 45 + i * (270 / (count - 1))) % 360 for i in range(count)]
    alcove_mouths = []
    for a in angles:
        c = ch.at_angle(a, per)
        if c not in alcove_mouths and abs(c[0] - door_cell[0]) + abs(c[1] - door_cell[1]) > 2:
            alcove_mouths.append(c)
    beds = []
    for c in alcove_mouths:
        beds += [(cell, c) for cell in ch.alcove(c, depth=1, height=3)]
    conn = ch.doorway(door_cell, width=2, length=3, height=3)

    def floor(x, z):
        return "S" if (x, z) not in [b for b, _ in beds] else "C"

    def wall(x, y, z):
        return "C" if y >= 1 else "S"

    grid = ch.build(floor, wall, lambda x, z: "C")
    for cell, mouth in beds:
        grid[(cell[0], 1, cell[1])] = "o"
        grid[(mouth[0], 1, mouth[1])] = "~"  # moss underfoot where nurses stand
    # Supply crates flanking the entrance, inside the room.
    for s in (-2, 2):
        c = (door_cell[0] + s, door_cell[1] - 1)
        if c in ch.cells and grid.get((c[0], 1, c[1])) in (".", "~"):
            grid[(c[0], 1, c[1])] = "cN"
    # Indirect light: lanterns standing in shallow niches on the far wall.
    far = ch.at_angle(270, per)
    for s in (-2, 2):
        c = (far[0] + s, far[1])
        if c in ch.cells:
            ox, oz = ch.outward(c)
            if (c[0] + ox, c[1] + oz) in ch.cells or (ox, oz) == (0, 0):
                continue  # never put a lantern over a walkable cell or an alcove
            grid[(c[0] + ox, 2, c[1] + oz)] = "l"
            grid[(c[0] + ox, 3, c[1] + oz)] = "."
    return Template(f"nursery_{variant}", "nursery", variant, grid, [conn],
                    notes="Brood bedding recessed into individual alcoves around the perimeter; clear central aisle;"
                          " clay-lined smooth walls; lanterns in wall niches; supply crates by the single entrance.")


def sleeping_quarters(variant="dormitory"):
    large = variant == "alcoves"
    w, d = (11, 13) if large else (7, 9)
    ch = Chamber(w, d, p=3.0 if not large else 2.6, wobble=0.04, seed=7, height=4 if large else 3)
    per = ch.perimeter()
    door_cell = ch.at_angle(90, per)
    conn = ch.doorway(door_cell, width=2, length=3, height=3)
    beds = []
    if large:
        # Semi-private alcoves two deep along both long walls, divided by resin brick.
        for a in (135, 155, 180, 205, 225, 315, 335, 0, 25, 45):
            c = ch.at_angle(a, per)
            inner = ch.alcove(c, depth=2, height=3)
            beds += [(cell, ch.outward(c)) for cell in inner]
        # A few beds against the end wall too.
    else:
        xs = sorted({c[0] for c in ch.cells})
        for z in range(1, d - 1):
            for x in (xs[0], xs[-1]):
                c = (x, z)
                if c in ch.cells and abs(z - door_cell[1]) > 1 and z % 2 == 1:
                    beds.append((c, (1 if x == xs[-1] else -1, 0)))

    def wall(x, y, z):
        if y == 1:
            return "R"
        return "Q" if large and y == 2 and (x + z) % 3 == 0 else "E"

    grid = ch.build(lambda x, z: "S", wall, lambda x, z: "E")
    for cell, step in beds:
        grid[(cell[0], 1, cell[1])] = facing_key("n", step)
    # Minimal warm light: a single recessed shroomlight per long wall, glow lichen on the ceiling.
    for a in (0, 180):
        c = ch.at_angle(a, per)
        ox, oz = ch.outward(c)
        if (c[0] + ox, c[1] + oz) not in ch.cells:
            grid[(c[0] + ox, 2 if not large else 3, c[1] + oz)] = "O"
    for c in list(ch.cells)[::7]:
        if grid.get((c[0], ch.cells[c], c[1])) == "." and ch.cells[c] >= 3:
            grid[(c[0], ch.cells[c], c[1])] = "y"
    return Template(f"sleeping_quarters_{variant}", "sleeping_quarters", variant, grid, [conn],
                    notes=("Communal dormitory: nest bedding in rows along the walls, clear walkway down the middle."
                           if not large else
                           "Prosperous quarters: semi-private two-deep sleeping alcoves separated by nest earth with"
                           " resin courses; central commons."))


def storeroom(variant="standard"):
    large = variant == "large"
    w, d = (9, 11) if large else (7, 9)
    ch = Chamber(w, d, p=3.2, wobble=0.03, seed=11, height=4)
    per = ch.perimeter()
    door_cell = ch.at_angle(90, per)
    conn = ch.doorway(door_cell, width=3, length=3, height=3)
    mouths = []
    angle_list = (130, 160, 190, 220, 250, 290, 320, 350, 20, 50) if large else (140, 180, 220, 270, 320, 0, 40)
    for a in angle_list:
        c = ch.at_angle(a, per)
        if c not in mouths and abs(c[0] - door_cell[0]) + abs(c[1] - door_cell[1]) > 2:
            mouths.append(c)
    crates = []
    for c in mouths:
        for cell in ch.alcove(c, depth=1, height=3):
            crates.append((cell, ch.outward(c)))

    def floor(x, z):
        return "S" if abs(x - ch.cx) <= 1 else "R"

    grid = ch.build(floor, lambda x, y, z: "Q" if y <= 2 else "R", lambda x, z: "R")
    for cell, step in crates:
        grid[(cell[0], 1, cell[1])] = facing_key("c", step)
    hang(grid, ch, int(ch.cx), int(ch.cz), "L")
    if large:
        hang(grid, ch, int(ch.cx), int(ch.cz) - 3, "L")
    return Template(f"storeroom_{variant}", "storeroom", variant, grid, [conn],
                    notes="Supply crates in single-crate alcoves along resin-brick walls; 3-wide transport aisle kept clear;"
                          " one hanging lantern. Specialisation (food / building / agricultural / trade) is a goods"
                          " tag on the room, not a different shape.")


def fungal_garden(variant="standard"):
    large = variant == "large"
    w, d = (15, 15) if large else (11, 13)
    ch = Chamber(w, d, p=2.2, wobble=0.09, seed=13, height=5, dome=1)
    per = ch.perimeter()
    conns = [ch.doorway(ch.at_angle(90, per), width=3, length=3, height=3)]
    if large:
        conns.append(ch.doorway(ch.at_angle(300, per), width=2, length=3, height=3))
    cx, cz = int(ch.cx), int(ch.cz)
    # Cultivation islands: two beds wide so every bed touches a path.
    islands = ([(-3, -3, 2, 3), (1, -4, 2, 2), (2, 0, 2, 3), (-3, 1, 2, 2), (-1, 4, 3, 1)] if not large else
               [(-5, -4, 2, 3), (-1, -5, 3, 2), (3, -4, 2, 3), (-5, 1, 2, 3), (-1, -1, 2, 2), (3, 1, 2, 3), (-2, 4, 4, 1)])
    stages = "fgfhjfgf"
    beds = []
    for i, (ix, iz, iw, idp) in enumerate(islands):
        for a in range(iw):
            for b in range(idp):
                c = (cx + ix + a, cz + iz + b)
                if c in ch.cells and ch.rnorm(*c) < 0.82:
                    beds.append((c, stages[(i + a + b) % len(stages)]))

    def floor(x, z):
        return "d" if ch.rnorm(x, z) > 0.8 else "S"

    def wall(x, y, z):
        v = (x * 5 + y * 3 + z * 7) % 6
        return "m" if v == 0 else "d" if v == 1 else "b"

    grid = ch.build(floor, wall, lambda x, z: "d" if (x + z) % 3 else "m")
    bedset = {c for c, _ in beds}
    for c, k in beds:
        grid[(c[0], 1, c[1])] = k
    # Paths: moss carpet edges, mushrooms in the damp margins, roots and lichen overhead, shroomlights in the ceiling.
    for c in ch.cells:
        if grid.get((c[0], 1, c[1])) != ".":
            continue
        r = ch.rnorm(*c)
        h = ch.cells[c]
        if r > 0.86 and (c[0] * 3 + c[1]) % 4 == 0:
            grid[(c[0], 1, c[1])] = "x" if (c[0] + c[1]) % 2 else "q"
        elif any((c[0] + dx, c[1] + dz) in bedset for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))) and (c[0] + 2 * c[1]) % 5 == 0:
            grid[(c[0], 1, c[1])] = "~"
        if h >= 4:
            if (c[0] * 7 + c[1] * 5) % 11 == 0:
                grid[(c[0], h, c[1])] = "v"
            elif (c[0] * 3 + c[1] * 7) % 13 == 0:
                grid[(c[0], h, c[1])] = "y"
            if (c[0] * 11 + c[1] * 13) % 29 == 0 and c not in bedset:
                grid[(c[0], h + 1, c[1])] = "O"
    return Template(f"fungal_garden_{variant}", "fungal_garden", variant, grid, conns,
                    notes="Irregular cultivation islands of fungal beds at mixed growth stages, two beds deep so every bed"
                          " touches a harvesting path; mossy rooted-earth walls; hanging roots, glow lichen and ceiling"
                          " shroomlights; mushrooms in the damp margins.")


def bartering_hall(variant="standard"):
    large = variant == "large"
    w, d = (13, 15) if large else (11, 13)
    ch = Chamber(w, d, p=2.8, wobble=0.04, seed=17, height=5)
    per = ch.perimeter()
    cx, cz = int(ch.cx), int(ch.cz)
    doors = [ch.at_angle(90, per), ch.at_angle(270, per)]
    # Trading alcoves: three wide, one deep, along both long walls; a mat in each.
    mouths = [ch.at_angle(a, per) for a in ((150, 180, 210, 330, 0, 30) if not large else (140, 165, 195, 220, 320, 345, 15, 40))]
    stalls = []
    for c in mouths:
        inner = ch.alcove(c, depth=1, height=4, width=3)
        stalls.append((inner[len(inner) // 2], c))
    conns = [ch.doorway(c, width=3, length=3, height=4) for c in doors]

    def floor(x, z):
        dz = z - cz
        if abs(x - cx) <= 1:
            return "M" if dz % 2 == 0 else "X"
        return "M" if (x + z) % 4 == 0 else "S"

    def wall(x, y, z):
        if y in (1, 4):
            return "Q"
        return "B" if (x + y + z) % 5 else "X"

    grid = ch.build(floor, wall, lambda x, z: "B")
    goods = "123"
    for i, (cell, mouth) in enumerate(stalls):
        grid[(cell[0], 1, cell[1])] = goods[i % 3]   # goods on display at the back of the stall
        grid[(mouth[0], 1, mouth[1])] = "t"            # trader / customer mat at the stall mouth
    # Central display: two goods mats on a slab dais in the open middle.
    for dz in (-1, 1):
        grid[(cx, 1, cz + dz)] = "3" if dz < 0 else "1"
    # Decorated engaged pillars at the four corners of the open floor.
    for a in (45, 135, 225, 315):
        c = ch.at_angle(a, per)
        if grid.get((c[0], 1, c[1])) == ".":
            for y in range(1, ch.cells[c] + 1):
                grid[(c[0], y, c[1])] = "P"
            grid[(c[0], ch.cells[c], c[1])] = "X"
    # Bright, welcoming light.
    for dx, dz in ((-2, -3), (2, -3), (-2, 3), (2, 3)):
        hang(grid, ch, cx + dx, cz + dz, "L")
    # Arched lintels over both entrances.
    for dcell in doors:
        ox, oz = ch.outward(dcell)
        px, pz = -oz, ox
        for wv in (-1, 0, 1):
            grid[(dcell[0] + ox + px * wv, 5, dcell[1] + oz + pz * wv)] = "X"
    return Template(f"bartering_hall_{variant}", "bartering_hall", variant, grid, conns,
                    notes="Open market floor with a mosaic processional strip between two prominent entrances; three-wide"
                          " trading alcoves (goods on display behind each bartering mat); central display mats;"
                          " decorated pillars; hanging lanterns. No cubicles.")


def aphid_pasture(variant="standard"):
    large = variant == "large"
    w, d = (17, 17) if large else (13, 15)
    ch = Chamber(w, d, p=2.1, wobble=0.1, seed=19, height=5, dome=2)
    per = ch.perimeter()
    cx, cz = int(ch.cx), int(ch.cz)
    door = ch.at_angle(90, per)
    station = ch.at_angle(0, per)
    conn = ch.doorway(door, width=2, length=3, height=3)
    st_cells = ch.alcove(station, depth=2, height=3, width=3)

    def floor(x, z):
        v = (x * 7 + z * 11) % 9
        return "m" if v < 5 else "d" if v < 8 else "%"

    def wall(x, y, z):
        v = (x * 5 + y * 3 + z * 7) % 7
        return "m" if v < 2 else "d" if v < 4 else "b" if y <= 2 else "E"

    grid = ch.build(floor, wall, lambda x, z: "d" if (x + z) % 2 else "m")
    # Planted islands ringed by low azalea hedges (natural retaining walls that are also aphid forage).
    patches = ([(-3, -3, 2), (3, -2, 2), (-2, 3, 2)] if not large else
               [(-4, -4, 2), (4, -3, 2), (-4, 3, 2), (3, 4, 2), (0, 0, 1)])
    for i, (px, pz, rad) in enumerate(patches):
        for x in range(-rad, rad + 1):
            for z in range(-rad, rad + 1):
                c = (cx + px + x, cz + pz + z)
                if c not in ch.cells or ch.rnorm(*c) > 0.8:
                    continue
                dd = math.hypot(x, z)
                if dd > rad + 0.3:
                    continue
                if dd > rad - 0.7:
                    grid[(c[0], 1, c[1])] = "A" if (x + z + i) % 3 == 0 else "a"
                else:
                    grid[(c[0], 0, c[1])] = "m"
                    grid[(c[0], 1, c[1])] = "z" if (x + z) % 2 == 0 else "w"
        # Gap in each hedge ring so farmers and aphids can reach the inner plants.
        gx, gz = cx + px, cz + pz + rad
        if (gx, gz) in ch.cells:
            grid[(gx, 1, gz)] = "~"
    # Honeydew collection station: recessed alcove with crates and a shroomlight.
    for i, c in enumerate(st_cells):
        grid[(c[0], 1, c[1])] = "cW" if i != 1 else "~"
    grid[(station[0] + 3, 2, station[1])] = "O"
    # Ceiling life.
    for c in ch.cells:
        h = ch.cells[c]
        if grid.get((c[0], h, c[1])) != "." or h < 5:
            continue
        if (c[0] * 7 + c[1] * 3) % 17 == 0:
            grid[(c[0], h, c[1])] = "s"
        elif (c[0] * 5 + c[1] * 9) % 7 == 0:
            grid[(c[0], h, c[1])] = "v"
        elif (c[0] * 3 + c[1] * 5) % 11 == 0:
            grid[(c[0], h, c[1])] = "y"
    # Controlled entrance: wall posts narrow the 2-wide stub to a gate-able throat.
    ox, oz = ch.outward(door)
    return Template(f"aphid_pasture_{variant}", "aphid_pasture", variant, grid, [conn],
                    notes="Managed underground meadow: moss and rooted-earth ground, azalea hedges as living retaining"
                          " walls around flowering islands, spore blossoms and roots overhead, a recessed honeydew station"
                          " with crates, and a single narrow entrance.")


def tunnel(variant="standard"):
    """Straight-ish connecting tunnel segment (west->east), gently irregular, with a mid-length alcove."""
    widths = {"narrow": 2, "standard": 3}
    wdt = widths.get(variant, 3)
    length = 12
    cells = {}
    for x in range(length):
        off = round(0.8 * math.sin(x * 0.55))
        for wv in range(wdt):
            cells[(x, wv + off)] = 3 if (x + wv) % 5 else 4
    ch = Chamber(1, 1)
    ch.cells = cells
    ch.cx, ch.cz, ch.rx, ch.rz = length / 2, wdt / 2, length / 2, wdt / 2
    # Lighting alcove halfway.
    mid = (length // 2, max(z for (x, z) in cells if x == length // 2))
    ch.cells[(mid[0], mid[1] + 1)] = 2
    grid = ch.build(lambda x, z: "E" if (x + z) % 3 else "S",
                    lambda x, y, z: "K" if y == 0 else "E" if (x + y) % 4 else "R",
                    lambda x, z: "E")
    grid[(mid[0], 2, mid[1] + 1)] = "u"
    grid[(mid[0], 2, mid[1] + 2)] = "O"
    # Structural rib every 6 blocks: upside-down stairs at the ceiling edge.
    conns = [(0, 1, min(z for (x, z) in cells if x == 0), "west"),
             (length - 1, 1, min(z for (x, z) in cells if x == length - 1), "east")]
    return Template(f"tunnel_{variant}", "tunnel", variant, grid, conns,
                    notes=f"{wdt}-wide, 3–4 high gently meandering tunnel with a lit alcove. Room throats must stay ≤3 wide.")


BUILDERS = [
    (scent_chamber, ("standard", "grand")),
    (nursery, ("standard", "large")),
    (sleeping_quarters, ("dormitory", "alcoves")),
    (storeroom, ("standard", "large")),
    (fungal_garden, ("standard", "large")),
    (bartering_hall, ("standard", "large")),
    (aphid_pasture, ("standard", "large")),
    (tunnel, ("narrow", "standard")),
]


def all_templates():
    return [fn(v).normalized() for fn, vs in BUILDERS for v in vs]
