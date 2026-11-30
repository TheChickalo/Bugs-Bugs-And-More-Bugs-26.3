# Myrmid colony foundation — manual verification

Creative prototype, deliberately not a natural nest generator. Place a Scentstone or empty-hand right-click an existing one to establish a colony. Each anchor has a distinct persistent UUID and biome palette. Unaffiliated workers within 16 blocks adopt the closest registered loaded anchor on their periodic scan. Existing members do not transfer automatically, even if their anchor is destroyed. Destroying an anchor removes the active registry record; a replacement creates a new identity. Unloaded anchors are not considered destroyed. Colony records are dimension-local.

1. Run compileJava and runDatagen, then launch client and a dedicated server.
2. Place two Scentstones more than 32 blocks apart. Empty-hand right-click each for its short ID, founding biome and reputation. Spawn workers within 16 blocks of each. Wait six seconds; compare colors and entity NBT fields MyrmidColonyId, MyrmidColonyDimension and MyrmidColonyPalette. Same biome should produce same color but distinct IDs.
3. Bring members of different nests together in a test area within their home range; they should display Stage 5 warnings and not pair in normal conversations. Unaffiliated workers can still interact with one another.
4. Move a member more than 32 blocks from home along a walkable route; verify it attempts to return. Obstruct the route and ensure it retries without teleporting or force-loading chunks.
5. Give accepted gifts to one member and verify the Scentstone reputation changes. Damage a worker twice and verify other members of that colony become wary; unrelated colony reputation is unchanged.
6. Save/reload, unload/reload chunks, verify membership, palette, anchor and reputation. Break one anchor and place a new one at the same coordinates; old members retain their original identity/color. Verify other colonies unaffected.

Not implemented: room detection, full abandonment/recovery, population caps, automatic spawning, brood ownership, intercolony diplomacy, colony alarms or combat. No compile/game test performed here. Distances and reputation increments are initial tuning values.
