"""Myrmid tunnel profiles.

A profile turns a centre-line path [(x, y, z), ...] into blocks. Profiles vary width, height, cross-section, materials,
ribs, lighting and growth so a settlement's passages read by district: public galleries are carved and lit, residential
ways are smooth earth, agricultural runs are rooty and damp, nursery passages are narrow and quiet.

Recognition rule every profile keeps: free width <= 3 (3-wide throats never merge chambers). Waystations are the one
deliberate widening; they hold no functional blocks, so they never become rooms.
"""
import random
from dataclasses import dataclass, field

from blocks import PALETTE


@dataclass
class Profile:
    name: str
    width: tuple            # (min, max) free width; varied along the path
    height: tuple           # (min, max) free height at the centre
    floor: list             # weighted palette keys
    wall: list
    ceiling: list
    arch: bool = False      # fill the top corners for an arched section (needs width 3)
    rib_every: int = 0      # structural rib (pillars in the walls + chiseled lintel) every n blocks
    light_every: int = 10   # lit wall niche every n blocks
    light: str = "O"        # what lights the niche ("O" glow resin, "L" hanging bulb, "y" glowworm, "l" glowshroom)
    hang: list = field(default_factory=list)   # (key, chance) hung from the ceiling
    ground: list = field(default_factory=list)  # (key, chance) on the floor along the edges
    notes: str = ""


PROFILES = {
    "gallery": Profile("gallery", (3, 3), (4, 4), ["K", "K", "S"], ["K", "K", "W"], ["K"], arch=True, rib_every=5,
                       light_every=5, light="O", notes="Processional gallery: carved stone, pillar ribs, glow-resin niches."),
    "hubway": Profile("hubway", (3, 3), (3, 4), ["S", "S", "E"], ["B", "B", "E", "R"], ["E"], arch=True, rib_every=0,
                      light_every=9, light="L", notes="Arched hub way: nest-brick walls, hanging lantern bulbs."),
    "residential": Profile("residential", (2, 3), (3, 3), ["S"], ["E", "E", "R"], ["E"], light_every=11, light="y",
                           ground=[("~", 0.05)], notes="Residential way: smoothed earth, resin courses, glowworm light."),
    "root": Profile("root", (2, 3), (3, 4), ["d", "d", "G", "m"], ["d", "m", "E", "b"], ["d", "m"], light_every=8,
                    light="y", hang=[("v", 0.22), ("y", 0.06)], ground=[("q", 0.08), ("x", 0.05), ("~", 0.08)],
                    notes="Root run: rooted loam and moss, hanging roots, ferns and glowshrooms."),
    "nursery": Profile("nursery", (2, 2), (3, 3), ["S"], ["C"], ["C"], light_every=12, light="l",
                       notes="Nursery passage: narrow, clay-lined, dim."),
    "old": Profile("old", (2, 3), (3, 3), ["E", "S", "r"], ["k", "B", "r", "b"], ["E", "r"], light_every=14, light="y",
                   hang=[("v", 0.1)], ground=[("u", 0.05)], notes="Old works: cracked brick, decayed resin, sparse light."),
}


def pick(rnd, options):
    return options[rnd.randrange(len(options))]


def _put(world, p, key, keep_fixtures=True):
    world.blocks[p] = PALETTE[key]


