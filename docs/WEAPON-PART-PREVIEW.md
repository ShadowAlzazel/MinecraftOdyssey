# Weapon part smithing preview

ODSY-14 begins with a read-only comparison inside Odyssey's existing part-upgrade recipe. Put the pattern, weapon, and part template into the smithing table. Right-click the result with an empty cursor to compare the current and proposed weapon and see which part changes. Back or Escape returns to the table. Left-click the result to use the existing recipe and consume its inputs.

The preview uses the result already shown by the smithing table. It displays the actual items with their hover tooltips. Opening the dialog grants no advancement and spends no materials. The plugin checks the open smithing view, selected change, and result again before opening it.

The source of truth is [WeaponPartChange](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartChange.kt). It resolves a pattern and a single slot. Updating that slot preserves the other model strings, tint colors, flags, floats, and item metadata. Older model data with missing slots receives the existing defaults before the requested part is written.

The resource pack supplies the parchment folio through assets/odyssey/font/weapon_parts.json and assets/odyssey/textures/gui/weapon_parts/folio.png. The confirmation palette should follow the originating menu when this preview grows into a dedicated workbench. See [the UI design precedent](TOME-UI-DESIGN.md).

Live test with two different patterns on the same part and check that the other parts remain unchanged. Try canceling and taking the vanilla result. The native dialog currently shows slot-size item models with tooltips. Evaluate a larger, player-only in-world item display before selecting the full preview design.
