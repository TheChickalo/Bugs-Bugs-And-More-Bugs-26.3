# Sundering Horizon mining gate

The existing solid horizon (Y -68 through -60) is made of Ashstone and Shatterstone. Both block IDs are protected everywhere, including placed copies. Eclogite and other stone types are unchanged.

- Survival and adventure-mode mining progress requires exactly the Indium Pickaxe in the main hand, subject to normal game-mode restrictions.
- The same check runs on the logical server immediately before actual player block removal.
- Creative mode remains unrestricted.
- Ashstone hardness is 8, Shatterstone hardness is 12. Both use bedrock-level explosion resistance, cannot be moved by pistons, and are added to vanilla wither/dragon immunity tags.
- Ordinary pickaxe mining tags and loot tables are retained.
- An enchantment is deliberately not required yet. Future requirements can be added to the shared canMine predicate.

## Manual validation

Run the development client and server. Place both blocks. Test with empty hand, all vanilla pickaxes (including netherite), each Elsewhere pickaxe, Indium axe, and Indium pickaxe. Only Indium pickaxe should make survival mining progress and yield drops. Test swapping tools while mining, creative-mode removal, TNT, pistons, and existing horizon chunks. Confirm normal Eclogite mining is unaffected. This protects vanilla mining and common environmental removal; commands, creative, and third-party mods that directly edit the world are not blocked.
