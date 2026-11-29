# Draft 5 grip and animation playtest

The off-hand is never removed, hidden, or disabled. Main-hand greatswords and halberds use their two-handed grip when the off-hand is empty, and their one-handed grip when it is occupied. The server reads the equipped stacks directly. Existing item IDs and recipes remain unchanged.

- Greatsword: 1.0 attack speed; one-hand damage attribute multiplier 0.80; sweep ratio bonus +0.60 two-handed / +0.20 one-handed.
- Halberd: 2.0 attack speed; one-hand damage attribute multiplier 0.85; entity interaction range bonus +1.0 / +0.5 blocks; no sweep.
- Grip attributes use transient namespaced modifiers, removed when switching weapons, not permanent player data. Damage multiplier affects the attack-damage attribute (not every later enchantment/effect). Sweeping retains vanilla readiness rules. Reach is the vanilla entity-interaction attribute, so non-attack entity interactions may also be extended.
- No charged abilities, new controls, hit delays, or duplicate damage packets. Vanilla damage remains immediate; the animation impact frame is cosmetic.
- Client-only PAL layer uses already-replicated swing and equipped item state. Full/early classification is an interval-based visual approximation, not authoritative cooldown data. Chain handoffs are 8 ticks for greatsword and 4 ticks for halberd; a grip swap ends a chain and fades into the new hold. Vanilla first person stays active.
- PAL 1.2.8+26.3 is optional for installed clients. Without it, stats and normal vanilla animation still work. Install the matching Fabric PAL jar to see third-person clips.

## Manual checks before merge
1. Build on Java 25 with `./gradlew build`, then `./gradlew runClient`.
2. Equip all four tiers of each item. Swap an offhand shield, torch, food, map and totem in/out; check grip transition, vanilla interactions, cooldown and stats.
3. Compare `/attribute @s minecraft:attack_damage get`, `/attribute @s minecraft:entity_interaction_range get` and `/attribute @s minecraft:sweeping_damage_ratio get` with either grip, after switching items, after death/rejoin, and during rapid swaps.
4. Test full cooldown and rapid clicks, armor, slim skins, both handedness settings, swimming/climbing, spectator mode, first person, multiplayer observers, and resource reload.
5. Calibrate held model transforms against the actual 32x32 art; exported grip points assume a forward-facing item basis. Check clipping in third person.
6. Verify a dedicated server can start without PAL and the client gracefully falls back if PAL or the animation assets are absent.

Status: source-level implementation; Minecraft build and in-game checks are required.
