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

ASSETS = os.path.join(ROOT, "src/main/resources/assets/bugsbugsandmorebugs")
TOP_KEYS = ("top", "all", "end", "texture", "cross", "plant", "up", "lid", "substrate", "moss", "particle", "side")
SIDE_KEYS = ("side", "all", "texture", "cross", "plant", "particle", "top")
_cache = {}


GEN_ASSETS = os.path.join(ROOT, "src/main/generated/assets/bugsbugsandmorebugs")


def _find(sub, name):
    for base in (ASSETS, GEN_ASSETS):
        p = os.path.join(base, sub, name)
        if os.path.exists(p):
            return p
    return None


def _model_textures(short):
    """Texture map of the first model the block's blockstate points at (follows parents inside the mod)."""
    bs = _find("blockstates", short + ".json")
    if not bs:
        return {}
    d = json.load(open(bs))
    if "variants" in d:
        v = next(iter(d["variants"].values()))
    else:
        v = d["multipart"][0]["apply"]
    model = (v[0] if isinstance(v, list) else v)["model"]
    out = {}
    while model and model.startswith("bugsbugsandmorebugs:"):
        mp = _find("models", model.split(":")[1] + ".json")
        if not mp:
            break
        md = json.load(open(mp))
        for k, t in md.get("textures", {}).items():
            out.setdefault(k, t)
        model = md.get("parent")
    return out


def tex(name, side=False):
    """16x16 tile for a block id, read from the mod's own assets (None = air)."""
    key = (name, side)
    if key in _cache:
        return _cache[key]
    img = None
    if name == "minecraft:air":
        _cache[key] = None
        return None
    short = name.split(":")[1]
    textures = _model_textures(short)
    for k in (SIDE_KEYS if side else TOP_KEYS):
        t = textures.get(k)
        while t and t.startswith("#"):
            t = textures.get(t[1:])
        if t and t.startswith("bugsbugsandmorebugs:"):
            path = os.path.join(ASSETS, "textures", t.split(":")[1] + ".png")
            if os.path.exists(path):
                img = Image.open(path).convert("RGBA").crop((0, 0, 16, 16))
                break
    if img is None:
        path = os.path.join(TEX, short + ".png")
        if os.path.exists(path):
            img = Image.open(path).convert("RGBA").crop((0, 0, 16, 16))
    if img is None:
        img = Image.new("RGBA", (16, 16), (120, 120, 120, 255))
    if img.getextrema()[3][0] < 255:  # cut-out plant: lay it over a dark floor so it reads in plan
        base = Image.new("RGBA", (16, 16), (52, 44, 38, 255))
        base.alpha_composite(img)
        img = base
    _cache[key] = img
    return img


FIXTURE_MARK = {"scentstone": "@", "brood_bedding": "B", "nest_bedding": "N", "supply_crate": "C", "bartering_mat": "T",
                "fungal_bed": "F", "honeydew_trough": "H"}


def label(draw, x, y, s, scale, color=(255, 255, 255)):
    draw.text((x * scale + scale * 0.3, y * scale + scale * 0.05), s, fill=color, stroke_width=2, stroke_fill=(0, 0, 0))


def plan(t, scale=24):
    (x0, y0, z0), (x1, y1, z1) = t.bounds()
    W, D = x1 - x0 + 1, z1 - z0 + 1
    img = Image.new("RGBA", (W * scale, D * scale), (38, 34, 32, 255))
    draw = ImageDraw.Draw(img)
    for x in range(W):
        for z in range(D):
            # floor level of this column: the lowest non-solid cell resting on something solid (tunnels climb)
            fy = 1
            for yy in range(1, 12):
                k_here, k_below = t.grid.get((x, yy, z)), t.grid.get((x, yy - 1, z))
                if k_here and k_below and collision(PALETTE[k_here]) < 1.0 and collision(PALETTE[k_below]) >= 0.5 \
                        and PALETTE[k_below] != "minecraft:air":
                    fy = yy
                    break
            floor = t.grid.get((x, fy - 1, z))
            at1 = t.grid.get((x, fy, z))
            at2 = t.grid.get((x, fy + 1, z))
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
            elif at2 and "glowshroom_cluster" in PALETTE.get(at2, ""):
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


def save_png(img, path):
    """Palette-quantised so the docs stay small in the repository."""
    img.convert("RGB").quantize(256, method=Image.Quantize.MEDIANCUT).save(path, optimize=True)


def main():
    os.makedirs(OUT_JSON, exist_ok=True)
    os.makedirs(OUT_PNG, exist_ok=True)
    for t in all_templates():
        with open(os.path.join(OUT_JSON, f"{t.name}.json"), "w") as f:
            json.dump(export_json(t), f, indent=1)
        save_png(plan(t), os.path.join(OUT_PNG, f"{t.name}_plan.png"))
        save_png(section(t), os.path.join(OUT_PNG, f"{t.name}_section.png"))
        print("exported", t.name, t.bounds()[1])
    with open(os.path.join(OUT_JSON, "index.json"), "w") as f:
        json.dump({"templates": sorted(t.name for t in all_templates())}, f, indent=1)


if __name__ == "__main__":
    main()
