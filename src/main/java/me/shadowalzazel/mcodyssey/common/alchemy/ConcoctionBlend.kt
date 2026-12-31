@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.PotionContents
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.inventory.ItemStack

internal enum class ConcoctionBlend {
    NAMED,
    CUSTOM;

    fun concentration(potionCount: Int): Double = when (this) {
        NAMED -> 1.25
        CUSTOM -> ((7 - potionCount).coerceAtLeast(1)) / 5.0
    }

    fun apply(result: ItemStack, ingredients: List<ItemStack>) {
        val potions = ingredients.mapNotNull { item ->
            val effects = item.getData(DataComponentTypes.POTION_CONTENTS)?.effects().orEmpty()
            if (effects.isEmpty()) null else effects to (item.getData(DataComponentTypes.POTION_DURATION_SCALE) ?: 1f)
        }
        val concentration = concentration(potions.size)
        val effects = potions.flatMap { (effects, scale) ->
            effects.map { it.rebuiltForBrew(scale * concentration) }
        }
        result.setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents().addCustomEffects(effects))
        markCombination(result)
    }

    companion object : DataTagManager {
        private fun markCombination(result: ItemStack) = result.addTag(ItemDataTags.IS_ALCHEMY_COMBINATION)
    }
}