def carve(world, path, profile, seed=0, set_block=None):
    """Carves `path` (list of (x, y, z) floor-level centre cells, 4-connected in x/z) with a profile.

    Returns the set of free cells carved. `set_block(pos, key)` defaults to writing PALETTE keys into world.blocks.
    """
    rnd = random.Random(seed)
    put = set_block or (lambda p, k: world.blocks.__setitem__(p, PALETTE[k]))
    free = set()
    n = len(path)
    # width / height vary slowly along the path
    widths, heights = [], []
    w, h = profile.width[1], profile.height[1]
    for i in range(n):
        if i % 4 == 0:
            w = rnd.randint(*profile.width)
            h = rnd.randint(*profile.height)
        widths.append(w)
        heights.append(h)
    dirs = []
    for i in range(n):
        a = path[max(0, i - 1)]
        b = path[min(n - 1, i + 1)]
        dx, dz = b[0] - a[0], b[2] - a[2]
        dirs.append((1, 0) if abs(dx) >= abs(dz) else (0, 1))
    cross = {}
    for i, (x, y, z) in enumerate(path):
        ux, uz = dirs[i]
        px, pz = -uz, ux  # perpendicular
        wdt = widths[i]
        offs = range(-(wdt // 2), wdt - wdt // 2)
        for o in offs:
            cx, cz = x + px * o, z + pz * o
            centre = o == 0 or (wdt == 2 and o == 1)
            top = heights[i] - (1 if (profile.arch and wdt >= 3 and not centre) else 0)
            for k in range(top):
                cross[(cx, y + k, cz)] = True
            free.update((cx, y + k, cz) for k in range(top))
    # Shell first (never overwriting carved air), then air, then details.
    for (cx, cy, cz) in list(free):
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0), (0, -1, 0)):
            q = (cx + dx, cy + dy, cz + dz)
            if q in free:
                continue
            existing = world.blocks.get(q)
            if existing is not None and existing != "minecraft:stone" and existing != PALETTE["."]:
                continue  # keep other architecture (rooms, earlier tunnels)
            if existing == PALETTE["."]:
                continue
            key = pick(rnd, profile.floor if dy == -1 else profile.ceiling if dy == 1 else profile.wall)
            put(q, key)
    for p in free:
        if not _is_fixture(world.blocks.get(p)):
            put(p, ".")
    # Stairs: on every one-block rise the floor block under the higher cell becomes a stair facing the climb.
    for i in range(1, n):
        a, b = path[i - 1], path[i]
        if abs(b[1] - a[1]) != 1:
            continue
        low, hi = (a, b) if b[1] > a[1] else (b, a)
        facing = {(1, 0): "E", (-1, 0): "W", (0, 1): "S", (0, -1): "N"}.get((hi[0] - low[0], hi[2] - low[2]))
        if facing is None:
            continue
        ux, uz = dirs[i]
        px, pz = -uz, ux
        wdt = widths[i]
        for o in range(-(wdt // 2), wdt - wdt // 2):
            s = (hi[0] + px * o, low[1], hi[2] + pz * o)
            if s not in free and (s[0], s[1] + 1, s[2]) in free:
                put(s, "^" + facing)
    # Ribs and lights along the path.
    for i, (x, y, z) in enumerate(path):
        ux, uz = dirs[i]
        px, pz = -uz, ux
        wdt = widths[i]
        lo, hi = -(wdt // 2) - 1, wdt - wdt // 2
        if profile.rib_every and i % profile.rib_every == 2 and 2 < i < n - 3:
            for side in (lo, hi):
                for k in range(heights[i]):
                    q = (x + px * side, y + k, z + pz * side)
                    if q not in free and world.blocks.get(q) not in (None, PALETTE["."]):
                        put(q, "P")
            for o in range(lo + 1, hi):
                q = (x + px * o, y + heights[i], z + pz * o)
                if q not in free:
                    put(q, "X")
        if profile.light_every and i % profile.light_every == profile.light_every // 2 and 1 < i < n - 2:
            side = hi if (i // profile.light_every) % 2 == 0 else lo
            if profile.light == "L":
                q = (x, y + heights[i] - 1, z)
                if q in free:
                    put(q, "L")
            elif profile.light == "y":
                q = (x, y + heights[i] - 1, z)
                if q in free:
                    put(q, "y")
            else:
                niche = (x + px * side, y + 1, z + pz * side)
                back = (x + px * (side + (1 if side > 0 else -1)), y + 1, z + pz * (side + (1 if side > 0 else -1)))
                if niche not in free and world.blocks.get(niche) not in (None, PALETTE["."]):
                    if profile.light == "O":
                        put(niche, "O")
                    else:
                        put(niche, ".")
                        put((niche[0], niche[1] - 1, niche[2]), pick(rnd, profile.wall))
                        put(niche, profile.light)
    # Growth.
    for (cx, cy, cz) in free:
        if world.blocks.get((cx, cy, cz)) != PALETTE["."]:
            continue
        above_solid = (cx, cy + 1, cz) not in free
        below_solid = (cx, cy - 1, cz) not in free
        if above_solid and not below_solid:
            for key, chance in profile.hang:
                if rnd.random() < chance:
                    put((cx, cy, cz), key)
                    break
        elif below_solid and not above_solid:
            edge = sum((cx + dx, cy, cz + dz) not in free for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))) >= 1
            for key, chance in profile.ground:
                if edge and rnd.random() < chance:
                    put((cx, cy, cz), key)
                    break
    return free


def _is_fixture(state):
    from recognize import fixture_type
    return fixture_type(state) is not None


def waystation(world, centre, seed=0):
    """A lit widening (5x5, 4 high) where tunnels meet: a resting knuckle with a glow-resin column and moss."""
    rnd = random.Random(seed)
    x, y, z = centre
    free = set()
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if abs(dx) == 2 and abs(dz) == 2:
                continue
            for k in range(4 if abs(dx) < 2 and abs(dz) < 2 else 3):
                free.add((x + dx, y + k, z + dz))
    for p in free:
        world.blocks[p] = PALETTE["."]
    for (cx, cy, cz) in list(free):
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0), (0, -1, 0)):
            q = (cx + dx, cy + dy, cz + dz)
            if q in free:
                continue
            if world.blocks.get(q) == PALETTE["."]:
                continue
            world.blocks[q] = PALETTE[pick(rnd, ["S", "M"] if dy == -1 else ["E"] if dy == 1 else ["K", "E", "R"])]
    world.blocks[(x, y + 4, z)] = PALETTE["O"]
    for dx, dz in ((-1, -1), (1, 1)):
        world.blocks[(x + dx, y, z + dz)] = PALETTE["~"]
    return free
