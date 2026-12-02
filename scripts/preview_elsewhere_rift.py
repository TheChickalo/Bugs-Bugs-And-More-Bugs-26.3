#!/usr/bin/env python3
"""Offline preview of the Elsewhere rift shader (numpy + Pillow).

A line-by-line port of src/main/resources/assets/bugsbugsandmorebugs/shaders/include/elsewhere_rift.glsl,
ray-cast against a portal opening from a moving camera, so the parallax can be judged without
launching the game. Keep it in sync with the GLSL when either changes.

    python scripts/preview_elsewhere_rift.py --out build/rift-preview
"""
import argparse
from pathlib import Path

import numpy as np
from PIL import Image

f32 = np.float32


def fract(x):
    return x - np.floor(x)


def hash12(px, py):
    p3x, p3y, p3z = fract(px * f32(0.1031)), fract(py * f32(0.1031)), fract(px * f32(0.1031))
    d = p3x * (p3y + f32(33.33)) + p3y * (p3z + f32(33.33)) + p3z * (p3x + f32(33.33))
    p3x, p3y, p3z = p3x + d, p3y + d, p3z + d
    return fract((p3x + p3y) * p3z)


def hash22(px, py):
    p3x, p3y, p3z = fract(px * f32(0.1031)), fract(py * f32(0.1030)), fract(px * f32(0.0973))
    d = p3x * (p3y + f32(33.33)) + p3y * (p3z + f32(33.33)) + p3z * (p3x + f32(33.33))
    p3x, p3y, p3z = p3x + d, p3y + d, p3z + d
    return fract((p3x + p3y) * p3z), fract((p3x + p3z) * p3y)


def noise(px, py):
    ix, iy = np.floor(px), np.floor(py)
    fx, fy = px - ix, py - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = hash12(ix, iy), hash12(ix + 1, iy)
    c, d = hash12(ix, iy + 1), hash12(ix + 1, iy + 1)
    return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy


def fbm(px, py):
    s, a = 0.0, 0.5
    for _ in range(3):
        s = s + a * noise(px, py)
        px, py = px * 2.03 + 17.1, py * 2.03 + 9.2
        a *= 0.5
    return s / 0.875


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def layer(u, v, rx, ry, rz, depth):
    k = depth / np.maximum(np.abs(rz), 0.18)
    return u + rx * k, v + ry * k


def pixel(qx, qy):
    return (np.floor(qx * 16) + 0.5) / 16, (np.floor(qy * 16) + 0.5) / 16


def steps(v):
    return np.floor(v * 4 + 0.001) / 4


def stars(qx, qy, cell, density, t, seed):
    idx, idy = np.floor(qx / cell), np.floor(qy / cell)
    h = hash12(idx + seed, idy + seed)
    hx, hy = hash22(idx + seed + 3.1, idy + seed + 3.1)
    cx, cy = (idx + 0.25 + 0.5 * hx) * cell, (idy + 0.25 + 0.5 * hy) * cell
    dx, dy = np.floor(qx * 16) - np.floor(cx * 16), np.floor(qy * 16) - np.floor(cy * 16)
    bright = hash12(idx + seed + 1.3, idy + seed + 1.3)
    tw = 0.55 + 0.45 * np.sin(t * (0.5 + 1.5 * hash12(idx + seed + 7.7, idy + seed + 7.7)) + h * 40)
    core = ((dx == 0) & (dy == 0)).astype(f32)
    c1 = ((np.abs(dx) == 1) & (dy == 0)) | ((dx == 0) & (np.abs(dy) == 1))
    c2 = ((np.abs(dx) == 2) & (dy == 0)) | ((dx == 0) & (np.abs(dy) == 2))
    arms = np.where((bright > 0.72) & c1, 0.45, 0) + np.where((bright > 0.9) & c2, 0.18, 0)
    hue = hash12(idx + seed + 5.0, idy + seed + 5.0)
    tint = np.where((hue < 0.5)[..., None], [0.88, 0.95, 1.0],
                    np.where((hue < 0.78)[..., None], [0.62, 0.95, 0.95], [0.80, 0.70, 1.0]))
    val = (core + arms) * tw * (h <= density)
    return tint * val[..., None]


def wisp(qx, qy, drift, t, scale, seed):
    px, py = qx * scale + drift[0] * t + seed, qy * scale + drift[1] * t + seed
    wx = fbm(px * 0.7 + t * 0.03, py * 0.7 + t * 0.03)
    wy = fbm(px * 0.7 - t * 0.02 + 4, py * 0.7 - t * 0.02 + 4)
    n = fbm(px + wx * 1.3, py + wy * 1.3)
    ridge = 1 - np.abs(2 * n - 1)
    return smoothstep(0.90, 0.985, ridge)


