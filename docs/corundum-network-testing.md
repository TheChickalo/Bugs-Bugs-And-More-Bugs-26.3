# Corundum network test checklist

- Place dust on north, south, east and west faces. Top and underside clicks must fail. Remove backing block: dust should drop.
- Place a Corundum Block adjacent to a wall wire: POWER=15. Continue the line horizontally and vertically; each connected wire loses one level, and the sixteenth dust is zero.
- Make branches and loops. Removing the source must clear every powered wire; a second source should maintain the strongest remaining signal.
- Route around the exposed outside corner of a single solid block. Wires mounted on opposite sides of a wall should not couple.
- Isolated dust toggles dot/cross with an empty-hand click. Dust should render in the wall plane on all four facings.
- Redstone dust, torches, levers, repeaters, comparators and vanilla powered blocks must not source Corundum. Corundum must not power any vanilla component, even through a solid block.
- Check both ore types in darkness. Clicking, attacking and walking over them lights them (level 9); random ticks return them to darkness. Fortune, Silk Touch and the original 3–7 XP should remain intact.
- Powered wire should brighten in steps but not emit world light, like vanilla dust. Check the custom dust textures and model light_emission visually.
- Run gradlew runDatagen and gradlew build. Verify generated ore blockstates still cover both LIT values (a default empty variant is valid).
- Test save/reload and chunk borders, plus old floor-wire migration in a backup world.

Current scope: wall-only wire, same-plane links and outside corners, permanent Corundum Block power source, independent power lookup for future components. A single wire occupies one block cell, so inside corners requiring two faces in the same cell are not supported. Updates are scheduled rather than vanilla redstone's exact same-tick ordering. The converter, dedicated switches/repeaters and other Corundum devices are not included.
