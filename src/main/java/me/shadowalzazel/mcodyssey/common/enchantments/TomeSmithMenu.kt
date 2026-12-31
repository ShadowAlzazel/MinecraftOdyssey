package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

internal enum class TomeSmithInput(override val slot: Int) : TomeStationInput {
    TOME(10), TARGET(12), LAPIS(14);

    override fun accepts(item: ItemStack?): Boolean {
        if (item == null || item.isEmpty) return false
        return when (this) {
            TOME -> TomeSmithing.kindOf(item) != null
            TARGET -> TomeSmithing.acceptsTarget(Odyssey.instance.server, item)
            LAPIS -> item.type == Material.LAPIS_LAZULI
        }
    }
}

internal class TomeSmithPreview(
    val tome: TomeKind,
    val target: ItemStack,
    val result: ItemStack?,
) {
    fun matches(tome: TomeKind?, target: ItemStack?): Boolean =
        this.tome == tome && target != null && this.target.isSimilar(target)
}

internal class TomeSmithMenu(val block: Block) : InventoryHolder {
    private val menu = Odyssey.instance.server.createInventory(
        this, 36, Component.empty()
            .append(TomeArtwork.glyph("odyssey.ui.tome.smith_desk"))
            .append(Component.translatable("odyssey.ui.tome.smith.title", "").color(TomeArtwork.gold))
            .append(Component.translatable("odyssey.ui.tome.smith.fallback", "Tome Smithing").color(NamedTextColor.DARK_PURPLE)),
    )
    var preview: TomeSmithPreview? = null
        private set

    init {
        refresh()
    }

    override fun getInventory(): Inventory = menu

    operator fun get(input: TomeSmithInput): ItemStack? = menu.getItem(input.slot)?.takeUnless { it.isEmpty }

    operator fun set(input: TomeSmithInput, stack: ItemStack?) = menu.setItem(input.slot, stack)

    fun kind(): TomeKind? = TomeSmithing.kindOf(this[TomeSmithInput.TOME])

    fun returnInputs(player: Player) = TomeStationInputs.returnInputs(menu, TomeSmithInput.entries, player)

    fun refresh(newApplication: Boolean = false) {
        val tome = kind()
        val target = this[TomeSmithInput.TARGET]?.takeIf(TomeSmithInput.TARGET::accepts)
        if (tome == null || target == null) {
            preview = null
        } else if (newApplication || preview?.matches(tome, target) != true) {
            val original = target.asOne()
            preview = TomeSmithPreview(tome, original, TomeSmithing.preview(tome, original))
        }
        val result = preview?.result
        menu.setItem(RESULT_SLOT, result?.clone() ?: ItemStack(Material.GRAY_STAINED_GLASS_PANE).apply {
            editMeta {
                it.displayName(Component.text("Tome result", TomeArtwork.gold).decoration(TextDecoration.ITALIC, false))
                it.lore(listOf(Component.text(hint(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)))
            }
        })
    }

    fun hint(): String = when {
        kind() == null -> "Insert a finished tome."
        this[TomeSmithInput.TARGET] == null -> "Insert a supported tool, weapon, armor piece, or enchanted book."
        preview?.result == null -> "This tome has no valid result for that item."
        !TomeSmithInput.LAPIS.accepts(this[TomeSmithInput.LAPIS]) -> "Insert 1 lapis."
        else -> "Click the result to compare and apply."
    }

    companion object {
        const val RESULT_SLOT = 16
    }
}
