# Myrmid rooms and architecture

Full design package (palette, seven room designs with plans and sections, tunnels, settlement layouts,
recognition design and validation status): https://claude.ai/artifact/4beHVBbJoefWSvXWLQyaSq

## Where things live
- `src/main/java/.../entity/myrmid/rooms/` — room types, chamber analyzer, persistent room data, templates, debug + `/myrmid` commands
- `src/main/java/.../entity/myrmid/MyrmidRooms.java` — per-colony scheduler and public API for AI
- `data/bugsbugsandmorebugs/tags/block/myrmid_room/*.json` — which blocks count as each room's fixtures (data-driven)
- `data/bugsbugsandmorebugs/myrmid_room_template/*.json` — 16 architectural templates (generated)
- `data/bugsbugsandmorebugs/myrmid_settlement_layout/*.json` — small / established / large example colonies (generated)
- `docs/myrmid/plans/` — textured plans, cross-sections, settlement renders (generated)
- `scripts/myrmid/` — template generator (`rooms.py`), reference recognizer (`recognize.py`), tests, exporters

## Workflow
```
python3 scripts/myrmid/test_recognition.py   # headless recognition tests (also run in CI)
python3 scripts/myrmid/export.py             # templates JSON + plan/section PNGs (needs Pillow)
python3 scripts/myrmid/settlement.py         # settlement layouts + renders + recognition check
```
Keep `recognize.py` and `MyrmidChamberAnalyzer.java` in sync when tuning thresholds.

## In game
- Sneak + empty hand on any Myrmid functional block: evaluates its room now (or explains why it is not one).
- `/myrmid rooms`, `/myrmid rescan`, `/myrmid template list|place <name> [0|90|180|270]` (creative/console).
