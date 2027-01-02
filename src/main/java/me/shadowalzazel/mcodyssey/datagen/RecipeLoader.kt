package me.shadowalzazel.mcodyssey.datagen

import me.shadowalzazel.mcodyssey.common.alchemy.BrewingRule
import me.shadowalzazel.mcodyssey.common.effects.HemorrhagePotion
import me.shadowalzazel.mcodyssey.datagen.recipes.*
import me.shadowalzazel.mcodyssey.datagen.recipes.crafting.EquipmentRecipes
import me.shadowalzazel.mcodyssey.datagen.recipes.crafting.FoodRecipes
import me.shadowalzazel.mcodyssey.datagen.recipes.crafting.ItemRecipes
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.inventory.Recipe

class RecipeLoader {

    internal fun registerMissingRecipes() {
        val recipes = createAllRecipes() + BrewingRule.recipes() + HemorrhagePotion.recipe()
        val server = Bukkit.getServer()
        val missing = recipes.filter { recipe -> (recipe as? Keyed)?.key?.let { server.getRecipe(it) == null } ?: true }
        if (missing.isNotEmpty()) server.addRecipes(missing)
    }

    fun createAllRecipes(): List<Recipe> {
        val recipeList: MutableList<Recipe> = mutableListOf()
        recipeList.apply {
            addAll(GeneratedRecipes().getRecipes())
            addAll(ItemRecipes().getRecipes())
            addAll(EquipmentRecipes().getRecipes())
            addAll(FoodRecipes().getRecipes())
            addAll(CookingRecipes().getRecipes())
            addAll(MerchantRecipes().getRecipes())
            addAll(SmeltingRecipes().getRecipes())
            addAll(UtilityCrafting().getRecipes())
            addAll(UtilitySmithing().getRecipes())
            addAll(StonecutterRecipes().getRecipes())
        }
        return recipeList
    }
}