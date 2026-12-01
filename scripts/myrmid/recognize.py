"""Reference implementation of Myrmid chamber segmentation and room recognition.

This mirrors MyrmidChamberAnalyzer / MyrmidRoomRecognizer in Java line-for-line in spirit, so the algorithm can be
exercised headlessly against the generated templates and a composed settlement (see test_recognition.py).

Vocabulary
  space cell  : a block position an entity's feet could occupy: the cell above is collision-free, the cell itself is
                not structural (air, plants, carpets, or a "furnishing" such as a crate), and it rests on something.
                Furniture is therefore *inside* chamber geometry, never part of the walls.
  open cell   : a space cell whose free span is >= OPEN_SPAN along x, z and both diagonals. Doorways and tunnels
                (<= OPEN_SPAN-1 wide) are never open, so chambers joined by tunnels stay separate.
  chamber     : one 4-connected component of open cells plus narrow "fringe" cells within FRINGE steps of it
                (alcoves, corners, tunnel mouths).
"""
from collections import deque

from blocks import base_id, collision, FIXTURE_ROOM, FEEDING, LEAVES, INFRASTRUCTURE, FLUID

OPEN_SPAN = 4          # min free span along x and z for an open cell => doorways <= 3 wide separate rooms
OPEN_SPAN_DIAG = 3     # diagonal cells are sqrt(2) apart, so 3 diagonal cells ~ 4.2 blocks
SPAN_PROBE = 3         # cells probed each way when measuring a span
FRINGE = 2             # alcove / corner depth absorbed into a chamber
SEED_REACH = 3         # how far a fixture's access cell may be from open space (alcove depth)
OPEN_BUDGET = 1200     # open cells; exceeding it means the "room" is an unbounded cave
COMPACT_BUDGET = 64    # fully enclosed tiny rooms without any open cell (closets with a door)
CEILING_PROBE = 12
POCKET = 6             # open components smaller than this are nooks of the surrounding chamber
OVERLOOK = 8           # max vertical air between a terrace/mezzanine edge and the floor it overlooks
GATHER = 5             # scent chamber capacity: floor within this many blocks of the Scentstone / 2

FURNISHING = set(FIXTURE_ROOM) | LEAVES  # data/.../myrmid_room/furnishing.json (fixtures + #leaves)

H_DIRS = ((1, 0), (-1, 0), (0, 1), (0, -1))
SPAN_DIRS = ((1, 0), (0, 1), (1, 1), (1, -1))


class RoomType:
    def __init__(self, rid, access, slots, min_fixtures, min_floor, capacity="per_fixture", needs_ceiling=False,
                 standalone=None, min_infra=0):
        self.id, self.access, self.slots = rid, access, slots
        self.min_infra = min_infra  # accessible infrastructure blocks required (honeydew troughs for pastures)
        # Fewer fixtures than this, in a chamber dominated by another function, become that room's auxiliary fixtures.
        self.standalone = standalone or min_fixtures
        self.min_fixtures, self.min_floor = min_fixtures, min_floor
        self.capacity, self.needs_ceiling = capacity, needs_ceiling


TYPES = {t.id: t for t in [
    RoomType("scent_chamber", "adjacent", 0, 1, 12, capacity="gathering"),
    RoomType("nursery", "adjacent", 4, 1, 6, standalone=2),
    RoomType("sleeping_quarters", "on_or_adjacent", 1, 1, 4, standalone=2),
    RoomType("storeroom", "adjacent", 1, 1, 4, standalone=3),
    RoomType("fungal_garden", "adjacent", 1, 1, 6, standalone=2),
    RoomType("bartering_hall", "on_or_adjacent", 1, 1, 9, standalone=2),
    RoomType("aphid_pasture", "on_or_adjacent", 1, 4, 20, needs_ceiling=True, min_infra=1),
]}


def fixture_type(state):
    if state is None:
        return None
    b = base_id(state)
    if b in FIXTURE_ROOM:
        return FIXTURE_ROOM[b]
    if b in FEEDING:
        return "aphid_pasture"
    return None


class World:
    def __init__(self, blocks=None, default="minecraft:stone", loaded=None):
        self.blocks = blocks or {}
        self.default = default
        self.loaded = loaded  # optional predicate(pos) -> bool
        self.reads = 0

    def get(self, p):
        self.reads += 1
        return self.blocks.get(p, self.default)

    def is_loaded(self, p):
        return self.loaded is None or self.loaded(p)


class Unloaded(Exception):
    pass


