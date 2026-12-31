package me.shadowalzazel.mcodyssey.common.alchemy

import me.shadowalzazel.mcodyssey.common.alchemy.utility.IngredientChoice
import org.bukkit.Material
import org.bukkit.inventory.ItemStack

internal class CauldronAlchemyRecipe(
    private val result: ItemStack,
    private val fuels: List<Material>,
    private val ingredients: List<IngredientChoice>,
    private val blend: ConcoctionBlend? = null,
) {
    fun resolve(input: List<ItemStack>, fuel: Material): ItemStack? {
        if (fuel !in fuels || input.size != ingredients.size) return null
        val candidates = ingredients.map { choice -> input.indices.filter { choice.validateIngredient(input[it]) } }
        val match = CauldronIngredients.assign(candidates, input.size) ?: return null
        return result.clone().also { output ->
            blend?.apply(output, match.map(input::get))
        }
    }
}
