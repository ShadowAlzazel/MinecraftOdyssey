package me.shadowalzazel.mcodyssey.common.enchantments

import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

internal interface TomeStationInput {
    val slot: Int
    fun accepts(item: ItemStack?): Boolean
}

internal object TomeStationInputs {
    private val manualActions = setOf(
        InventoryAction.PICKUP_ALL, InventoryAction.PICKUP_HALF, InventoryAction.PICKUP_ONE,
        InventoryAction.PICKUP_SOME, InventoryAction.PLACE_ALL, InventoryAction.PLACE_SOME,
        InventoryAction.PLACE_ONE, InventoryAction.SWAP_WITH_CURSOR,
    )

    fun handle(event: InventoryClickEvent, inputs: List<TomeStationInput>): Boolean {
        when (event.action) {
            InventoryAction.COLLECT_TO_CURSOR -> {
                event.isCancelled = true
                return true
            }
            InventoryAction.MOVE_TO_OTHER_INVENTORY -> {
                event.isCancelled = true
                transfer(event, inputs)
                return true
            }
            else -> Unit
        }

        val input = inputs.firstOrNull { it.slot == event.rawSlot } ?: return false
        val cursor = event.cursor
        event.isCancelled = event.action !in manualActions || (!cursor.isEmpty && !input.accepts(cursor))
        return true
    }

    private fun transfer(event: InventoryClickEvent, inputs: List<TomeStationInput>) {
        val item = event.currentItem?.takeUnless { it.isEmpty } ?: return
        val inventory = event.view.topInventory
        if (event.rawSlot in 0 until inventory.size) {
            val input = inputs.firstOrNull { it.slot == event.rawSlot } ?: return
            inventory.setItem(input.slot, event.whoClicked.inventory.addItem(item.clone()).values.singleOrNull())
            return
        }

        val input = inputs.firstOrNull { it.accepts(item) } ?: return
        val target = inventory.getItem(input.slot)?.takeUnless { it.isEmpty }
        if (target != null && !target.isSimilar(item)) return
        val occupied = target?.amount ?: 0
        val moved = minOf(item.amount, item.maxStackSize - occupied)
        if (moved <= 0) return
        inventory.setItem(input.slot, item.clone().apply { amount = occupied + moved })
        event.currentItem = remainder(item, moved)
    }

    fun returnInputs(inventory: Inventory, inputs: List<TomeStationInput>, player: Player) {
        for (input in inputs) {
            val stack = inventory.getItem(input.slot)?.takeUnless { it.isEmpty } ?: continue
            inventory.setItem(input.slot, null)
            player.inventory.addItem(stack).values.forEach { player.world.dropItemNaturally(player.location, it) }
        }
    }

    fun remainder(stack: ItemStack, count: Int): ItemStack? =
        if (stack.amount == count) null else stack.clone().apply { amount -= count }

    fun canUse(player: Player, block: Block, station: Material): Boolean =
        player.world == block.world && player.location.distanceSquared(block.location.toCenterLocation()) <= 64.0 &&
            block.type == station
}
