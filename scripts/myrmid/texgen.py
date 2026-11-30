"""Vanilla-style 16x16 textures for the Myrmid block set.

Conventions copied from vanilla stone/brick/dirt textures:
  * 4-6 tone palettes per material, light from the top-left
  * bricks: 1 px mortar, a lit top row and lit left column per brick, darker bottom row, sparse 1-2 px speckle
  * earth: clustered (not per-pixel) speckle so the surface reads at a distance without shimmering
  * deterministic: the same seed always gives the same pixels, so re-running changes nothing

Run: python3 scripts/myrmid/texgen.py [--preview]   (writes into textures/block, preview sheet to /tmp)
"""
import os
import random
import sys

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TEX = os.path.join(ROOT, "src/main/resources/assets/bugsbugsandmorebugs/textures/block")


def hexes(*h):
    return [tuple(int(x[i:i + 2], 16) for i in (1, 3, 5)) for x in h]


# Palettes dark -> light. Hues kept from the existing assets; only the drawing changes.
P = {
    "earth": hexes("#3b2a20", "#4f3829", "#634633", "#76563f", "#8a674c", "#9c7a5c"),
    "smooth": hexes("#5a4433", "#6c5340", "#7c614c", "#8a6e57", "#977b63", "#a3876e"),
    "brick": hexes("#2e211a", "#4a3427", "#5f4432", "#73543e", "#86644a", "#987557"),
    "mortar": hexes("#2a1f19", "#3a2b22"),
    "resin": hexes("#3a1d08", "#5c2f0c", "#7e4512", "#a15e18", "#c47c25", "#e09d3c"),
    "carved": hexes("#3d3439", "#4e444a", "#5f555b", "#70666b", "#827879", "#958b8a"),
    "clay": hexes("#6b3f2a", "#7e4b33", "#8f583c", "#9e6545", "#ab714f", "#b97f5b"),
    "moss": hexes("#2f4a24", "#3f5f2d", "#4f7336", "#638a41", "#7a9f4e"),
    "mosaic_a": hexes("#7a3d22", "#9a5130", "#b5683e"),
    "mosaic_b": hexes("#a88653", "#c2a26a", "#d6b980"),
    "mosaic_c": hexes("#3f2b20", "#553a2a", "#6a4a35"),
    "wood": hexes("#3e2a1a", "#553a24", "#6b4b2f", "#80603b", "#957247"),
    "glow": hexes("#8a3f0c", "#b85c12", "#e0861f", "#f6b23b", "#ffd76a", "#fff2b0"),
    "honeydew": hexes("#9c8a2c", "#b9a63d", "#d4c25a", "#e7d97e", "#f4eaa6"),
    "dark": hexes("#1f1612", "#2b1f18", "#38291f"),
}


def img():
    return Image.new("RGBA", (16, 16))


def fill(im, pal, idx):
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), pal[idx] + (255,))


def clustered(im, pal, base, seed, density=0.16, spread=(-2, -1, 1, 2), mask=None):
    """Vanilla dirt-style speckle: small 1-3 px clusters, light and dark, never per-pixel noise."""
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            if mask and not mask(x, y):
                continue
            im.putpixel((x, y), pal[base] + (255,))
    n = int(256 * density / 2)
    for _ in range(n):
        x, y = rnd.randrange(16), rnd.randrange(16)
        d = rnd.choice(spread)
        c = pal[max(0, min(len(pal) - 1, base + d))] + (255,)
        cells = [(x, y)] + rnd.sample([(x + 1, y), (x, y + 1), (x - 1, y)], rnd.randint(0, 2))
        for cx, cy in cells:
            if 0 <= cx < 16 and 0 <= cy < 16 and (not mask or mask(cx, cy)):
                im.putpixel((cx, cy), c)


