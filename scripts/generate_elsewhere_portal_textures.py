#!/usr/bin/env python3
"""Deterministic generator for the Elsewhere portal textures (Pillow required).

    python scripts/generate_elsewhere_portal_textures.py            # write assets into src/main/resources
    python scripts/generate_elsewhere_portal_textures.py --preview build/portal-preview

Everything is drawn from small hand-authored pixel maps and fixed palettes; nothing is random, so
re-running produces byte-identical PNGs.

  block/veilstone.png                16x16, static, dull
  block/veilstone_charged_veins.png  16x384, 24 frames: transparent overlay holding only the
                                     fracture pixels; the charged model draws it over veilstone.png
  block/elsewhere_portal.png         16x512, 32 frames: tileable, loop-exact drifting rift
  particle/rift_star_0..3.png        white four-pointed star, growing (tinted in code)
  particle/rift_sparkle_0..1.png     one- and two-pixel sparkles
"""
import argparse
import json
import math
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/bugsbugsandmorebugs/textures")


def hexrgb(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


# --------------------------------------------------------------------------- Veilstone

# Chosen from three candidates (faceted cells, strata, conchoidal; see docs/ELSEWHERE_PORTAL.md):
# irregular faceted cells with large coherent dark masses, a lit top edge on a few facets, sparse
# mineral grains, one glassy glint and two faint purple-grey inclusions. Brightness sits around
# vanilla blackstone so the block does not read as a void under in-game lighting.
STONE = {
    "K": "#1d211e",  # near-black charcoal
    "D": "#262b26",
    "B": "#30362f",  # base dark green-grey
    "M": "#393f37",
    "O": "#434636",  # muted olive
    "L": "#4e5649",
    "H": "#626b5c",  # the single glassy glint
    "P": "#342e3a",  # purple-grey inclusion
    "Q": "#453c4d",  # inclusion core
}
STONE_MAP = [
    "BMMMDDDDDKKKKKMB",
    "BBBDKDKKKKMKKKDB",
    "BBBDMKBBBDKKKKKB",
    "DDDKKKDBBDKKKKMO",
    "MKKKKKKDDDDKKKMM",
    "BMKKKKKOOOOOMPQB",
    "BDKKKKKMMMHBBBPB",
    "DDKMKKOMMMMBDDBB",
    "DDDDDKDBBBBBMKDD",
    "DDDDDKMMMMDDODDK",
    "KDDDKMBBBDKDDDDK",
    "KKKKMBBBBBMKDDDD",
    "KMBBDDPBBDKKKKKK",
    "BBBBBPDDDKKKKKKK",
    "DBBBBDDKKKKKKKKK",
    "MDDDDDDDKMKKKKKM",
]
# Fractures, hand-drawn as ordered paths (the order is the direction energy travels when charged).
# The two cyan cracks wrap across the tile edges, so neighbouring frame blocks form one network.
CRACKS = {
    "a": ("cyan", [(7, 0), (6, 1), (6, 2), (5, 3), (5, 4), (4, 5), (4, 6), (5, 7), (6, 8), (6, 9),
                   (7, 10), (8, 11), (9, 12), (8, 13), (8, 14), (7, 15)]),
    "b": ("cyan", [(3, 6), (2, 7), (1, 7), (0, 8), (15, 8), (14, 8), (13, 9), (12, 10), (11, 11), (10, 12)]),
    "l1": ("lavender", [(12, 4), (11, 3)]),
    "l2": ("lavender", [(4, 14), (3, 15)]),
    "l3": ("lavender", [(3, 1), (2, 2)]),
}
JUNCTIONS = {(4, 6), (9, 12)}
CRACK_PHASE = {"a": 0.0, "b": 0.41, "l1": 0.15, "l2": 0.62, "l3": 0.83}

# Vein ramps, dim -> bright. Fixed hand-picked steps (no smooth gradients).
RAMP_CYAN = ["#1e3836", "#25534f", "#2e7c76", "#47aea4", "#86dccf"]
RAMP_LAV = ["#2f2a3c", "#41385a", "#5d4f84", "#8a77b8"]
JUNCTION_PEAK = "#c9f3ea"
CHARGED_FRAMES = 24


def crack_pixels():
    return {pt for _, (_, path) in CRACKS.items() for pt in path}


def veilstone_dormant():
    """Static stone. A fracture is one step darker than the stone it crosses, so it reads as a
    faint crack on lit facets and disappears into the dark masses."""
    img = Image.new("RGBA", (16, 16))
    cracks = crack_pixels()
    for y, row in enumerate(STONE_MAP):
        for x, c in enumerate(row):
            if (x, y) in cracks:
                c = "D" if c in "BMOLH" else "K"
            img.putpixel((x, y), hexrgb(STONE[c]))
    return img


def vein_frame(t):
    """Charged overlay frame: transparent except on fracture pixels. Drawn over the dormant stone
    by the charged model with a high light_emission, so only the veins glow."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    tau = 2 * math.pi
    for name, (kind, path) in CRACKS.items():
        n = len(path)
        for i, (x, y) in enumerate(path):
            # One pulse per loop travels along the crack; each crack has its own timing.
            phase = tau * (t / CHARGED_FRAMES - CRACK_PHASE[name]) - tau * i / max(n, 6)
            wave = (0.5 + 0.5 * math.cos(phase)) ** 2
            if kind == "cyan":
                step = min(4, int(round(0.6 + wave * 3.0)))     # 1..4 (rarely 0 at the dimmest)
                col = RAMP_CYAN[step]
                if (x, y) in JUNCTIONS and wave > 0.8:
                    col = JUNCTION_PEAK                          # brief brighter junction
            else:
                col = RAMP_LAV[min(3, int(round(0.5 + wave * 2.6)))]
            img.putpixel((x, y), hexrgb(col))
    return img


# --------------------------------------------------------------------------- Portal surface

PORTAL_FRAMES = 32
# Darkest first. Depth bands are navy/indigo; wisps are teal->cyan and violet->lavender.
P_DEEP = ["#070a1a", "#0b1126", "#101a35", "#142443"]
P_TEAL = ["#123447", "#18505f", "#2a7f8c", "#5cc3cc"]
P_VIOLET = ["#1c1840", "#2d2560", "#4b3a86", "#8a74c8"]
STAR_CORE, STAR_ARM, STAR_DIM = "#e8f6ff", "#9fd8e6", "#5a7fa8"


def wave(x, y, t, kx, ky, m, phase):
    """Integer spatial and temporal frequencies: seamless at tile edges and at the loop seam."""
    return math.sin(2 * math.pi * (kx * x / 16 + ky * y / 16 + m * t / PORTAL_FRAMES) + phase)


def portal_fields(x, y, t):
    """Depth, teal wisp and violet wisp strength at a pixel. Every term uses integer spatial and
    temporal frequencies, so the tile wraps seamlessly and frame 32 equals frame 0.

    Wisps are thin, wavy streaks that run continuously across tile edges (instead of blobs that
    would stamp a grid onto a 3x3 portal), fading in and out along their length."""
    tau = 2 * math.pi
    u, v, w = x / 16, y / 16, t / PORTAL_FRAMES
    depth = 0.6 * math.sin(tau * (u + w) + 0.3) + 0.4 * math.sin(tau * (v - w) + 1.7)
    # Teal: a streak along the x+y diagonal, wobbling as it drifts down-right.
    tp = tau * (u + v + w) + 0.75 * math.sin(tau * (u - v - 2 * w) + 0.4)
    tfade = 0.5 + 0.5 * math.sin(tau * (u - v + w) + 2.0)
    # Violet: a streak on the other diagonal, drifting the opposite way.
    vp = tau * (u - v - w) + 0.7 * math.sin(tau * (u + v + 2 * w) + 1.9)
    vfade = 0.5 + 0.5 * math.sin(tau * (u + v - w) + 0.7)
    # Crest (where the streak is) and fade (how bright that part of it is) are kept separate, so a
    # streak never breaks into dashes: it dims along its length instead.
    teal = (math.sin(tp), tfade)
    violet = (math.sin(vp), vfade)
    return depth, teal, violet


# (x, y, first frame, size): sparse stars. Size 2 = four-pointed; 1 = a single twinkle.
STARS = [(3, 4, 2, 2), (12, 10, 13, 1), (7, 13, 21, 2), (13, 2, 27, 1), (1, 9, 9, 1)]
# Lifecycle (frames from birth): dim dot, core, full star (size 2 only), core, dim dot.
STAR_LIFE = ["dim", "core", "full", "core", "dim"]


def portal_frame(t):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            depth, teal, violet = portal_fields(x, y, t)
            d = 0 if depth < -0.2 else 1 if depth < 0.45 else 2 if depth < 0.85 else 3
            col = P_DEEP[d]
            (tc, tf), (vc, vf) = teal, violet
            # Only the brighter half of each streak shows, so roughly half of every band is hidden
            # at any moment and the visible halves drift along it. Teal wins where they cross.
            if tc > 0.9 and tf > 0.5:
                col = P_TEAL[3 if tf > 0.9 else 2 if tf > 0.7 else 1]
            elif vc > 0.92 and vf > 0.55:
                col = P_VIOLET[3 if vf > 0.95 else 2 if vf > 0.78 else 1]
            elif tc > 0.75 and tf > 0.3:
                col = P_TEAL[0]
            elif vc > 0.8 and vf > 0.35:
                col = P_VIOLET[0]
            img.putpixel((x, y), hexrgb(col))
    for sx, sy, birth, size in STARS:
        age = (t - birth) % PORTAL_FRAMES
        if age >= len(STAR_LIFE):
            continue
        stage = STAR_LIFE[age]
        if stage == "dim":
            img.putpixel((sx, sy), hexrgb(STAR_DIM))
        elif stage == "core" or size == 1:
            img.putpixel((sx, sy), hexrgb(STAR_ARM if size == 1 and stage == "full" else STAR_CORE))
        else:
            img.putpixel((sx, sy), hexrgb(STAR_CORE))
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                img.putpixel(((sx + dx) % 16, (sy + dy) % 16), hexrgb(STAR_ARM))
    return img


# --------------------------------------------------------------------------- Particles

# Star and sparkle sprites are drawn in white/grey and tinted in code (white, pale cyan, lavender,
# dim), so one sprite set serves every colour. Arms taper to dim tips around a small diamond core:
# a four-pointed star rather than a thick plus. Frames 0..3 grow; the particle plays them forward
# and back as it brightens and fades.
PARTICLES = {
    "rift_star_0": [".a.", "aWa", ".a."],
    "rift_star_1": ["..d..", "..a..", "daWad", "..a..", "..d.."],
    "rift_star_2": ["...d...", "...a...", "..cbc..", "dabWbad", "..cbc..", "...a...", "...d..."],
    "rift_star_3": ["....d....", "....a....", "....b....", "...cbc...", "dabbWbbad",
                    "...cbc...", "....b....", "....a....", "....d...."],
    "rift_sparkle_0": ["W"],
    "rift_sparkle_1": ["W.", ".a"],
}
PARTICLE_COLOURS = {"W": ("#ffffff", 255), "b": ("#e6e6e6", 255), "a": ("#b8b8b8", 230),
                    "d": ("#8a8a8a", 150), "c": ("#7a7a7a", 90)}


def particle(rows):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    h, w = len(rows), max(len(r) for r in rows)
    ox, oy = (16 - w) // 2, (16 - h) // 2
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in PARTICLE_COLOURS:
                colour, alpha = PARTICLE_COLOURS[c]
                img.putpixel((ox + x, oy + y), hexrgb(colour, alpha))
    return img


# --------------------------------------------------------------------------- output

def strip(frames):
    sheet = Image.new("RGBA", (16, 16 * len(frames)))
    for i, f in enumerate(frames):
        sheet.paste(f, (0, 16 * i))
    return sheet


def save_png(img, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG", optimize=True)


def save_meta(path, frametime, interpolate):
    meta = {"animation": {"frametime": frametime, "interpolate": interpolate}}
    path.write_text(json.dumps(meta, indent=2) + "\n")


def build():
    """Returns (dormant, vein overlay frames, charged composites for previews, portal frames)."""
    dormant = veilstone_dormant()
    veins = [vein_frame(t) for t in range(CHARGED_FRAMES)]
    charged = [Image.alpha_composite(dormant, v) for v in veins]
    portal = [portal_frame(t) for t in range(PORTAL_FRAMES)]
    return dormant, veins, charged, portal


def write_assets(root):
    dormant, veins, _, portal = build()
    save_png(dormant, root / "block/veilstone.png")
    # Charged Veilstone = this overlay drawn over veilstone.png (see models/block/veilstone_charged.json).
    # 24 frames x 4 ticks = 4.8 s; interpolation smooths brightness between frames. The overlay is
    # transparent everywhere except the fracture pixels, so the stone geometry cannot change.
    save_png(strip(veins), root / "block/veilstone_charged_veins.png")
    save_meta(root / "block/veilstone_charged_veins.png.mcmeta", 4, True)
    for old in ("block/veilstone_charged.png", "block/veilstone_charged.png.mcmeta"):
        if (root / old).exists():
            (root / old).unlink()
    save_png(strip(portal), root / "block/elsewhere_portal.png")
    # 32 frames x 3 ticks = 4.8 s loop; no interpolation so stars appear and vanish crisply.
    save_meta(root / "block/elsewhere_portal.png.mcmeta", 3, False)
    for name, rows in PARTICLES.items():
        save_png(particle(rows), root / f"particle/{name}.png")


def write_previews(out):
    """Comparison sheet and animated GIF of a lit 5x5 frame (3x3 interior)."""
    out.mkdir(parents=True, exist_ok=True)
    dormant, _, charged, portal = build()
    S = 12
    up = lambda im, s=S: im.resize((im.width * s, im.height * s), Image.NEAREST)
    bg = (24, 24, 28, 255)

    # Comparison sheet: dormant | charged frames 0, 4, 8, 12 | portal frames 0, 8, 16, 24 | 3x3 tiling.
    tiles = [dormant] + [charged[i] for i in (0, 6, 12, 18)]
    ptiles = [portal[i] for i in (0, 8, 16, 24)]
    tiled = Image.new("RGBA", (48, 48))
    for i in range(3):
        for j in range(3):
            tiled.paste(portal[0], (16 * i, 16 * j))
    parts = Image.new("RGBA", (16 * 9, 16))
    for i, im in enumerate(tiles + ptiles):
        parts.paste(im, (16 * i, 0))
    W = max(parts.width * S, tiled.width * 6) + 40
    sheet = Image.new("RGBA", (W, 16 * S + 48 * 6 + 60), bg)
    sheet.paste(up(parts), (20, 20))
    sheet.paste(up(tiled, 6), (20, 16 * S + 40))
    parts_p = Image.new("RGBA", (16 * len(PARTICLES), 16), (0, 0, 0, 0))
    for i, rows in enumerate(PARTICLES.values()):
        parts_p.paste(particle(rows), (16 * i, 0))
    sheet.alpha_composite(up(parts_p, 6), (40 + 48 * 6, 16 * S + 40))
    sheet.save(out / "elsewhere_portal_texture_comparison.png")

    # Animated GIF: dormant frame for 1 s, then the lit portal looping (charged frame at its tick rate).
    gif_frames, durations = [], []
    def scene(frame_tex, portal_tex):
        img = Image.new("RGBA", (80, 80), bg)
        for i in range(5):
            for j in range(5):
                edge = i in (0, 4) or j in (0, 4)
                img.paste(frame_tex if edge else (portal_tex or bg_tile), (16 * i, 16 * j))
        return up(img, 5)
    bg_tile = Image.new("RGBA", (16, 16), bg)
    for _ in range(4):
        gif_frames.append(scene(dormant, None)); durations.append(250)
    for tick in range(0, 96 * 2, 3):          # two portal loops; GIF frame every 3 game ticks (150 ms)
        c = charged[(tick // 4) % CHARGED_FRAMES]
        p = portal[(tick // 3) % PORTAL_FRAMES]
        gif_frames.append(scene(c, p)); durations.append(150)
    rgb = [f.convert("RGB") for f in gif_frames]
    rgb[0].save(out / "elsewhere_portal_animation.gif", save_all=True, append_images=rgb[1:],
                duration=durations, loop=0, optimize=False, disposal=1)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview", type=Path, help="also write comparison PNG and animated GIF here")
    ap.add_argument("--assets", type=Path, default=OUT, help="texture root to write into")
    a = ap.parse_args()
    write_assets(a.assets)
    print(f"textures written to {a.assets}")
    if a.preview:
        write_previews(a.preview)
        print(f"previews written to {a.preview}")


if __name__ == "__main__":
    main()
