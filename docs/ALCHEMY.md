# Alchemy workshop

ODSY-15 starts with the brewer and potion presentation. The graph separates recipe eligibility, potion contents, and appearance. The Brewer, cauldron, and item catalog share potion output assembly wherever they can use the same item data. Each station still owns how it starts and consumes its inputs.

```mermaid
flowchart LR
    I[Input bottle and ingredient] --> R[Brewing rule]
    R --> S[Paper recipe registration]
    R --> B[Per-slot brew resolution]
    I --> B
    S --> N[Paper BrewEvent result]
    N --> B
    B --> P[Potion appearance]
    C[Cauldron and catalog potion definitions] --> P
    P --> M[Bottle and cap selectors]
```

## Brewer contract

[`BrewingRule`](../src/main/java/me/shadowalzazel/mcodyssey/common/alchemy/BrewingRule.kt) provides one input predicate for native `BrewingRecipe` registration and completion. Custom transformations depend on the actual contents of each bottle, so Paper starts and consumes the recipe and [`BrewingManager`](../src/main/java/me/shadowalzazel/mcodyssey/common/alchemy/BrewingManager.kt) resolves the registered output from that slot's original potion. Only the modified result slots are written. In particular, a water bottle, wrong form, or already enhanced potion must not get changed just because it sits next to a valid input. An already cancelled brew is left alone. Vanilla recipes supply their own potion contents.

The enhancer preserves custom color and name, instant and infinite durations, and effect visibility flags. Converting a custom potion keeps its potion contents and its form-specific cap. Appearance uses the existing slots at Custom Model Data string indices 1 and 2. The resource pack's `potions` generation target defines the existing 15 bottle and 11 cap nodes and reproduces all 27 model JSON objects. This keeps saved names and selectors compatible. Verify with `python tools/generate.py --check potions` in OdysseyResourcePack.

## Vial component contract

[`PotionVial`](../src/main/java/me/shadowalzazel/mcodyssey/common/alchemy/PotionVial.kt) owns vial identity and the three use forms. Prismarine Crystals turn one eligible drinkable potion into four vials. The stand accepts one bottle per slot, and Odyssey enhancements also reject stacked inputs so an externally populated slot cannot lose its remaining bottles.

- Newly brewed vials keep the source `POTION_CONTENTS` and use a native `POTION_DURATION_SCALE` of 40% of the original. Minecraft uses that value for both the display and application. The vial leaves `CONSUMABLE`'s on-consume effect list empty because the potion contents already apply the effects.
- A drinkable vial uses the native drink animation and takes 0.8 seconds. All vial forms discard the bottle. If a saved vial still carries a use remainder, the consume event passes a copy without that component to Minecraft so the remaining stack is preserved. Custom names survive conversion.
- Form changes preserve the vial's multiplier relative to the vanilla form. An old vial with already shortened contents keeps those contents and gets the appropriate form multiplier. Merely loading the plugin does not rewrite existing vial stacks.
- Aura keeps its custom nearby-player and mob pulses in the effects package, with a fixed pulse count and cancellation checks. Its own drink effects still run through native potion contents.

## Cauldron brewing and concoctions

The cauldron keeps its original interaction. Set the cauldron above the recipe's fire or lit campfire, drop the ingredients into the basin, then add water with a bottle or bucket. A named concoction retains its authored ingredients and bonus. Custom concoctions can combine two to five potion drops and the same count of Popped Chorus Fruit in one stack.

[`CauldronRecipes`](../src/main/java/me/shadowalzazel/mcodyssey/common/alchemy/CauldronRecipes.kt) supplies the recipes. [`CauldronIngredients`](../src/main/java/me/shadowalzazel/mcodyssey/common/alchemy/CauldronIngredients.kt) matches each slot to a distinct drop. Extra drops, duplicate substitutes, stacked potion ingredients, and missing ingredients fail the match. The matcher can reassign a multi-effect potion when two requirements overlap.

[`CauldronManager`](../src/main/java/me/shadowalzazel/mcodyssey/common/alchemy/CauldronManager.kt) anchors one batch to the filled block. The task rechecks the initial drops before reserving them. After ten seconds of server ticks it emits the result and spends one water level. If the water or heat is interrupted, the reserved ingredients return to the cauldron location. The task releases the cauldron on completion or abort.

A concoction keeps the selected potions' effects and visibility flags. It accounts for the source potion's native duration multiplier before applying the recipe concentration. The named blend uses 125%. Custom blends use 100%, 80%, 60%, and 40% for two through five bottles. Instant and infinite effects keep their original duration semantics.

## Cauldron Codex

Craft the Codex with a plain Book, an Amethyst Shard, and a Glass Bottle in any arrangement. Hold it in your main hand and right-click the air or a cauldron. For testing, use `/loot give @s loot odyssey:item/cauldron_codex`.

The read-only guide reads the live cauldron recipe catalog. Its three chapters cover seven potions, three named concoctions, and four custom blend sizes. Select a result to see its heat source and ingredients. Hover over an ingredient for its exact quantity or potion requirement. Blends also show their duration multiplier.

The Codex uses one 176 by 108 illustrated parchment for its index, chapter, and recipe pages. Recessed frames are drawn only for slots that contain an icon, so empty recipe spaces stay clear. The index names each chapter, and recipe pages label the heat, yield, brewing instructions and ingredient row. The resource pack's `odyssey:cauldron_codex` font places `textures/gui/alchemy/codex.png` behind the upper five rows.