class Analyzer:
    def __init__(self, world):
        self.w = world
        self._space, self._walk, self._open = {}, {}, {}

    def col(self, p):
        if not self.w.is_loaded(p):
            raise Unloaded(p)
        return collision(self.w.get(p))

    def structural(self, p):
        s = self.w.get(p)
        return collision(s) >= 1.0 and base_id(s) not in FURNISHING

    def space(self, p):
        if p in self._space:
            return self._space[p]
        x, y, z = p
        c = self.col(p)
        below = self.col((x, y - 1, z))
        r = (self.col((x, y + 1, z)) == 0 and c <= 1.0 and not self.structural(p)
             and (c > 0 or 0.5 < below <= 1.5))
        self._space[p] = r
        return r

    def walkable(self, p):
        if p in self._walk:
            return self._walk[p]
        x, y, z = p
        c = self.col(p)
        below = self.col((x, y - 1, z))
        r = (c <= 0.5 and self.col((x, y + 1, z)) == 0 and (c > 0 or 0.5 < below <= 1.0)
             and (c <= 0.45 or self.col((x, y + 2, z)) == 0))
        self._walk[p] = r
        return r

    def step(self, p, dx, dz, pred):
        x, y, z = p
        for dy in (0, 1, -1):
            q = (x + dx, y + dy, z + dz)
            if pred(q):
                return q
        return None

    def thin(self, q, dx, dz):
        """q blocks the span but is a single free-standing column (pillar): space on both sides across the line."""
        x, y, z = q
        px, pz = -dz, dx
        return self.space((x + px, y, z + pz)) and self.space((x - px, y, z - pz))

    def span_step(self, q, sx, sz):
        """Next cell along a span; a single-width pillar is stepped over (counts as two cells)."""
        n = self.step(q, sx, sz, self.space)
        if n is not None:
            return n, 1
        x, y, z = q
        block = (x + sx, y, z + sz)
        if not self.space(block) and self.thin(block, sx, sz):
            beyond = self.step(block, sx, sz, self.space)
            if beyond is not None:
                return beyond, 2
        return None, 0

    def is_open(self, p):
        if p in self._open:
            return self._open[p]
        r = self.space(p)
        if r:
            for dx, dz in SPAN_DIRS:
                span = 1
                for sx, sz in ((dx, dz), (-dx, -dz)):
                    q = p
                    steps = 0
                    while steps < SPAN_PROBE:
                        q, n = self.span_step(q, sx, sz)
                        if q is None:
                            break
                        span += n
                        steps += n
                if span < (OPEN_SPAN if dx == 0 or dz == 0 else OPEN_SPAN_DIAG):
                    r = False
                    break
        self._open[p] = r
        return r

    def overlooks(self, p, pred=None):
        """Cells (open by default, or matching pred) that share airspace with p across a terrace/mezzanine edge,
        in both directions: down over an edge next to p, and up to a deck edge above p."""
        pred = pred or self.is_open
        x, y, z = p
        out = []
        for dx, dz in H_DIRS:  # drop over an edge next to p
            n = (x + dx, y, z + dz)
            if self.col(n) != 0 or self.col((n[0], y - 1, n[2])) != 0:
                continue
            for k in range(1, OVERLOOK + 1):
                c = (n[0], y - k, n[2])
                if self.col(c) != 0:
                    break
                if pred(c):
                    out.append(c)
                    break
        for k in range(2, OVERLOOK + 1):  # look up the air column above p for a deck edge
            u = (x, y + k, z)
            if self.col(u) != 0:
                break
            for dx, dz in H_DIRS:
                m = (x + dx, y + k, z + dz)
                if pred(m):
                    out.append(m)
        return out

    def neighbours(self, p, pred):
        for dx, dz in H_DIRS:
            q = self.step(p, dx, dz, pred)
            if q is not None:
                yield q

    def access(self, pos, mode):
        x, y, z = pos
        out = []
        if mode == "on_or_adjacent" and self.walkable(pos):
            out.append(pos)
        for dx, dz in H_DIRS:
            for dy in (0, -1):
                q = (x + dx, y + dy, z + dz)
                if self.walkable(q):
                    out.append(q)
                    break
        return out

    # ------------------------------------------------------------------------------------------------
    def chamber(self, starts):
        """Returns (status, cells:set, open:set). status in ok/compact/corridor/unbounded/inaccessible."""
        starts = [s for s in starts if self.space(s)]
        if not starts:
            return "inaccessible", set(), set()
        # 1. Nearest open cell within SEED_REACH through space cells.
        seen, q, root = set(starts), deque((s, 0) for s in starts), None
        while q:
            p, d = q.popleft()
            if self.is_open(p):
                root = p
                break
            if d >= SEED_REACH:
                continue
            for n in list(self.neighbours(p, self.space)) + self.overlooks(p, self.space):
                if n not in seen:
                    seen.add(n)
                    q.append((n, d + 1))
        if root is None:
            return self.compact(starts)
        # 2. Open component.
        opened, q = {root}, deque([root])
        while q:
            p = q.popleft()
            for n in list(self.neighbours(p, self.is_open)) + self.overlooks(p):
                if n not in opened:
                    opened.add(n)
                    if len(opened) > OPEN_BUDGET:
                        return "unbounded", opened, opened
                    q.append(n)
        # 3. Fringe.
        cells, q = set(opened), deque((p, 0) for p in opened)
        while q:
            p, d = q.popleft()
            if d >= FRINGE:
                continue
            for n in list(self.neighbours(p, self.space)) + self.overlooks(p, self.space):
                if n not in cells and (not self.is_open(n) or self.pocket(n)):
                    cells.add(n)
                    q.append((n, d + 1))
        return "ok", cells, opened

    def pocket(self, p):
        """An open cell whose open component is tiny (a nook between furniture) is fringe, not another room."""
        seen, q = {p}, deque([p])
        while q:
            c = q.popleft()
            for n in self.neighbours(c, self.is_open):
                if n not in seen:
                    seen.add(n)
                    if len(seen) >= POCKET:
                        return False
                    q.append(n)
        return True

    def compact(self, starts):
        cells, q = set(starts), deque(starts)
        while q:
            p = q.popleft()
            for n in self.neighbours(p, self.space):
                if n not in cells:
                    cells.add(n)
                    if len(cells) > COMPACT_BUDGET:
                        return "corridor", cells, set()
                    q.append(n)
        return "compact", cells, set()

    def leads_somewhere(self, start, chamber, need=6):
        seen, q = {start}, deque([start])
        while q:
            p = q.popleft()
            for n in self.neighbours(p, self.space):
                if n not in seen and n not in chamber:
                    seen.add(n)
                    if len(seen) >= need:
                        return True
                    q.append(n)
        return False

    def entrances(self, cells):
        boundary = {}
        for p in cells:
            for n in self.neighbours(p, self.space):
                if n not in cells and self.leads_somewhere(n, cells):
                    boundary[p] = n
        # Cluster boundary cells.
        out, left = [], set(boundary)
        while left:
            s = left.pop()
            comp, q = [s], deque([s])
            while q:  # one doorway = boundary cells within 2 blocks of each other
                p = q.popleft()
                near = [n for n in left if abs(n[0] - p[0]) <= 2 and abs(n[2] - p[2]) <= 2 and abs(n[1] - p[1]) <= 1]
                for n in near:
                    left.discard(n)
                    comp.append(n)
                    q.append(n)
            cx = sum(c[0] for c in comp) / len(comp)
            cz = sum(c[2] for c in comp) / len(comp)
            out.append(min(comp, key=lambda c: (c[0] - cx) ** 2 + (c[2] - cz) ** 2))
        return sorted(out)

    def has_ceiling(self, p):
        x, y, z = p
        return any(self.col((x, y + k, z)) > 0 for k in range(2, CEILING_PROBE))