def bricks(im, pal, mortar, seed, row_h=4, brick_w=8, offset=4, crack=False, speck=0.10):
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), mortar[0] + (255,))
    for r in range(16 // row_h):
        y0 = r * row_h
        shift = offset if r % 2 else 0
        for b in range(-1, 16 // brick_w + 1):
            x0 = b * brick_w + shift
            base = rnd.choice((2, 3, 3, 4))
            for yy in range(y0, y0 + row_h - 1):
                for xx in range(x0, x0 + brick_w - 1):
                    if not (0 <= xx < 16):
                        continue
                    t = base
                    if yy == y0:
                        t = base + 1                       # lit top edge
                    elif yy == y0 + row_h - 2:
                        t = base - 1                       # shaded bottom edge
                    if xx == x0 and yy != y0:
                        t = min(t, base)                   # left edge never darker than face
                    if xx == x0 + brick_w - 2 and yy > y0:
                        t = base - 1                       # right edge shade
                    if rnd.random() < speck and y0 < yy < y0 + row_h - 2:
                        t += rnd.choice((-1, 1))
                    im.putpixel((xx % 16, yy), pal[max(0, min(len(pal) - 1, t))] + (255,))
            # mortar shadow under each brick
            yy = y0 + row_h - 1
            for xx in range(x0, x0 + brick_w - 1):
                if 0 <= xx < 16:
                    im.putpixel((xx % 16, yy), mortar[1] + (255,) if rnd.random() < 0.5 else mortar[0] + (255,))
    if crack:
        x, y = 5, 0
        path = [(5, 0), (5, 1), (6, 2), (6, 3), (7, 4), (7, 5), (6, 6), (6, 7), (7, 8), (8, 9), (8, 10), (9, 11),
                (10, 11), (11, 12), (11, 13), (12, 14), (12, 15), (2, 9), (3, 10), (3, 11), (4, 12)]
        for px, py in path:
            im.putpixel((px, py), mortar[0] + (255,))


def overlay_moss(im, seed, amount=0.33):
    rnd = random.Random(seed)
    moss = P["moss"]
    # moss creeps down from the top and gathers in mortar lines
    for x in range(16):
        depth = rnd.randint(1, 5) if rnd.random() < 0.8 else 0
        for y in range(depth):
            im.putpixel((x, y), moss[rnd.choice((1, 2, 2, 3))] + (255,))
        if depth:
            im.putpixel((x, depth), moss[0] + (255,))
    for _ in range(int(16 * amount)):
        x, y = rnd.randrange(16), rnd.randrange(4, 16)
        for cx, cy in ((x, y), (x + 1, y), (x, y + 1)):
            if 0 <= cx < 16 and 0 <= cy < 16:
                im.putpixel((cx, cy), moss[rnd.choice((1, 2, 3))] + (255,))


def carved(im, pal, seed, weathered=False):
    """Two large ashlar blocks per row with bevels (vanilla polished deepslate / tuff bricks feel)."""
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), pal[0] + (255,))
    blocks = [(0, 0, 9, 8), (9, 0, 7, 8), (0, 8, 5, 8), (5, 8, 11, 8)]
    for bx, by, bw, bh in blocks:
        base = rnd.choice((2, 3))
        for yy in range(by, by + bh - 1):
            for xx in range(bx, bx + bw - 1):
                t = base
                if yy == by or xx == bx:
                    t = base + 2
                elif yy == by + bh - 2 or xx == bx + bw - 2:
                    t = base - 1
                elif rnd.random() < 0.08:
                    t = base + rnd.choice((-1, 1))
                im.putpixel((xx, yy), pal[max(0, min(len(pal) - 1, t))] + (255,))
    if weathered:
        moss = P["moss"]
        for _ in range(7):
            x, y = rnd.randrange(16), rnd.randrange(16)
            for cx, cy in ((x, y), (x + 1, y), (x, y + 1), (x + 1, y + 1)):
                if 0 <= cx < 16 and 0 <= cy < 16 and rnd.random() < 0.8:
                    im.putpixel((cx, cy), moss[rnd.choice((1, 2))] + (255,))
        for px, py in ((3, 2), (4, 3), (4, 4), (12, 10), (12, 11), (13, 12)):
            im.putpixel((px, py), pal[0] + (255,))


