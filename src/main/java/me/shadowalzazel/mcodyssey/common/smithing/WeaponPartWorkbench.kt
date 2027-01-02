package me.shadowalzazel.mcodyssey.common.smithing

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.api.AdvancementManager
import me.shadowalzazel.mcodyssey.util.DataTagManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

internal object WeaponPartWorkbench : Listener, DataTagManager, AdvancementManager {
    private const val TEMPLATE = "empty_part_upgrade_template"

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun openWithTemplate(event: PlayerInteractEvent) {
        val table = event.clickedBlock ?: return
        if (event.action != Action.RIGHT_CLICK_BLOCK || event.hand != EquipmentSlot.HAND ||
            event.useInteractedBlock() == Event.Result.DENY || table.type != Material.SMITHING_TABLE ||
            event.item?.getItemNameId() != TEMPLATE || event.player.isSneaking
        ) return

        event.isCancelled = true
        val player = event.player
        player.openInventory(WeaponPartWorkbenchMenu(table, player).inventory)
    }

    @EventHandler(ignoreCancelled = true)
    fun click(event: InventoryClickEvent) {
        val menu = event.view.topInventory.getHolder(false) as? WeaponPartWorkbenchMenu ?: return
        event.isCancelled = true
        if (event.click != ClickType.LEFT && event.click != ClickType.RIGHT) return
        val player = event.whoClicked as? Player ?: return
        if (!canUse(player, menu)) {
            hint(player, "Return to the smithing table with the empty template.")
            return
        }

        val view = event.view
        val top = view.topInventory
        val reviewing = top != menu.inventory
        if (!reviewing && event.clickedInventory == player.inventory &&
            event.slot in player.inventory.storageContents.indices
        ) {
            clickStorage(event, menu, player)
            return
        }
        if (!reviewing && event.rawSlot == WeaponPartWorkbenchMenu.WEAPON_SLOT) {
            if (event.cursor.isEmpty) menu.clearWeapon()
            else selectCursorWeapon(player, menu, event.cursor)
            return
        }
        if (event.rawSlot !in 0 until top.size || !event.cursor.isEmpty) return

        val selected = menu.weapon ?: return
        if (player.inventory.getItem(selected.slot) != selected.stack) {
            menu.clearWeapon()
            hint(player, "The weapon changed. Select it again from your inventory.")
            if (reviewing) afterClick(player, top) { player.openInventory(menu.inventory) }
            return
        }
        if (reviewing) {
            if (event.click != ClickType.LEFT) return
            when (event.rawSlot) {
                WeaponPartWorkbenchMenu.BACK_SLOT -> afterClick(player, top) { player.openInventory(menu.inventory) }
                WeaponPartWorkbenchMenu.CONFIRM_SLOT -> {
                    apply(player, menu, selected)
                    afterClick(player, top) {
                        if (canUse(player, menu)) player.openInventory(menu.inventory)
                        else player.closeInventory()
                    }
                }
            }
            return
        }

        when (event.rawSlot) {
            WeaponPartWorkbenchMenu.REVIEW_SLOT -> {
                val offer = menu.offer ?: return
                if (event.click != ClickType.LEFT) return
                afterClick(player, top) {
                    if (menu.offer === offer && menu.weapon === selected &&
                        player.inventory.getItem(selected.slot) == selected.stack
                    ) menu.openReview(selected, offer)
                }
            }
            else -> {
                val part = menu.partAt(event.rawSlot)
                val pattern = menu.patternAt(event.rawSlot)
                if (part != null) menu.selectPart(part)
                else if (pattern != null) menu.selectPattern(pattern)
            }
        }
    }