class Result:
    def __init__(self, status, rooms=(), cells=(), seen=(), boundary=(), inaccessible=()):
        self.status, self.rooms, self.cells, self.seen = status, list(rooms), set(cells), set(seen)
        self.boundary, self.inaccessible = list(boundary), list(inaccessible)


def analyze(world, seed):
    """Mirror of MyrmidChamberAnalyzer.analyze: status, rooms, covered fixtures and debug data."""
    a = Analyzer(world)
    try:
        st = world.get(seed)
        rtype = fixture_type(st)
        if rtype is None:
            return Result("not_a_fixture", seen={seed})
        starts = a.access(seed, TYPES[rtype].access)
        if a.space(seed):
            starts = [seed] + starts
        status, cells, opened = a.chamber(starts)
        fixtures, infra_seen = {}, {}
        for p in cells:  # fixtures in the chamber or set into its walls (alcove backs)
            for q in [p] + [(p[0] + dx, p[1], p[2] + dz) for dx, dz in H_DIRS]:
                it = INFRASTRUCTURE.get(base_id(world.get(q)))
                if it and q not in infra_seen.get(it, []):
                    infra_seen.setdefault(it, []).append(q)
                t = fixture_type(world.get(q))
                if t and q not in fixtures.get(t, []):
                    fixtures.setdefault(t, []).append(q)
        all_fx = {p for fx in fixtures.values() for p in fx} | {seed}
        if status not in ("ok", "compact"):
            return Result(status, cells=cells, seen=all_fx)
        boundary = sorted(p for p in cells if any((p[0] + dx, p[1], p[2] + dz) not in cells
                                                  and (p[0] + dx, p[1] + 1, p[2] + dz) not in cells
                                                  and (p[0] + dx, p[1] - 1, p[2] + dz) not in cells for dx, dz in H_DIRS))
        floor = [p for p in cells if a.walkable(p)]
        valid_by_type, inaccessible = {}, []
        for t, fx in sorted(fixtures.items()):
            rt = TYPES[t]
            valid, inter = [], set()
            for f in fx:
                acc = [q for q in a.access(f, rt.access) if q in cells]
                if acc:
                    valid.append(f)
                    inter.update(acc)
                elif t != "aphid_pasture":
                    inaccessible.append(f)
            if valid:
                valid_by_type[t] = (sorted(valid), inter)
        # Dominant function = most fixtures (scent chamber always dominates its chamber).
        order = sorted(valid_by_type, key=lambda t: (t != "scent_chamber", -len(valid_by_type[t][0]), t))
        rooms = []
        entrances = None
        for t in order:
            rt = TYPES[t]
            valid, inter = valid_by_type[t]
            standalone_needed = rt.min_fixtures if t == order[0] else max(rt.min_fixtures, rt.standalone)
            if len(valid) < standalone_needed or len(floor) < rt.min_floor:
                if rooms:
                    rooms[0]["auxiliary"][t] = valid
                continue
            infra = [q for q in infra_seen.get(t, []) if any(x in cells for x in a.access(q, "adjacent"))]
            if len(infra) < rt.min_infra:
                continue
            if rt.needs_ceiling and sum(a.has_ceiling(p) for p in floor) < 0.8 * len(floor):
                continue
            if rt.capacity == "gathering":
                cap = sum(1 for p in floor if any(abs(p[0] - f[0]) <= GATHER and abs(p[2] - f[2]) <= GATHER for f in valid)) // 2
            else:
                cap = len(valid) * max(1, rt.slots)
            if entrances is None:
                entrances = a.entrances(cells)
            xs, ys, zs = zip(*cells)
            rooms.append(dict(type=t, fixtures=valid, capacity=cap, interactions=sorted(inter), floor=len(floor),
                              entrances=entrances, status=status, auxiliary={"infrastructure": infra} if infra else {},
                              key=min(opened) if opened else min(cells),
                              min=(min(xs), min(ys), min(zs)), max=(max(xs), max(ys), max(zs))))
        return Result(status, rooms, cells, all_fx, boundary, inaccessible)
    except Unloaded:
        return Result("deferred", seen={seed})


