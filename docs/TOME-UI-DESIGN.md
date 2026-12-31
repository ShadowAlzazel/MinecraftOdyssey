# Tome UI design notes

## Visual direction

The reference potion screen uses dark framed panels, a large pixel-art item, and one clear action. Odyssey uses the same hierarchy with its own plum desk, brass trim, and book sprites. The three columns use lavender, slate blue, and amber for tiers I, II, and III. [Potion UI reference](https://cdn.modrinth.com/data/oYe4cXFm/images/45290b26a29b693605f27f0a56d42e50350cc0cb.png)

The five-row design gives the two book choices in each column a row of breathing room. The painted top labels identify the tiers and ingredient slots. Decorative items were removed from those headers after the first playtest because they looked like extra choices. The confirmation repeats the tier color and frame around the selected book, followed by its effect, price, and actions. The dialog reports shortages alongside the price if ingredients or levels are missing.

## Client layout

The desk is a real Paper inventory. A resource-pack bitmap rendered in its title paints the frame around the slots. The confirmation uses a native Paper Dialog over that inventory. Minecraft draws the outer dialog and its button shapes. Odyssey controls the contents, preview artwork, label colors, and actions. This keeps the skin specific to enchanting. [Paper Dialog API](https://docs.papermc.io/paper/dev/dialogs/) and [inventory bitmap layout](https://resourcepack.studio/guides/reference/custom-gui-textures-in-chest-menus)

| Element | Contract |
| --- | --- |
| Desk frame | 176 by 108 pixels in assets/odyssey/textures/gui/tome/writing_desk.png |
| Title placement | The font advances 8 pixels left before drawing the frame at ascent 13, then restores the original title position |
| Ingredient slots | Zero-based inventory slots 10 for the Blank Tome and 28 for lapis |
| Tier I, II, III choices | Slot pairs 12/30, 14/32, and 16/34 |
| Confirmation artwork | Six 176 by 64 pixel cards stacked in assets/odyssey/textures/gui/tome/confirmation_cards.png |
| Asset lookup | assets/odyssey/font/tome_ui.json maps the desk and card glyphs. Odyssey's en_us.json connects those glyphs to the title and preview keys |
| Missing client art | The translation fallbacks leave a plain inventory title and a readable dialog with the selected tome, effect, and cost |

If you move a slot in Kotlin, move its recess in the desk texture as part of the same change. If you add a picker tome, check both its tier's slot capacity and the matching preview glyph and translation. Keep the six card cells in the same order as their font glyphs.

## Interaction and verification

[TomeMenu](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeMenu.kt) draws the desk. [TomeDialog](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeDialog.kt) presents one resolved offer. [TomeTable](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeTable.kt) verifies the same menu is still open and reads the live Blank Tome, lapis, and XP balances before charging. The one-use confirmation callback applies the same offer the player saw. Back and Escape leave the materials in the open desk. Closing the desk returns unused materials. The picker charges tier plus one in both lapis and XP levels. Tier IV stays outside the picker.

Run *gradlew check shadowJar* in the plugin and *python tools/build_pack.py 26.4 --check* in the resource pack. For a client pass, load the rebuilt plugin and reload resources with F3+T. Check the frame at two GUI scales, preview each tier, go back without buying, try a purchase with insufficient XP or lapis, and verify one successful purchase charges exactly the displayed cost.

Progress is recorded in Concierge thread **ODSY-13**. The matching confirmation implementation is MinecraftOdyssey *8426248* and OdysseyResourcePack *60a479ad*. See [Developer architecture](DEVELOPMENT.md) for the shared tome and mob definition flow.
