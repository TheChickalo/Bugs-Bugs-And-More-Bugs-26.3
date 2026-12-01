# Round 5.2: hanging-chain assembly

Based on the supplied Round 5.1 patch series and its registered cave/hanging blocks. Does not replace the earlier LanternPlantBlock.Vine startup fix.

- Cave root strands, glowworm threads, flowstone curtains, hanging forest moss and lantern vines use complete, seeded, clearance-limited chains. Lantern chains end in exactly one bulb.
- Final room and settlement assembly recalculates base/tip state from adjacent segments. Only explicit air may be used to extend a chain; two clear cells remain below additions. Singleton blocks remain valid in low ceilings.
- Shared Java placement helper defers hanging attachments until ceilings and foliage are placed, places top-down, checks survival and derives flags from the surviving neighbours.
- Updated the indexed baked room and settlement files without modifying their fixtures, solid blocks or bounds. `scripts/myrmid/fix_hanging_templates.py` audits the affected data and is idempotent.

Offline tests (reconstructed Round 5.1 Python scripts and architecture profiles): 80 generated templates have consistent chain states; all 12 generated settlements have all intended recognized rooms and no unreachable rooms. Baked data audit checked 80 indexed templates and 12 settlements, changing 59 templates and 12 settlements (11,459 cells; 1,634 lantern vine cells after). No Java compilation or game launch was possible here; the full registry validation requires the actual repository assets. Existing placed nests will not change automatically.

In a disposable Creative test world: build each culture's large settlement, inspect high and low ceilings, root strands, glowworm threads, curtains, moss and terminal bulbs. Check paths and stairways, then remove a chain segment to verify normal neighbour updates. Test both individual and full-settlement commands.
