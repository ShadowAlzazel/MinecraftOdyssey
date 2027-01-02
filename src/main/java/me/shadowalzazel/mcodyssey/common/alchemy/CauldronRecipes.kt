package me.shadowalzazel.mcodyssey.common.alchemy

import me.shadowalzazel.mcodyssey.common.alchemy.utility.CauldronFuels
import me.shadowalzazel.mcodyssey.common.alchemy.utility.IngredientChoice
import me.shadowalzazel.mcodyssey.common.items.Item
import org.bukkit.Material
import org.bukkit.potion.PotionEffectType
import org.bukkit.potion.PotionType

internal object CauldronRecipes {
    private val CRYSTALLINE_POTION_RECIPE = CauldronAlchemyRecipe(
        result = Item.CRYSTALLINE_POTION.newItemStack(3),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.MaterialChoice(Material.AMETHYST_SHARD, 1),
            IngredientChoice.PotionTypeChoice(PotionType.AWKWARD)))


    private val POTION_OF_LEVITATION_RECIPE = CauldronAlchemyRecipe(
        result = Item.POTION_OF_LEVITATION.newItemStack(3),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.PotionTypeChoice(PotionType.AWKWARD),
            IngredientChoice.MaterialChoice(Material.SHULKER_SHELL, 1)))

    private val POTION_OF_STONE_SKIN_RECIPE = CauldronAlchemyRecipe(
        result = Item.POTION_OF_STONE_SKIN.newItemStack(3),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.OdysseyItemChoice(Item.CRYSTALLINE_POTION),
            IngredientChoice.MaterialChoice(Material.STONE, 1),
            IngredientChoice.MaterialChoice(Material.LEATHER, 1),
            IngredientChoice.MaterialChoice(Material.ARMADILLO_SCUTE, 1)))


    private val POTION_OF_WRATH_RECIPE = CauldronAlchemyRecipe(
        result = Item.POTION_OF_WRATH.newItemStack(3),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.OdysseyItemChoice(Item.CRYSTALLINE_POTION),
            IngredientChoice.OdysseyItemChoice(Item.COAGULATED_BLOOD),
            IngredientChoice.MaterialChoice(Material.CRIMSON_FUNGUS, 1),
            IngredientChoice.MaterialChoice(Material.WARPED_FUNGUS, 1)))


    private val POTION_OF_ZOOM_RECIPE = CauldronAlchemyRecipe(
        result = Item.POTION_OF_ZOOM.newItemStack(3),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.OdysseyItemChoice(Item.CRYSTALLINE_POTION),
            IngredientChoice.MaterialChoice(Material.SUGAR, 1),
            IngredientChoice.MaterialChoice(Material.COCOA_BEANS, 1),
            IngredientChoice.MaterialChoice(Material.FEATHER, 1)))


    private val POTION_OF_RECOUP_RECIPE = CauldronAlchemyRecipe(
        result = Item.POTION_OF_RECOUP.newItemStack(3),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.OdysseyItemChoice(Item.CRYSTALLINE_POTION),
            IngredientChoice.MaterialChoice(Material.GHAST_TEAR, 1),
            IngredientChoice.MaterialChoice(Material.HONEYCOMB, 1),
            IngredientChoice.MaterialChoice(Material.APPLE, 1)))


    private val POTION_OF_SHIMMER_RECIPE = CauldronAlchemyRecipe(
        result = Item.POTION_OF_SHIMMER.newItemStack(3),
        fuels = CauldronFuels.SOUL_FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.OdysseyItemChoice(Item.CRYSTALLINE_POTION),
            IngredientChoice.MaterialChoice(Material.DIAMOND, 1),
            IngredientChoice.MaterialChoice(Material.GLOW_BERRIES, 1),
            IngredientChoice.MaterialChoice(Material.AMETHYST_SHARD, 1)))

    private val ANGLERS_CONCOCTION_RECIPE = CauldronAlchemyRecipe(
        result = Item.ANGLERS_CONCOCTION.newItemStack(1),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.PotionEffectChoice(PotionEffectType.WATER_BREATHING),
            IngredientChoice.PotionEffectChoice(PotionEffectType.NIGHT_VISION),
            IngredientChoice.MaterialChoice(Material.KELP, 1),
            IngredientChoice.MaterialChoice(Material.POPPED_CHORUS_FRUIT, 1)),
        blend = ConcoctionBlend.NAMED)


    private val SPELUNKERS_CONCOCTION_RECIPE = CauldronAlchemyRecipe(
        result = Item.SPELUNKERS_CONCOCTION.newItemStack(1),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.PotionEffectChoice(PotionEffectType.HASTE),
            IngredientChoice.PotionEffectChoice(PotionEffectType.GLOWING),
            IngredientChoice.MaterialChoice(Material.RAW_GOLD, 1),
            IngredientChoice.MaterialChoice(Material.POPPED_CHORUS_FRUIT, 1)),
        blend = ConcoctionBlend.NAMED)


    private val NETHER_OWL_CONCOCTION_RECIPE = CauldronAlchemyRecipe(
        result = Item.NETHER_OWL_CONCOCTION.newItemStack(1),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = listOf(
            IngredientChoice.PotionEffectChoice(PotionEffectType.FIRE_RESISTANCE),
            IngredientChoice.PotionEffectChoice(PotionEffectType.NIGHT_VISION),
            IngredientChoice.MaterialChoice(Material.WEEPING_VINES, 1),
            IngredientChoice.MaterialChoice(Material.POPPED_CHORUS_FRUIT, 1)),
        blend = ConcoctionBlend.NAMED)

    private fun customConcoction(potionCount: Int) = CauldronAlchemyRecipe(
        result = Item.CUSTOM_CONCOCTION.newItemStack(1),
        fuels = CauldronFuels.FIRE_FUELS,
        ingredients = List(potionCount) { IngredientChoice.AnyEffectChoice() } +
            IngredientChoice.MaterialChoice(Material.POPPED_CHORUS_FRUIT, potionCount),
        blend = ConcoctionBlend.CUSTOM,
    )

    val allRecipes = listOf(
        CRYSTALLINE_POTION_RECIPE,
        POTION_OF_LEVITATION_RECIPE,
        POTION_OF_STONE_SKIN_RECIPE,
        POTION_OF_WRATH_RECIPE,
        POTION_OF_RECOUP_RECIPE,
        POTION_OF_ZOOM_RECIPE,
        POTION_OF_SHIMMER_RECIPE,
        ANGLERS_CONCOCTION_RECIPE,
        NETHER_OWL_CONCOCTION_RECIPE,
        SPELUNKERS_CONCOCTION_RECIPE,
    ) + (2..5).map(::customConcoction)
}
