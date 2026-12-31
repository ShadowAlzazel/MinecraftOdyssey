package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.util.DataTagManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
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
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

internal object TomeTable : Listener, DataTagManager {
    private const val BLANK_SLOT = 10
    private const val LAPIS_SLOT = 19
    private val offerSlots = listOf(12, 21, 14, 23, 16, 25).zip(TomeKind.tableChoices).toMap()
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
            !isBlankTome(event.item) || event.player.isSneaking
        ) return

        event.isCancelled = true
        open(event.player, block)
    }

    @EventHandler(ignoreCancelled = true)
    fun redirectBlankTome(event: PrepareItemEnchantEvent) {
        if (!isBlankTome(event.item)) return
        event.isCancelled = true
        val player = event.enchanter
        val view = event.view
        val source = view.topInventory
        val block = event.enchantBlock

        player.scheduler.run(Odyssey.instance, {
            if (player.openInventory != view || !canUse(player, block)) return@run
            val blank = source.item?.takeIf(::isBlankTome)?.clone() ?: return@run
            val lapis = source.getSecondary()?.takeUnless { it.isEmpty }?.clone()
            source.item = null
            source.setSecondary(null)
            open(player, block, blank, lapis)
        }, null)
    }

    @EventHandler
    fun stopRandomTome(event: EnchantItemEvent) {
        if (isBlankTome(event.item)) event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun click(event: InventoryClickEvent) {
        val menu = event.view.topInventory.getHolder(false) as? Menu ?: return
        val slot = event.rawSlot
        if (event.action == InventoryAction.COLLECT_TO_CURSOR) {
            event.isCancelled = true
            return
        }
        if (event.action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            event.isCancelled = true
            transfer(event, menu)
            return
        }
        if (slot !in 0 until menu.inventory.size) return
        val cursor = event.cursor
        if (slot == BLANK_SLOT || slot == LAPIS_SLOT) {
            event.isCancelled = event.action !in manualInputActions ||
                (!cursor.isEmpty && if (slot == BLANK_SLOT) !isBlankTome(cursor) else cursor.type != Material.LAPIS_LAZULI)
            return
        }

        event.isCancelled = true
        val tome = offerSlots[slot] ?: return
        val player = event.whoClicked as? Player ?: return
        if (event.click != ClickType.LEFT || !cursor.isEmpty) return
        purchase(player, menu, tome)
    }

    private fun transfer(event: InventoryClickEvent, menu: Menu) {
        val item = event.currentItem?.takeUnless { it.isEmpty } ?: return
        val inventory = menu.inventory
        if (event.rawSlot < inventory.size) {
            if (event.rawSlot != BLANK_SLOT && event.rawSlot != LAPIS_SLOT) return
            val remainder = event.whoClicked.inventory.addItem(item.clone()).values.singleOrNull()
            inventory.setItem(event.rawSlot, remainder)
            return
        }
        val targetSlot = when {
            isBlankTome(item) -> BLANK_SLOT
            item.type == Material.LAPIS_LAZULI -> LAPIS_SLOT
            else -> return
        }
        val target = inventory.getItem(targetSlot)?.takeUnless { it.isEmpty }
        if (target != null && !target.isSimilar(item)) return
        val occupied = target?.amount ?: 0
        val moved = minOf(item.amount, item.maxStackSize - occupied)
        if (moved <= 0) return
        inventory.setItem(targetSlot, item.clone().apply { amount = occupied + moved })
        event.currentItem = remainder(item, moved)
    }

    @EventHandler(ignoreCancelled = true)
    fun drag(event: InventoryDragEvent) {
        val inventory = event.view.topInventory
        if (inventory.getHolder(false) is Menu && event.rawSlots.any { it in 0 until inventory.size }) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun close(event: InventoryCloseEvent) {
        val menu = event.inventory.getHolder(false) as? Menu ?: return
        val player = event.player as? Player ?: return
        menu.returnInputs(player)
    }

    private fun open(player: Player, block: Block, blank: ItemStack? = null, lapis: ItemStack? = null) {
        val menu = Menu(block)
        menu.inventory.setItem(BLANK_SLOT, blank)
        menu.inventory.setItem(LAPIS_SLOT, lapis)
        if (player.openInventory(menu.inventory) == null) menu.returnInputs(player)
    }

    private fun purchase(player: Player, menu: Menu, tome: TomeKind) {
        if (!canUse(player, menu.block)) {
            player.sendActionBar(label("Move closer to the enchanting table.", NamedTextColor.RED))
            return
        }
        val cost = tome.tier ?: return
        val inventory = menu.inventory
        val blank = inventory.getItem(BLANK_SLOT)?.takeIf(::isBlankTome)
        val lapis = inventory.getItem(LAPIS_SLOT)
        when {
            blank == null -> player.sendActionBar(label("Insert a Blank Tome.", NamedTextColor.YELLOW))
            lapis == null || lapis.type != Material.LAPIS_LAZULI || lapis.amount < cost ->
                player.sendActionBar(label("Insert at least $cost lapis.", NamedTextColor.YELLOW))
            player.level < cost -> player.sendActionBar(label("You need $cost levels.", NamedTextColor.YELLOW))
            else -> {
                val result = tome.createBook()
                if (result.isEmpty) return
                inventory.setItem(BLANK_SLOT, remainder(blank, 1))
                inventory.setItem(LAPIS_SLOT, remainder(lapis, cost))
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

    private fun isBlankTome(item: ItemStack?): Boolean =
        item != null && !item.isEmpty && item.type == Material.BOOK && item.getItemNameFromData() == Item.BLANK_TOME.name

    private fun celebrate(player: Player, block: Block) {
        val location = block.location.toCenterLocation()
        block.world.spawnParticle(Particle.CRIT, location, 75, 0.5, 0.5, 0.5)
        block.world.spawnParticle(Particle.HAPPY_VILLAGER, location, 35, 0.5, 0.5, 0.5)
        block.world.playSound(location, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 2.5F, 0.9F)
        block.world.playSound(location, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2.5F, 1.3F)
        val advancement = player.server.getAdvancement(advancementKey) ?: return
        player.getAdvancementProgress(advancement).awardCriteria("requirement")
    }

    private fun label(text: String, color: NamedTextColor): Component =
        Component.text(text, color).decoration(TextDecoration.ITALIC, false)

    private fun icon(material: Material, title: String, color: NamedTextColor, vararg lines: String): ItemStack =
        ItemStack(material).apply {
            editMeta {
                it.displayName(label(title, color))
                it.lore(lines.map { line -> label(line, NamedTextColor.GRAY) })
            }
        }

    private class Menu(val block: Block) : InventoryHolder {
        private val menu = Odyssey.instance.server.createInventory(this, 36, label("Tome Enchanting", NamedTextColor.DARK_PURPLE))

        init {
            val border = ItemStack(Material.PURPLE_STAINED_GLASS_PANE).apply {
                editMeta {
                    it.displayName(Component.space())
                    it.isHideTooltip = true
                }
            }
            for (slot in listOf(0, 8, 9, 17, 18, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35)) menu.setItem(slot, border)
            menu.setItem(1, icon(Material.BOOK, "Blank Tome", NamedTextColor.LIGHT_PURPLE, "Put a Blank Tome in the slot below."))
            menu.setItem(28, icon(Material.LAPIS_LAZULI, "Lapis Lazuli", NamedTextColor.BLUE, "Put lapis in the slot above."))
            for ((index, tier) in listOf(2 to 1, 4 to 2, 6 to 3)) {
                menu.setItem(index, icon(Material.AMETHYST_SHARD, "Tier $tier", NamedTextColor.LIGHT_PURPLE))
            }
            for ((slot, tome) in offerSlots) {
                val tier = requireNotNull(tome.tier)
                val book = tome.createBook()
                book.editMeta {
                    it.lore(listOf(
                        label(tome.description, NamedTextColor.GRAY),
                        label("$tier lapis ? $tier XP level" + if (tier == 1) "" else "s", NamedTextColor.AQUA),
                    ))
                }
                menu.setItem(slot, book)
            }
        }

        override fun getInventory(): Inventory = menu

        fun returnInputs(player: Player) {
            for (slot in listOf(BLANK_SLOT, LAPIS_SLOT)) {
                val stack = menu.getItem(slot)?.takeUnless { it.isEmpty } ?: continue
                menu.setItem(slot, null)
                player.inventory.addItem(stack).values.forEach { player.world.dropItemNaturally(player.location, it) }
            }
        }
    }
}
