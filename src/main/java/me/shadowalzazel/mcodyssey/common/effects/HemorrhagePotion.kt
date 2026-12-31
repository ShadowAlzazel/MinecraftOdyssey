@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.effects

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemLore
import io.papermc.paper.datacomponent.item.TooltipDisplay
import me.shadowalzazel.mcodyssey.common.effects.StatusEffectManager.applyOdysseyEffect
import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.common.items.ItemConstructor.PotionConstructor
import me.shadowalzazel.mcodyssey.util.constants.EffectTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.LivingEntity
import org.bukkit.inventory.BrewingRecipe
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.RecipeChoice
import org.bukkit.potion.PotionType

internal object HemorrhagePotion : EffectTagsManager {
    private const val DURATION_TICKS = 8 * 20
    private const val DAMAGE_PER_PULSE = 1
    private val drinkName = label("Potion of Hemorrhage")
    private val splashName = label("Splash Potion of Hemorrhage")

    fun recipe(): BrewingRecipe {
        val color = EffectColors.HEMORRHAGING
        val output = PotionConstructor(
            material = Material.POTION,
            itemModel = "alchemy_potion",
            bottleModel = "pearshape_bottle",
            color = color.toItemColor(),
            potionType = null,
        ).createItemStack("potion_of_hemorrhage").apply {
            setData(DataComponentTypes.CUSTOM_NAME, drinkName)
            setData(DataComponentTypes.LORE, ItemLore.lore(listOf(
                label("Hemorrhage (0:08)").color(color.color),
            )))
            setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.POTION_CONTENTS))
            writeOdysseyEffect(EffectPayload(EffectTags.HEMORRHAGING, DURATION_TICKS, DAMAGE_PER_PULSE))
        }
        return BrewingRecipe(
            NamespacedKey("odyssey", "hemorrhage_brewing"),
            output,
            RecipeChoice.predicateChoice({ input ->
                input.type == Material.POTION && !hasEffect(input) &&
                    input.getData(DataComponentTypes.POTION_CONTENTS)?.let {
                        it.potion() == PotionType.AWKWARD && it.customEffects().isEmpty()
                    } == true
            }, ItemStack(Material.POTION)),
            RecipeChoice.predicateChoice({ ingredient ->
                ingredient.type == Material.ROTTEN_FLESH && ingredient.getItemNameId() == Item.COAGULATED_BLOOD.name
            }, ItemStack(Material.ROTTEN_FLESH)),
        )
    }

    fun hasEffect(item: ItemStack): Boolean = effectOf(item) != null

    fun effectOf(item: ItemStack): EffectPayload? = item.readOdysseyEffect()
        ?.takeIf { it.id == EffectTags.HEMORRHAGING && it.durationTicks > 0 && it.amplifier > 0 }
    fun nameSplash(source: ItemStack, result: ItemStack) {
        if (source.getData(DataComponentTypes.CUSTOM_NAME) == drinkName) {
            result.setData(DataComponentTypes.CUSTOM_NAME, splashName)
        }
    }

    fun apply(effect: EffectPayload, target: LivingEntity, intensity: Double = 1.0) {
        val duration = (effect.durationTicks * intensity.coerceIn(0.0, 1.0)).toInt()
        val damage = effect.amplifier
        if (duration < 20 || damage < 1) return
        target.applyOdysseyEffect(StatusEffect.HEMORRHAGE, duration, damage.toDouble())
    }

    private fun label(text: String): Component = Component.text(text).decoration(TextDecoration.ITALIC, false)
}
