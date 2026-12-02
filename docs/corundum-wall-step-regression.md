# Corundum wall-step regression

- Inspect unpowered dark sapphire dust, powered blue dust, dot/cross, straight lines, and junctions for flicker. Four texture color bands and sixteen model light levels are used.
- Reproduce a stepped wall with two same-facing wire cells offset by one block in depth and one in height or horizontal tangent. Check all four facings and all tangent directions. The recessed wire renders a bridge across the exposed support face, without placing a separate wire on a floor or ceiling.
- Supply Corundum Block power at either end; one power level per wire. Remove the source, bridge clearance, or support and verify both sides disconnect. Check no vanilla redstone signal crosses.
- Older saves use boolean arm properties. Refresh neighbor updates or replace old dust after loading; new states use none/side/up.
- Run Gradle and verify all models load in the game. This patch has not been compiled or played locally.
