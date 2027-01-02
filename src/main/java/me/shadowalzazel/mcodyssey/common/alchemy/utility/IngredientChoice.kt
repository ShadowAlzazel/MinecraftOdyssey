package me.shadowalzazel.mcodyssey.common.alchemy.utility

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.PotionContents
import me.shadowalzazel.mcodyssey.common.alchemy.effects
import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.util.DataTagManager
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionEffectType
import org.bukkit.potion.PotionType

@Suppress("UnstableApiUsage")
sealed class IngredientChoice(val amount: Int = 1) : DataTagManager {
    class MaterialChoice(val material: Material, amount: Int = 1) : IngredientChoice(amount)
    class ItemNameChoice(val itemName: String, amount: Int = 1) : IngredientChoice(amount)
    class OdysseyItemChoice(val item: Item, amount: Int = 1) : IngredientChoice(amount)
    class SpecificChoice(val itemStack: ItemStack, amount: Int = 1) : IngredientChoice(amount)
    class PotionEffectChoice(val effectType: PotionEffectType) : IngredientChoice()
    class PotionTypeChoice(val potionType: PotionType) : IngredientChoice()
    class AnyEffectChoice : IngredientChoice()
    class AnySingleEffectChoice : IngredientChoice()

    fun validateIngredient(item: ItemStack): Boolean {
        if (item.amount != amount) return false
        return when (this) {
            is MaterialChoice -> item.type == material
            is ItemNameChoice -> item.getItemNameFromData() == itemName
            is OdysseyItemChoice -> item.getItemNameFromData() == this.item.name
            is SpecificChoice -> item == itemStack
            is PotionEffectChoice -> item.potionContents()?.effects()?.any { it.type == effectType } == true
            is PotionTypeChoice -> item.potionContents()?.potion() == potionType
            is AnyEffectChoice -> item.potionContents()?.effects()?.isNotEmpty() == true
            is AnySingleEffectChoice -> item.potionContents()?.effects()?.size == 1
        }
    }

    private fun ItemStack.potionContents(): PotionContents? =
        if (type == Material.POTION || type == Material.SPLASH_POTION || type == Material.LINGERING_POTION) {
            getData(DataComponentTypes.POTION_CONTENTS)
        } else null
}