## Odyssey custom effects

Look in [`common.effects`](../src/main/java/me/shadowalzazel/mcodyssey/common/effects) for effect definitions, active status handling, legacy task effects, item and cloud selectors, and delivery listeners. `EffectPayload` reads and writes existing effect IDs, durations and amplifiers for both items and clouds. `EffectListeners` connects drinks, splash, arrows, and tagged clouds to those effects. `StatusEffect` and `StatusEffectManager` handle the newer definitions. `EffectsManager` keeps the legacy dispatcher and its tasks available for older callers. The Hemorrhage potion is an example in the same package.

## Native effects and particles

- Fixed potion recipes can use vanilla `minecraft:brewing` data pack recipes. An item can carry its own recipe, name, model, tint, and combination of built-in effect instances in `minecraft:potion_contents`. Durations and amplifiers belong to the effect instances. [Minecraft 26.3 brewing format](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-3) and [Paper PotionContents](https://jd.papermc.io/paper/26.4/io/papermc/paper/datacomponent/item/PotionContents.html)
- In Paper 26.4.1, `MOB_EFFECT` and `PARTICLE_TYPE` are built-in registries. Paper has no supported registry builder for adding new entries to either. A novel server-side mechanic can remain an explicit Odyssey mechanic. A true new status ID with native HUD behavior would require a mod on the client as well. [Paper registry keys](https://jd.papermc.io/paper/26.4.1/io/papermc/paper/registry/RegistryKey.html) and [Fabric custom mob effects](https://docs.fabricmc.net/develop/entities/effects)
- Use existing particle types with their supported options, for example color and scale on dust or a color transition. A true new particle type needs a client-side particle provider. Keep visual cues separate from the effect rules. [Paper particles](https://docs.papermc.io/paper/dev/particles/) and [Fabric custom particles](https://docs.fabricmc.net/develop/rendering/particles/creating-particles)
- Freezing Aspect, Frostbite and the existing combat/legacy freezing callers now apply `minecraft:freezing` using their existing durations. Vanilla owns buildup, damage and protection behavior. The old ticking effect is retired. Saved enchantment IDs and the legacy effect tag dispatcher remain usable. [Minecraft 26.4 Freezing](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4)

## Hemorrhage potion trial (paused)

Put an Awkward Potion in a brewing stand and add **Coagulated Blood**. The result is a Potion of Hemorrhage with a red tint and a `Hemorrhage (0:08)` tooltip. The recipe matches Odyssey's ingredient by item ID. Ordinary rotten flesh has no recipe here.

- Drink the potion to apply the same Odyssey Hemorrhage status used by the enchantment. The trial lasts eight seconds and uses one point of raw damage per pulse.
- Add gunpowder to make a Splash Potion of Hemorrhage. Paper supplies the targets and splash intensity. The effect gets shorter toward the edge of the splash. Player splash follows the PVP game rule and team friendly-fire setting.
- This trial covers drinkable and splash potions. Paper's empty lingering clouds skip target application, so Hemorrhage has no lingering recipe.
- The item carries Odyssey's existing effect tag, duration and power. The tooltip shows that effect and hides the empty native-effects line. The potion's native contents carry the tint. No client assets are needed.

For quick ingredients, use `/loot give @s loot odyssey:item/coagulated_blood` and `/give @s minecraft:potion[minecraft:potion_contents={potion:"minecraft:awkward"}]`. Check the tooltip, drink one potion, splash another beside a mob, and verify that regular rotten flesh and dragon breath do not brew these test bottles.

## Paper playtest

- Diamond with one effect potion, one water bottle, and one already enhanced potion. One bottle should change and the reagent should be consumed once. A stand with only ineligible inputs should remain idle.
- Try Honey Bottle, Experience Bottle, and Fire Charge. For Fire Charge, confirm that Splash is accepted and Drinkable is ignored.
- Brew a timed potion into four vials with Prismarine Crystals. Compare the native tooltip and applied duration, drink from a stack, and check that no empty bottle comes back. Try a potion that has an instant effect as well.
- Split off a vial and convert it with Gunpowder, then Dragon Breath. Verify that the item still throws, the effect is applied, and no drinking animation or remainder is inherited. Convert a vial saved before this change to check that its duration is reduced only by the standard change of form.
- Convert vanilla Harming II and Freezing, an Odyssey concoction, and a vial through their allowed forms. Check effects, tint, count, and bottle/cap. Try Dragon Breath with mixed drinkable and splash slots.
- Brew the native Freezing potion and compare Freeze Aspect and Frostbite on an unprotected target, a target in leather, and a burning target. Expect vanilla buildup and protection behavior.
- Brew Crystalline Potion from an Awkward Potion and one Amethyst Shard. Try a pair of Awkward Potions and then a valid batch with an extra unrelated item. Neither invalid combination should consume ingredients.
- For a custom concoction, use two separate effect potions with two Popped Chorus Fruit. Try a named recipe with overlapping potion effects in either drop order. Verify the tooltip and effect durations, including an input vial.
- During a valid brew, remove the water or extinguish the campfire. Verify the ingredients return, the cauldron releases, and a second brew can run.

For the next station pass, use fixed recipes in the datapack where the output is fully known. Keep computed results under typed rules. Engulfing retains its own recipe and station path.
