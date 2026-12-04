package me.shadowalzazel.mcodyssey.datagen.recipes.creators

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.items.ToolMaker
import me.shadowalzazel.mcodyssey.common.items.ToolMaterial
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.datagen.ChoiceManager
import me.shadowalzazel.mcodyssey.util.DataTagManager
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemType
import org.bukkit.inventory.Recipe
import org.bukkit.inventory.RecipeChoice
import org.bukkit.inventory.ShapedRecipe
import org.bukkit.inventory.recipe.CraftingBookCategory

@Suppress("UnstableApiUsage")
class WeaponRecipeCreator : DataTagManager, ChoiceManager, ToolMaker {
    private val weaponPatterns = mapOf(
        "katana" to listOf(
            "  X",
            "CX ",
            "|  "),
        "claymore" to listOf(
            " X ",
            "XXX",
            " | "),
        "dagger" to listOf(
            " X",
            "| "),
        "rapier" to listOf(
            "|XX"),
        "cutlass" to listOf(
            " X",
            " X",
            "|C"),
        "saber" to listOf(
            " X",
            "X ",
            "| "),
        "sickle" to listOf(
            " X",
            "|X"),
        "chakram" to listOf(
            "XC",
            "|X"),
        "kunai" to listOf(
            "X",
            "|",
            "C"),
        "longsword" to listOf(
            "  X",
            " X ",
            "|  "),
        "arm_blade" to listOf(
            " X ",
            "XCX"),
        "zweihander" to listOf(
            "X X",
            " X ",
            "C X"),
        "kriegsmesser" to listOf(
            " XX",
            "XX ",
            "|  "),

        "pike" to listOf(
            "  X",
            " C ",
            "|  "),
        "halberd" to listOf(
            " XX",
            " |C",
            "|  "),
        "poleaxe" to listOf(
            "XXX",
            " |X",
            "|  "),
        "glaive" to listOf(
            " XX",
            " |X",
            "|  "),

        "longaxe" to listOf(
            "|XX",
            "|XX",
            "|  "),
        "double_axe" to listOf(
            "X X",
            "X|X",
            " | "),

        "warhammer" to listOf(
            " X ",
            "X|X",
            " | "),

        "scythe" to listOf(
            "CXX",
            "|  ",
            "|  "),
        "battlesaw" to listOf(
            "|CX",
            "|XX",
            "|  "),

        "shuriken" to listOf(
            " X ",
            "XCX",
            " X "),
    )

    private val weaponSpecialMaterialKeys = mapOf(
        "shuriken" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.IRON_NUGGET)
        ),
        "katana" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.COPPER_INGOT)
        ),
        "cutlass" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.GOLD_INGOT)
        ),
        "kunai" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.IRON_NUGGET)
        ),
        "chakram" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.RABBIT_HIDE)
        ),
        "halberd" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.PRISMARINE_SHARD)
        ),
        "lance" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.RABBIT_HIDE)
        ),
        "arm_blade" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.RABBIT_HIDE)
        ),
        "zweihander" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.BREEZE_ROD)
        ),
        "pike" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.BREEZE_ROD)
        ),
        "battlesaw" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.HEAVY_CORE)
        ),
        "scythe" to mapOf(
            'C' to RecipeChoice.itemType(ItemType.COPPER_INGOT)
        ),
    )

    private fun createWeaponRecipe(material: ToolMaterial, type: ToolType): Recipe {
        val amount = if (type == ToolType.SHURIKEN) { 16 } else { 1 }
        val result = createToolStack(material, type, amount)
        val itemName = result.getItemNameFromData()!!
        val resultKey = NamespacedKey(Odyssey.instance, itemName)
        val pattern = weaponPatterns[type.toolName]!!
        val ingredientMap = materialKeys[material.nameId]!!.toMutableMap()
        val extraIngredientMap = weaponSpecialMaterialKeys[type.toolName]
        if (extraIngredientMap != null) {
            ingredientMap.putAll(extraIngredientMap)
        }
        val recipe = ShapedRecipe(resultKey, result).apply {
            shape(*pattern.toTypedArray())
            val patternChars = pattern.reduce { acc, s -> if (s !in acc) acc + s else acc}
            for (ingredient in ingredientMap) {
                if (ingredient.key in patternChars) {
                    setIngredient(ingredient.key, ingredient.value)
                }
            }
            group = type.toolName
            category = CraftingBookCategory.EQUIPMENT
        }
        return recipe
    }

    fun generateWeaponRecipes(): List<Recipe> {
        val recipes = mutableListOf<Recipe>()
        val baseTools = ToolType.getVanillaTypes()
        val odysseyWeaponTypes = ToolType.entries.toMutableList()
        odysseyWeaponTypes.removeAll(baseTools)
        val toolMaterialEntries = ToolMaterial.entries.toList()
        for (mat in toolMaterialEntries) {
            for (type in odysseyWeaponTypes) {
                recipes.add(createWeaponRecipe(mat, type))
            }
        }
        return recipes
    }

}