@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.PotionContents
import me.shadowalzazel.mcodyssey.common.effects.HemorrhagePotion
import me.shadowalzazel.mcodyssey.util.DataTagManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.event.inventory.BrewEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionType

internal object BrewingManager : DataTagManager {
    fun complete(event: BrewEvent) {
        val ingredient = event.contents.ingredient?.type ?: return
        val rule = BrewingRule.forIngredient(ingredient)
        for (slot in 0..2) {
            val input = event.contents.getItem(slot) ?: continue
            val result = event.results.getOrNull(slot)?.takeUnless { it.isEmpty } ?: continue
            val contents = input.getData(DataComponentTypes.POTION_CONTENTS) ?: continue

            if (rule != null && rule.accepts(input, contents)) {
                // Paper handles the brew and reagent consumption. These recipes supply a
                // placeholder result that is resolved from the matching slot's original item.
                val output = rule.enhancement?.let { enhance(input, contents, it) }
                    ?: input.withType(rule.outputForm).apply { setData(DataComponentTypes.POTION_CONTENTS, contents) }
                val stylingSource = if (rule.enhancement == null) input else output
                if (rule.enhancement != PotionEnhancement.VIAL) {
                    PotionAppearance.applyBrew(output, stylingSource, rule.appearance)
                }
                if (rule == BrewingRule.SPLASH && HemorrhagePotion.hasEffect(input)) {
                    HemorrhagePotion.nameSplash(input, output)
                }
                event.results[slot] = output
            } else if (result != input && result.getData(DataComponentTypes.POTION_CONTENTS) != null &&
                !HemorrhagePotion.hasEffect(result)
            ) {
                // Without a recipe, Paper returns the original item for that slot. Do not
                // restyle an unmatched bottle just because another slot successfully brewed.
                event.results[slot] = result.clone().apply {
                    PotionAppearance.applyBrew(this, input, PotionStyle.forVanillaIngredient(ingredient))
                }
            }
        }
    }

    private fun enhance(input: ItemStack, contents: PotionContents, enhancement: PotionEnhancement): ItemStack {
        if (enhancement == PotionEnhancement.VIAL) return PotionVial.brew(input)

        val effects = contents.effects()
        val rebuilt = PotionContents.potionContents().potion(PotionType.THICK)
        contents.customColor()?.let(rebuilt::customColor)
        contents.customName()?.let(rebuilt::customName)
        rebuilt.addCustomEffects(effects.map { it.rebuiltForBrew(enhancement.durationScale, enhancement.amplifierDelta) })

        return input.clone().apply {
            setData(DataComponentTypes.POTION_CONTENTS, rebuilt)
            addTag(enhancement.tag)
            when (enhancement) {
                PotionEnhancement.AURA -> setData(DataComponentTypes.ITEM_NAME, plainName("aura_potion"))
                PotionEnhancement.BLAST -> setData(DataComponentTypes.ITEM_NAME, plainName("blast_potion"))
                else -> Unit
            }
        }
    }

    private fun plainName(name: String): Component = Component.text(name)
        .decoration(TextDecoration.ITALIC, false)
        .decoration(TextDecoration.BOLD, false)
}
