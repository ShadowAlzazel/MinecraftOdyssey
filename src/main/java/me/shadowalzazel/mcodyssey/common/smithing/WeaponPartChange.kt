package me.shadowalzazel.mcodyssey.common.smithing

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.CustomModelData
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.SmithingInventory

internal data class WeaponPartChange(val part: String, val pattern: String, val index: Int) {
    val model: String get() = pattern + "_" + part

    fun currentPart(strings: List<String>): String {
        val value = strings.getOrNull(index) ?: part
        return if (value == part || value.isBlank()) "Standard"
        else value.removeSuffix("_" + part).replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun preview(input: ItemStack): ItemStack = input.clone().also { WeaponModelParts.replace(it, index, model) }

    companion object : DataTagManager {
        private val recipe = NamespacedKey("odyssey", "custom_part_upgrading")

        private val modelIndex = mapOf(
            "blade" to 1,
            "handle" to 2,
            "hilt" to 3,
            "pommel" to 4,
        )

        private val partFromItem = mapOf(
            "blade_part_upgrade_template" to "blade",
            "handle_part_upgrade_template" to "handle",
            "hilt_part_upgrade_template" to "hilt",
            "pommel_part_upgrade_template" to "pommel",
        )

        private val patternFromItem = mapOf(
            "voyager_part_pattern" to "voyager",
            "danger_part_pattern" to "danger",
            "seraph_part_pattern" to "seraph",
            "marauder_part_pattern" to "marauder",
            "crusader_part_pattern" to "crusader",
            "vandal_part_pattern" to "vandal",
            "imperial_part_pattern" to "imperial",
            "fancy_part_pattern" to "fancy",
            "humble_part_pattern" to "humble"
        )

        fun fromIds(patternId: String, templateId: String): WeaponPartChange? {
            val pattern = patternFromItem[patternId] ?: return null
            val part = partFromItem[templateId] ?: return null
            val index = modelIndex[part] ?: return null
            return WeaponPartChange(part, pattern, index)
        }

        fun fromInventory(inventory: SmithingInventory): WeaponPartChange? {
            if ((inventory.recipe as? Keyed)?.key != recipe) return null
            val pattern = inventory.inputTemplate ?: return null
            val part = inventory.inputMineral ?: return null
            return fromIds(pattern.getItemNameId(), part.getItemNameId())
        }
    }
}

@Suppress("UnstableApiUsage")
internal object WeaponModelParts : DataTagManager {
    fun strings(item: ItemStack): List<String> =
        item.getData(DataComponentTypes.CUSTOM_MODEL_DATA)?.strings().orEmpty()

    fun replace(item: ItemStack, index: Int, value: String) {
        val old = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA)
        val toolType = item.getStringTag(ItemDataTags.TOOL_TYPE) ?: "generic"
        val model = CustomModelData.customModelData().addStrings(replaceSlot(old?.strings().orEmpty(), toolType, index, value))
        if (old != null) {
            model.addFlags(old.flags())
            model.addFloats(old.floats())
            model.addColors(old.colors())
        }
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, model)
    }

    fun replaceSlot(strings: List<String>, toolType: String, index: Int, value: String): List<String> {
        val defaults = listOf(toolType, "blade", "handle", "hilt", "pommel", "no_trim")
        require(index in defaults.indices)
        val result = strings.toMutableList()
        result.addAll(defaults.drop(result.size))
        result[index] = value
        return result
    }
}
