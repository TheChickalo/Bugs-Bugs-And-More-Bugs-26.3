#!/usr/bin/env python3
"""Install the "Elsewhere Portal Textures 16x16" pack into the mod's resources.

Usage (from the repository root):
    python scripts/install_elsewhere_portal_textures.py path/to/Elsewhere_Portal_Textures_16x16_v2.zip
    python scripts/install_elsewhere_portal_textures.py pack.zip --dry-run
    python scripts/install_elsewhere_portal_textures.py pack.zip --map "some/odd_name.png=veilstone_charged"
    python scripts/install_elsewhere_portal_textures.py --check

Targets (what the block models reference):
    textures/block/veilstone.png                       dormant frame, single 16x16 frame
    textures/block/veilstone_charged.png(.mcmeta)      charged frame, animated vertical strip
    textures/block/elsewhere_portal.png(.mcmeta)       portal surface, animated vertical strip
    textures/particle/<original name>.png(.mcmeta)     optional rift-star sprites, kept for later

Files are matched by name: "veilstone"/"veil" + "charged"/"active"/"lit" -> charged frame,
other "veilstone" -> dormant frame, "portal" -> surface, "star"/"rift" -> particle. Use --map to
override. The pixels are never edited; the script only fixes packaging:
  * a horizontal strip (W > 16, H == 16) is re-stacked into a vertical strip (needs Pillow);
  * an animated strip with no .mcmeta gets a minimal one;
  * a .mcmeta whose "frames" index past the end of the strip is reported.
Frames must be 16 px wide; anything else is refused rather than resampled.
"""
import argparse
import json
import re
import struct
import sys
import zipfile
from pathlib import Path

ASSETS = Path("src/main/resources/assets/bugsbugsandmorebugs/textures")
TARGETS = {
    "veilstone": ASSETS / "block/veilstone.png",
    "veilstone_charged": ASSETS / "block/veilstone_charged.png",
    "elsewhere_portal": ASSETS / "block/elsewhere_portal.png",
}
DEFAULT_FRAMETIME = {"veilstone_charged": 6, "elsewhere_portal": 3}
REQUIRED = ["veilstone", "veilstone_charged", "elsewhere_portal"]


def png_size(data: bytes):
    if data[:8] != b"\x89PNG\r\n\x1a\n" or data[12:16] != b"IHDR":
        raise ValueError("not a PNG")
    return struct.unpack(">II", data[16:24])


LIT_WORDS = {"charged", "active", "lit", "on", "glow", "glowing", "powered", "animated"}
DARK_WORDS = {"inactive", "dormant", "off", "idle", "unlit", "uncharged"}


def classify(name: str):
    low = Path(name).name.lower()
    if not low.endswith(".png"):
        return None
    words = set(re.split(r"[^a-z0-9]+", low[:-4])) - {""}
    if words & {"star", "stars", "rift", "particle", "sparkle"} or any(w.startswith("star") for w in words):
        return "particle"
    if "veil" in low:
        return "veilstone_charged" if words & LIT_WORDS and not words & DARK_WORDS else "veilstone"
    if "portal" in low:
        return "elsewhere_portal"
    return None


def restack_horizontal(data: bytes, frames: int) -> bytes:
    try:
        from PIL import Image
    except ImportError:
        sys.exit("A horizontal sprite strip needs Pillow to re-stack: pip install pillow")
    import io
    src = Image.open(io.BytesIO(data))
    out = Image.new(src.mode, (16, 16 * frames))
    for i in range(frames):
        out.paste(src.crop((16 * i, 0, 16 * i + 16, 16)), (0, 16 * i))
    buf = io.BytesIO()
    out.save(buf, "PNG")
    return buf.getvalue()


def check_mcmeta(meta: dict, frames: int, label: str):
    anim = meta.get("animation")
    if not isinstance(anim, dict):
        return [f"{label}: .mcmeta has no 'animation' object"]
    problems = []
    for f in anim.get("frames", []):
        idx = f.get("index") if isinstance(f, dict) else f
        if not isinstance(idx, int) or not 0 <= idx < frames:
            problems.append(f"{label}: .mcmeta frame index {idx!r} outside 0..{frames - 1}")
    for key in ("width", "height"):
        if key in anim and anim[key] != 16:
            problems.append(f"{label}: .mcmeta '{key}' is {anim[key]}, expected 16")
    return problems


