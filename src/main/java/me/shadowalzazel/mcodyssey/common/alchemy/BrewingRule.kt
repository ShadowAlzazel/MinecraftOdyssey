@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.PotionContents
import me.shadowalzazel.mcodyssey.common.effects.HemorrhagePotion
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.BrewingRecipe
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.RecipeChoice

internal enum class BrewingRule(
    val ingredient: Material,
    private val inputForm: Material,
    private val recipeId: String,
    val enhancement: PotionEnhancement? = null,
    val outputForm: Material = inputForm,
    val appearance: PotionStyle = PotionStyle(),
) {
    VIAL(Material.PRISMARINE_CRYSTALS, Material.POTION, "vial_brewing", PotionEnhancement.VIAL),
    UPGRADED(Material.DIAMOND, Material.POTION, "upgraded_plus_brewing", PotionEnhancement.UPGRADED,
        appearance = PotionStyle("square_bottle", "diamond_cap")),
    EXTENDED(Material.HONEY_BOTTLE, Material.POTION, "extended_plus_brewing", PotionEnhancement.EXTENDED,
        appearance = PotionStyle("volumetric_bottle", "tall_cap")),
    AURA(Material.EXPERIENCE_BOTTLE, Material.POTION, "aura_potion_brewing", PotionEnhancement.AURA,
        appearance = PotionStyle("aura_bottle", "ring_cap")),
    BLAST(Material.FIRE_CHARGE, Material.SPLASH_POTION, "blast_potion_brewing", PotionEnhancement.BLAST),
    SPLASH(Material.GUNPOWDER, Material.POTION, "custom_splash_brewing", outputForm = Material.SPLASH_POTION),
    LINGERING(Material.DRAGON_BREATH, Material.SPLASH_POTION, "custom_lingering_brewing", outputForm = Material.LINGERING_POTION);

    fun accepts(input: ItemStack, contents: PotionContents): Boolean = accepts(
        input.type,
        isEnhanced(input),
        hasBaseEffects = contents.potion()?.potionEffects?.isNotEmpty() == true,
        hasCustomEffects = contents.customEffects().isNotEmpty() || this == SPLASH && HemorrhagePotion.hasEffect(input),
        amount = input.amount,
    )

    internal fun accepts(
        form: Material,
        enhanced: Boolean,
        hasBaseEffects: Boolean,
        hasCustomEffects: Boolean,
        amount: Int = 1,
    ): Boolean {
        if (form != inputForm) return false
        return if (enhancement == null) enhanced || hasCustomEffects
        else amount == 1 && !enhanced && (hasBaseEffects || hasCustomEffects)
    }

    companion object : DataTagManager {
        private val byIngredient = entries.associateBy(BrewingRule::ingredient)
        private val enhancementTags = PotionEnhancement.entries.filter { it != PotionEnhancement.VIAL }.map(PotionEnhancement::tag)

        fun forIngredient(ingredient: Material): BrewingRule? = byIngredient[ingredient]

        fun recipes(): List<BrewingRecipe> = entries.map { rule ->
            BrewingRecipe(
                NamespacedKey("odyssey", rule.recipeId),
                ItemStack(rule.outputForm),
                RecipeChoice.predicateChoice({ input ->
                    input.getData(DataComponentTypes.POTION_CONTENTS)?.let { rule.accepts(input, it) } == true
                }, ItemStack(rule.inputForm)),
                RecipeChoice.itemType(requireNotNull(rule.ingredient.asItemType())),
            )
        }

        private fun isEnhanced(input: ItemStack): Boolean =
            PotionVial.isVial(input) || enhancementTags.any { input.hasTag(it) }
    }
}

internal enum class PotionEnhancement(val tag: String, val durationScale: Double = 1.0, val amplifierDelta: Int = 0) {
    VIAL(ItemDataTags.IS_POTION_VIAL),
    UPGRADED(ItemDataTags.IS_UPGRADED_PLUS, 0.6, 1),
    EXTENDED(ItemDataTags.IS_EXTENDED_PLUS, 1.5),
    AURA(ItemDataTags.IS_AURA_POTION, 0.6),
    BLAST(ItemDataTags.IS_BLAST_POTION, 1.0),
}
