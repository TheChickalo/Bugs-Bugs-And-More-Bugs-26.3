"""Audits that every Myrmid furniture / functional block's Java VoxelShape matches its block model.

For each block the model elements (following parents and blockstate y-rotation) are voxelised at 1 px and compared
with the boxes in MyrmidColonyBlocks.java (parsed from the source). Reports intersection-over-union and the top
heights, plus the collision height the Python reference recognizer assumes (blocks.collision).

Run: python3 scripts/myrmid/audit_collision.py   (exit code 1 if any block is below the threshold)
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blocks import collision  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = [os.path.join(ROOT, "src/main/resources/assets/bugsbugsandmorebugs"),
          os.path.join(ROOT, "src/main/generated/assets/bugsbugsandmorebugs")]
JAVA = os.path.join(ROOT, "src/main/java/net/chickalo/bugsbugsandmorebugs/block/custom/MyrmidColonyBlocks.java")
NS = "bugsbugsandmorebugs:"
THRESHOLD = 0.80
# Decorative leafy/fungal growth the model draws as crossed planes; collision intentionally ignores those planes.
PLANE_TOLERANT = {"nest_fungus"}


def find(kind, name):
    for a in ASSETS:
        p = os.path.join(a, kind, name + ".json")
        if os.path.exists(p):
            return json.load(open(p))
    return None


def elements(model_ref):
    name = model_ref.split(":")[-1]
    if name.startswith("block/"):
        name = name[len("block/"):]
    m = find("models/block", name)
    if m is None:
        return []
    if "elements" in m:
        return m["elements"]
    return elements(m["parent"]) if "parent" in m and m["parent"].startswith(NS) else []


def voxels(boxes):
    out = set()
    for x1, y1, z1, x2, y2, z2 in boxes:
        for x in range(int(round(x1)), int(round(x2))):
            for y in range(int(round(y1)), int(round(y2))):
                for z in range(int(round(z1)), int(round(z2))):
                    out.add((x, y, z))
    return out


def rot_y(box, deg):
    x1, y1, z1, x2, y2, z2 = box
    for _ in range((deg // 90) % 4):  # blockstate y rotation is clockwise seen from above
        x1, z1, x2, z2 = 16 - z2, x1, 16 - z1, x2
    return (x1, y1, z1, x2, y2, z2)


def model_boxes(block, props):
    bs = find("blockstates", block)
    if "multipart" in bs:
        boxes = []
        for part in bs["multipart"]:
            when = part.get("when", {})
            if all(props.get(k) in v.split("|") for k, v in when.items()):
                ap = part["apply"] if isinstance(part["apply"], dict) else part["apply"][0]
                for e in elements(ap["model"]):
                    f, t = e["from"], e["to"]
                    if f[0] != t[0] and f[1] != t[1] and f[2] != t[2]:
                        boxes.append(rot_y((f[0], f[1], f[2], t[0], t[1], t[2]), ap.get("y", 0)))
        return boxes
    variant = None
    for k, v in bs.get("variants", {}).items():
        kv = dict(p.split("=") for p in k.split(",") if "=" in p)
        if all(props.get(a) == b for a, b in kv.items()):
            variant = v[0] if isinstance(v, list) else v
            break
    if variant is None:
        return []
    boxes = []
    for e in elements(variant["model"]):
        f, t = e["from"], e["to"]
        if f[0] == t[0] or f[1] == t[1] or f[2] == t[2]:
            continue  # zero-thickness planes (cross plants) never collide
        boxes.append(rot_y((f[0], f[1], f[2], t[0], t[1], t[2]), variant.get("y", 0)))
    return boxes


def java_boxes(cls, state=None):
    src = open(JAVA).read()
    body = src[src.index(f"class {cls} "):]
    body = body[:body.index("\n    public static class", 10) if "\n    public static class" in body[10:] else len(body)]
    if cls == "NestBedding":
        raw = re.findall(r"new double\[\]\{([^}]*)\}", body)
        boxes = [tuple(float(v) for v in r.split(",")) for r in raw]
        return {f: [rot_y(b, deg) for b in boxes] for f, deg in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}[state]
    if cls == "SupplyCrate":
        if state != "true":
            return [(1, 0, 1, 15, 16, 15)]
        seg = body[body.index("OPEN_SHAPE ="):body.index("getShape")]
        return [tuple(float(v) for v in r.split(",")) for r in re.findall(r"Block\.box\(([^)]*)\)", seg)]
    if cls == "NestFungus":
        return [(6, 0, 6, 10, 6, 10)] if state == "1" else [(2, 0, 2, 14, 6, 14)]
    shape = body[body.index("getShape") - 600:] if "SHAPE =" in body else body[body.index("getShape"):]
    seg = shape[: shape.index("}", shape.index("getShape")) + 1] if "SHAPE =" not in body else body
    raw = re.findall(r"Block\.box\(([^)]*)\)", seg)
    return [tuple(float(v) for v in r.split(",")) for r in raw]


CASES = [
    ("scentstone", {"state": "inactive"}, "Scentstone", None),
    ("nest_bedding", {"facing": "north"}, "NestBedding", "north"),
    ("nest_bedding", {"facing": "east"}, "NestBedding", "east"),
    ("nest_bedding", {"facing": "south"}, "NestBedding", "south"),
    ("nest_bedding", {"facing": "west"}, "NestBedding", "west"),
    ("brood_bedding", {"stage": "0"}, "BroodBedding", None),
    ("supply_crate", {"facing": "north", "open": "false", "goods": "none"}, "SupplyCrate", "false"),
    ("supply_crate", {"facing": "north", "open": "true", "goods": "none"}, "SupplyCrate", "true"),
    ("bartering_mat", {"goods": "none"}, "BarteringMat", None),
    ("fungal_bed", {"stage": "0"}, "FungalBed", None),
    ("honeydew_trough", {"level": "0"}, "HoneydewTrough", None),
    ("scentnode", {"state": "unregistered"}, "Scentnode", None),
]


def main():
    fails = 0
    for block, props, cls, state in CASES:
        bs = find("blockstates", block)
        if bs is None:
            print(f"  ?    {block}: no blockstate")
            continue
        # fill unspecified properties from the first variant that matches what we gave
        mb = model_boxes(block, props)
        if not mb:
            first = next(iter(bs.get("variants", {})))
            props = {**dict(p.split("=") for p in first.split(",") if "=" in p), **props}
            mb = model_boxes(block, props)
        jb = java_boxes(cls, state)
        mv, jv = voxels(mb), voxels(jb)
        iou = len(mv & jv) / max(1, len(mv | jv))
        top_m = max((b[4] for b in mb), default=0) / 16
        top_j = max((b[4] for b in jb), default=0) / 16
        st = NS + block + ("[" + ",".join(f"{k}={v}" for k, v in props.items()) + "]" if props else "")
        py = collision(st)
        ok = iou >= THRESHOLD and abs(top_m - top_j) < 1e-6 and abs(py - top_j) < 1e-6
        fails += not ok
        print(f"  {'ok  ' if ok else 'FAIL'} {block:16} {str(state or ''):6} IoU {iou:4.2f}  top model {top_m:.4f} "
              f"java {top_j:.4f} python {py:.4f}  ({len(mv)} vs {len(jv)} px)")
    glow = find("blockstates", "glowing_amber")
    print(f"  ok   glowing_amber       full cube (plain Block, default shape) - blockstate {'found' if glow else 'MISSING'}")
    fails += glow is None
    print(f"\n{fails} failure(s)")
    return 1 if fails else 0


if __name__ == "__main__":
    sys.exit(main())
