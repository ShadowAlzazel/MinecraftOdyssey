@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.CustomModelData
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack

internal data class PotionStyle(val bottle: String? = null, val cap: String? = null) {
    companion object {
        fun forVanillaIngredient(ingredient: Material): PotionStyle = when (ingredient) {
            Material.REDSTONE -> PotionStyle("volumetric_bottle", "tall_cap")
            Material.GLOWSTONE_DUST -> PotionStyle("square_bottle", "short_cap")
            else -> PotionStyle()
        }
    }
}

internal object PotionAppearance {
    fun applyBrew(target: ItemStack, input: ItemStack, style: PotionStyle) {
        val modelData = input.getData(DataComponentTypes.CUSTOM_MODEL_DATA)
        if (PotionVial.isVial(input)) {
            if (target.type == input.type) PotionVial.configure(target)
            else PotionVial.convert(input, target)
            return
        }

        val cap = when (target.type) {
            Material.SPLASH_POTION -> "splash_cap"
            Material.LINGERING_POTION -> "lingering_cap"
            else -> style.cap
        }
        target.setData(DataComponentTypes.ITEM_MODEL, NamespacedKey("odyssey", "alchemy_potion"))
        target.setData(DataComponentTypes.MAX_STACK_SIZE, 8)
        applyLayers(target, PotionStyle(style.bottle, cap), modelData)
    }

    fun applyLayers(item: ItemStack, style: PotionStyle, source: CustomModelData? = null) {
        val previous = source?.strings().orEmpty()
        val parts = layerStrings(previous, style)
        val data = CustomModelData.customModelData().addStrings(parts)
        if (source != null) {
            data.addFlags(source.flags()).addFloats(source.floats()).addColors(source.colors())
        }
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, data)
    }

    fun layerStrings(previous: List<String>, style: PotionStyle): List<String> {
        val defaults = listOf("alchemy_potion", "bottle", "cap")
        val parts = previous.toMutableList().apply { addAll(defaults.drop(size)) }
        style.bottle?.let { parts[1] = it }
        style.cap?.let { parts[2] = it }
        return parts
    }
}
