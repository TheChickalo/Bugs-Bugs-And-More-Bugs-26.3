"""Block vocabulary shared by the Myrmid room template generator, recognition prototype and plan renderer.

Collision heights mirror the Java VoxelShapes (in blocks). Only the *maximum* collision height matters for the
recognition prototype; detailed shapes live in MyrmidColonyBlocks.java.
"""

NS = "bugsbugsandmorebugs"


def m(name):
    return f"{NS}:{name}"


# Short palette keys used in template JSON. Every id below is a real registered block (mod) or vanilla block.
PALETTE = {
    ".": "minecraft:air",
    # Nest earth and masonry
    "E": m("packed_nest_earth"),
    "S": m("smoothed_nest_earth"),
    "R": m("amber_reinforced_nest_earth"),
    "r": m("decayed_amber_reinforced_nest_earth"),
    "C": m("clay_lining"),
    "B": m("nest_bricks"),
    "b": m("mossy_nest_bricks"),
    "k": m("cracked_nest_bricks"),
    "X": m("chiseled_nest_bricks"),
    "Q": m("amber_bricks"),
    "K": m("carved_nest_stone"),
    "W": m("weathered_carved_nest_stone"),
    "P": m("nest_pillar"),
    "M": m("nest_mosaic"),
    "_": m("smoothed_nest_earth_slab"),
    "-": m("nest_mosaic_slab"),
    "|": m("nest_brick_wall"),
    "!": m("amber_brick_wall"),
    "^": m("carved_nest_stone_stairs") + "[half=top,facing=north]",
    # Functional fixtures
    "@": m("scentstone") + "[state=active]",
    "%": m("scentnode") + "[state=unregistered]",
    "n": m("nest_bedding") + "[facing=north]",
    "o": m("brood_bedding"),
    "c": m("supply_crate") + "[facing=north]",
    "t": m("bartering_mat"),
    "1": m("bartering_mat") + "[goods=seeds]",
    "2": m("bartering_mat") + "[goods=fungi]",
    "3": m("bartering_mat") + "[goods=mixed]",
    "f": m("fungal_bed") + "[stage=5]",
    "g": m("fungal_bed") + "[stage=3]",
    "h": m("fungal_bed") + "[stage=1]",
    "j": m("fungal_bed") + "[stage=6]",
    "u": m("nest_fungus") + "[fungi=3]",
    # Living Elsewhere accents (no Overworld/Nether blocks anywhere in Myrmid architecture)
    "m": m("cave_moss"),
    "~": m("liverwort") + "[segment_amount=4]",
    "d": m("rooted_loam"),
    "G": m("loam"),
    "g2": m("coarse_loam"),
    "v": m("cave_root_strands"),
    "y": m("glowworm_threads"),
    "L": m("lantern_bulb"),
    "l": m("glowshroom_cluster"),
    "O": m("glowing_amber"),
    "a": m("cedar_leaves") + "[persistent=true]",
    "A": m("flowering_mimosa_leaves") + "[persistent=true]",
    "z": m("anemone_flowers"),
    "z2": m("bellflowers"),
    "w": m("pink_clover") + "[segment_amount=4]",
    "x": m("glowshroom_cluster"),
    "q": m("cave_fern"),
    "s": m("hanging_forest_moss"),
    "%": m("silt"),
    "H": m("honeydew_trough") + "[level=2]",
    "Lv": m("lantern_vine"),
}

# Stair steps in tunnels: smoothed nest earth stairs facing the direction of the climb.
for _f, _k in (("north", "N"), ("south", "S"), ("east", "E"), ("west", "W")):
    PALETTE["^" + _k] = m("smoothed_nest_earth_stairs") + f"[facing={_f},half=bottom]"

# Facing-variant keys generated at runtime (bedding/crates turned toward the aisle).
for _f, _k in (("north", "N"), ("south", "S"), ("east", "E"), ("west", "W")):
    PALETTE["n" + _k] = m("nest_bedding") + f"[facing={_f}]"
    PALETTE["c" + _k] = m("supply_crate") + f"[facing={_f}]"


def base_id(state):
    return state.split("[")[0]


# Maximum collision height (blocks). Anything absent defaults to 1.0 (full cube).
COLLISION = {
    "minecraft:air": 0.0,
    m("nest_bedding"): 5 / 16, m("brood_bedding"): 6 / 16, m("bartering_mat"): 2 / 16,
    m("supply_crate"): 1.0, m("fungal_bed"): 1.0, m("scentstone"): 1.0, m("nest_fungus"): 0.0,
    m("smoothed_nest_earth_slab"): 0.5, m("nest_mosaic_slab"): 0.5,
    m("nest_brick_wall"): 1.5, m("amber_brick_wall"): 1.5,
    m("liverwort"): 0.0, m("pink_clover"): 0.0, m("cave_root_strands"): 0.0, m("glowworm_threads"): 0.0,
    m("lantern_bulb"): 0.0, m("lantern_vine"): 0.0, m("glowshroom_cluster"): 0.0, m("cave_fern"): 0.0,
    m("anemone_flowers"): 0.0, m("bellflowers"): 0.0, m("hanging_forest_moss"): 0.0,
    m("honeydew_trough"): 7 / 16,
    m("scentnode"): 11 / 16,
    m("crystal_cluster"): 7 / 16,  # CrystalClusterBlock.SHAPE: Block.box(4,0,4,12,7,12), amethyst-style hitbox
}

