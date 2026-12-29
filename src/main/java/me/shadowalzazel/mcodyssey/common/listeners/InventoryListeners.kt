package me.shadowalzazel.mcodyssey.common.listeners

import me.shadowalzazel.mcodyssey.util.ItemToolTipManager
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.inventory.Inventory

@Suppress("UnstableApiUsage")
object InventoryListeners : Listener, ItemToolTipManager {

    @EventHandler
    fun mainClickEvent(event: InventoryClickEvent) {
        val item = event.currentItem ?: return
        if (!item.hasItemMeta()) return
        toolTipHandler(event)
    }

    @EventHandler
    fun joinHandler(event: PlayerJoinEvent) = refreshOldWeapons(event.player.inventory)

    @EventHandler
    fun openHandler(event: InventoryOpenEvent) {
        refreshOldWeapons(event.inventory)
        refreshOldWeapons(event.player.inventory)
    }

    private fun refreshOldWeapons(inventory: Inventory) {
        inventory.contents.forEach { it?.removeFalseMiningLine() }
    }

    private fun toolTipHandler(event: InventoryClickEvent) {
        if (event.click != ClickType.RIGHT) return
        val item = event.currentItem ?: return
        item.updateToolTip()
    }

}