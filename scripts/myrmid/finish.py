"""Finishing passes shared by rooms, hallways and settlements.

  * supports(): decoration only where the real block could stand - floor plants, crystals and carpets on a full solid
    block (never on water, slabs, stairs or air), hanging roots / glowworms / bulbs / curtains under a sturdy ceiling or
    under their own chain. Anything else is removed (it would float, or pop off in game).
  * chains(): hanging roots, glowworm threads, curtains and moss get base/tip states; lanterns receive base vines
    and a terminal bulb. Seeded length (2-5 blocks where clearance permits).
  * seal(): every open cell (air, water, decoration, slab, stair, furniture) must be enclosed by something the build
    placed. Missing neighbours become wall / ceiling / floor, so a nest dropped into open air or onto a hillside has no
    holes - stepped ceilings, niches and terrace edges included. Doorway mouths and the surface entrance are exempt.

All passes work on a dict {(x, y, z): blockstate string}; rooms convert their palette-key grid around the call.
"""
from architecture import h01
from blocks import PALETTE, collision, props, FLUID, key

NS = "bugsbugsandmorebugs:"
FLOOR_DECOR = {NS + n for n in ("crystal_cluster", "cave_fern", "glowshroom_cluster", "nest_fungus", "liverwort",
                                "pink_clover", "anemone_flowers", "bellflowers", "wild_violet")} | {"minecraft:moss_carpet"}
NEEDS_SOIL = {NS + n for n in ("anemone_flowers", "bellflowers", "wild_violet")}
HANGING = {NS + n for n in ("cave_root_strands", "glowworm_threads", "flowstone_curtain", "lantern_bulb",
                            "hanging_forest_moss", "lantern_vine")}
CHAIN = {NS + n for n in ("cave_root_strands", "glowworm_threads", "flowstone_curtain", "hanging_forest_moss")}  # base/tip chains
LANTERN_VINE = NS + "lantern_vine"
LANTERN_BULB = NS + "lantern_bulb"
LANTERNS = {LANTERN_VINE, LANTERN_BULB}
SPELEOTHEM = NS + "limestone_speleothem"
AIR = "minecraft:air"


def base(st):
    return st.split("[")[0] if st else None


def full_solid(st):
    """A full, sturdy cube: the only thing decoration may stand on or hang from."""
    if st is None or st == AIR:
        return False
    b = base(st)
    if b in FLOOR_DECOR or b in HANGING or b == SPELEOTHEM or "minecraft:water" in b:
        return False
    if b.endswith(("_slab", "_stairs", "_wall")):
        return props(st).get("type") == "double"
    return collision(st) >= 1.0 and collision(st) != FLUID and "bedding" not in b and "crate" not in b \
        and "fungal_bed" not in b and "trough" not in b and "scentstone" not in b and "scentnode" not in b


def _with(st, **kv):
    b = base(st)
    pr = props(st)
    pr.update({k: str(v).lower() for k, v in kv.items()})
    return b + "[" + ",".join(f"{k}={v}" for k, v in sorted(pr.items())) + "]"


def supports(blocks, protect=()):
    """Removes unsupported decoration (iterates, so a chain loses everything below a missing link)."""
    removed = 0
    changed = True
    while changed:
        changed = False
        for p, st in list(blocks.items()):
            if p in protect or st is None:
                continue
            b = base(st)
            x, y, z = p
            below, above = blocks.get((x, y - 1, z)), blocks.get((x, y + 1, z))
            ok = True
            if b in FLOOR_DECOR:
                ok = full_solid(below) and (b not in NEEDS_SOIL or "loam" in (below or "") or "moss" in (below or ""))
            elif b == SPELEOTHEM:
                up = props(st).get("up") == "true"
                sup = below if up else above
                ok = full_solid(sup) or base(sup) == SPELEOTHEM
            elif b == NS + "hanging_forest_moss":
                ok = base(above) == b or "leaves" in (above or "")
            elif b in LANTERNS:
                ok = full_solid(above) or base(above) == LANTERN_VINE
            elif b in HANGING:
                ok = full_solid(above) or base(above) == b
            if not ok:
                blocks[p] = AIR
                removed += 1
                changed = True
    return removed


def chains(blocks):
    """Derive all segment flags from the finished geometry, including lantern vines and hanging moss."""
    for p, st in list(blocks.items()):
        b = base(st)
        x, y, z = p
        if b in CHAIN:
            blocks[p] = _with(st, base=base(blocks.get((x, y + 1, z))) != b,
                              tip=base(blocks.get((x, y - 1, z))) != b)
        elif b == LANTERN_VINE:
            blocks[p] = _with(st, base=base(blocks.get((x, y + 1, z))) != LANTERN_VINE)


