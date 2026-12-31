package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.Odyssey
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Server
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
import org.bukkit.inventory.SmithingTransformRecipe

internal class TomeSmithingRule(
    val preview: TomeEnchanting.(ItemStack, List<HumanEntity>) -> ItemStack?,
    val afterTake: (TomeEnchanting.(ItemStack, ItemStack, Player) -> Unit)? = null,
)

internal object TomeSmithing : Listener, TomeEnchanting {
    private val tomeRecipes = listOf("book_combining", "book_smithing").map { NamespacedKey("odyssey", it) }

    fun kindOf(stack: ItemStack?): TomeKind? {
        if (stack == null || stack.isEmpty || stack.type != Material.ENCHANTED_BOOK) return null
        return TomeKind.forId(stack.getItemNameFromData())
    }

    fun acceptsTarget(server: Server, input: ItemStack): Boolean = tomeRecipes.any { key ->
        (server.getRecipe(key) as? SmithingTransformRecipe)?.base?.test(input) == true
    }

    fun preview(tome: TomeKind, equipment: ItemStack, viewers: List<HumanEntity> = emptyList()): ItemStack? =
        tome.smithing.preview(this, equipment.asOne(), viewers)?.also { it.updateToolTip() }

    fun complete(tome: TomeKind, equipment: ItemStack, result: ItemStack, player: Player) {
        tome.smithing.afterTake?.invoke(this, equipment, result, player)
    }

    fun findTome(inventory: SmithingInventory): TomeKind? {
        val key = (inventory.recipe as? Keyed)?.key ?: return null
        return if (key in tomeRecipes) kindOf(inventory.inputTemplate) else null
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun prepare(event: PrepareSmithingEvent) {
        val inventory = event.inventory
        val tome = findTome(inventory) ?: return
        val equipment = inventory.inputEquipment
        event.result = if (inventory.inputMineral?.type == Material.LAPIS_LAZULI &&
            equipment != null && equipment.type != Material.BOOK
        ) {
            preview(tome, equipment, event.viewers)
        } else null
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun take(event: SmithItemEvent) {
        if (event.action == InventoryAction.NOTHING) return
        val inventory = event.inventory
        if (inventory.inputMineral?.type != Material.LAPIS_LAZULI) return
        val tome = findTome(inventory) ?: return
        if (tome.smithing.afterTake == null) return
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
            ) complete(tome, equipment, result, player)
        }, null)
    }

    private fun canShiftResult(player: Player, result: ItemStack): Boolean =
        player.inventory.storageContents.any { item ->
            item == null || item.isEmpty || (item.isSimilar(result) && item.amount + result.amount <= item.maxStackSize)
        }
}
