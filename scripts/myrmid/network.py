"""Reference model of the Myrmid colony network (mirrors entity/myrmid/MyrmidNetwork.java).

A colony is founded only by its Scentstone (the anchor, source of the colony UUID). Scentnodes extend it:

  * coverage of an anchor or node = a vertical cylinder: horizontal radius R (32), vertical range +-V (48);
    recruitment uses the smaller horizontal radius (16) with the same vertical range;
  * territory = union of the coverage of the anchor and every *connected* node (never one growing central radius);
  * a node registers only when placed inside its colony's connected territory; it then belongs to that colony for good
    (no other colony can claim it, workers are never silently moved);
  * two elements are linked when either lies inside the other's coverage; a node is connected while a chain of links
    leads to the anchor - redundant chains are fine, losing one keeps the node connected;
  * a destroyed node is removed and connectivity recomputed: nodes cut off become ISOLATED, keeping their colony id;
    restoring a link (or the node) reconnects them; if the anchor itself is destroyed its nodes become ABANDONED;
  * unloaded chunks are never evidence of destruction: an element is only removed when its block is seen to be gone.
"""
from dataclasses import dataclass, field

R, V, RECRUIT, ANCHOR_RECRUIT = 32, 48, 16, 16
UNREGISTERED, ACTIVE, ISOLATED, ABANDONED = "unregistered", "active", "isolated", "abandoned"


def covers(centre, pos, r=R, v=V):
    dx, dz, dy = pos[0] - centre[0], pos[2] - centre[2], pos[1] - centre[1]
    return dx * dx + dz * dz <= r * r and abs(dy) <= v


def linked(a, b):
    return covers(a, b) or covers(b, a)


@dataclass
class Colony:
    id: str
    anchor: tuple
    nodes: dict = field(default_factory=dict)  # pos -> status


class Network:
    def __init__(self):
        self.colonies = {}
        self.node_owner = {}  # pos -> colony id (persisted ownership, never transferred)
        self.abandoned = {}   # pos -> former colony id

    # -- anchors -----------------------------------------------------------------------------------------------
    def found(self, cid, anchor):
        self.colonies[cid] = Colony(cid, anchor)
        return self.colonies[cid]

    def destroy_anchor(self, cid):
        c = self.colonies.pop(cid)
        for p in c.nodes:
            self.node_owner[p] = cid  # identity kept: abandoned nodes never join another colony
            self.abandoned[p] = cid
        return c

    # -- queries -----------------------------------------------------------------------------------------------
    def elements(self, cid):
        c = self.colonies[cid]
        return [c.anchor] + sorted(p for p, s in c.nodes.items() if s == ACTIVE)

    def in_territory(self, cid, pos):
        return any(covers(e, pos) for e in self.elements(cid))

    def owner(self, pos):
        """Colony owning a position: inside its territory; overlaps go to the nearest covering element (ties: id)."""
        best = None
        for cid in sorted(self.colonies):
            for e in self.elements(cid):
                if covers(e, pos):
                    d = (e[0] - pos[0]) ** 2 + (e[2] - pos[2]) ** 2 + (e[1] - pos[1]) ** 2
                    if best is None or d < best[0]:
                        best = (d, cid)
        return best[1] if best else None

    def recruiter(self, pos):
        best = None
        for cid in sorted(self.colonies):
            for e in self.elements(cid):
                if covers(e, pos, RECRUIT, V):
                    d = (e[0] - pos[0]) ** 2 + (e[2] - pos[2]) ** 2 + (e[1] - pos[1]) ** 2
                    if best is None or d < best[0]:
                        best = (d, cid)
        return best[1] if best else None

    def nearest_section(self, cid, pos):
        """Where a worker outside the territory heads: the nearest connected element, not always the anchor."""
        return min(self.elements(cid), key=lambda e: (e[0] - pos[0]) ** 2 + (e[2] - pos[2]) ** 2 + (e[1] - pos[1]) ** 2)

    # -- nodes -------------------------------------------------------------------------------------------------
    def place_node(self, pos):
        """Registers a node placed at pos. Returns its status; it never founds a colony."""
        if pos in self.node_owner:  # restored node: its colony is fixed
            cid = self.node_owner[pos]
            if cid not in self.colonies:
                return ABANDONED
            self.colonies[cid].nodes[pos] = ISOLATED
            self.recompute(cid)
            return self.colonies[cid].nodes[pos]
        cid = self.owner(pos)
        if cid is None:
            return UNREGISTERED
        self.node_owner[pos] = cid
        self.colonies[cid].nodes[pos] = ACTIVE
        self.recompute(cid)
        return self.colonies[cid].nodes[pos]

    def destroy_node(self, pos, loaded=True):
        if not loaded:  # an unloaded chunk is not a destroyed node
            return False
        cid = self.node_owner.get(pos)
        if cid in self.colonies and pos in self.colonies[cid].nodes:
            del self.colonies[cid].nodes[pos]
            self.recompute(cid)
        return True

    def recompute(self, cid):
        c = self.colonies[cid]
        reached, frontier = {c.anchor}, [c.anchor]
        pending = set(c.nodes)
        while frontier:
            cur = frontier.pop()
            for p in list(pending):
                if linked(cur, p):
                    pending.discard(p)
                    reached.add(p)
                    frontier.append(p)
        for p in c.nodes:
            c.nodes[p] = ACTIVE if p in reached else ISOLATED


def plan_coverage(anchor, targets, candidates, already=()):
    """Greedy: smallest set of node positions (from candidates, each inside the growing territory) that covers every
    target cell. candidates: list of (pos, kind) with kind 'room' (in an existing room) or 'satellite'.
    Rooms win ties so no chamber is generated when an existing room can host the node."""
    elements = [anchor] + list(already)
    remaining = {t for t in targets if not any(covers(e, t) for e in elements)}
    chosen = []
    while remaining:
        best = None
        for pos, kind in candidates:
            if pos in elements or not any(covers(e, pos) for e in elements):
                continue
            gain = sum(1 for t in remaining if covers(pos, t))
            if gain == 0:
                continue
            score = (gain * (1.25 if kind == "room" else 1.0), kind == "room")  # hosting rooms first
            if best is None or score > best[0]:
                best = (score, pos, kind)
        if best is None:
            break
        _, pos, kind = best
        chosen.append((pos, kind))
        elements.append(pos)
        remaining = {t for t in remaining if not covers(pos, t)}
    return chosen, remaining
