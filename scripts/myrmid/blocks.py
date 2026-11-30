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
    "R": m("resin_reinforced_nest_earth"),
    "r": m("decayed_resin_reinforced_nest_earth"),
    "C": m("clay_lining"),
    "B": m("nest_bricks"),
    "b": m("mossy_nest_bricks"),
    "k": m("cracked_nest_bricks"),
    "X": m("chiseled_nest_bricks"),
    "Q": m("resin_bricks"),
    "K": m("carved_nest_stone"),
    "W": m("weathered_carved_nest_stone"),
    "P": m("nest_pillar"),
    "M": m("nest_mosaic"),
    "_": m("smoothed_nest_earth_slab"),
    "-": m("nest_mosaic_slab"),
    "|": m("nest_brick_wall"),
    "!": m("resin_brick_wall"),
    "^": m("carved_nest_stone_stairs") + "[half=top,facing=north]",
    # Functional fixtures
    "@": m("scentstone") + "[state=active]",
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
    # Living and vanilla accents
    "m": "minecraft:moss_block",
    "~": "minecraft:moss_carpet",
    "d": "minecraft:rooted_dirt",
    "v": "minecraft:hanging_roots",
    "y": "minecraft:glow_lichen[up=true]",
    "L": "minecraft:lantern[hanging=true]",
    "l": "minecraft:lantern",
    "O": "minecraft:shroomlight",
    "a": "minecraft:azalea_leaves[persistent=true]",
    "A": "minecraft:flowering_azalea_leaves[persistent=true]",
    "z": "minecraft:flowering_azalea",
    "w": "minecraft:pink_petals",
    "x": "minecraft:brown_mushroom",
    "q": "minecraft:red_mushroom",
    "s": "minecraft:spore_blossom",
    "%": "minecraft:mud",
}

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
    m("nest_brick_wall"): 1.5, m("resin_brick_wall"): 1.5,
    "minecraft:moss_carpet": 1 / 16, "minecraft:hanging_roots": 0.0, "minecraft:glow_lichen": 0.0,
    "minecraft:lantern": 9 / 16, "minecraft:flowering_azalea": 1.0, "minecraft:pink_petals": 0.0,
    "minecraft:brown_mushroom": 0.0, "minecraft:red_mushroom": 0.0, "minecraft:spore_blossom": 0.0,
    "minecraft:mud": 14 / 16,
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
FEEDING = {"minecraft:azalea_leaves", "minecraft:flowering_azalea_leaves", "minecraft:flowering_azalea",
           "minecraft:pink_petals", "minecraft:spore_blossom"}


def collision(state):
    if state is None:
        return 1.0
    return COLLISION.get(base_id(state), 1.0)
