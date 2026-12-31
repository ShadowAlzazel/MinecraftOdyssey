package me.shadowalzazel.mcodyssey.common.enchantments.registry

import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack

interface EnchantabilityHandler : EnchantmentManager, DescriptionManager, DataTagManager {
    fun Enchantment.enchantabilityCost(level: Int = 1): Int {
        return maxOf((this.anvilCost / 2), 1) * level
    }

    fun getEnchantabilityCost(enchant: Pair<Enchantment, Int>, override: Int? = null): Int {
        val level = override ?: enchant.second
        return enchant.first.enchantabilityCost(level)
    }

    fun ItemStack.getMaxEnchantabilityPoints(): Int {
        return itemEnchantabilityPoints(this)
    }

    fun ItemStack.getUsedEnchantabilityPoints(): Int {
        var usedEnchantabilityPoints = 0

        if (this.enchantments.isNotEmpty()) {
            for (enchant in this.enchantments) {
                usedEnchantabilityPoints += enchant.key.enchantabilityCost(enchant.value)
            }
        }

        return usedEnchantabilityPoints
    }

    private fun itemEnchantabilityPoints(item: ItemStack): Int {
        var bonusPoints = 0
        val materialType = item.getStringTag(ItemDataTags.MATERIAL_TYPE)
        val isEnchantableMaterial = materialType == "mithril" || materialType == "crystal_alloy"
        val nameId = item.getItemNameId()
        val hasEnchantableName = nameId.contains("mithril") || nameId.contains("crystal_alloy")
        if (isEnchantableMaterial || hasEnchantableName) {
            bonusPoints += 5
        }
        when(nameId) {
            "excalibur" -> bonusPoints += 5
            "frost_fang", "knight_breaker", "abzu_blade", "elucidator", "shogun_lightning" -> {
                bonusPoints += 5
            }
        }

        val extraPoints = item.getIntTag(ItemDataTags.EXTRA_ENCHANTABILITY_POINTS) ?: 0
        bonusPoints += extraPoints

        return BASE_ENCHANTABILITY_POINTS + bonusPoints
    }

}

private const val BASE_ENCHANTABILITY_POINTS = 35
