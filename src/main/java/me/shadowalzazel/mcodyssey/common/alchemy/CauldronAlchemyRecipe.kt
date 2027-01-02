package me.shadowalzazel.mcodyssey.common.alchemy

import me.shadowalzazel.mcodyssey.common.alchemy.utility.IngredientChoice
import org.bukkit.Material
import org.bukkit.inventory.ItemStack

internal class CauldronAlchemyRecipe(
    private val result: ItemStack,
    val fuels: List<Material>,
    val ingredients: List<IngredientChoice>,
    val blend: ConcoctionBlend? = null,
) {
    fun previewResult(): ItemStack = result.clone()

    fun resolve(input: List<ItemStack>, fuel: Material): ItemStack? {
        if (fuel !in fuels || input.size != ingredients.size) return null
        val candidates = ingredients.map { choice -> input.indices.filter { choice.validateIngredient(input[it]) } }
        val match = CauldronIngredients.assign(candidates, input.size) ?: return null
        return previewResult().also { output ->
            blend?.apply(output, match.map(input::get))
        }
    }
}
