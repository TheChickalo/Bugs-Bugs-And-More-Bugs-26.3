#!/usr/bin/env python3
"""Validate real baked layouts with the exact Java chunk-index implementation."""
import json
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parents[2]
data = root / "src/main/resources/data/bugsbugsandmorebugs/myrmid_settlement"
source = root / "src/main/java/net/chickalo/bugsbugsandmorebugs/entity/myrmid/rooms/MyrmidNaturalLayout.java"
test = Path(__file__).with_name("NaturalLayoutTest.java")
expected = {f"{c}_{s}" for c in ("umber", "red_clay", "ochre", "ash")
            for s in ("small", "established", "large", "grand")}
names = json.loads((data / "index.json").read_text())["settlements"]
if len(names) != 16 or set(names) != expected:
    raise ValueError("Expected exactly 16 distinct variants")
with tempfile.TemporaryDirectory(prefix="myrmid-layout-test-") as tmp:
    temp = Path(tmp)
    subprocess.run(["javac", "-d", tmp, str(source), str(test)], check=True)
    files = []
    for name in names:
        layout = json.loads((data / (name + ".json")).read_text())
        if layout["culture"] + "_" + layout["size"] != name or layout["entrance"] != [0,0,0]:
            raise ValueError(f"Invalid identity or entrance: {name}")
        rows = layout["runs"]
        if any(len(r) != 5 or any(type(n) != int for n in r) for r in rows):
            raise ValueError(f"Invalid row: {name}")
        fixture = temp / (name + ".txt")
        fixture.write_text("\n".join([str(len(layout["palette"])), *layout["palette"],
                           *(",".join(map(str, r)) for r in rows)]) + "\n")
        files.append(str(fixture))
    subprocess.run(["java", "-Xmx512m", "-cp", tmp, "NaturalLayoutTest", *files], check=True)