def make():
    out = {}
    # --- earths -------------------------------------------------------------------------------------
    im = img(); clustered(im, P["earth"], 3, 11, density=0.34)
    for y in (5, 11):  # faint compression layers
        for x in range(16):
            if (x * 7 + y) % 5:
                im.putpixel((x, y), P["earth"][2] + (255,))
    out["packed_nest_earth"] = im
    im = img(); clustered(im, P["smooth"], 3, 12, density=0.14, spread=(-1, 1)); out["smoothed_nest_earth"] = im
    im = img(); clustered(im, P["clay"], 3, 13, density=0.12, spread=(-1, 1))
    for y in (3, 8, 13):  # hand-smoothed lining strokes
        for x in range(16):
            if (x + y) % 6 < 4:
                im.putpixel((x, y), P["clay"][4] + (255,))
    out["clay_lining"] = im
    import math
    for name, dec in (("resin_reinforced_nest_earth", False), ("decayed_resin_reinforced_nest_earth", True)):
        im = img(); clustered(im, P["earth"], 2, 14, density=0.3)
        res = P["resin"]
        rnd = random.Random(17)
        # two wavy resin seams that wrap seamlessly (period 16), lit above, shadowed below
        seams = []
        for base, ph in ((3, 0.0), (11, 2.1)):
            ys = [base + round(1.2 * math.sin(2 * math.pi * x / 16 + ph)) for x in range(16)]
            seams.append(ys)
        for ys in seams:
            for x in range(16):
                y = ys[x]
                if dec and (x * 5 + y) % 6 == 0:
                    continue  # broken seam
                im.putpixel((x, (y - 1) % 16), (res[2] if not dec else res[1]) + (255,))
                im.putpixel((x, y % 16), (res[4] if not dec else res[2]) + (255,))
                im.putpixel((x, (y + 1) % 16), (res[3] if not dec else res[1]) + (255,))
                im.putpixel((x, (y + 2) % 16), P["earth"][0] + (255,))
        # short vertical struts tying the seams together
        for sx in (4, 12):
            for y in range(seams[0][sx] + 2, seams[1][sx] - 1):
                if dec and y % 3 == 0:
                    continue
                im.putpixel((sx, y), (res[3] if not dec else res[1]) + (255,))
                im.putpixel((sx + 1, y), P["earth"][1] + (255,))
        if dec:
            for px, py in ((8, 6), (8, 7), (9, 8), (9, 9), (1, 14), (2, 15)):
                im.putpixel((px, py), P["dark"][0] + (255,))
            moss = P["moss"]
            for x, y in ((6, 1), (7, 1), (7, 0), (13, 9), (14, 9), (14, 8), (2, 13)):
                im.putpixel((x, y), moss[rnd.choice((1, 2))] + (255,))
        out[name] = im
    # --- bricks -------------------------------------------------------------------------------------
    im = img(); bricks(im, P["brick"], P["mortar"], 21); out["nest_bricks"] = im
    im = img(); bricks(im, P["brick"], P["mortar"], 21, crack=True); out["cracked_nest_bricks"] = im
    im = img(); bricks(im, P["brick"], P["mortar"], 21); overlay_moss(im, 22); out["mossy_nest_bricks"] = im
    im = img(); bricks(im, P["resin"], hexes("#24120a", "#3a1d08"), 23, speck=0.06)
    for r in range(4):  # glossy highlight pixel per brick
        y = r * 4
        for x in ((2, 10) if r % 2 == 0 else (6, 14)):
            im.putpixel((x, y + 1), P["resin"][5] + (255,))
    out["resin_bricks"] = im
    # chiseled: a recessed panel with a carved Myrmid head (antennae, head, mandibles), like vanilla chiseled bricks
    im = img(); pal = P["brick"]; rnd = random.Random(24)
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                t = 0
            elif edge == 1:
                t = 4 if (x == 1 or y == 1) else 2       # lit outer frame
            elif edge == 2:
                t = 1 if (x == 2 or y == 2) else 4       # recess: shadow top-left, light bottom-right
            else:
                t = 3 if rnd.random() > 0.1 else 2
            im.putpixel((x, y), pal[t] + (255,))
    glyph = ["A........A", ".A......A.", "..A....A..", "...HHHH...", "..HHHHHH..",
             "..H.HH.H..", "..HHHHHH..", "...HHHH...", "..M....M..", "...M..M..."]
    for gy, row in enumerate(glyph):
        for gx, ch in enumerate(row):
            x, y = gx + 3, gy + 3
            if ch != ".":
                im.putpixel((x, y), pal[1] + (255,))
                if x + 1 < 13 and y + 1 < 13 and row[gx + 1:gx + 2] in (".", "") :
                    im.putpixel((x + 1, y), pal[4] + (255,))
    out["chiseled_nest_bricks"] = im
    # --- carved stone ---------------------------------------------------------------------------------
    im = img(); carved(im, P["carved"], 31); out["carved_nest_stone"] = im
    im = img(); carved(im, P["carved"], 31, weathered=True); out["weathered_carved_nest_stone"] = im
    # pillar side: fluted like vanilla quartz/purpur pillar
    im = img(); pal = P["carved"]
    for y in range(16):
        for x in range(16):
            t = (3, 4, 4, 3, 2, 1, 2, 3)[x % 8] if 0 < x < 15 else 1
            if y in (0, 15):
                t = 1 if y == 15 else 5
            if y in (1, 14):
                t = 2 if y == 14 else 4
            im.putpixel((x, y), pal[t] + (255,))
    out["nest_pillar"] = im
    im = img()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            t = {7.5: 1, 6.5: 4, 5.5: 3, 4.5: 2, 3.5: 3, 2.5: 4, 1.5: 3, 0.5: 2}[d]
            im.putpixel((x, y), pal[t] + (255,))
    out["nest_pillar_top"] = im
    # mosaic: 4x4 tiles (3 px + 1 px grout), a radial medallion pattern that tiles seamlessly
    im = img()
    layout = ["ABAB", "BCCB", "BCCB", "ABAB"]
    grout = P["mortar"][1]
    for ty in range(4):
        for tx in range(4):
            key = layout[ty][tx]
            pal = {"A": P["mosaic_a"], "B": P["mosaic_b"], "C": P["mosaic_c"]}[key]
            for yy in range(3):
                for xx in range(3):
                    t = 1
                    if yy == 0 or xx == 0:
                        t = 2
                    if yy == 2 and xx == 2:
                        t = 0
                    im.putpixel((tx * 4 + xx, ty * 4 + yy), pal[t] + (255,))
            for k in range(4):
                im.putpixel((tx * 4 + 3, ty * 4 + k), grout + (255,))
                im.putpixel((tx * 4 + k, ty * 4 + 3), grout + (255,))
    out["nest_mosaic"] = im
    # --- crate lid: planks with resin corner caps (no longer the bedding weave) ---------------------
    im = img(); pal = P["wood"]; rnd = random.Random(41)
    for y in range(16):
        plank = y // 4
        for x in range(16):
            t = 2 + (plank % 2)
            if y % 4 == 0:
                t += 1
            if y % 4 == 3:
                t = 0
            if rnd.random() < 0.08 and y % 4 in (1, 2):
                t -= 1
            im.putpixel((x, y), pal[max(0, t)] + (255,))
    for x, y in ((3, 1), (12, 1), (3, 9), (12, 9), (7, 5), (8, 13)):  # pegs
        im.putpixel((x, y), pal[0] + (255,))
    for cx, cy in ((0, 0), (14, 0), (0, 14), (14, 14)):
        for dx in (0, 1):
            for dy in (0, 1):
                im.putpixel((cx + dx, cy + dy), P["resin"][3 if dx == dy == 0 else 2] + (255,))
    out["supply_crate_lid"] = im
    # --- new blocks --------------------------------------------------------------------------------
    im = img(); g = P["glow"]; rnd = random.Random(51)
    clustered(im, g, 2, 52, density=0.25, spread=(-1, 1))
    for _ in range(9):  # bright fungal inclusions suspended in resin
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        im.putpixel((x, y), g[5] + (255,))
        for cx, cy in ((x + 1, y), (x, y + 1), (x - 1, y), (x, y - 1)):
            if 0 <= cx < 16 and 0 <= cy < 16:
                im.putpixel((cx, cy), g[4] + (255,))
    out["glow_resin"] = im
    im = img(); carved(im, P["carved"], 61)
    for x in range(16):  # resin lip along the top edge
        im.putpixel((x, 9), P["resin"][4] + (255,))
        im.putpixel((x, 10), P["resin"][2] + (255,))
    out["honeydew_trough_side"] = im
    im = img(); pal = P["carved"]
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            t = 4 if edge == 1 else 3 if edge == 2 else 2
            if edge >= 3:
                t = 1
            im.putpixel((x, y), (pal[t] if edge < 3 else P["resin"][2]) + (255,))
    out["honeydew_trough_top"] = im
    im = img(); clustered(im, P["resin"], 1, 62, density=0.2, spread=(-1, 1)); out["honeydew_trough_inside"] = im
    im = img(); clustered(im, P["honeydew"], 2, 63, density=0.18, spread=(-1, 1))
    for x, y in ((3, 3), (4, 3), (10, 6), (11, 6), (6, 11)):
        im.putpixel((x, y), P["honeydew"][4] + (255,))
    out["honeydew_fill"] = im
    return out


def main():
    textures = make()
    preview = "--preview" in sys.argv
    if preview:
        S, cols = 96, 7
        names = list(textures)
        rows = (len(names) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * (S * 2 + 24), rows * (S + 20)), (245, 243, 240))
        from PIL import ImageDraw
        d = ImageDraw.Draw(sheet)
        for i, n in enumerate(names):
            x, y = (i % cols) * (S * 2 + 24), (i // cols) * (S + 20)
            old = os.path.join(TEX, n + ".png")
            if os.path.exists(old):
                o = Image.open(old).convert("RGBA").crop((0, 0, 16, 16)).resize((S, S), Image.NEAREST)
                sheet.paste(o, (x, y), o)
            nimg = textures[n].resize((S, S), Image.NEAREST)
            sheet.paste(nimg, (x + S + 4, y), nimg)
            d.text((x, y + S + 3), n[:30], fill=(0, 0, 0))
        sheet.save("/tmp/texture_preview.png")
        print("preview -> /tmp/texture_preview.png")
        return
    for n, im in textures.items():
        im.save(os.path.join(TEX, n + ".png"))
        print("wrote", n)


if __name__ == "__main__":
    main()
