# Myrmid rooms and visible interaction

> Room recognition below is superseded by chamber-based recognition; see docs/myrmid/README.md. The registration and item-display notes still apply.

Furniture-derived functional zones, not enclosed-room detection. Existing colony anchors own markers within 32 blocks and ±16 vertically; nearest colony wins overlap, ties use UUID. Same-type markers within four blocks and one vertical block form a cluster if the short sampled path above the furniture is air. Different functions can share a chamber. Each room has a fixture list and representative fixture center, capacity = number of fixtures. No worker claims an individual marker. The Scentstone itself is a scent chamber. Nursery = brood bedding; sleeping quarters = nest bedding; storeroom = supply crate; fungal garden = fungal bed; bartering hall = bartering mat. Aphid pasture, room navigation, inventory capacity and room jobs are deferred.

Survey is one x-plane per five ticks per colony with a worker present (~16 seconds for first pass); resurvey starts after 30 seconds; only loaded chunks are observed and no chunk loads are forced. Max 512 markers per kind. Results are derived, not persistent, and may temporarily be incomplete for unloaded chunks. Empty-hand right-click Scentstone reports room counts. Survey continues while workers are loaded. Initial thresholds and grip transform need in-game tuning.

Registration: happy-villager particles when founding anchor and joining, Stage 5 recognize-member animation; angry particles on entry into defensive state and periodically while defensive. Existing feud particles preserved.

Item display: visual-only synced stack copy; inventory remains authority. Accepted gifts enter real inventory immediately, rejected offers are preview only, and inspection precedes reaction. Empty-hand interaction with stocked worker can show an existing item. Real sharing/apologies display the transferred item; no equipment or extra inventory drops. Right hand socket; suppress display if carrying brood. Transient display clears on encounter cancellation, injury, or timeout.

## Verification
- Compile and runDatagen; check dedicated server.
- Place Scentstone, spawn workers, verify registration particles and matching palette. Bring foreign workers close, verify warning particles without constant spam.
- Give liked/disliked items, check item grip, inspect and reaction; confirm inventory/held item counts. Empty-hand inspect inventory; test sharing/apology and interruption.
- Place two groups of brood bedding separated by >4 blocks or a wall, several crates and fungal beds, mats, beds. Wait ~16 seconds with workers nearby; inspect Scentstone counts. Break furniture and wait for next survey. Check separate colonies and chunk reload. Rooms are functional groups; open corridors and complex geometry may need future refinement.
