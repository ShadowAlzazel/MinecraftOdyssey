package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.util.DataTagManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

internal enum class TomeInput(val slot: Int, private val material: Material) : DataTagManager {
    BLANK(10, Material.BOOK),
    LAPIS(19, Material.LAPIS_LAZULI);

    fun accepts(item: ItemStack?): Boolean =
        item != null && !item.isEmpty && item.type == material &&
            (this != BLANK || item.getItemNameFromData() == Item.BLANK_TOME.name)
}

internal class TomeMenu(val block: Block) : InventoryHolder {
    private val menu = Odyssey.instance.server.createInventory(
        this, 36, label("Tome Enchanting", NamedTextColor.DARK_PURPLE),
    )
    private val offers = mutableMapOf<Int, TomeOffer>()

    init {
        val border = ItemStack(Material.PURPLE_STAINED_GLASS_PANE).apply {
            editMeta {
                it.displayName(Component.space())
                it.isHideTooltip = true
            }
        }
        for (slot in listOf(0, 8, 9, 17, 18, 26, 27, 29, 30, 31, 32, 33, 34, 35)) {
            menu.setItem(slot, border)
        }
        menu.setItem(1, icon(Material.BOOK, "Blank Tome", NamedTextColor.LIGHT_PURPLE, "Put a Blank Tome in the slot below."))
        menu.setItem(28, icon(Material.LAPIS_LAZULI, "Lapis Lazuli", NamedTextColor.BLUE, "Put lapis in the slot above."))

        for ((tier, choices) in TomeKind.tableOffers.groupBy { it.tier }) {
            val column = tier.number * 2 + 1
            menu.setItem(column, icon(Material.AMETHYST_SHARD, "Tier " + tier.name, NamedTextColor.LIGHT_PURPLE))
            val slots = listOf(column + 9, column + 18)
            check(choices.size <= slots.size) { "Tome tier " + tier.name + " has more offers than menu slots" }
            for ((slot, offer) in slots.zip(choices)) {
                offers[slot] = offer
                menu.setItem(slot, bookIcon(offer))
            }
        }
    }

    override fun getInventory(): Inventory = menu

    operator fun get(input: TomeInput): ItemStack? = menu.getItem(input.slot)?.takeUnless { it.isEmpty }

    operator fun set(input: TomeInput, stack: ItemStack?) = menu.setItem(input.slot, stack)

    fun offerAt(slot: Int): TomeOffer? = offers[slot]

    fun returnInputs(player: Player) {
        for (input in TomeInput.entries) {
            val stack = this[input] ?: continue
            this[input] = null
            player.inventory.addItem(stack).values.forEach { player.world.dropItemNaturally(player.location, it) }
        }
    }

    private fun bookIcon(offer: TomeOffer): ItemStack = offer.tome.createBook().apply {
        editMeta {
            it.lore(listOf(
                label(offer.tome.description, NamedTextColor.GRAY),
                label("${offer.cost} lapis and ${offer.cost} XP levels", NamedTextColor.AQUA),
            ))
        }
    }

    private fun icon(material: Material, title: String, color: NamedTextColor, detail: String? = null): ItemStack =
        ItemStack(material).apply {
            editMeta {
                it.displayName(label(title, color))
                detail?.let { line -> it.lore(listOf(label(line, NamedTextColor.GRAY))) }
            }
        }

    private fun label(text: String, color: NamedTextColor): Component =
        Component.text(text, color).decoration(TextDecoration.ITALIC, false)
}
