package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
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
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot

internal object TomeSmithTable : Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun openWithTome(event: PlayerInteractEvent) {
        val block = event.clickedBlock ?: return
        if (event.action != Action.RIGHT_CLICK_BLOCK || event.hand != EquipmentSlot.HAND ||
            event.useInteractedBlock() == Event.Result.DENY || block.type != Material.SMITHING_TABLE ||
            TomeSmithing.kindOf(event.item) == null || event.player.isSneaking
        ) return

        event.isCancelled = true
        val player = event.player
        val menu = TomeSmithMenu(block)
        if (player.openInventory(menu.inventory) == null || !isOpen(player, menu)) return
        val held = player.inventory.itemInMainHand
        if (TomeSmithing.kindOf(held) == null) return
        menu[TomeSmithInput.TOME] = held.asOne()
        player.inventory.setItemInMainHand(TomeStationInputs.remainder(held, 1))
        menu.refresh()
    }

    @EventHandler(ignoreCancelled = true)
    fun click(event: InventoryClickEvent) {
        val menu = event.view.topInventory.getHolder(false) as? TomeSmithMenu ?: return
        val player = event.whoClicked as? Player ?: return
        if (TomeStationInputs.handle(event, TomeSmithInput.entries)) {
            // Input clicks can be applied by Paper after this listener returns.
            player.scheduler.run(Odyssey.instance, {
                if (isOpen(player, menu)) menu.refresh()
            }, null)
            return
        }
        if (event.rawSlot !in 0 until menu.inventory.size) return

        event.isCancelled = true
        if (event.rawSlot != TomeSmithMenu.RESULT_SLOT || event.click != ClickType.LEFT || !event.cursor.isEmpty) return
        val preview = menu.preview
        val result = preview?.result
        if (result == null || !TomeSmithInput.LAPIS.accepts(menu[TomeSmithInput.LAPIS])) {
            player.sendActionBar(Component.text(menu.hint(), NamedTextColor.YELLOW))
            return
        }
        player.scheduler.run(Odyssey.instance, {
            if (!isOpen(player, menu) || !canUse(player, menu)) return@run
            if (menu.preview !== preview || !preview.matches(menu.kind(), menu[TomeSmithInput.TARGET])) return@run
            TomeDialog.showSmithing(player, preview.tome, preview.target, result) { buyer ->
                apply(buyer, menu, preview)
            }
        }, null)
    }

    @EventHandler(ignoreCancelled = true)
    fun drag(event: InventoryDragEvent) {
        val inventory = event.view.topInventory
        if (inventory.getHolder(false) is TomeSmithMenu && event.rawSlots.any { it in 0 until inventory.size }) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun close(event: InventoryCloseEvent) {
        val menu = event.inventory.getHolder(false) as? TomeSmithMenu ?: return
        val player = event.player as? Player ?: return
        menu.returnInputs(player)
    }

    private fun apply(player: Player, menu: TomeSmithMenu, preview: TomeSmithPreview) {
        if (!isOpen(player, menu) || !canUse(player, menu) || !player.itemOnCursor.isEmpty) return
        val tome = menu[TomeSmithInput.TOME] ?: return
        val target = menu[TomeSmithInput.TARGET] ?: return
        val lapis = menu[TomeSmithInput.LAPIS]?.takeIf(TomeSmithInput.LAPIS::accepts) ?: return
        val result = preview.result ?: return
        if (menu.preview !== preview || !preview.matches(menu.kind(), target)) return

        menu[TomeSmithInput.TOME] = TomeStationInputs.remainder(tome, 1)
        menu[TomeSmithInput.TARGET] = TomeStationInputs.remainder(target, 1)
        menu[TomeSmithInput.LAPIS] = TomeStationInputs.remainder(lapis, 1)
        player.setItemOnCursor(result.clone())
        TomeSmithing.complete(preview.tome, preview.target.clone(), result.clone(), player)
        menu.block.world.playSound(menu.block.location, Sound.BLOCK_SMITHING_TABLE_USE, 1F, 1F)
        menu.refresh(newApplication = true)
    }

    private fun isOpen(player: Player, menu: TomeSmithMenu): Boolean =
        player.openInventory.topInventory.getHolder(false) === menu

    private fun canUse(player: Player, menu: TomeSmithMenu): Boolean =
        TomeStationInputs.canUse(player, menu.block, Material.SMITHING_TABLE)
}