def complete_hanging(blocks, seed=0, floor_gap=2):
    """Finish the actual assembled geometry, not the original room fragments.

    Extend short supported chains into explicitly carved air only. Two blocks of clear air remain
    below every added segment. A lantern chain is vines followed by exactly one terminal bulb.
    Short ceilings retain legitimate singleton decorations. Never carve or replace fixtures.
    """
    for (x, y, z), state in sorted(((p, s) for p, s in blocks.items() if base(s) in CHAIN | LANTERNS),
                                    key=lambda e: -e[0][1]):
        b = base(state)
        if b not in CHAIN | LANTERNS or base(blocks.get((x, y, z))) != b:
            continue
        family = LANTERNS if b in LANTERNS else {b}
        above = blocks.get((x, y + 1, z))
        if base(above) in family:
            continue
        if b == NS + "hanging_forest_moss":
            supported = "leaves" in (above or "")
        else:
            supported = full_solid(above)
        if not supported:
            continue  # placement validates the actual world support, including preserved geology
        length = 1
        while base(blocks.get((x, y - length, z))) in family:
            length += 1
        # Prefer visible bases/middles/tips; retain irregular seeded lengths instead of uniform curtains.
        target = max(length, chain_length(seed, x, y, z))
        while length < target:
            q = (x, y - length, z)
            if not all(blocks.get((x, q[1] - j, z)) == AIR for j in range(floor_gap + 1)):
                break
            blocks[q] = LANTERN_BULB if b in LANTERNS else b
            length += 1
        if b in LANTERNS:
            for i in range(length):
                blocks[(x, y - i, z)] = LANTERN_BULB if i == length - 1 else LANTERN_VINE
    chains(blocks)


LENGTHS = (2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 5)  # ceiling clearance still limits length


def chain_length(seed, *pos, longest=5):
    return min(longest, LENGTHS[int(h01(seed, "chain", *pos) * len(LENGTHS))])


def dangle(blocks, top, state, seed, floor_gap=1, longest=5, free=None):
    """Hang `state` from the ceiling cell `top` downward, seeded length, never closer than floor_gap to the floor.
    `free(p)` says whether p may be used (default: air)."""
    if free is None:
        free = lambda q: blocks.get(q) == AIR
    b = base(state)
    n = chain_length(seed, *top, longest=longest) if b in CHAIN | LANTERNS else 1
    x, y, z = top
    placed = 0
    for k in range(n):
        p = (x, y - k, z)
        if not free(p):
            break
        # keep floor_gap air cells above whatever is below the chain's end
        clear = all(blocks.get((x, y - k - j, z)) == AIR for j in range(1, floor_gap + 1))
        if not clear:
            break
        blocks[p] = state
        placed += 1
    if b in LANTERNS and placed:
        for i in range(placed):
            blocks[(x, y - i, z)] = LANTERN_BULB if i == placed - 1 else LANTERN_VINE
    return placed


def open_cell(st):
    return st is not None and not full_solid(st)


def seal(blocks, fill, exempt=frozenset(), keep_open=None):
    """Close every hole around open cells. fill(p, d) -> state for the missing neighbour p, d = 'up'/'down'/'side'."""
    added = 0
    for p, st in list(blocks.items()):
        if not open_cell(st):
            continue
        x, y, z = p
        for dx, dy, dz, d in ((1, 0, 0, "side"), (-1, 0, 0, "side"), (0, 0, 1, "side"), (0, 0, -1, "side"),
                              (0, 1, 0, "up"), (0, -1, 0, "down")):
            q = (x + dx, y + dy, z + dz)
            if q in blocks or q in exempt or (keep_open and keep_open(q)):
                continue
            blocks[q] = fill(q, d)
            added += 1
    return added


def style_fill(style):
    """fill() for a culture Style: walls on the sides, ceiling above, floor below."""
    def f(p, d):
        x, y, z = p
        k = style.ceiling(x, z, y) if d == "up" else style.floor(x, z) if d == "down" else style.wall(x, y, z)
        return PALETTE[k]
    return f


def finish_states(blocks, fill, exempt=frozenset(), protect=()):
    supports(blocks, protect)
    added = seal(blocks, fill, exempt)
    complete_hanging(blocks)
    return added


def finish_grid(grid, style, exempt=frozenset()):
    """Same passes on a palette-key grid (room and hallway templates)."""
    states = {p: PALETTE[k] for p, k in grid.items()}
    finish_states(states, style_fill(style), exempt)
    grid.clear()
    grid.update({p: key(st) for p, st in states.items()})
    return grid
