package me.shadowalzazel.mcodyssey.common.listeners

import me.shadowalzazel.mcodyssey.common.arcane.RuneInscribing
import me.shadowalzazel.mcodyssey.common.enchantments.TomeSmithing
import me.shadowalzazel.mcodyssey.common.smithing.ArmorUpgrading
import me.shadowalzazel.mcodyssey.common.smithing.CustomTrimming
import me.shadowalzazel.mcodyssey.common.smithing.SmithingMaps
import me.shadowalzazel.mcodyssey.common.smithing.ToolUpgrading
import me.shadowalzazel.mcodyssey.common.smithing.WeaponPartPreview
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.FurnaceSmeltEvent
import org.bukkit.event.inventory.PrepareSmithingEvent
import org.bukkit.event.inventory.SmithItemEvent

object SmithingListeners : Listener, CustomTrimming, ToolUpgrading, ArmorUpgrading, RuneInscribing {
    @EventHandler
    fun smithingHandler(event: PrepareSmithingEvent) {
        val recipe = event.inventory.recipe
        if (recipe?.result?.type == Material.ENCHANTED_BOOK) return
        val equipment = event.inventory.inputEquipment ?: return
        val addition = event.inventory.inputMineral ?: return
        val template = event.inventory.inputTemplate ?: return
        val additionId = addition.getItemNameId()
        val templateId = template.getItemNameId()
        if (templateId in SmithingMaps.UPGRADE_TEMPLATES) {
            if (itemIsArmor(equipment.type)) armorSmithingHandler(event)
            else toolSmithingHandler(event)
        }
        else if (templateId in SmithingMaps.TRIM_TEMPLATES) {
            customTrimsHandler(event)
        }
        else if (templateId.contains("part_pattern") && additionId.contains("part_upgrade")) {
            customPartUpgrading(event)
        }
        else if (addition.type == Material.AMETHYST_SHARD && template.type == Material.PAPER) {
            customEngraving(event)
        }
        else if (addition.type == Material.INK_SAC
            && template.type == Material.PAPER
            && equipment.type == Material.BUNDLE) {
            smithingRuneInscribing(event)
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun smithingDoneHandler(event: SmithItemEvent) {
        if (WeaponPartPreview.openIfRequested(event)) return
        val smithingInventory = event.inventory
        if (TomeSmithing.findTome(smithingInventory) != null) return
        val result = smithingInventory.result ?: return
        val template = smithingInventory.inputTemplate ?: return
        val mineral = smithingInventory.inputMineral ?: return
        val equipment = smithingInventory.inputEquipment ?: return
        val player = event.whoClicked

        // The datapack can't reference plugin recipes since 26.4, so this advancement is granted here.
        if ((smithingInventory.recipe as? Keyed)?.key?.key == "custom_part_upgrading") {
            rewardAdvancement(event.viewers, "odyssey/smith_with_any_part")
        }

        if (equipment.getItemNameId() == "arcane_pen") {
            val overflow = player.inventory.addItem(equipment.clone())
            if (overflow.isNotEmpty()) {
                player.world.dropItem(player.location, overflow[0]!!)
            }
        }

    }

    @EventHandler
    fun furnaceFinishTemperItem(event: FurnaceSmeltEvent) {
        if (event.block.type != Material.BLAST_FURNACE) return
        val input = event.source
        if (!input.hasItemMeta()) return
        val itemMeta = input.itemMeta
        if (!itemMeta.hasCustomModelData()) return
        if (input.getStringTag(ItemDataTags.MATERIAL_TYPE) != "titanium") return
        val result = input.clone()
        event.result = result
    }

}
