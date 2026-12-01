"""Satellite chambers: small (about 6x6x4) waypoint chambers that carry a Scentnode out to the edge of a colony's
territory. Three kinds, each in the four regional styles:

  throughway  the corridor runs straight through; the node sits in a wall niche beside the path
  alcove      a chamber opening off one side of a corridor (dead end), node at the back wall
  junction    where corridors meet; openings on three or four sides, node in a corner niche

Templates (for /myrmid template place) come from satellite_templates(); settlement assembly carves the same chambers
in place with carve() around an existing corridor, so paths, entrances and the culture's look are kept.
A satellite is never a room: it holds no fixtures, and its openings are corridor-width.
"""
import math

from architecture import PROFILE_IDS, PROFILES, Style, h01
from blocks import PALETTE, key
from finish import dangle, full_solid

NODE = "bugsbugsandmorebugs:scentnode[state=unregistered]"
STEP = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
FACE = {v: k for k, v in STEP.items()}
KINDS = ("throughway", "alcove", "junction")
HALF = 3       # interior spans -2..+3 around the centre column (6 cells)
HEIGHT = 4     # air above the floor


def footprint(pid, centre, seed=0):
    """Interior columns of a satellite centred on `centre` (x, z): a 6x6 square, rounded per culture."""
    cx, cz = centre
    out = set()
    round_ = PROFILES[pid]["geometry"].get("roundness", 2.0) < 3.0
    for x in range(cx - 2, cx + HALF + 1):
        for z in range(cz - 2, cz + HALF + 1):
            corner = x in (cx - 2, cx + HALF) and z in (cz - 2, cz + HALF)
            if corner and (round_ or h01(seed, "satcorner", x, z) < 0.3):
                continue
            out.add((x, z))
    return out


def shell(cells, width=1):
    out = set()
    for (x, z) in cells:
        for dx in range(-width, width + 1):
            for dz in range(-width, width + 1):
                if (x + dx, z + dz) not in cells:
                    out.add((x + dx, z + dz))
    return out


