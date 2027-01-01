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

    fun currentPart(strings: List<String>): String = currentPart(part, strings)

    fun preview(input: ItemStack): ItemStack = input.clone().also { WeaponModelParts.replace(it, index, model) }

    companion object : DataTagManager {
        private val recipe = NamespacedKey("odyssey", "custom_part_upgrading")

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

        fun currentPart(part: String, strings: List<String>): String {
            val value = WeaponModelParts.indexOf(part)?.let(strings::getOrNull) ?: part
            return if (value == part || value.isBlank()) "Standard"
            else value.removeSuffix("_" + part).replace('_', ' ').replaceFirstChar { it.uppercase() }
        }

        fun patternName(patternId: String): String? = patternFromItem[patternId]

        fun fromPart(part: String, patternId: String): WeaponPartChange? {
            val pattern = patternName(patternId) ?: return null
            val index = WeaponModelParts.indexOf(part) ?: return null
            return WeaponPartChange(part, pattern, index)
        }

        fun fromIds(patternId: String, templateId: String): WeaponPartChange? {
            val part = partFromItem[templateId] ?: return null
            return fromPart(part, patternId)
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
    private val slots = listOf("blade", "handle", "hilt", "pommel")

    fun indexOf(part: String): Int? = (slots.indexOf(part) + 1).takeIf { it > 0 }

    fun randomize(item: ItemStack, patterns: List<String>) {
        val toolType = item.getStringTag(ItemDataTags.TOOL_TYPE) ?: return
        val old = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA)
        val values = styledSlots(old?.strings().orEmpty(), toolType, patterns)
        if (values != old?.strings().orEmpty()) write(item, old, values)
    }

    fun styledSlots(strings: List<String>, toolType: String, patterns: List<String>): List<String> =
        WeaponPartCatalog.partsFor(toolType).fold(strings) { values, part ->
            replaceSlot(values, toolType, requireNotNull(indexOf(part)), "${patterns.random()}_$part")
        }

    fun strings(item: ItemStack): List<String> =
        item.getData(DataComponentTypes.CUSTOM_MODEL_DATA)?.strings().orEmpty()

    fun replace(item: ItemStack, index: Int, value: String) {
        val old = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA)
        val toolType = item.getStringTag(ItemDataTags.TOOL_TYPE) ?: "generic"
        write(item, old, replaceSlot(old?.strings().orEmpty(), toolType, index, value))
    }

    fun largePreview(item: ItemStack): ItemStack = item.asOne().apply {
        val itemModel = getData(DataComponentTypes.ITEM_MODEL) ?: return@apply
        // Legacy broadswords have their own models outside the generated composite catalog.
        if (itemModel.namespace() != "odyssey" || itemModel.value().endsWith("_broadsword")) return@apply
        val old = getData(DataComponentTypes.CUSTOM_MODEL_DATA)
        val values = old?.strings().orEmpty().toMutableList()
        // The six weapon model slots stay intact on this display-only copy.
        val previewModelSlot = 6
        while (values.size <= previewModelSlot) values.add("")
        values[previewModelSlot] = itemModel.asString()
        write(this, old, values)
        setData(DataComponentTypes.ITEM_MODEL, NamespacedKey("odyssey", "ui/weapon_part_review"))
    }

    private fun write(item: ItemStack, old: CustomModelData?, values: List<String>) {
        val model = CustomModelData.customModelData().addStrings(values)
        if (old != null) {
            model.addFlags(old.flags())
            model.addFloats(old.floats())
            model.addColors(old.colors())
        }
        item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, model)
    }

    fun replaceSlot(strings: List<String>, toolType: String, index: Int, value: String): List<String> {
        val defaults = listOf(toolType) + slots + "no_trim"
        require(index in defaults.indices)
        val result = strings.toMutableList()
        result.addAll(defaults.drop(result.size))
        result[index] = value
        return result
    }
}
