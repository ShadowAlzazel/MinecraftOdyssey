# Developer architecture

The mob and tome systems use a one-way flow from definitions to a resolved result. Paper events and commands select the inputs. The code that applies the result owns the game mutations.

## Mob definitions

~~~text
EntityNode ----------------> MobDefinition -> MobVector -> Paper entity
WeaponNode -> GearNode ---->
~~~

An entity node supplies the entity type, attributes, and behavior. Optional gear supplies equipment. Gear can take an upstream weapon and creates item stacks when applied, so different mobs get their own stacks. The mob does not feed back into the gear or weapon definition. An absent gear node performs no equipment writes.

A vector applies each layer in order. It runs entity preparation, applies gear, runs any trait that depends on the gear result, then applies stats and finishing behavior. Keep deliberate stacking in the resolved vector. A structure profile selects archetypes, falls back when appropriate, and applies its baseline after the selected layers. Existing tags and attribute keys matter to saved entities and other listeners.

Named summons use the same definitions as gameplay. An admin vanilla summon selects an optional structure profile and appends a final layer for explicit overrides. The spawn callback marks that entity as handled before the structure listener sees it, so only the selected profile runs. Named summons keep their normal spawn and mount setup, and the override layer applies to the returned mob. Leave an override's gear branch absent when no equipment change is requested.

The core types are in [MobDefinition.kt](../src/main/java/me/shadowalzazel/mcodyssey/common/mobs/MobDefinition.kt). Profile selection lives in [SpawnProfiles.kt](../src/main/java/me/shadowalzazel/mcodyssey/common/mobs/SpawnProfiles.kt). See [Summoning mobs for testing](ADMIN-SUMMON-MOB.md) for the command.

## Tome definitions

~~~text
TomeKind + optional TomeTier -> TomeOffer -> menu and purchase
TomeKind + TomeSmithingRule --------------> smithing preview and completion
~~~

*TomeKind* is the catalog entry for a book. Its ID maps to the existing datapack loot-table item and resource-pack model. Its optional tier makes it eligible for the enchanting picker. Its smithing rule handles the item after the player obtains it.

The picker resolves a *TomeOffer* once. The menu and purchase handler read the same cost, which is tier plus one in both lapis and XP levels. The picker supports tiers I through III. Extraction and Replication have smithing rules and no picker tier. *TomeMenu* lays out slots and icons. *TomeTable* validates inputs and applies the purchase at the enchanting table.

*TomeSmithing* routes recognized Odyssey smithing recipes through the catalog. Preview works on a one-item copy. Completion uses the shown result and checks that the template was consumed before granting XP, advancement progress, or returning a transformed input. This matters for canceled clicks, repeated previews, and operations such as Extraction.

The definitions are in [TomeKind.kt](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeKind.kt). [TomeMenu.kt](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeMenu.kt), [TomeTable.kt](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeTable.kt), and [TomeSmithing.kt](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/TomeSmithing.kt) contain the Paper integrations.

### Tome UI layout

The enchanting table keeps an inventory open for the two real input slots. Clicking a tome opens a Paper confirmation dialog with its description, artwork, and the current costs. Confirming checks the same inventory is still open and runs the shared purchase. Back or Escape returns to the inventory. The plugin checks the live inputs and XP again before consuming anything. [Paper Dialog API](https://docs.papermc.io/paper/dev/dialogs/)

Dialogs supply a title, body, and controls with a layout chosen by the client. Item bodies show the normal item at slot size. Odyssey uses bitmap-font art for the large preview and the desk frame. The 176 by 108 pixel frame is aligned to the title of the five-row inventory. The ingredient and tome slots are on rows two and four. Painted column headers label tiers I through III. [Mojang dialog format](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-6) and [inventory bitmap layout](https://resourcepack.studio/guides/reference/custom-gui-textures-in-chest-menus)

The assets live under the Odyssey resource pack's namespace. One bitmap sheet supplies a framed preview for each tome in the same tier colors as the desk. The dialog keeps the tome title, effect, and price readable when the pack is absent. For a local playtest, enable the updated Odyssey Resource Pack in the client and reload resources. Check title alignment at two GUI scales, cancel from the dialog, then confirm one offer with enough resources and one without.

## Verification

Run *./gradlew check shadowJar* or *gradlew.bat check shadowJar* on Windows. The checks cover structure selection, vector order, summon argument parsing, tome availability, and picker pricing. Use a local Paper world with the Odyssey datapack to check actual spawns, menu slots, and smithing interactions.
