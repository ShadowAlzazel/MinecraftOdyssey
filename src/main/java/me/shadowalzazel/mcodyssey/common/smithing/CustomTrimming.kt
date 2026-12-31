@file:Suppress("removal")

package me.shadowalzazel.mcodyssey.common.smithing

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemArmorTrim
import io.papermc.paper.datacomponent.item.ItemLore
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.util.MessageHandler.sendBarMessage
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.event.inventory.PrepareSmithingEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.trim.ArmorTrim

@Suppress("UnstableApiUsage")
internal interface CustomTrimming : DataTagManager, RegistryTagManager {
    fun customTrimsHandler(event: PrepareSmithingEvent) {
        val trimMaterial = event.inventory.inputMineral ?: return
        val trimTemplate = event.inventory.inputTemplate ?: return
        val materialId = trimMaterial.getItemNameId()
        val patternId = trimTemplate.getItemNameId()
        val equipment = event.inventory.inputEquipment ?: return
        val item = equipment.clone()
        val toolType = item.getStringTag(ItemDataTags.TOOL_TYPE)
        val isWeapon = toolType != null
        val finalPattern = if (isWeapon) {
            SmithingMaps.WEAPON_TRIM_PATTERNS_FROM_ITEM[patternId]
        } else {
            SmithingMaps.ARMOR_TRIM_PATTERNS_FROM_ITEM[patternId]
        }
        if (finalPattern == null) return
        val finalMaterial = SmithingMaps.TRIM_MATERIAL_FROM_ITEM_MAP[materialId] ?: return
        val newTrim = ItemArmorTrim.itemArmorTrim(ArmorTrim(finalMaterial, finalPattern))
        item.setData(DataComponentTypes.TRIM, newTrim)
        if (isWeapon) {
            val trimKey = getPaperRegistry(RegistryKey.TRIM_PATTERN).getKey(finalPattern)!!
            val trimName = "${trimKey.key}_trim"
            WeaponModelParts.replace(item, 5, trimName)
        }
        event.result = item
        event.inventory.result = item
    }

    fun customPartUpgrading(event: PrepareSmithingEvent) {
        val change = WeaponPartChange.fromInventory(event.inventory) ?: return
        val equipment = event.inventory.inputEquipment ?: return
        val item = change.preview(equipment)
        event.result = item
        event.inventory.result = item
        event.viewers.forEach { it.sendBarMessage("Right-click the result to compare weapon parts.", CustomColors.GRAY.color) }
    }

    fun customEngraving(event: PrepareSmithingEvent) {
        val equipment = event.inventory.inputEquipment ?: return
        val isEngraved = equipment.hasTag(ItemDataTags.IS_ENGRAVED)
        if (isEngraved) {
            event.viewers.forEach { it.sendBarMessage("This Item Is Already Engraved!", CustomColors.GRAY.color) }
            event.result = ItemStack(Material.AIR)
            return
        }
        if (event.viewers.isEmpty()) return
        val engraver = event.viewers.first()
        val item = equipment.clone()
        item.addTag(ItemDataTags.IS_ENGRAVED)
        item.setStringTag(ItemDataTags.ENGRAVED_BY, engraver.name)
        val pretext = "Created"
        val engraving = Component.text("$pretext by ${engraver.name}", CustomColors.DARK_GRAY.color, TextDecoration.ITALIC)
        val oldLore = item.getData(DataComponentTypes.LORE)
        val newLore = if (oldLore != null) ItemLore.lore(oldLore.lines()) else ItemLore.lore(mutableListOf(engraving))
        item.setData(DataComponentTypes.LORE, newLore)
        event.result = item
    }

}
