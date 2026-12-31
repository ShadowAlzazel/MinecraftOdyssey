package me.shadowalzazel.mcodyssey.common.enchantments.registry

import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.enchantments.Enchantment

interface DescriptionManager {
    fun Enchantment.getDescription(level: Int): List<Component> =
        EnchantmentDescriptions.lines(key.key, level).map {
            Component.text(it)
                .decoration(TextDecoration.ITALIC, false)
                .color(CustomColors.DARK_GRAY.color)
        }
}

internal object EnchantmentDescriptions {
    fun lines(name: String, level: Int): List<String> =
        VanillaDescriptions.lines(name, level)
            ?: ArmorDescriptions.lines(name, level)
            ?: OdysseyDescriptions.lines(name, level)
            ?: listOf("No description for $name")
}

internal fun Double.format(digits: Int): String = "%.${digits}f".format(this)
