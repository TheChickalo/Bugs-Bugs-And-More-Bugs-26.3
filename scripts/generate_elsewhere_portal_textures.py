#!/usr/bin/env python3
"""Deterministic generator for the Elsewhere portal textures (Pillow required).

    python scripts/generate_elsewhere_portal_textures.py            # write assets into src/main/resources
    python scripts/generate_elsewhere_portal_textures.py --preview build/portal-preview

Everything is drawn from small hand-authored pixel maps and fixed palettes; nothing is random, so
re-running produces byte-identical PNGs.

  block/veilstone.png                16x16, static, dull
  block/veilstone_charged.png        16x256, 16 frames: the SAME pixel map with its fracture
                                     pixels lit; stone pixels never change
  block/elsewhere_portal.png         16x512, 32 frames: tileable, loop-exact drifting rift
  particle/rift_star_0..3.png        four-pointed star, small -> large -> fading
  particle/rift_fragment_0..2.png    irregular cyan-violet shards
  particle/dimensional_spark_0..1.png  tiny bright spark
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

# Stone palette: desaturated forest green over charcoal. Values are deliberately close together so
# the block reads as one matte mineral; only 'h' and 'q' step out, and only by a little.
STONE = {
    "k": "#121714",  # fracture / deepest charcoal
    "d": "#1b231e",  # shadowed facet edge
    "b": "#252f29",  # base mineral
    "m": "#2e3a32",  # mid facet
    "g": "#3a483c",  # lit facet edge (top-left light, like vanilla stone)
    "s": "#475548",  # muted grey-green streak
    "h": "#546253",  # glassy streak highlight (sparse)
    "p": "#3c3648",  # lavender inclusion, muted
    "q": "#4e4560",  # lavender inclusion, lighter core
}
# Fracture pixels. Dormant, they are just dark cracks; charged, they carry the light.
# Digit = vein group (phase offset). Letters below are the dormant colour of each group.
VEIN_DORMANT = {"1": "#18211d", "2": "#18211d", "3": "#18211d", "4": "#18211d"}

VEILSTONE_MAP = [
    "mmgbbd1kbmgskbdm",
    "mgbbdk1dbgsmbdkb",
    "gbbmd1kbmmbbbd2d",
    "bbmmd1dbmgbbd2kb",
    "dbmgk1bbmbbmk2bb",
    "kdbbd1mgbbbd2dbm",
    "pkdbbk1gbbmk2bmg",
    "qpdbmbk1bbd2dbgs",
    "pdbmgbd1kd2kbmsh",
    "dbmgsbbk3kdbbmgs",
    "bbgshbbd3dbbbbmg",
    "4kbsgbmd3bmgbbbk",
    "d44kbbmbk3dbbdpb",
    "bbd44kbmbk3kdpqp",
    "mbbdk44bbbd3kdpb",
    "gmbbbd4kbbmk3dbm",
]

# Charged ramps, dark -> bright. Five steps each, hand-picked rather than interpolated, so every
# frame stays on a small fixed palette (no smooth gradients).
RAMP_CYAN = ["#1d3a37", "#245a54", "#2f8a80", "#4fc4b6", "#8eeadb"]
RAMP_MINT = ["#1f3a2c", "#2b5c43", "#3f8f64", "#69c98f", "#a6efbf"]
RAMP_LAV = ["#2e2a40", "#463d63", "#6b5a96", "#9a84cc", "#c9b6ef"]
GLOW_EDGE = "#1b2d29"   # a crack pixel touching a vein at high brightness
GROUP_RAMP = {"1": RAMP_CYAN, "2": RAMP_MINT, "3": RAMP_CYAN, "4": RAMP_CYAN}
# Phase of each group within the cycle (fraction of a turn): energy visibly circulates.
GROUP_PHASE = {"1": 0.00, "2": 0.18, "3": 0.08, "4": 0.30}
# Crystal glints: a few single pixels that briefly reach the top step. (x, y, ramp, frame of peak)
GLINTS = [(6, 1, RAMP_CYAN, 6), (13, 4, RAMP_MINT, 10), (14, 13, RAMP_LAV, 3), (8, 10, RAMP_CYAN, 13)]
CHARGED_FRAMES = 16


def veilstone_dormant():
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(VEILSTONE_MAP):
        for x, c in enumerate(row):
            img.putpixel((x, y), hexrgb(STONE.get(c) or VEIN_DORMANT[c]))
    return img


def veilstone_charged_frame(t):
    """One charged frame. Only fracture pixels (digits), crack neighbours and inclusions change."""
    img = veilstone_dormant()
    lit = {}
    for y, row in enumerate(VEILSTONE_MAP):
        for x, c in enumerate(row):
            if c not in GROUP_RAMP:
                continue
            # Global swell: dim at frame 0, peak at frame 8, back to dim at 16 (cosine, loop-exact).
            swell = 0.5 - 0.5 * math.cos(2 * math.pi * (t / CHARGED_FRAMES - GROUP_PHASE[c]))
            # A pulse travels down each crack (loop-exact: one wavelength per cycle), and a fixed
            # per-pixel offset keeps the vein uneven, like light caught in a real fracture.
            travel = 0.55 * math.sin(2 * math.pi * (t / CHARGED_FRAMES) - y * 0.7 - x * 0.25)
            grain = ((x * 7 + y * 13) % 5 - 2) * 0.18
            level = 0.9 + swell * 1.5 + travel + grain   # ~0.3 .. ~3.4
            step = max(0, min(3, int(round(level))))     # step 4 is reserved for glints
            img.putpixel((x, y), hexrgb(GROUP_RAMP[c][step]))
            lit[(x, y)] = step
    # Crack pixels beside a bright vein pick up a faint teal edge; the stone itself never changes.
    for (x, y), step in list(lit.items()):
        if step < 3:
            continue
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = (x + dx) % 16, (y + dy) % 16
            if VEILSTONE_MAP[ny][nx] == "k":
                img.putpixel((nx, ny), hexrgb(GLOW_EDGE))
    # Lavender inclusions breathe on the opposite phase to the cyan veins.
    lav = 0.5 - 0.5 * math.cos(2 * math.pi * (t / CHARGED_FRAMES - 0.5))
    for y, row in enumerate(VEILSTONE_MAP):
        for x, c in enumerate(row):
            if c == "q":
                img.putpixel((x, y), hexrgb(RAMP_LAV[1 + int(round(lav * 2))]))
            elif c == "p" and lav > 0.6:
                img.putpixel((x, y), hexrgb(RAMP_LAV[1]))
    # Glints: one pixel each, two frames at the top step, a frame either side one step lower.
    for gx, gy, ramp, peak in GLINTS:
        d = min((t - peak) % CHARGED_FRAMES, (peak - t) % CHARGED_FRAMES)
        if d == 0:
            img.putpixel((gx, gy), hexrgb(ramp[4]))
        elif d == 1:
            img.putpixel((gx, gy), hexrgb(ramp[3]))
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

PARTICLES = {
    # Four-pointed rift star, growing then fading (for a sprite-set particle later).
    "rift_star_0": ["..........", "....a.....", "...aCa....", "....a....."],
    "rift_star_1": ["....d.....", "....a.....", "..daCad...", "....a.....", "....d....."],
    "rift_star_2": ["....d.....", "....a.....", "....a.....", ".daaCaad..", "....a.....", "....a.....", "....d....."],
    "rift_star_3": ["....d.....", "...dad....", "....d....."],
    # Rift fragments: small irregular shards, cyan with a violet edge.
    "rift_fragment_0": [".cc.", "cCv.", ".vv."],
    "rift_fragment_1": ["..c.", ".cCv", "cvv.", ".v.."],
    "rift_fragment_2": ["cc..", ".Cv.", "..vv"],
    # Dimensional spark: 1-3 bright pixels.
    "dimensional_spark_0": [".a.", "aCa", ".a."],
    "dimensional_spark_1": ["C"],
}
PARTICLE_COLOURS = {"C": "#f2fbff", "a": "#a9e6ef", "d": "#6f8fc0", "c": "#62d3d6", "v": "#8b6fd1"}


def particle(rows):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    h, w = len(rows), max(len(r) for r in rows)
    ox, oy = (16 - w) // 2, (16 - h) // 2
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in PARTICLE_COLOURS:
                img.putpixel((ox + x, oy + y), hexrgb(PARTICLE_COLOURS[c]))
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
    charged = [veilstone_charged_frame(t) for t in range(CHARGED_FRAMES)]
    portal = [portal_frame(t) for t in range(PORTAL_FRAMES)]
    return veilstone_dormant(), charged, portal


def write_assets(root):
    dormant, charged, portal = build()
    save_png(dormant, root / "block/veilstone.png")
    save_png(strip(charged), root / "block/veilstone_charged.png")
    # 16 frames x 4 ticks = 3.2 s pulse; interpolation smooths the brightness steps over time
    # without adding spatial blur (the stone pixels are identical in every frame).
    save_meta(root / "block/veilstone_charged.png.mcmeta", 4, True)
    save_png(strip(portal), root / "block/elsewhere_portal.png")
    # 32 frames x 3 ticks = 4.8 s loop; no interpolation so stars appear and vanish crisply.
    save_meta(root / "block/elsewhere_portal.png.mcmeta", 3, False)
    for name, rows in PARTICLES.items():
        save_png(particle(rows), root / f"particle/{name}.png")


def write_previews(out):
    """Comparison sheet and animated GIF of a lit 5x5 frame (3x3 interior)."""
    out.mkdir(parents=True, exist_ok=True)
    dormant, charged, portal = build()
    S = 12
    up = lambda im, s=S: im.resize((im.width * s, im.height * s), Image.NEAREST)
    bg = (24, 24, 28, 255)

    # Comparison sheet: dormant | charged frames 0, 4, 8, 12 | portal frames 0, 8, 16, 24 | 3x3 tiling.
    tiles = [dormant] + [charged[i] for i in (0, 4, 8, 12)]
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
