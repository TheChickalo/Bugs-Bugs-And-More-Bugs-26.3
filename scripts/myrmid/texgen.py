"""Myrmid block textures, calibrated against vanilla.

Calibration (measured from Mojang's official textures, used as reference only; nothing vanilla is copied):
  * 5-9 colours per texture, luminance std-dev 10-25, only 25-55 % of horizontally adjacent pixels identical
    -> surfaces are finely textured at LOW contrast, never flat fills with strong lines
  * hue-shifted ramps: light tones lean warm/yellow, dark tones lean red/cool and slightly more saturated
  * bricks: mortar only one tone away from the brick (mud bricks: lighter), irregular top bevel, face tone varies
    a little per brick, large bricks (8x4 or 8x8 courses)

Run:
  python3 scripts/myrmid/texgen.py            write textures (and print the check)
  python3 scripts/myrmid/texgen.py --check    exit 1 if any texture leaves the vanilla ranges
  python3 scripts/myrmid/texgen.py --preview [dir]  /tmp/texture_preview.png (texture in dir | new)
"""
import colorsys
import math
import os
import random
import statistics
import sys

from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TEX = os.path.join(ROOT, "src/main/resources/assets/bugsbugsandmorebugs/textures/block")

# Vanilla ranges (mud bricks, packed mud, bricks, stone/tuff/deepslate bricks, dirt, dripstone, polished tuff).
RANGES = {"lstd": (9.0, 26.0), "same": (0.20, 0.58), "colors": (5, 12)}
SMOOTH_RANGES = {"lstd": (3.0, 14.0), "same": (0.25, 0.70), "colors": (4, 10)}  # plaster/smoothed surfaces


def ramp(base, n=6, step=0.075, hue=0.018, sat=0.06):
    """Hue-shifted tone ramp around `base` (hex). Index n//2 ~ base."""
    r, g, b = (int(base[i:i + 2], 16) / 255 for i in (1, 3, 5))
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    out = []
    mid = (n - 1) / 2
    for i in range(n):
        k = i - mid
        hh = (h + hue * k / mid) % 1.0
        ll = min(0.95, max(0.04, l + step * k))
        ss = min(1.0, max(0.0, s - sat * k / mid))
        rr, gg, bb = colorsys.hls_to_rgb(hh, ll, ss)
        out.append((round(rr * 255), round(gg * 255), round(bb * 255), 255))
    return out


