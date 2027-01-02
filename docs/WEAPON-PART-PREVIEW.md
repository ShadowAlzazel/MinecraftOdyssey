# Weapon part smithing

## Weapon Part Workbench

Hold an Empty Part Upgrade Template in your main hand and right-click a smithing table. Left-click a weapon in the lower inventory to select it. You can also right-click to pick it up, then click or drag it into the Before slot. Choose an illustrated part in the middle and a carried pattern on the right. The Before and After recesses preview the actual weapon and its proposed result. Click Review for larger Before and After weapon renders. Confirm spends one blank template and one copy of the selected pattern, then replaces the weapon in its original slot. The workbench closes when the last blank is spent.

The Before slot is a preview. A weapon placed there goes back into player storage, using its original slot when available. The review repeats the parchment skin and keeps Back and Confirm alongside the larger renders. Back restores the picker with the same selection. The plugin rechecks the table, held template, weapon, and available pattern before applying and awards the existing part-smithing advancement.

[WeaponPartCatalog](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartCatalog.kt) limits each weapon to slots that have visual variants in the resource pack. [WeaponPartChange](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartChange.kt) resolves the pattern and part into a single model string. It preserves other part strings, custom model data channels, and item metadata. The workbench uses one resolved result for comparison and application.

Craft one Empty Part Upgrade Template with one Lapis Lazuli in the center and eight Gold Ingots surrounding it. To clone it, put a Gold Ingot directly above an existing blank to get two. Picking up an ingredient unlocks the crafting recipe. Obtaining a blank unlocks cloning. Operators can also use `/odyssey_recipe empty_part_upgrade_template`.

## Parchment skin

The screen uses the same inventory-title bitmap technique as [Tome Enchanting](TOME-UI-DESIGN.md). The 176 by 222 pixel workbench texture covers the six-row container and the player inventory below it. The title glyph moves left by eight pixels, draws the parchment at ascent 13, then restores the original title position. The [menu layout](../src/main/java/me/shadowalzazel/mcodyssey/common/smithing/WeaponPartWorkbenchMenu.kt) and the resource pack's `assets/odyssey/textures/gui/weapon_parts/workbench.png` must agree on slot positions.

| Control | Zero-based upper inventory slots |
| --- | --- |
| Before and After | 10 and 28 |
| Blade, Hilt, Pommel, Handle | 12, 21, 30, 39 |
| Carried patterns | 15-17, 24-26, 33-35 |
| Review | 46 |

The review has its own 176 by 222 parchment bitmap. The Before/After display copies occupy slots 20 and 24, with Back in slot 47 and Confirm in slot 51. The preview-only item model enables Minecraft's oversized GUI rendering for the generated composite weapons. Its Custom Model Data string at index 6 selects the original model graph while the weapon's existing style and trim strings stay intact. Ordinary weapon rendering and the saved result still use the original model. Legacy broadswords use their own item models in the review.

Regenerate or verify the preview definition with the resource pack's `python tools/generate.py weapon_review --yes` or `python tools/generate.py --check weapon_review`.

## Supported weapons and part slots

`WeaponPartCatalog` mirrors `COMPOSITE_WEAPON_PARTS` in the resource pack's `tools/catalog.py`.

| Tier | Weapons | Workbench part slots |
| --- | --- | --- |
| 4-part polearms & long-shafts | `double_axe`, `glaive`, `halberd`, `longaxe`, `pike`, `poleaxe`, `warhammer` | `blade`, `hilt`, `pommel`, `handle` (all 9 styles each) |
| 3-part blades & greatswords | `claymore`, `cutlass`, `dagger`, `katana`, `kriegsmesser`, `kunai`, `longsword`, `rapier`, `saber`, `sickle`, `zweihander` | `blade`, `hilt`, `pommel` (all 9 styles; standard `handle`) |
| Legacy | `broadsword` | `hilt` |
| Base-only (no variants yet) | `chakram`, `scythe` | none |

### Part anatomy on polearms

Polearms reuse the same four Custom Model Data slots (`blade=1`, `handle=2`, `hilt=3`, `pommel=4`) with weapon-specific anatomy:

- **`halberd` (48×48):** `blade` = axe edge, `handle` = lower shaft, `hilt` = upper socket + top thrusting spike, `pommel` = rear beak/fluke.
- **`glaive` (32×32):** `blade` = glaive blade, `handle` = shaft, `hilt` = guard/collar, `pommel` = shaft butt-cap/ferrule (base `pommel.png` is intentionally blank).
- **`warhammer` (32×32):** `blade` = top finial spike, `handle` = shaft, `hilt` = hammer head + rear pick + neck, `pommel` = butt-cap.
- **`poleaxe` (32×32):** `blade` = axe edge, `handle` = shaft, `hilt` = top spear-spike + rear poll + socket, `pommel` = butt-cap.
- **`pike` (64×64):** `blade` = spearhead, `handle` = long shaft, `hilt` = socket/guard, `pommel` = butt-spike/shoe.
- **`double_axe` (32×32):** `blade` = twin symmetric axe blades, `handle` = shaft, `hilt` = central eye + finial, `pommel` = butt-cap.
- **`longaxe` (32×32):** `blade` = bearded axe blade, `handle` = shaft, `hilt` = rear poll + top spike + socket, `pommel` = butt-cap.
- **`zweihander` (48×48):** `blade` = greatblade, `hilt` = crossguard + ricasso + parrying lugs, `pommel` = heavy counterweight (standard `handle`).