    private fun clickStorage(event: InventoryClickEvent, menu: WeaponPartWorkbenchMenu, player: Player) {
        val stack = player.inventory.getItem(event.slot)
        if (!event.cursor.isEmpty) {
            if (WeaponPartCatalog.partsOf(event.cursor).isNotEmpty() && (stack == null || stack.isEmpty)) {
                menu.weaponCursorOrigin = null
                event.isCancelled = false
            }
            return
        }
        if (stack == null || WeaponPartCatalog.partsOf(stack).isEmpty()) return
        if (event.click == ClickType.RIGHT) {
            if (menu.weapon?.slot == event.slot) menu.clearWeapon()
            menu.weaponCursorOrigin = event.slot
            event.isCancelled = false
        } else {
            menu.selectWeapon(event.slot, stack)
        }
    }

    private fun selectCursorWeapon(player: Player, menu: WeaponPartWorkbenchMenu, cursor: ItemStack) {
        if (WeaponPartCatalog.partsOf(cursor).isEmpty()) return
        val expected = cursor.clone()
        afterClick(player, menu.inventory) {
            if (!canUse(player, menu) || player.itemOnCursor != expected) return@afterClick
            val inventory = player.inventory
            val originalSlot = menu.weaponCursorOrigin?.takeIf { inventory.getItem(it)?.isEmpty != false }
            val slot = originalSlot ?: inventory.firstEmpty()
            if (slot < 0) {
                hint(player, "Make room in your inventory to select this weapon.")
                return@afterClick
            }

            player.setItemOnCursor(null)
            inventory.setItem(slot, expected)
            menu.weaponCursorOrigin = null
            menu.selectWeapon(slot, expected)
        }
    }

    private fun canUse(player: Player, menu: WeaponPartWorkbenchMenu): Boolean {
        val table = menu.table
        return player.world == table.world && player.location.distanceSquared(table.location.toCenterLocation()) <= 64.0 &&
            table.type == Material.SMITHING_TABLE && player.inventory.itemInMainHand.getItemNameId() == TEMPLATE
    }

    private fun afterClick(player: Player, top: Inventory, action: () -> Unit) {
        player.scheduler.run(Odyssey.instance, {
            if (player.openInventory.topInventory == top) action()
        }, null)
    }


    @EventHandler(ignoreCancelled = true)
    fun drag(event: InventoryDragEvent) {
        val top = event.view.topInventory
        val menu = top.getHolder(false) as? WeaponPartWorkbenchMenu ?: return
        event.isCancelled = true
        if (top != menu.inventory || event.rawSlots != setOf(WeaponPartWorkbenchMenu.WEAPON_SLOT)) return
        val player = event.whoClicked as? Player ?: return
        selectCursorWeapon(player, menu, event.oldCursor)
    }

    private fun apply(player: Player, menu: WeaponPartWorkbenchMenu, weapon: WeaponPartWorkbenchMenu.Weapon) {
        val offer = menu.offer ?: return
        val inventory = player.inventory
        val patternSlot = inventory.storageContents.indexOfFirst { WeaponPartCatalog.patternId(it) == offer.patternId }
        val pattern = if (patternSlot < 0) null else inventory.getItem(patternSlot)
        if (pattern == null || patternSlot == weapon.slot) {
            menu.selectPart(offer.change.part)
            hint(player, "That pattern is no longer available.")
            return
        }

        val template = inventory.itemInMainHand
        if (template.isEmpty || template.getItemNameId() != TEMPLATE) return

        inventory.setItem(patternSlot, consumeOne(pattern))
        inventory.setItemInMainHand(consumeOne(template))
        inventory.setItem(weapon.slot, offer.result.clone())
        menu.selectWeapon(weapon.slot, offer.result, offer.change.part)
        rewardAdvancement(listOf(player), "odyssey/smith_with_any_part")
        menu.table.world.playSound(menu.table.location, Sound.BLOCK_SMITHING_TABLE_USE, 1F, 1F)
        player.sendActionBar(Component.text("Weapon pattern applied.", WeaponPartFolio.gold))
    }

    private fun consumeOne(stack: ItemStack): ItemStack? =
        if (stack.amount == 1) null else stack.clone().apply { amount-- }

    private fun hint(player: Player, text: String) {
        player.sendActionBar(Component.text(text, NamedTextColor.YELLOW))
    }
}