def install(zip_path: Path, overrides: dict, dry: bool):
    with zipfile.ZipFile(zip_path) as z:
        names = [n for n in z.namelist() if not n.endswith("/") and "__MACOSX" not in n]
        print(f"{zip_path.name}: {len(names)} files")
        for n in names:
            print("   ", n)

        chosen, problems = {}, []
        for n in names:
            role = overrides.get(n) or classify(n)
            if role is None:
                continue
            if role == "particle":
                chosen.setdefault("particle", []).append(n)
            elif role in chosen:
                problems.append(f"ambiguous: both {chosen[role]} and {n} look like '{role}' (use --map)")
            else:
                chosen[role] = n
        for role in REQUIRED:
            if role not in chosen:
                problems.append(f"missing: nothing in the zip looks like '{role}' (use --map)")
        if problems:
            sys.exit("\n".join(["Cannot install:"] + problems))

        writes, notes = [], []
        jobs = [(role, chosen[role], TARGETS[role]) for role in REQUIRED]
        jobs += [("particle", n, ASSETS / "particle" / Path(n).name) for n in chosen.get("particle", [])]
        for role, src, dest in jobs:
            data = z.read(src)
            w, h = png_size(data)
            meta_name = src + ".mcmeta"
            meta = json.loads(z.read(meta_name)) if meta_name in names else None

            if w > 16 and h == 16 and w % 16 == 0:
                notes.append(f"{src}: horizontal strip {w}x{h} re-stacked to 16x{w}")
                data = restack_horizontal(data, w // 16)
                w, h = 16, w
            if w != 16 or h % 16:
                sys.exit(f"{src}: {w}x{h} is not a 16 px wide strip of 16x16 frames; refusing to resample")
            frames = h // 16

            if role == "veilstone" and frames > 1:
                notes.append(f"{src}: dormant Veilstone has {frames} frames; the brief says it should not animate")
            if frames > 1 and meta is None:
                meta = {"animation": {"frametime": DEFAULT_FRAMETIME.get(role, 4)}}
                notes.append(f"{src}: {frames} frames but no .mcmeta; wrote frametime {meta['animation']['frametime']}")
            if meta is not None:
                problems += check_mcmeta(meta, frames, src)

            writes.append((dest, data))
            if meta is not None:
                writes.append((dest.with_name(dest.name + ".mcmeta"), (json.dumps(meta, indent=2) + "\n").encode()))
            print(f"  {src} -> {dest}  ({frames} frame{'s' if frames != 1 else ''})")

        if problems:
            sys.exit("\n".join(["Cannot install:"] + problems))
        for n in notes:
            print("  note:", n)
        if dry:
            print("dry run: nothing written")
            return
        for dest, data in writes:
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(data)
        print(f"wrote {len(writes)} files")


def check():
    ok = True
    for role in REQUIRED:
        p = TARGETS[role]
        if not p.exists():
            print(f"MISSING  {p}")
            ok = False
            continue
        w, h = png_size(p.read_bytes())
        meta = p.with_name(p.name + ".mcmeta")
        anim = "animated" if meta.exists() else "static"
        flag = "OK " if w == 16 and h % 16 == 0 and (h == 16 or meta.exists()) else "BAD"
        ok &= flag == "OK "
        print(f"{flag}      {p}  {w}x{h}  {anim}")
    sys.exit(0 if ok else 1)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("zip", nargs="?", type=Path)
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--check", action="store_true", help="verify the installed textures only")
    ap.add_argument("--map", action="append", default=[], metavar="ZIPPATH=ROLE",
                    help="force a file's role: veilstone, veilstone_charged, elsewhere_portal, particle")
    a = ap.parse_args()
    if not Path("src/main/resources").is_dir():
        sys.exit("run this from the repository root")
    if a.check:
        check()
    if a.zip is None:
        ap.error("zip path required (or --check)")
    overrides = dict(m.split("=", 1) for m in a.map)
    install(a.zip, overrides, a.dry_run)


if __name__ == "__main__":
    main()
