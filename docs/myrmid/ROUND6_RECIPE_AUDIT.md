# Round 6D: survival acquisition audit

Every registered block and item (421 ids) was checked against generated and hand-written recipes, block loot
tables (including drops from other blocks), entity loot, world generation (worldgen JSON and Java features),
tool transformations (stripping, tilling) and Myrmid settlement templates. The audit script is
`scripts/check_survival_acquisition.py`; it is static analysis, not an in-game test.

## Bug found: recipes that were built but never saved

`ModRecipeProvider` called `bricksBuilder`, `chiseledBuilder` and `pillarBuilder` without `.unlockedBy(...).save(output)`,
so 13 recipes never reached the generated data: polished amphibolite, amphibolite bricks, both chiseled amphibolites,
chiseled rhyolite, rhyolite bricks, cracked rhyolite bricks, polished schist, schist bricks, chiseled schist, limestone
bricks, limestone pillar and lithosol. They are now saved. Cracked rhyolite bricks used the same 2x2-rhyolite pattern as
rhyolite bricks (a recipe collision), so it is now smelted from rhyolite bricks, like every other cracked brick.

## Newly added (51 items gained a survival recipe; 172 recipes in total)

| Group | Recipes |
|---|---|
| Myrmid earth and masonry | Packed Nest Earth (2 loam + 2 clay balls → 4), Smoothed Nest Earth (2x2 packed → 4), Nest Bricks (2x2 smoothed → 4), Cracked (smelt), Chiseled (2 slabs), Mossy (+ vine / + moss block), Nest Pillar (2 → 2), Nest Mosaic (2 bricks + 2 clay lining → 4), Carved Nest Stone (stonecutter from nest bricks), Weathered Carved Nest Stone (smelt) |
| Amber | Glowing Amber (8 honeydew around 1 cannel), Amber Bricks (2x2 glowing amber → 4), Amber-Reinforced Nest Earth (4 packed + 1 glowing amber → 4), Decayed variant (smelt) |
| Myrmid furniture | Supply Crate (7 planks + 1 Glowing Amber, chest shape with amber lid), Nest Bedding (3 moss carpet over 3 wooden slabs), Brood Bedding (packed nest earth basin around a moss block), Bartering Mat (carpet + honeydew + carpet → 2), Fungal Bed (3 brown mushrooms over 3 rooted loam → 2), Nest Fungus (brown mushroom + honeydew), Honeydew Trough (amber bricks, cauldron shape), Scentnode (5 carved nest stone + 1 glowing amber) |
| Regional | Red Clay (4 clay blocks around raw ferrum → 4), Red Loam (red clay + loam → 2), Cracked Serpentinite Bricks (smelt) |
| Hinoki wood | Planks (from `#bugsbugsandmorebugs:hinoki_logs`, new tag), wood, stripped wood, stairs, slab, door, trapdoor, button, pressure plate, fence, fence gate. Hinoki planks/logs added to `#minecraft:planks` / `#minecraft:logs_that_burn` like the other Elsewhere woods |
| Stonecutting | 134 recipes: slabs (x2), stairs, walls, polished, bricks, chiseled and pillar variants for nest bricks, packed/smoothed nest earth, mossy nest bricks, amber bricks, carved nest stone, nest mosaic, clay lining, serpentinite, red clay, dacite, chert, amphibolite, rhyolite, schist, eclogite and limestone families |

Progression notes:

- **Supply Crates** need Glowing Amber, which in survival only comes from aphid honeydew (Elsewhere husbandry), so a
  crate is never just a cheaper chest. Its capacity stays at nine slots.
- **Scentnodes** are craftable, but crafting bypasses nothing: a node still only registers when placed inside an
  existing colony's connected territory, and stays unregistered anywhere else.
- No new ingredients were invented: every input already exists in the mod or in vanilla.

## Intentionally left without a crafting recipe

| Item | Acquisition / reason |
|---|---|
| Scentstone | Founds a colony on placement. Kept colony-only so crafting cannot create colonies at will; obtainable by mining a settlement's stone (which ends that colony, as before). |
| Honeydew | Harvested from aphids (entity interaction). |
| Corundum Wire | Technical block placed by Corundum Dust. |
| Daikon / Rice crops, potted saplings, Tilled Loam | Technical states (planting, potting, hoe). |
| Spawn eggs (6) | Creative only, like vanilla. |
| Fungal Mat | Hidden from creative tabs and absent from world generation: treated as technical. |
| Portal | Marked "TEMPORARY PORTAL BLOCK, DELETE LATER" in code. |

## Needs a design decision (not changed)

| Item | Issue |
|---|---|
| Exoskeleton | No source at all, yet it is the only ingredient of the Reinforced Shield, which is therefore uncraftable in survival. A mob drop (e.g. Cave Beetle or Titan Rhino Beetle) would fix both. |
| Ameisenhaufen music disc | No loot table, mob drop or recipe. Typically a chest-loot or creeper-drop disc. |
| Infested Dirt | Has no loot table, so it drops nothing when mined. Either add `dropSelf` or mark it technical. |
