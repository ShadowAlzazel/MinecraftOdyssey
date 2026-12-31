# Enchantments

Odyssey's enchantment IDs, tags, compatibility rules, and data-driven effects live in the datapack under `data/odyssey/enchantment/` and `data/odyssey/tags/enchantment/`. Keep definition changes there. Paper loads those definitions into the enchantment registry. The plugin reads that registry and binds the effects that need server-side logic.

The code has two main packages under `common.enchantments`.

| Package | Responsibility |
| --- | --- |
| `registry` | Look up datapack enchantments, read item and stored book enchantments, calculate enchantability, and build tooltip descriptions. |
| `effects` | Listen for server events and run Odyssey's Kotlin enchantment effects. Scheduled effect tasks sit in `effects.tasks`. |

The tome stations sit at the enchantments package root and use the lookup helpers when they need enchantability or item enchantments.

## Server-side triggers

[MeleeListeners](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/melee/MeleeListeners.kt) binds Paper's melee, death, and knockback events. A melee hit first checks the active blocking item and whether the damage bypasses it. A valid block runs the block reactions. For an unblocked hit, damage modifiers run on the weapon and then the shield. The listener commits damage once, then dispatches weapon hit effects. Death and knockback have their own handlers.

- [Melee damage](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/melee/MeleeDamageEffects.kt) has the damage-modifier table and its calculations.
- [Melee hit effects](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/melee/MeleeHitEffects.kt) has the on-hit table, including scheduled damage and effects that track a previous target.
- [Melee block reactions](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/melee/MeleeBlockEffects.kt) owns block timing and the pending Counterattack and Riposte multipliers that the damage phase consumes.
- [Melee death and knockback](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/melee/MeleeAftermathEffects.kt) has kill rewards, on-kill reactions, and knockback effects.

[ArmorListeners](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/armor/ArmorListeners.kt) binds events and shares the helmet-to-boots enchantment scan. [Armor combat](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/armor/ArmorCombatEffects.kt) runs attacking armor before defending armor and owns damage and immunity changes. [Armor movement](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/armor/ArmorMovementEffects.kt) handles jumping, sneaking, and mounting. [Other armor triggers](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/effects/armor/ArmorUtilityEffects.kt) handle consumption, falling, projectiles, and regeneration.

Add an enchantment to the table for the event and phase that should own it. Use `common.effects` for a status applied to an entity. When an effect spans two phases, keep its shared state together, as Counterattack and Riposte do in the block reactions file.

## Lookup and descriptions

[EnchantmentManager](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/registry/EnchantmentManager.kt) contains the shared lookup and item component reads. [OdysseyEnchantments](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/registry/OdysseyEnchantments.kt) provides named handles for existing callers.

[DescriptionManager](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/registry/DescriptionManager.kt) formats tooltip text. Edit the list of lines in [VanillaDescriptions](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/registry/VanillaDescriptions.kt), [ArmorDescriptions](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/registry/ArmorDescriptions.kt), or [OdysseyDescriptions](../src/main/java/me/shadowalzazel/mcodyssey/common/enchantments/registry/OdysseyDescriptions.kt). Each description takes the displayed enchantment level so it can show calculated values.

## Paper smoke test

- Hit once with a damage enchantment and an on-hit enchantment together. Confirm the damage modifier and on-hit effect both fire in order.
- Block with Counterattack or Riposte, then strike. Confirm that the stored multiplier is consumed on the attack.
- Take a melee hit wearing two relevant armor pieces. Then try one movement enchantment and one food- or potion-triggered enchantment.
- Check a vanilla enchantment tooltip, an Odyssey armor tooltip, and an enchanted book.