def recognize(world, seed, colony="c0"):
    """Tuple form used by the older tests: (status, rooms, chamber_cells, fixtures_seen)."""
    r = analyze(world, seed)
    return r.status, r.rooms, r.cells, r.seen


def _overlap(a, b):
    ax0, ay0, az0 = a["min"]; ax1, ay1, az1 = a["max"]
    bx0, by0, bz0 = b["min"]; bx1, by1, bz1 = b["max"]
    ix = max(0, min(ax1, bx1) - max(ax0, bx0) + 1)
    iz = max(0, min(az1, bz1) - max(az0, bz0) + 1)
    area = min((ax1 - ax0 + 1) * (az1 - az0 + 1), (bx1 - bx0 + 1) * (bz1 - bz0 + 1))
    return ix * iz / max(1, area) if abs(ay0 - by0) <= 3 else 0.0


def assign_ids(previous, fresh):
    """Room identity across rescans (mirrors MyrmidRooms.toRoom): same type and (1) a shared fixture, else (2) chamber
    footprints overlapping >= 50 % on roughly the same level. Each previous id is reused at most once."""
    used = set()
    for r in fresh:
        best = None
        cands = [p for p in previous if p["type"] == r["type"] and p.get("id") not in used]
        shared = [p for p in cands if set(map(tuple, p["fixtures"])) & set(map(tuple, r["fixtures"]))]
        if shared:
            best = max(shared, key=lambda p: len(set(map(tuple, p["fixtures"])) & set(map(tuple, r["fixtures"]))))
        else:
            ov = [p for p in cands if _overlap(p, r) >= 0.5]
            if ov:
                best = max(ov, key=lambda p: _overlap(p, r))
        if best:
            r["id"] = best["id"]
            used.add(best["id"])
        else:
            r["id"] = f'{r["type"]}-{r["key"][0]}_{r["key"][1]}_{r["key"][2]}'
    return fresh


def recognize_all(world, colony_fixtures):
    """Full pass: analyse each unprocessed fixture once; fixtures covered by a chamber are not re-seeded."""
    done, rooms, statuses = set(), [], {}
    for f in sorted(colony_fixtures):
        if f in done:
            continue
        status, rs, cells, seen = recognize(world, f)
        statuses[f] = status
        done |= seen
        keys = {r["key"] for r in rooms}
        rooms += [r for r in rs if r["key"] not in keys]
    return rooms, statuses