### The 9 pattern style signatures

All composite weapon part PNGs author against `odyssey:colormap/weapon_palettes/base_weapon_palette` (8 steel shades, 4 wood shades, 4 accents) so `assets/minecraft/atlases/items.json` generates all 14 material permutations automatically:

| Pattern | Head / Guard / Pommel signature | Polearm `handle` signature |
| --- | --- | --- |
| `crusader` | Flared/cross-barbed tips, heavy double-arched gothic guards, flared pommels | Iron-banded timber with cross-rivet lugs |
| `danger` | Unique lethal silhouettes (bardiche/bec-de-corbin/harpoon/clip-point), sharp tactical guards, barbed spikes | Dark tactical steel shaft with ribbed combat grip chevrons |
| `fancy` | Broad pierced blades with dark filigree fullers, scrolled basket guards, ringed/jeweled pommels | Wood shaft inlaid with silver filigree rings & midpoint swell |
| `humble` | Lean, unadorned militia shapes, minimal stub guards, plain caps | Plain peeled timber with subtle grain knots |
| `imperial` | Elongated crowned blades, upward-swept winged guards/tridents, flanged pommels | Dark lacquered shaft with royal rings & central crest medallion |
| `marauder` | Stepped zig-zag / flamberge sawtooth blades, jagged guards, hooked brutalist pommels | Iron-strapped dark timber with alternating thorns |
| `seraph` | Radiant feathered/barbed blades, wide halo-winged guards, delicate flared pommels | Luminous fluted silver-sheathed shaft with twin feather fins |
| `vandal` | Rugged/notched salvage blades, warm wood/bronze-ramped bolted guards & heavy pommels | Thick rawhide-lashed warm timber with chunky bindings |
| `voyager` | Sleek swept beveled blades, wave-curved/asymmetric guards, crescent pommels | Rope-whipped tapered wood shaft with clean steel ferrules |

### Resource pack generation & validation contract

After adding or editing weapon part PNGs in `OdysseyResourcePack`:

1. Update `COMPOSITE_WEAPON_PARTS` in `tools/catalog.py` (and match `WeaponPartCatalog.kt` in the plugin).
2. Run `python tools/generate.py --sync-atlas --yes` to sync `assets/minecraft/atlases/items.json`.
3. Run `python tools/generate.py weapons weapon_review --yes` to rebuild part models, 14-material item definitions, and `ui/weapon_part_review.json`.
4. Run `python tools/generate.py --check` (verifies disk JSON parity, atlas coverage, per-weapon PNG canvas dimensions, non-empty styled parts, `base_weapon_palette` RGB hygiene, and clean `assets/`) and `python tools/build_pack.py <version> --check`.

The lower inventory is selectable within the workbench. Hovering over weapons, parts, patterns, or Apply shows their names and tooltips. Without the resource pack, the plain inventory title and tooltips provide the fallback.

## Weapon part icons

The Blade, Hilt, Pommel, and Handle buttons use `odyssey:ui/weapon_parts/<part>`. These GUI models use the longsword blade and hilt, a short warhammer grip, and a claymore pommel. One source pixel maps to one GUI pixel. The pommel sits toward the back of its slot. The icons appear before a weapon is selected, and the tooltip shows which parts the selected weapon supports.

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

Grant the existing template with `/loot give @s loot odyssey:item/empty_part_upgrade_template`. Grant a sample pattern with `/loot give @s loot odyssey:item/voyager_part_pattern`. Carry an Odyssey `longsword` (or `zweihander`) and a 4-part polearm such as `halberd`, `glaive`, `warhammer`, or `pike`. Load the rebuilt plugin and reload the Odyssey resource pack with F3+T.

- Check both inventory sections at two GUI scales. The outline of each recess (`BLADE`, `HILT`, `POMMEL`, `HANDLE`) should surround its item cleanly.
- Select the `longsword` or `zweihander` and check for **Blade, Hilt, and Pommel**. Select any polearm (`halberd`, `glaive`, `warhammer`, `poleaxe`, `pike`, `double_axe`, `longaxe`) and check for **Blade, Hilt, Pommel, and Handle**.
- Preview a style (including `Handle` on a polearm), switch patterns or weapons, and close the table. Check that no items were spent.
- Reopen, review a pattern, and inspect the blade tip, shaft, and pommel in both oversized panels. Try Back, then reopen the review and confirm. Check that exactly one blank and one pattern are spent and the changed weapon stays in its original slot. Confirm that using the last blank closes the workbench.
- Check that the equipped style is omitted for that part. Try another style and check the other model layers and item metadata.
- Open the normal smithing table without holding the blank and try the original recipe (including `handle_part_upgrade_template` on a polearm).
