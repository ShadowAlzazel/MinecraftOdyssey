package me.shadowalzazel.mcodyssey.common.smithing

import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.inventory.ItemStack

internal object WeaponPartCatalog : DataTagManager {
    // Match the slots with style variants in the resource pack item models.
    private val bladeAndHilt = listOf("blade", "hilt")
    private val withPommel = bladeAndHilt + "pommel"
    private val allParts = withPommel + "handle"

    fun partsFor(weaponType: String?): List<String> = when (weaponType) {
        "broadsword" -> listOf("hilt")
        "double_axe", "glaive", "halberd", "longaxe", "pike", "poleaxe", "warhammer" -> allParts
        "claymore", "cutlass", "dagger", "katana", "kriegsmesser", "longsword",
        "kunai", "rapier", "saber", "sickle", "zweihander" -> withPommel
        else -> emptyList()
    }

    fun partsOf(weapon: ItemStack): List<String> =
        if (weapon.amount == 1) partsFor(weapon.getStringTag(ItemDataTags.TOOL_TYPE)) else emptyList()

    fun patternId(item: ItemStack?): String? =
        item?.takeUnless { it.isEmpty }?.getItemNameId()?.takeIf { WeaponPartChange.patternName(it) != null }

    fun change(weapon: ItemStack, part: String, patternId: String): WeaponPartChange? {
        if (part !in partsOf(weapon)) return null
        val change = WeaponPartChange.fromPart(part, patternId) ?: return null
        return change.takeUnless { WeaponModelParts.strings(weapon).getOrNull(it.index) == it.model }
    }
}
