"""Exports Myrmid room templates (JSON for the mod), textured floor plans and cross-sections (PNG for the design doc).

Run: python3 scripts/myrmid/export.py
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(__file__))
from blocks import PALETTE, base_id, collision  # noqa: E402
from rooms import all_templates  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TEX = os.path.join(ROOT, "src/main/resources/assets/bugsbugsandmorebugs/textures/block")
OUT_JSON = os.path.join(ROOT, "src/main/resources/data/bugsbugsandmorebugs/myrmid_room_template")
OUT_PNG = os.path.join(ROOT, "docs/myrmid/plans")

# Mod blocks -> texture used for top views. Vanilla blocks get flat vanilla-like colours (no vanilla jar here).
TOP_TEX = {
    "packed_nest_earth": "packed_nest_earth", "smoothed_nest_earth": "smoothed_nest_earth",
    "resin_reinforced_nest_earth": "resin_reinforced_nest_earth",
    "decayed_resin_reinforced_nest_earth": "decayed_resin_reinforced_nest_earth", "clay_lining": "clay_lining",
    "nest_bricks": "nest_bricks", "mossy_nest_bricks": "mossy_nest_bricks", "cracked_nest_bricks": "cracked_nest_bricks",
    "chiseled_nest_bricks": "chiseled_nest_bricks", "resin_bricks": "resin_bricks", "carved_nest_stone": "carved_nest_stone",
    "weathered_carved_nest_stone": "weathered_carved_nest_stone", "nest_pillar": "nest_pillar_top",
    "nest_mosaic": "nest_mosaic", "smoothed_nest_earth_slab": "smoothed_nest_earth", "nest_mosaic_slab": "nest_mosaic",
    "nest_brick_wall": "nest_bricks", "resin_brick_wall": "resin_bricks", "carved_nest_stone_stairs": "carved_nest_stone",
    "scentstone": "scentstone_top_active", "brood_bedding": "brood_bedding_substrate", "nest_bedding": "nest_bedding_moss",
    "supply_crate": "supply_crate_lid", "bartering_mat": "bartering_mat_top", "fungal_bed": "fungal_bed_top_inoculated",
    "nest_fungus": "nest_fungus",
}
SIDE_TEX = dict(TOP_TEX, nest_pillar="nest_pillar", scentstone="scentstone_side_active", fungal_bed="fungal_bed_side",
                bartering_mat="bartering_mat_side")
FLAT = {
    "minecraft:air": None, "minecraft:moss_block": (89, 109, 45), "minecraft:moss_carpet": (98, 120, 50),
    "minecraft:rooted_dirt": (144, 104, 76), "minecraft:hanging_roots": (161, 115, 92),
    "minecraft:glow_lichen": (112, 130, 120), "minecraft:lantern": (232, 172, 82), "minecraft:shroomlight": (240, 146, 70),
    "minecraft:azalea_leaves": (90, 115, 44), "minecraft:flowering_azalea_leaves": (110, 120, 70),
    "minecraft:flowering_azalea": (120, 125, 80), "minecraft:pink_petals": (236, 160, 200),
    "minecraft:brown_mushroom": (150, 111, 81), "minecraft:red_mushroom": (200, 46, 45),
    "minecraft:spore_blossom": (206, 98, 160), "minecraft:mud": (60, 57, 61), "minecraft:stone": (125, 125, 125),
}
FIXTURE_MARK = {"scentstone": "@", "brood_bedding": "B", "nest_bedding": "N", "supply_crate": "C", "bartering_mat": "T",
                "fungal_bed": "F", "lantern": "L", "shroomlight": "O"}
_cache = {}


def tex(name, side=False):
    key = (name, side)
    if key in _cache:
        return _cache[key]
    img = None
    short = name.split(":")[1]
    if name.startswith("bugsbugsandmorebugs:"):
        t = (SIDE_TEX if side else TOP_TEX).get(short)
        path = os.path.join(TEX, f"{t}.png") if t else None
        if path and os.path.exists(path):
            img = Image.open(path).convert("RGBA").crop((0, 0, 16, 16))
    if img is None:
        col = FLAT.get(name, (150, 150, 150))
        if col is None:
            img = None
        else:
            img = Image.new("RGBA", (16, 16), col + (255,))
    _cache[key] = img
    return img


def label(draw, x, y, s, scale, color=(255, 255, 255)):
    draw.text((x * scale + scale * 0.3, y * scale + scale * 0.05), s, fill=color, stroke_width=2, stroke_fill=(0, 0, 0))


def plan(t, scale=24):
    (x0, y0, z0), (x1, y1, z1) = t.bounds()
    W, D = x1 - x0 + 1, z1 - z0 + 1
    img = Image.new("RGBA", (W * scale, D * scale), (38, 34, 32, 255))
    draw = ImageDraw.Draw(img)
    for x in range(W):
        for z in range(D):
            floor = t.grid.get((x, 0, z))
            at1 = t.grid.get((x, 1, z))
            at2 = t.grid.get((x, 2, z))
            if floor is None and at1 is None:
                continue
            s1 = PALETTE.get(at1) if at1 else None
            is_wall = s1 is not None and collision(s1) >= 1.0 and base_id(s1).split(":")[1] not in FIXTURE_MARK \
                and "leaves" not in s1 and "nest_pillar" not in s1
            block = s1 if (s1 and base_id(s1) != "minecraft:air") else PALETTE.get(floor)
            im = tex(base_id(block)) if block else None
            if im is not None:
                tile = im.resize((scale, scale), Image.NEAREST)
                if is_wall:
                    tile = Image.blend(tile, Image.new("RGBA", tile.size, (20, 16, 14, 255)), 0.55)
                img.paste(tile, (x * scale, z * scale))
            short = base_id(block).split(":")[1] if block else ""
            if short in FIXTURE_MARK:
                label(draw, x, z, FIXTURE_MARK[short], scale)
            elif "nest_pillar" in (s1 or ""):
                label(draw, x, z, "P", scale, (255, 230, 170))
            elif at2 and PALETTE.get(at2, "").startswith("minecraft:lantern"):
                label(draw, x, z, "l", scale, (255, 220, 120))
    for x, y, z, f in t.connectors:
        draw.rectangle([x * scale + 3, z * scale + 3, (x + 1) * scale - 3, (z + 1) * scale - 3], outline=(120, 220, 255), width=3)
    # grid
    for x in range(W + 1):
        draw.line([(x * scale, 0), (x * scale, D * scale)], fill=(0, 0, 0, 60))
    for z in range(D + 1):
        draw.line([(0, z * scale), (W * scale, z * scale)], fill=(0, 0, 0, 60))
    return img


def section(t, scale=24):
    (x0, y0, z0), (x1, y1, z1) = t.bounds()
    cz = round((z0 + z1) / 2)
    W, H = x1 - x0 + 1, y1 - y0 + 1
    img = Image.new("RGBA", (W * scale, H * scale), (38, 34, 32, 255))
    draw = ImageDraw.Draw(img)
    for x in range(W):
        for y in range(H):
            k = t.grid.get((x, y, cz))
            if k is None:
                continue
            s = PALETTE[k]
            if base_id(s) == "minecraft:air":
                img.paste(Image.new("RGBA", (scale, scale), (70, 62, 56, 255)), (x * scale, (H - 1 - y) * scale))
                continue
            im = tex(base_id(s), side=True)
            if im is not None:
                img.paste(im.resize((scale, scale), Image.NEAREST), (x * scale, (H - 1 - y) * scale))
            short = base_id(s).split(":")[1]
            if short in FIXTURE_MARK:
                label(draw, x, H - 1 - y, FIXTURE_MARK[short], scale)
    return img


def export_json(t):
    keys = sorted({k for k in t.grid.values()})
    (x0, y0, z0), (x1, y1, z1) = t.bounds()
    layers = []
    for y in range(y0, y1 + 1):
        rows = []
        for z in range(z0, z1 + 1):
            row = []
            for x in range(x0, x1 + 1):
                k = t.grid.get((x, y, z))
                row.append(" " if k is None else k)
            rows.append(row)
        layers.append(rows)
    # One character per cell: multi-char palette keys are remapped to unused single characters.
    pool = iter("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#$&*+=<>?/")
    single = {}
    used = {k for k in keys if len(k) == 1}
    for k in keys:
        if len(k) == 1:
            single[k] = k
        else:
            c = next(pool)
            while c in used:
                c = next(pool)
            used.add(c)
            single[k] = c
    return {
        "room_type": "bugsbugsandmorebugs:" + t.room_type if t.room_type != "tunnel" else "tunnel",
        "variant": t.variant,
        "size": [x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1],
        "notes": t.notes,
        "legend": {" ": "keep existing block (surrounding geology)", **{single[k]: PALETTE[k] for k in keys}},
        "layers_bottom_up": [["".join(single[c] if c != " " else " " for c in row) for row in rows] for rows in layers],
        "connectors": [{"pos": [x, y, z], "facing": f} for x, y, z, f in t.connectors],
    }


def main():
    os.makedirs(OUT_JSON, exist_ok=True)
    os.makedirs(OUT_PNG, exist_ok=True)
    for t in all_templates():
        with open(os.path.join(OUT_JSON, f"{t.name}.json"), "w") as f:
            json.dump(export_json(t), f, indent=1)
        plan(t).save(os.path.join(OUT_PNG, f"{t.name}_plan.png"))
        section(t).save(os.path.join(OUT_PNG, f"{t.name}_section.png"))
        print("exported", t.name, t.bounds()[1])
    with open(os.path.join(OUT_JSON, "index.json"), "w") as f:
        json.dump({"templates": sorted(t.name for t in all_templates())}, f, indent=1)


if __name__ == "__main__":
    main()
