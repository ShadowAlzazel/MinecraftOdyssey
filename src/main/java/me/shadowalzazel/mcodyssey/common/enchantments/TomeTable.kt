package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.enchantment.EnchantItemEvent
import org.bukkit.event.enchantment.PrepareItemEnchantEvent
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

internal object TomeTable : Listener {
    private val manualInputActions = setOf(
        InventoryAction.PICKUP_ALL, InventoryAction.PICKUP_HALF, InventoryAction.PICKUP_ONE,
        InventoryAction.PICKUP_SOME, InventoryAction.PLACE_ALL, InventoryAction.PLACE_SOME,
        InventoryAction.PLACE_ONE, InventoryAction.SWAP_WITH_CURSOR,
    )
    private val advancementKey = NamespacedKey("odyssey", "odyssey/enchant_a_tome")

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun openWithTome(event: PlayerInteractEvent) {
        val block = event.clickedBlock ?: return
        if (event.action != Action.RIGHT_CLICK_BLOCK || event.hand != EquipmentSlot.HAND ||
            event.useInteractedBlock() == Event.Result.DENY || block.type != Material.ENCHANTING_TABLE ||
            !TomeInput.BLANK.accepts(event.item) || event.player.isSneaking
        ) return

        event.isCancelled = true
        open(event.player, block)
    }

    @EventHandler(ignoreCancelled = true)
    fun redirectBlankTome(event: PrepareItemEnchantEvent) {
        if (!TomeInput.BLANK.accepts(event.item)) return
        event.isCancelled = true
        val player = event.enchanter
        val view = event.view
        val source = view.topInventory
        val block = event.enchantBlock

        player.scheduler.run(Odyssey.instance, {
            if (player.openInventory != view || !canUse(player, block)) return@run
            val blank = source.item?.takeIf(TomeInput.BLANK::accepts)?.clone() ?: return@run
            val lapis = source.getSecondary()?.takeUnless { it.isEmpty }?.clone()
            source.item = null
            source.setSecondary(null)
            open(player, block, blank, lapis)
        }, null)
    }

