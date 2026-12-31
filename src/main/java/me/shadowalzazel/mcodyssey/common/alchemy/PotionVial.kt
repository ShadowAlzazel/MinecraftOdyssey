@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Sound
import org.bukkit.inventory.ItemStack

internal object PotionVial : DataTagManager {
    private const val BATCH_SIZE = 4
    private const val DURATION_MULTIPLIER = 0.4f
    private val itemModel = NamespacedKey("odyssey", "potion_vial")
    private val itemName = label("potion_vial")
    private val namesByForm = mapOf(
        Material.POTION to label("Potion Vial"),
        Material.SPLASH_POTION to label("Splash Vial"),
        Material.LINGERING_POTION to label("Lingering Vial"),
    )

    fun isVial(item: ItemStack): Boolean =
        item.hasTag(ItemDataTags.IS_POTION_VIAL) ||
            item.getData(DataComponentTypes.ITEM_MODEL)?.asString() == itemModel.asString()

    fun isThrown(item: ItemStack): Boolean =
        (item.type == Material.SPLASH_POTION || item.type == Material.LINGERING_POTION) && isVial(item)

    fun brew(input: ItemStack): ItemStack = input.clone().apply {
        amount = BATCH_SIZE
        setData(DataComponentTypes.POTION_DURATION_SCALE, durationScaleOf(input) * DURATION_MULTIPLIER)
    }.also(::configure)

    fun convert(input: ItemStack, target: ItemStack) {
        // The bottle's relative strength survives a form change. Older vials
        // already store shorter effects and have the usual multiplier for their form.
        val scale = scaleForNewForm(durationScaleOf(input), defaultScale(input.type), defaultScale(target.type))
        target.setData(DataComponentTypes.POTION_DURATION_SCALE, scale)
        configure(target)
    }

    internal fun scaleForNewForm(scale: Float, oldDefault: Float, newDefault: Float): Float =
        (scale / oldDefault) * newDefault

    fun configure(item: ItemStack) {
        item.setData(DataComponentTypes.ITEM_MODEL, itemModel)
        item.setData(DataComponentTypes.ITEM_NAME, itemName)
        val currentName = item.getData(DataComponentTypes.CUSTOM_NAME)
        if (currentName == null || currentName in namesByForm.values) {
            namesByForm[item.type]?.let { item.setData(DataComponentTypes.CUSTOM_NAME, it) }
        }
        item.setData(DataComponentTypes.MAX_STACK_SIZE, 64)
        if (!item.hasTag(ItemDataTags.IS_POTION_VIAL)) item.addTag(ItemDataTags.IS_POTION_VIAL)

        item.unsetData(DataComponentTypes.USE_REMAINDER)
        if (item.type == Material.POTION) {
            item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable()
                .consumeSeconds(0.8f)
                .animation(ItemUseAnimation.DRINK)
                .sound(Sound.ENTITY_GENERIC_DRINK)
                .hasConsumeParticles(false))
        } else {
            item.unsetData(DataComponentTypes.CONSUMABLE)
        }
    }

    fun discardSavedRemainder(item: ItemStack): ItemStack? {
        if (item.type != Material.POTION || !isVial(item) || !item.hasData(DataComponentTypes.USE_REMAINDER)) return null
        return item.clone().apply { unsetData(DataComponentTypes.USE_REMAINDER) }
    }

    private fun label(text: String): Component = Component.text(text)
        .decoration(TextDecoration.ITALIC, false)
        .decoration(TextDecoration.BOLD, false)

    private fun durationScaleOf(item: ItemStack): Float =
        item.getData(DataComponentTypes.POTION_DURATION_SCALE) ?: defaultScale(item.type)

    private fun defaultScale(form: Material): Float =
        form.asItemType()?.getDefaultData(DataComponentTypes.POTION_DURATION_SCALE) ?: 1f
}