def field(seed, smooth=0.45, stretch=(1, 1)):
    """Tileable 16x16 noise in [0,1]: white noise blended with its (optionally anisotropic) blur."""
    rnd = random.Random(seed)
    w = [[rnd.random() for _ in range(16)] for _ in range(16)]
    sx, sy = stretch
    out = [[0.0] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            acc, n = 0.0, 0
            for dy in range(-sy, sy + 1):
                for dx in range(-sx, sx + 1):
                    acc += w[(y + dy) % 16][(x + dx) % 16]
                    n += 1
            out[y][x] = (1 - smooth) * w[y][x] + smooth * acc / n
    return out


def quantize(f, weights, mask=None):
    """Rank-quantize a field into tone indices with the given distribution (keeps contrast predictable)."""
    cells = sorted((f[y][x], x, y) for y in range(16) for x in range(16) if mask is None or mask(x, y))
    total = sum(weights)
    out, i = {}, 0
    for tone, wgt in enumerate(weights):
        take = round(len(cells) * wgt / total) if tone < len(weights) - 1 else len(cells) - i
        for v, x, y in cells[i:i + take]:
            out[(x, y)] = tone
        i += take
    return out


def surface(pal, seed, weights=(1, 3, 5, 5, 3, 1), smooth=0.45, stretch=(1, 1)):
    im = Image.new("RGBA", (16, 16))
    for (x, y), t in quantize(field(seed, smooth, stretch), weights).items():
        im.putpixel((x, y), pal[min(len(pal) - 1, t)])
    return im


def bricks(pal, mortar_tone, seed, course=4, brick_w=8, offset=4, mortar_light=False, face=(1, 3, 4, 3, 1)):
    """Vanilla-like brick: noisy faces from the middle of the ramp, irregular lit top edge, soft mortar."""
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    f = field(seed, 0.5)

    def is_mortar(x, y):
        return (y % course == course - 1) or ((x - (offset if (y // course) % 2 else 0)) % brick_w == brick_w - 1)

    face_tones = quantize(f, face, mask=lambda x, y: not is_mortar(x, y))
    bias = {}
    for y in range(16):
        for x in range(16):
            if is_mortar(x, y):
                t = mortar_tone + (rnd.choice((0, 0, 0, 1)) if mortar_light else rnd.choice((0, 0, 0, -1)))
                im.putpixel((x, y), pal[max(0, min(len(pal) - 1, t))])
                continue
            row = y // course
            bx = (x - (offset if row % 2 else 0)) // brick_w
            b = bias.setdefault((row, bx), rnd.choice((0, 0, 1, -1)))
            t = 1 + face_tones[(x, y)] + b
            yy = y % course
            if yy == 0 and rnd.random() < 0.75:
                t += 1  # lit top edge, broken like vanilla
            if yy == course - 2 and rnd.random() < 0.5:
                t -= 1
            im.putpixel((x, y), pal[max(0, min(len(pal) - 1, t))])
    return im


def overlay(im, pal, seed, density, where=lambda x, y: True, weights=(1, 2, 2, 1)):
    f = field(seed, 0.7)
    thr = sorted(f[y][x] for y in range(16) for x in range(16))[int(255 * (1 - density))]
    tones = quantize(field(seed + 1, 0.4), weights)
    for y in range(16):
        for x in range(16):
            if f[y][x] >= thr and where(x, y):
                im.putpixel((x, y), pal[tones[(x, y)] + 1])


def crack(im, tone, pts):
    for x, y in pts:
        im.putpixel((x % 16, y % 16), tone)


# Palettes: hue identities kept from the original Myrmid assets.
EARTH = ramp("#76563f", 7, 0.05)
SMOOTH = ramp("#8a6e57", 6, 0.04, sat=0.04)
CLAY = ramp("#9e6545", 5, 0.03, sat=0.03)
MUDBRICK = ramp("#7a5a42", 7, 0.05)
AMBER = ramp("#9a5a1c", 7, 0.045, hue=0.02, sat=0.08)
CARVED = ramp("#6c6266", 7, 0.05, hue=0.012, sat=0.03)
MOSS = ramp("#5c7a34", 5, 0.06, hue=0.03)
WOOD = ramp("#7a5a38", 6, 0.05)
GLOW = ramp("#e48a24", 6, 0.05, hue=0.025, sat=0.05)
HONEY = ramp("#cdb95a", 5, 0.045)
SERP = ramp("#4f6457", 7, 0.05, hue=-0.02, sat=0.04)     # serpentinite: deep green-grey
SERP_VEIN = ramp("#7d9381", 4, 0.035)
REDCLAY = ramp("#a3573b", 7, 0.045, hue=0.02, sat=0.06)  # fired red clay / terracotta-like
REDLOAM = ramp("#7a4a36", 7, 0.05, hue=0.015)
TILE_A, TILE_B, TILE_C = ramp("#9a5a3c", 4, 0.035), ramp("#a8865c", 4, 0.035), ramp("#86604a", 4, 0.035)


def make():
    T = {}
    T["packed_nest_earth"] = surface(EARTH, 101, (1, 2, 4, 5, 4, 2, 1), 0.5, stretch=(2, 1))
    T["smoothed_nest_earth"] = surface(SMOOTH, 102, (1, 3, 6, 4, 1), 0.6)
    T["clay_lining"] = surface(CLAY, 103, (2, 6, 6, 2), 0.7, stretch=(3, 1))
    for name, dec in (("amber_reinforced_nest_earth", False), ("decayed_amber_reinforced_nest_earth", True)):
        im = surface(EARTH, 104, (1, 2, 4, 5, 4, 2, 1), 0.5 if not dec else 0.8, stretch=(2, 1))
        rnd = random.Random(105 if not dec else 106)
        for base, ph in ((3, 0.3), (11, 2.4)):  # amber ribs, two pixels, gently wavy
            for x in range(16):
                y = base + round(0.9 * math.sin(2 * math.pi * x / 16 + ph))
                if dec and rnd.random() < 0.3:
                    continue
                im.putpixel((x, y % 16), AMBER[4 if not dec else 2] if rnd.random() < 0.8 else AMBER[3])
                im.putpixel((x, (y + 1) % 16), AMBER[2 if not dec else 1])
        if dec:
            crack(im, EARTH[0], [(9, 5), (9, 6), (10, 7), (10, 8), (2, 13), (3, 14)])
            overlay(im, MOSS, 107, 0.05, weights=(1, 1))
        T[name] = im
    T["nest_bricks"] = bricks(MUDBRICK, 5, 111, mortar_light=True)
    im = bricks(MUDBRICK, 5, 111, mortar_light=True)
    crack(im, MUDBRICK[1], [(5, 0), (6, 1), (6, 2), (7, 4), (7, 5), (6, 6), (8, 9), (9, 10), (10, 11), (11, 13), (12, 14)])
    T["cracked_nest_bricks"] = im
    im = bricks(MUDBRICK, 5, 111, mortar_light=True)
    overlay(im, MOSS, 112, 0.26, where=lambda x, y: y < 10 or (x + y) % 3 == 0)
    T["mossy_nest_bricks"] = im
    T["amber_bricks"] = bricks(AMBER, 0, 113, face=(1, 3, 3, 1))
    # chiseled: low-relief panel with a Myrmid head engraved one tone deep (chiseled tuff / carved sandstone feel)
    im = bricks(MUDBRICK, 5, 114, course=16, brick_w=16, offset=0, mortar_light=True)
    motif = ["..A......A..", "...A....A...", "....HHHH....", "...HHHHHH...", "...H.HH.H...", "...HHHHHH...",
             "....HHHH....", "...M....M...", "..M......M.."]
    for gy, row in enumerate(motif):
        for gx, ch in enumerate(row):
            if ch != ".":
                x, y = gx + 2, gy + 4
                im.putpixel((x, y), MUDBRICK[1])
                if x + 1 < 15 and row[gx + 1:gx + 2] in (".", ""):
                    im.putpixel((x + 1, y), MUDBRICK[6])
    for i in range(1, 15):
        im.putpixel((i, 1), MUDBRICK[5]); im.putpixel((1, i), MUDBRICK[5])
        im.putpixel((i, 14), MUDBRICK[2]); im.putpixel((14, i), MUDBRICK[2])
    T["chiseled_nest_bricks"] = im
    # carved nest stone: large ashlar in 8-high staggered courses (deepslate-tile structure)
    T["carved_nest_stone"] = bricks(CARVED, 1, 121, course=8, brick_w=8, offset=4, face=(1, 2, 4, 2, 1))
    im = bricks(CARVED, 1, 121, course=8, brick_w=8, offset=4, face=(1, 2, 4, 2, 1))
    crack(im, CARVED[1], [(3, 2), (4, 3), (4, 4), (12, 10), (12, 11), (13, 12)])
    overlay(im, MOSS, 122, 0.12)
    T["weathered_carved_nest_stone"] = im
    # pillar: grooved column at stone contrast
    im = Image.new("RGBA", (16, 16))
    f = quantize(field(123, 0.6, (0, 2)), (1, 5, 1))
    groove = {0: 0, 1: 1, 2: 2, 3: 2, 4: 1, 5: 0, 6: 1, 7: 2}
    for y in range(16):
        for x in range(16):
            t = 1 + f[(x, y)] + groove[x % 8]
            if x in (0, 15):
                t = 1
            if y in (0, 15):
                t = 1 if y == 15 else 5
            im.putpixel((x, y), CARVED[max(0, min(6, t))])
    T["nest_pillar"] = im
    im = Image.new("RGBA", (16, 16))
    f = quantize(field(124, 0.6), (1, 5, 1))
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            ring = {7.5: 0, 6.5: 4, 5.5: 3, 4.5: 1, 3.5: 3, 2.5: 4, 1.5: 3, 0.5: 2}[d]
            im.putpixel((x, y), CARVED[max(0, min(6, ring + f[(x, y)]))])
    T["nest_pillar_top"] = im
    # mosaic: 4x4 tesserae, each tile noisy within its own ramp, soft dark grout
    im = Image.new("RGBA", (16, 16))
    f = quantize(field(125, 0.3), (1, 2, 2, 1))
    layout = ["ABAB", "BCCB", "BCCB", "ABAB"]
    for y in range(16):
        for x in range(16):
            if x % 4 == 3 or y % 4 == 3:
                im.putpixel((x, y), TILE_C[1] if (x + y) % 3 else TILE_C[0])
                continue
            pal = {"A": TILE_A, "B": TILE_B, "C": TILE_C}[layout[y // 4][x // 4]]
            im.putpixel((x, y), pal[min(3, f[(x, y)] + (1 if y % 4 == 0 else 0))])
    T["nest_mosaic"] = im
    # crate lid: planks (beehive-side structure), not the bedding weave
    im = Image.new("RGBA", (16, 16))
    f = quantize(field(126, 0.5, (3, 0)), (1, 3, 4, 3, 1))
    for y in range(16):
        for x in range(16):
            t = f[(x, y)] + (1 if (y // 4) % 2 else 0)
            if y % 4 == 3:
                t = 0
            if x in (0, 15) or (x in (7, 8) and y % 4 != 3):
                t = max(0, t - 1)
            im.putpixel((x, y), WOOD[max(0, min(5, t))])
    for x, y in ((2, 1), (13, 1), (2, 9), (13, 9), (2, 5), (13, 13)):
        im.putpixel((x, y), AMBER[2])
    T["supply_crate_lid"] = im
    T["glowing_amber"] = surface(GLOW, 131, (1, 2, 4, 4, 3, 2), 0.55)
    im = bricks(CARVED, 1, 132, course=8, brick_w=16, offset=8, face=(1, 2, 4, 2, 1))
    for x in range(16):
        im.putpixel((x, 9), AMBER[4])
    T["honeydew_trough_side"] = im
    im = surface(CARVED, 133, (1, 3, 4, 2), 0.5)
    for y in range(3, 13):
        for x in range(3, 13):
            im.putpixel((x, y), AMBER[2] if (x + y) % 5 else AMBER[1])
    T["honeydew_trough_top"] = im
    T["honeydew_trough_inside"] = surface(AMBER[:6], 134, (1, 2, 4, 3, 1), 0.5)
    T["honeydew_fill"] = surface(HONEY, 135, (1, 3, 4, 2), 0.6)
    # Serpentinite family (Ash culture): mottled green-grey stone with pale fibrous veins
    im = surface(SERP, 141, (1, 2, 4, 5, 3, 2, 1), 0.55, stretch=(2, 1))
    rnd = random.Random(142)
    for start in ((0, 4), (3, 12)):
        x, y = start
        for _ in range(16):
            im.putpixel((x % 16, y % 16), SERP_VEIN[rnd.choice((1, 2, 2, 3))])
            x += 1
            y += rnd.choice((0, 0, 1, -1))
    T["serpentinite"] = im
    im = surface(SERP, 143, (1, 3, 6, 4, 1), 0.65)
    for i in range(16):
        im.putpixel((i, 0), SERP[5]); im.putpixel((0, i), SERP[5])
        im.putpixel((i, 15), SERP[1]); im.putpixel((15, i), SERP[1])
    T["polished_serpentinite"] = im
    T["serpentinite_bricks"] = bricks(SERP, 1, 144, course=8, brick_w=8, offset=4, face=(1, 2, 4, 2, 1))
    im = bricks(SERP, 1, 144, course=8, brick_w=8, offset=4, face=(1, 2, 4, 2, 1))
    crack(im, SERP[0], [(2, 1), (3, 2), (3, 3), (4, 5), (11, 9), (12, 10), (12, 11), (13, 13), (7, 12), (8, 13)])
    T["cracked_serpentinite_bricks"] = im
    im = bricks(SERP, 1, 145, course=16, brick_w=16, offset=0, face=(1, 2, 4, 2, 1))
    for y in range(3, 13):  # vein lattice carving
        for x in range(3, 13):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                im.putpixel((x, y), SERP[1] if (x + y) % 8 else SERP_VEIN[1])
    for i in range(2, 14):
        im.putpixel((i, 2), SERP[5]); im.putpixel((2, i), SERP[5]); im.putpixel((i, 13), SERP[1]); im.putpixel((13, i), SERP[1])
    T["chiseled_serpentinite"] = im
    # Red clay family (Red Clay culture)
    T["red_clay"] = surface(REDCLAY, 151, (1, 2, 4, 5, 3, 2, 1), 0.6, stretch=(3, 1))
    T["smooth_red_clay"] = surface(REDCLAY, 152, (1, 3, 6, 4, 1), 0.7)
    T["red_clay_bricks"] = bricks(REDCLAY, 4, 153, course=4, brick_w=8, offset=4, mortar_light=True)
    im = bricks(REDCLAY, 4, 154, course=16, brick_w=16, offset=0, mortar_light=True)
    for y in range(4, 12):
        for x in range(4, 12):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d in (3.5, 1.5):
                im.putpixel((x, y), REDCLAY[1])
            elif d == 2.5:
                im.putpixel((x, y), REDCLAY[5])
    T["chiseled_red_clay"] = im
    im = surface(REDLOAM, 155, (1, 3, 6, 4, 2), 0.6, stretch=(2, 1))
    overlay(im, REDCLAY, 156, 0.08, weights=(1, 1, 1))
    T["red_loam"] = im
    return T


SMOOTH_NAMES = {"smoothed_nest_earth", "clay_lining", "honeydew_fill", "smooth_red_clay"}


def measure(im):
    im = im.convert("RGB").crop((0, 0, 16, 16))
    px = [im.getpixel((x, y)) for y in range(16) for x in range(16)]
    L = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b in px]
    same = sum(im.getpixel((x, y)) == im.getpixel((x + 1, y)) for y in range(16) for x in range(15)) / (16 * 15)
    return {"lstd": statistics.pstdev(L), "same": same, "colors": len(set(px))}


def check(textures):
    bad = []
    for n, im in textures.items():
        m = measure(im)
        rng = SMOOTH_RANGES if n in SMOOTH_NAMES else RANGES
        ok = all(rng[k][0] <= m[k] <= rng[k][1] for k in rng)
        print(f"{'ok  ' if ok else 'FAIL'} {n:38} lstd={m['lstd']:5.1f} same={m['same']:.2f} colors={m['colors']}")
        if not ok:
            bad.append(n)
    return bad


def main():
    T = make()
    if "--check" in sys.argv:
        sys.exit(1 if check(T) else 0)
    if "--preview" in sys.argv:
        i = sys.argv.index("--preview")
        orig_dir = sys.argv[i + 1] if len(sys.argv) > i + 1 else TEX
        S, cols = 96, 5
        names = list(T)
        rows = (len(names) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * (S * 2 + 28), rows * (S + 20)), (245, 243, 240))
        d = ImageDraw.Draw(sheet)
        for k, n in enumerate(names):
            x, y = (k % cols) * (S * 2 + 28), (k // cols) * (S + 20)
            o = os.path.join(orig_dir, n + ".png")
            if os.path.exists(o):
                oi = Image.open(o).convert("RGBA").crop((0, 0, 16, 16)).resize((S, S), Image.NEAREST)
                sheet.paste(oi, (x, y), oi)
            ni = T[n].resize((S, S), Image.NEAREST)
            sheet.paste(ni, (x + S + 4, y), ni)
            d.text((x, y + S + 3), n[:34], fill=(0, 0, 0))
        sheet.save("/tmp/texture_preview.png")
        return
    for n, im in T.items():
        im.save(os.path.join(TEX, n + ".png"))
    check(T)


if __name__ == "__main__":
    main()
