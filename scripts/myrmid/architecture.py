"""Regional Myrmid architecture profiles (Umber, Red Clay, Ochre, Ash).

Profiles are data: data/bugsbugsandmorebugs/myrmid_architecture/<id>.json, shared with the Java side
(MyrmidArchitecture). This module turns a profile + seed into deterministic material, light and vegetation choices.

Founding culture vs local adaptation: a settlement's *profile* never changes along a tunnel; `adapt()` only shifts the
weights of a few roles (wall, geology) toward the local environment's stone, ramping in over `blend_distance` blocks.
"""
import hashlib
import json
import os

from blocks import key

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PROFILE_DIR = os.path.join(ROOT, "src/main/resources/data/bugsbugsandmorebugs/myrmid_architecture")
PROFILE_IDS = ("umber", "red_clay", "ochre", "ash")


def load(pid):
    with open(os.path.join(PROFILE_DIR, pid + ".json")) as f:
        return json.load(f)


PROFILES = {pid: load(pid) for pid in PROFILE_IDS}


def h01(*parts):
    """Deterministic hash in [0,1)."""
    d = hashlib.blake2b("|".join(map(str, parts)).encode(), digest_size=8).digest()
    return int.from_bytes(d, "big") / 2 ** 64


class Style:
    """Material resolver for one profile and one seed. Every choice is a pure function of (seed, role, position)."""

    def __init__(self, pid, seed=0, environment=None, env_strength=0.0):
        self.pid = pid
        self.p = PROFILES[pid]
        self.seed = seed
        self.env = environment
        self.env_strength = env_strength
        self.geo = dict(self.p["geometry"])
        # seeded variation of the culture's preferences (never outside what the culture allows)
        self.veg_factor = 0.75 + 0.5 * h01(seed, pid, "veg")
        self.weather_factor = 0.6 + 0.8 * h01(seed, pid, "weather")

    # -- weighted picks ----------------------------------------------------------------------------------
    def weights(self, role):
        mats = self.p["materials"].get(role) or {}
        if isinstance(mats, str):
            return {mats: 1}
        w = dict(mats)
        if self.env and self.env_strength > 0:
            ad = self.p.get("local_adaptation", {}).get("environments", {}).get(self.env, {}).get(role)
            if ad:
                total = sum(w.values()) or 1
                for st, wt in ad.items():
                    w[st] = w.get(st, 0) + wt * total / max(1, sum(ad.values())) * self.env_strength
        return w

    def pick(self, role, *pos, fallback="wall"):
        w = self.weights(role) or self.weights(fallback)
        items = sorted(w.items())
        total = sum(v for _, v in items)
        r = h01(self.seed, self.pid, role, *pos) * total
        for st, v in items:
            r -= v
            if r < 0:
                return key(st)
        return key(items[-1][0])

    def wall(self, x, y, z):
        """Wall block with geology exposure and weathering applied (seeded)."""
        if h01(self.seed, "geo", x, y, z) < self.p.get("geology_exposure", 0):
            return self.pick("geology", x, y, z)
        if h01(self.seed, "wth", x, y, z) < self.p.get("weathering", 0) * self.weather_factor:
            return self.pick("weathered", x, y, z)
        if y <= 1 and self.p["materials"].get("wall_base"):
            return self.pick("wall_base", x, y, z)
        return self.pick("wall", x, y, z)

    def ceiling(self, x, z, y=0):
        if h01(self.seed, "cgeo", x, z) < self.p.get("geology_exposure", 0) * 0.6:
            return self.pick("geology", x, y, z)
        return self.pick("ceiling", x, y, z)

    def floor(self, x, z):
        return self.pick("floor", x, 0, z)

    def one(self, role):
        st = self.p["materials"][role]
        return key(st if isinstance(st, str) else sorted(st.items(), key=lambda kv: -kv[1])[0][0])

    def stairs(self, facing, half="bottom"):
        return key(f"{self.p['materials']['stairs']}[facing={facing},half={half}]")

    def slab(self, kind="bottom"):
        return key(f"{self.p['materials']['slab']}[type={kind}]")

    def light(self, kind):
        st = self.p["lighting"].get(kind) or self.p["lighting"]["embedded"]
        if "lantern_bulb" in st or "glowworm" in st or "strands" in st:
            return key(st)
        return key(st)

    def embedded_ok(self, *pos):
        return h01(self.seed, "emb", *pos) < self.p["lighting"].get("embedded_rarity", 1.0)

    def veg(self, kind, *pos, agricultural=False, scale=1.0):
        v = self.p["vegetation"]
        permitted = v.get("permitted", "everywhere")
        if permitted == "agricultural" and not agricultural:
            return None
        mats = v.get(kind) or {}
        if not mats:
            return None
        density = v.get("density", 0.1) * self.veg_factor * scale
        if agricultural and permitted != "everywhere":
            density = max(density, 0.12 * scale)
        if h01(self.seed, "veg", kind, *pos) >= density:
            return None
        items = sorted(mats.items())
        total = sum(w for _, w in items)
        r = h01(self.seed, "vegpick", kind, *pos) * total
        for st, w in items:
            r -= w
            if r < 0:
                return key(st)
        return key(items[-1][0])