    @EventHandler
    fun stopRandomTome(event: EnchantItemEvent) {
        if (TomeInput.BLANK.accepts(event.item)) event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun click(event: InventoryClickEvent) {
        val menu = event.view.topInventory.getHolder(false) as? TomeMenu ?: return
        when (event.action) {
            InventoryAction.COLLECT_TO_CURSOR -> {
                event.isCancelled = true
                return
            }
            InventoryAction.MOVE_TO_OTHER_INVENTORY -> {
                event.isCancelled = true
                transfer(event, menu)
                return
            }
            else -> Unit
        }

        val slot = event.rawSlot
        if (slot !in 0 until menu.inventory.size) return
        val cursor = event.cursor
        val input = TomeInput.entries.firstOrNull { it.slot == slot }
        if (input != null) {
            event.isCancelled = event.action !in manualInputActions || (!cursor.isEmpty && !input.accepts(cursor))
            return
        }

        event.isCancelled = true
        if (event.click != ClickType.LEFT || !cursor.isEmpty) return
        val offer = menu.offerAt(slot) ?: return
        val player = event.whoClicked as? Player ?: return
        player.scheduler.run(Odyssey.instance, {
            if (!menuIsOpen(player, menu) || !canUse(player, menu.block)) return@run
            val blanks = menu[TomeInput.BLANK]?.amount ?: 0
            val lapis = menu[TomeInput.LAPIS]?.amount ?: 0
            TomeDialog.show(player, offer, blanks, lapis) { buyer ->
                if (menuIsOpen(buyer, menu) && buyer.itemOnCursor.isEmpty) purchase(buyer, menu, offer)
            }
        }, null)
    }

    private fun menuIsOpen(player: Player, menu: TomeMenu): Boolean =
        player.openInventory.topInventory.getHolder(false) === menu

    private fun transfer(event: InventoryClickEvent, menu: TomeMenu) {
        val item = event.currentItem?.takeUnless { it.isEmpty } ?: return
        if (event.rawSlot in 0 until menu.inventory.size) {
            val input = TomeInput.entries.firstOrNull { it.slot == event.rawSlot } ?: return
            menu[input] = event.whoClicked.inventory.addItem(item.clone()).values.singleOrNull()
            return
        }

        val input = TomeInput.entries.firstOrNull { it.accepts(item) } ?: return
        val target = menu[input]
        if (target != null && !target.isSimilar(item)) return
        val occupied = target?.amount ?: 0
        val moved = minOf(item.amount, item.maxStackSize - occupied)
        if (moved <= 0) return
        menu[input] = item.clone().apply { amount = occupied + moved }
        event.currentItem = remainder(item, moved)
    }

    @EventHandler(ignoreCancelled = true)
    fun drag(event: InventoryDragEvent) {
        val inventory = event.view.topInventory
        if (inventory.getHolder(false) is TomeMenu && event.rawSlots.any { it in 0 until inventory.size }) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun close(event: InventoryCloseEvent) {
        val menu = event.inventory.getHolder(false) as? TomeMenu ?: return
        val player = event.player as? Player ?: return
        menu.returnInputs(player)
    }

    private fun open(player: Player, block: Block, blank: ItemStack? = null, lapis: ItemStack? = null) {
        val menu = TomeMenu(block)
        menu[TomeInput.BLANK] = blank
        menu[TomeInput.LAPIS] = lapis
        if (player.openInventory(menu.inventory) == null) menu.returnInputs(player)
    }

    private fun purchase(player: Player, menu: TomeMenu, offer: TomeOffer) {
        if (!canUse(player, menu.block)) {
            player.sendActionBar(label("Move closer to the enchanting table.", NamedTextColor.RED))
            return
        }
        val cost = offer.cost
        val blank = menu[TomeInput.BLANK]?.takeIf(TomeInput.BLANK::accepts)
        val lapis = menu[TomeInput.LAPIS]?.takeIf(TomeInput.LAPIS::accepts)
        when {
            blank == null -> player.sendActionBar(label("Insert a Blank Tome.", NamedTextColor.YELLOW))
            lapis == null || lapis.amount < cost ->
                player.sendActionBar(label("Insert at least $cost lapis.", NamedTextColor.YELLOW))
            player.level < cost -> player.sendActionBar(label("You need $cost levels.", NamedTextColor.YELLOW))
            else -> {
                val result = offer.tome.createBook()
                if (result.isEmpty) return
                menu[TomeInput.BLANK] = remainder(blank, 1)
                menu[TomeInput.LAPIS] = remainder(lapis, cost)
                player.giveExpLevels(-cost)
                player.setItemOnCursor(result)
                celebrate(player, menu.block)
            }
        }
    }

    private fun remainder(stack: ItemStack, count: Int): ItemStack? =
        if (stack.amount == count) null else stack.clone().apply { amount -= count }

    private fun canUse(player: Player, block: Block): Boolean =
        player.world == block.world && player.location.distanceSquared(block.location.toCenterLocation()) <= 64.0 &&
            block.type == Material.ENCHANTING_TABLE

    private fun celebrate(player: Player, block: Block) {
        val location = block.location.toCenterLocation()
        block.world.spawnParticle(Particle.CRIT, location, 75, 0.5, 0.5, 0.5)
        block.world.spawnParticle(Particle.HAPPY_VILLAGER, location, 35, 0.5, 0.5, 0.5)
        block.world.playSound(location, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 2.5F, 0.9F)
        block.world.playSound(location, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2.5F, 1.3F)
        val advancement = player.server.getAdvancement(advancementKey) ?: return
        player.getAdvancementProgress(advancement).awardCriteria("requirement")
    }

    private fun label(text: String, color: NamedTextColor): Component = Component.text(text, color)
}
