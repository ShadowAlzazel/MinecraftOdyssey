# Weapon part smithing

## Weapon Part Workbench

Hold an Empty Part Upgrade Template in your main hand and right-click a smithing table. Click a weapon in the lower inventory, choose a part in the middle, then choose a carried pattern on the right. The Before and After recesses preview the actual weapon and its proposed result. Click Review for larger Before and After weapon renders. Confirm spends one copy of the selected pattern and replaces the weapon in its original slot. The template is reusable.

The screen reads selections from player storage without moving the items into the workbench. The review repeats the parchment skin and keeps Back and Confirm alongside the larger renders. Back restores the picker with the same selection. The plugin rechecks the table, held template, weapon, and available pattern before applying and awards the existing part-smithing advancement.

[WeaponPartCatalog](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartCatalog.kt) limits each weapon to slots that have visual variants in the resource pack. [WeaponPartChange](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartChange.kt) resolves the pattern and part into a single model string. It preserves other part strings, custom model data channels, and item metadata. The workbench uses one resolved result for comparison and application.

## Parchment skin

The screen uses the same inventory-title bitmap technique as [Tome Enchanting](TOME-UI-DESIGN.md). The 176 by 222 pixel workbench texture covers the six-row container and the player inventory below it. The title glyph moves left by eight pixels, draws the parchment at ascent 13, then restores the original title position. The [menu layout](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartWorkbenchMenu.kt) and the resource pack's `assets/odyssey/textures/gui/weapon_parts/workbench.png` must agree on slot positions.

| Control | Zero-based upper inventory slots |
| --- | --- |
| Before and After | 10 and 28 |
| Blade, Hilt, Pommel | 12, 21, 30 |
| Carried patterns | 15-17, 24-26, 33-35 |
| Review | 46 |

The review has its own 176 by 222 parchment bitmap. The Before/After display copies occupy slots 20 and 24, with Back in slot 47 and Confirm in slot 51. The preview-only item model enables Minecraft's oversized GUI rendering for the generated composite weapons. Its Custom Model Data string at index 6 selects the original model graph while the weapon's existing style and trim strings stay intact. Ordinary weapon rendering and the saved result still use the original model. Legacy broadswords use their own item models in the review.

Regenerate or verify the preview definition with the resource pack's `python tools/generate.py weapon_review --yes` or `python tools/generate.py --check weapon_review`.

The lower inventory is selectable within the workbench. Hovering over weapons, parts, patterns, or Apply shows their names and tooltips. Without the resource pack, the plain inventory title and tooltips provide the fallback.

## Reusing parchment buttons

The workbench uses four shared item models for its action icons.

| Action | `minecraft:item_model` |
| --- | --- |
| Back | `odyssey:ui/buttons/back` |
| Review | `odyssey:ui/buttons/review` |
| Review, disabled | `odyssey:ui/buttons/review_disabled` |
| Apply | `odyssey:ui/buttons/apply` |

The 16 by 16 sprites are in `assets/odyssey/textures/item/ui/buttons/`. Call `ParchmentButton.BACK.icon()` or use the corresponding enum entry for a fresh menu ItemStack. Each menu supplies the tooltip text, click handling, and disabled-state rules. Use the same icons for equivalent actions across parchment menus.

## Original smithing recipe

Put a pattern, weapon, and part-specific upgrade template in the normal smithing table. Right-click the result with an empty cursor to open the read-only parchment comparison. Left-click the result to use the recipe.

## Local playtest

Grant the existing template with `/loot give @s loot odyssey:item/empty_part_upgrade_template`. Grant a sample pattern with `/loot give @s loot odyssey:item/voyager_part_pattern`. Carry an Odyssey longsword and glaive. Load the rebuilt plugin and reload the Odyssey resource pack with F3+T.

- Check both inventory sections at two GUI scales. The outline of each recess should surround its item.
- Select the longsword and check for Blade, Hilt, and Pommel. Select the glaive and check for Blade and Hilt.
- Preview a style, switch patterns or weapons, and close the table. Check that no items were spent.
- Reopen, review a pattern, and inspect the blade tip and pommel in both panels. Try Back, then reopen the review and confirm. Check that exactly one pattern is spent and the changed weapon stays in its original slot.
- Check that the equipped style is omitted for that part. Try another style and check the other model layers and item metadata.
- Open the normal smithing table without holding the blank and try the original recipe.
