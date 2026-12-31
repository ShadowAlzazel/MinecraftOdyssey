package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.entity.HumanEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.PrepareSmithingEvent
import org.bukkit.event.inventory.SmithItemEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.SmithingInventory

internal class TomeSmithingRule(
    val preview: TomeEnchanting.(ItemStack, List<HumanEntity>) -> ItemStack?,
    val afterTake: (TomeEnchanting.(ItemStack, ItemStack, Player) -> Unit)? = null,
)

internal object TomeSmithing : Listener, TomeEnchanting {
    private val tomeRecipes = setOf("book_combining", "book_smithing")

    fun findTome(inventory: SmithingInventory): TomeKind? {
        val key = (inventory.recipe as? Keyed)?.key ?: return null
        if (key.namespace != "odyssey" || key.key !in tomeRecipes) return null
        val template = inventory.inputTemplate?.takeIf { it.type == Material.ENCHANTED_BOOK } ?: return null
        return TomeKind.forId(template.getItemNameFromData())
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun prepare(event: PrepareSmithingEvent) {
        val inventory = event.inventory
        val tome = findTome(inventory) ?: return
        val equipment = inventory.inputEquipment
        event.result = if (inventory.inputMineral?.type == Material.LAPIS_LAZULI &&
            equipment != null && equipment.type != Material.BOOK
        ) {
            tome.smithing.preview(this, equipment.asOne(), event.viewers)?.also { it.updateToolTip() }
        } else null
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun take(event: SmithItemEvent) {
        if (event.action == InventoryAction.NOTHING) return
        val inventory = event.inventory
        if (inventory.inputMineral?.type != Material.LAPIS_LAZULI) return
        val tome = findTome(inventory) ?: return
        val complete = tome.smithing.afterTake ?: return
        val result = inventory.result?.takeUnless { it.isEmpty }?.clone() ?: return
        val equipment = inventory.inputEquipment?.asOne() ?: return
        val template = inventory.inputTemplate?.clone() ?: return
        val player = event.whoClicked as? Player ?: return
        if (event.action == InventoryAction.MOVE_TO_OTHER_INVENTORY && !canShiftResult(player, result)) return

        // Paper emits SmithItemEvent before vanilla takes the result and shrinks the inputs.
        player.scheduler.run(Odyssey.instance, {
            if (event.isCancelled) return@run
            val remaining = inventory.inputTemplate
            if (remaining == null || remaining.isEmpty ||
                (remaining.isSimilar(template) && remaining.amount < template.amount)
            ) complete(this, equipment, result, player)
        }, null)
    }

    private fun canShiftResult(player: Player, result: ItemStack): Boolean =
        player.inventory.storageContents.any { item ->
            item == null || item.isEmpty || (item.isSimilar(result) && item.amount + result.amount <= item.maxStackSize)
        }
}