FIXTURE_ROOM = {  # mirrors data/bugsbugsandmorebugs/tags/block/myrmid_room/*.json
    m("scentstone"): "scent_chamber",
    m("brood_bedding"): "nursery",
    m("nest_bedding"): "sleeping_quarters",
    m("supply_crate"): "storeroom",
    m("fungal_bed"): "fungal_garden",
    m("bartering_mat"): "bartering_hall",
}
# Aphid feeding vegetation = AphidEntity.host(): #crops, #leaves, #flowers.
FEEDING = {m("cedar_leaves"), m("flowering_mimosa_leaves"), m("anemone_flowers"), m("bellflowers"),
           m("wild_violet"), m("pink_clover")}
LEAVES = {m("cedar_leaves"), m("flowering_mimosa_leaves")}
INFRASTRUCTURE = {m("honeydew_trough"): "aphid_pasture"}  # data/.../myrmid_room/aphid_pasture_infrastructure.json


FLUID = 3.0  # sentinel: fluids are never floor, never support (mirrors MyrmidChamberAnalyzer)

# Vanilla blocks allowed in Myrmid architecture: living moss (explicitly approved) and fluids (environment, not
# building material). Everything else must be registered by the mod.
VANILLA_ALLOWED = {"minecraft:air", "minecraft:moss_block", "minecraft:moss_carpet", "minecraft:water"}
COLLISION.update({"minecraft:moss_carpet": 1 / 16, "minecraft:moss_block": 1.0, "minecraft:water": FLUID})
NO_COLLISION_WORDS = ("flowstone_curtain", "speleothem", "glowshroom", "fern", "flowers",
                      "clover", "liverwort", "strands", "threads", "bulb", "vine", "hanging_forest_moss")


def props(state):
    if "[" not in state:
        return {}
    return dict(kv.split("=", 1) for kv in state[state.index("[") + 1:-1].split(","))


def collision(state):
    """Maximum collision height in blocks; FLUID for fluids. Rules mirror the blocks' real VoxelShapes."""
    if state is None:
        return 1.0
    b = base_id(state)
    if b == "bugsbugsandmorebugs:supply_crate" and props(state).get("open") == "true":
        return 14 / 16  # open crate: corner posts reach 14 px (MyrmidColonyBlocks.SupplyCrate.OPEN_SHAPE)
    if b in COLLISION:
        return COLLISION[b]
    short = b.split(":")[1]
    if short.endswith("_slab"):
        return 0.5 if props(state).get("type", "bottom") == "bottom" else 1.0
    if short.endswith("_wall") or short.endswith("_fence"):
        return 1.5
    if any(w in short for w in NO_COLLISION_WORDS):
        return 0.0
    return 1.0


_auto = [0]


def key(state):
    """Palette key for any block state (registers new states on demand)."""
    for k, v in PALETTE.items():
        if v == state:
            return k
    _auto[0] += 1
    k = f"#{_auto[0]}"
    PALETTE[k] = state
    return k


# ---------------------------------------------------------------------------------------------------------------
# Registry validation: every state used by templates/profiles must be a registered block with legal properties.
import json as _json
import os as _os

_ROOT = _os.path.abspath(_os.path.join(_os.path.dirname(__file__), "..", ".."))
_BS_DIRS = [_os.path.join(_ROOT, "src/main/resources/assets", NS, "blockstates"),
            _os.path.join(_ROOT, "src/main/generated/assets", NS, "blockstates")]
_EXTRA_PROPS = {  # properties a blockstate file may not enumerate (state is valid but rendered the same)
    m("cedar_leaves"): {"persistent", "distance", "waterlogged", "forest_distance"},
    m("flowering_mimosa_leaves"): {"persistent", "distance", "waterlogged", "forest_distance"},
    m("limestone_pillar"): {"axis"},
}


def _blockstate(short):
    for d in _BS_DIRS:
        p = _os.path.join(d, short + ".json")
        if _os.path.exists(p):
            return _json.load(open(p))
    return None


def validate_state(state):
    """Returns None if valid, else a reason string."""
    b = base_id(state)
    if b.startswith("minecraft:"):
        return None if b in VANILLA_ALLOWED else f"vanilla block not allowed: {b}"
    bs = _blockstate(b.split(":")[1])
    if bs is None:
        return f"unregistered or no blockstate: {b}"
    pr = props(state)
    if not pr:
        return None
    if "variants" in bs:
        keys = [dict(kv.split("=", 1) for kv in v.split(",") if "=" in kv) for v in bs["variants"]]
        names = set().union(*[set(k) for k in keys]) if keys else set()
        for k, v in pr.items():
            if k in _EXTRA_PROPS.get(b, ()):
                continue
            if k not in names:
                return f"{b} has no property {k}"
            if not any(kk.get(k) == v for kk in keys):
                return f"{b}: illegal value {k}={v}"
    return None