def rift_color(u, v, rx, ry, rz, t, seed, size, energy):
    sx, sy = seed * 37.0, seed * 91.0
    qbx, qby = pixel(*layer(u, v, rx, ry, rz, 40.0))
    neb = fbm(qbx * 0.06 + t * 0.004 + sx, qby * 0.06 + sy)
    col = np.array([0.010, 0.014, 0.040]) + (np.array([0.040, 0.024, 0.090]) - np.array([0.010, 0.014, 0.040])) \
        * smoothstep(0.50, 0.90, neb)[..., None]
    col = col + np.array([0.0, 0.035, 0.045]) * smoothstep(0.55, 0.9, fbm(qbx * 0.09 + sx + 5, qby * 0.09 - t * 0.003 + sy + 5))[..., None]
    col = col + stars(*pixel(*layer(u, v, rx, ry, rz, 14.0)), 0.75, 0.34, t, seed * 13.0) * 0.55
    col = col + stars(*pixel(*layer(u, v, rx, ry, rz, 5.0)), 1.0, 0.26, t, seed * 13.0 + 11.0) * (0.75 + 0.25 * energy)
    wv = steps(wisp(*pixel(*layer(u, v, rx, ry, rz, 2.2)), (0.05, 0.02), t, 0.55, seed + 3.0))
    col = col + wv[..., None] * np.array([0.30, 0.20, 0.60]) * 0.45
    wc = steps(wisp(*pixel(*layer(u, v, rx, ry, rz, 0.9)), (-0.04, 0.03), t, 0.8, seed + 7.0))
    col = col + wc[..., None] * np.array([0.16, 0.58, 0.62]) * 0.5
    wn = steps(wisp(*pixel(*layer(u, v, rx, ry, rz, 0.3)), (0.02, -0.05), t, 1.1, seed + 13.0))
    col = col + wn[..., None] * np.array([0.45, 0.85, 0.85]) * (0.18 + 0.4 * energy)
    ex, ey = np.minimum(u, size - u), np.minimum(v, size - v)
    edge = np.clip(np.minimum(ex, ey) / 0.9, 0, 1)
    col = col * (0.45 + 0.55 * edge)[..., None]
    col = col + np.array([0.03, 0.14, 0.15]) * ((1 - smoothstep(0.0, 0.12, np.minimum(ex, ey))) * (0.6 + 0.4 * energy))[..., None]
    return col


def render(cam, size=3, res=360, fov=70, t=10.0, seed=0.37, energy=0.0, frame_px=None):
    """Pinhole camera at `cam` (x, y, z) looking at the opening's centre; portal plane z = 0,
    opening spans x, y in [0, size]. Returns an RGB image with a dark frame around the opening."""
    cx, cy = size / 2, size / 2
    look = np.array([cx - cam[0], cy - cam[1], -cam[2]], dtype=np.float64)
    look /= np.linalg.norm(look)
    right = np.cross(look, [0, 1, 0]); right /= np.linalg.norm(right)
    up = np.cross(right, look)
    j, i = np.mgrid[0:res, 0:res]
    sx = (i + 0.5) / res * 2 - 1
    sy = 1 - (j + 0.5) / res * 2
    tanf = np.tan(np.radians(fov / 2))
    d = look[None, None] + sx[..., None] * tanf * right + sy[..., None] * tanf * up
    hit_t = -cam[2] / d[..., 2]
    hx, hy = cam[0] + hit_t * d[..., 0], cam[1] + hit_t * d[..., 1]
    inside = (hit_t > 0) & (hx >= 0) & (hx <= size) & (hy >= 0) & (hy <= size)
    # Ray in portal space: x along, y up, z into the portal (the camera is at +z looking toward -z).
    col = rift_color(hx, hy, d[..., 0], d[..., 1], -d[..., 2], t, seed, size, energy)
    frame = (hit_t > 0) & (hx >= -1) & (hx <= size + 1) & (hy >= -1) & (hy <= size + 1) & ~inside
    img = np.zeros((res, res, 3))
    img[inside] = col[inside]
    img[frame] = [0.17, 0.20, 0.18]
    img[~inside & ~frame] = [0.42, 0.55, 0.70]
    img = np.clip(img, 0, 1) ** (1 / 1.0)
    return Image.fromarray((img * 255).astype(np.uint8))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", type=Path, default=Path("build/rift-preview"))
    a = ap.parse_args()
    a.out.mkdir(parents=True, exist_ok=True)
    # 1. Strafe: camera slides left -> right 4 blocks in front of a 3x3 opening, time frozen.
    frames = [render((1.5 + x, 1.6, 4.0), t=10.0) for x in np.linspace(-2.5, 2.5, 26)]
    frames += frames[::-1]
    frames[0].save(a.out / "rift_parallax_strafe.gif", save_all=True, append_images=frames[1:], duration=80, loop=0)
    # 2. Time: fixed camera, 6 seconds of drift on a 5x5 opening.
    frames = [render((2.5, 2.5, 5.5), size=5, t=10.0 + k * 0.25) for k in range(48)]
    frames[0].save(a.out / "rift_time_5x5.gif", save_all=True, append_images=frames[1:], duration=125, loop=0)
    # 3. Stills: left / centre / right, and an oblique view.
    stills = [render(p) for p in ((-1.0, 1.6, 4.0), (1.5, 1.6, 4.0), (4.0, 1.6, 4.0), (6.0, 3.5, 2.5))]
    sheet = Image.new("RGB", (4 * 360 + 30, 360), (24, 24, 28))
    for k, im in enumerate(stills):
        sheet.paste(im, (k * 370, 0))
    sheet.save(a.out / "rift_parallax_stills.png")
    print(f"previews written to {a.out}")


if __name__ == "__main__":
    main()
