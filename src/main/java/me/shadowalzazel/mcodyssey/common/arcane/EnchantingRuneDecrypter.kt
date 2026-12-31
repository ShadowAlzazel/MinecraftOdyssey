package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.ModifierRune
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import org.bukkit.enchantments.Enchantment

object EnchantingRuneDecrypter : EnchantmentManager, RuneDataManager {
    fun getRunesFromEnchantment(enchant: Enchantment): List<ArcaneRune> = when(enchant.getNameId()) {
        "unbreaking" -> listOf(ModifierRune.Amplify(4.0))
        else -> listOf(ModifierRune.Amplify(4.0))
    }


    fun getRuneNamesFromEnchantment(enchant: Enchantment): List<String> = when(enchant.getNameId()) {
        "unbreaking" -> listOf("point", "amplify")
        "sharpness" -> listOf("point", "amplify")
        "lure" -> listOf("beam", "amplify")
        "power" -> listOf("direct", "trace")
        "punch" -> listOf("direct")
        "efficiency" -> listOf("break", "convergence")
        "fortune" -> listOf("origin", "pick_up")
        "looting" -> listOf("kernel", "pick_up")
        "riptide" -> listOf("next", "next")
        "mending" -> listOf("heal", "point", "self")
        "thorns" -> listOf("next", "nearby")
        "sweeping_edge" -> listOf("differ", "nearby")
        "loyalty" -> listOf("invert", "self")
        "protection" -> listOf("amplify", "self", "heal")
        else -> listOf("amplify")
    }


    fun decryptEnchantSimple(enchant: Enchantment): ArcaneRune {
        val runeName = getRuneNamesFromEnchantment(enchant).random()
        return ArcaneRune.fromNameID(runeName) ?: ModifierRune.Amplify(4.0)
    }


}