def carve(blocks, pid, kind, centre, y, axis, seed=0, envf=None, keep=lambda p: False):
    """Carve a satellite into `blocks` (state dict; missing = rock). centre (x, z) on the corridor, y = walk level,
    axis = corridor direction (dx, dz). Existing air is never filled (corridors keep flowing through), fixtures and
    cells for which keep(p) is true are never touched. Returns the node position."""
    envf = envf or (lambda x, z: (None, 0.0))
    st = Style(pid, seed, *envf(*centre))
    rough = PROFILES[pid]["geometry"].get("roughness", 0.2)
    ax, az = axis
    px, pz = -az, ax
    if kind == "alcove":  # chamber beside the corridor, joined by a 3-wide opening
        centre = (centre[0] + px * 4, centre[1] + pz * 4)
    cells = footprint(pid, centre, seed)
    if kind == "alcove":  # the opening back to the corridor
        for k in range(1, 4):
            for w in (-1, 0, 1):
                cells.add((centre[0] - px * k + ax * w, centre[1] - pz * k + az * w))
    air = "minecraft:air"

    def solid_or_rock(p):
        s = blocks.get(p)
        return s is None or s == "minecraft:stone" or full_solid(s)

    top = {}
    for (x, z) in cells:
        t = y + HEIGHT - 1 + (1 if h01(seed, "satpocket", x, z) < rough * 0.3 else 0)
        top[(x, z)] = t
        if not keep((x, y - 1, z)) and solid_or_rock((x, y - 1, z)):
            blocks[(x, y - 1, z)] = PALETTE[st.floor(x, z)]
        for yy in range(y, t + 1):
            p = (x, yy, z)
            if not keep(p):
                blocks[p] = air
        if solid_or_rock((x, t + 1, z)) and not keep((x, t + 1, z)):
            blocks[(x, t + 1, z)] = PALETTE[st.ceiling(x, z, t + 1)]
    for (x, z) in shell(cells):
        for yy in range(y - 1, y + HEIGHT + 2):
            p = (x, yy, z)
            if keep(p) or not solid_or_rock(p):
                continue
            blocks[p] = PALETTE[st.wall(x, yy, z)]
    # node niche: the wall cell beside the chamber that is farthest from every opening, at floor level
    openings = [(x, z) for (x, z) in shell(cells) if blocks.get((x, y, z)) == air]
    walls = [(x, z) for (x, z) in shell(cells, 1)
             if any((x + dx, z + dz) in cells for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
             and solid_or_rock((x, y, z)) and solid_or_rock((x, y + 1, z)) and solid_or_rock((x, y - 1, z))
             and not keep((x, y, z))]
    if not walls:
        return None
    if kind == "alcove":  # back wall, opposite the opening
        back = (centre[0] + px * 3, centre[1] + pz * 3)
        node = min(walls, key=lambda w: (w[0] - back[0]) ** 2 + (w[1] - back[1]) ** 2)
    else:
        node = max(walls, key=lambda w: (min(((w[0] - o[0]) ** 2 + (w[1] - o[1]) ** 2 for o in openings), default=99),
                                         -h01(seed, "node", *w)))
    blocks[(node[0], y, node[1])] = NODE
    # culture dressing: one light opposite the node, sparse floor growth, a hanging chain or two
    opp = (2 * centre[0] - node[0] + 1, 2 * centre[1] - node[1] + 1)
    light_wall = min((w for w in walls if w != node), key=lambda w: (w[0] - opp[0]) ** 2 + (w[1] - opp[1]) ** 2,
                     default=None)
    if light_wall:
        blocks[(light_wall[0], y + 1, light_wall[1])] = PALETTE[st.light("embedded")]
    for (x, z) in sorted(cells):
        if (x, z) in {(node[0] + dx, node[1] + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))}:
            continue
        edge = any((x + dx, z + dz) not in cells for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        on_axis = abs((x - centre[0]) * px + (z - centre[1]) * pz) <= 1 and kind != "alcove"
        if edge and not on_axis and blocks.get((x, y, z)) == air and full_solid(blocks.get((x, y - 1, z))):
            v = st.veg("ground", x, y, z, scale=1.2)
            if v:
                blocks[(x, y, z)] = PALETTE[v]
        t = top[(x, z)]
        if blocks.get((x, t, z)) == air and full_solid(blocks.get((x, t + 1, z))):
            v = st.veg("hanging", x, t, z, scale=1.2)
            if v:
                dangle(blocks, (x, t, z), PALETTE[v], seed, floor_gap=2)
    return (node[0], y, node[1])


def satellite_templates(seed=0, profiles=PROFILE_IDS):
    """One template per culture and kind, with doorway connectors, for /myrmid template place."""
    from finish import finish_states, style_fill
    from rooms import Template, mouths
    out = []
    notes = {"throughway": "the corridor runs straight through; Scentnode in a niche beside the path",
             "alcove": "a side chamber off a corridor; Scentnode at the back wall",
             "junction": "where corridors meet; Scentnode in a corner niche"}
    for pid in profiles:
        for kind in KINDS:
            blocks = {}
            st = Style(pid, seed)
            y = 1
            centre = (0, 0)
            # corridor stubs that the chamber is carved around (they become its openings)
            arms = {"throughway": ["west", "east"], "alcove": ["west", "east"], "junction": ["west", "east", "south"]}[kind]
            for arm in arms:
                dx, dz = STEP[arm]
                for k in range(0, 7):
                    for w in (-1, 0, 1):
                        x, z = centre[0] + dx * k - dz * w, centre[1] + dz * k + dx * w
                        blocks[(x, y - 1, z)] = PALETTE[st.floor(x, z)]
                        for yy in range(y, y + 3):
                            blocks[(x, yy, z)] = "minecraft:air"
            carve(blocks, pid, kind, centre, y, (1, 0), seed)
            conns = []
            for arm in arms:
                dx, dz = STEP[arm]
                conns.append((centre[0] + dx * 6, y, centre[1] + dz * 6, arm))
            finish_states(blocks, style_fill(st), exempt=mouths(conns))
            grid = {p: key(s) for p, s in blocks.items()}
            t = Template(f"satellite_{kind}_{pid}", "satellite", kind, grid, conns,
                         notes=f"{PROFILES[pid]['name']} satellite {kind}: {notes[kind]}", profile=pid)
            out.append(t.normalized())
    return out
