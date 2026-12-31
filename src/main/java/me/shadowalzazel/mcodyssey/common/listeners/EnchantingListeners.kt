package me.shadowalzazel.mcodyssey.common.listeners

import com.destroystokyo.paper.event.inventory.PrepareResultEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import me.shadowalzazel.mcodyssey.common.enchantments.TomeEnchanting
import me.shadowalzazel.mcodyssey.common.enchantments.TomeKind
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.enchantment.EnchantItemEvent
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.PrepareAnvilEvent
import org.bukkit.event.inventory.PrepareSmithingEvent
import org.bukkit.event.inventory.SmithItemEvent
import org.bukkit.inventory.GrindstoneInventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import java.util.*

@Suppress("UnstableApiUsage")
object EnchantingListeners : Listener, TomeEnchanting, RegistryTagManager {
    @EventHandler
    fun anvilHandler(event: PrepareAnvilEvent) {
        val first = event.inventory.firstItem ?: return
        val second = event.inventory.secondItem
        val result = event.result ?: return
        val anvilView = event.view

        // Cost is recomputed from scratch every time and never reads the vanilla prior-work penalty.
        // That, plus zeroing REPAIR_COST below, is what removes the exponential stacking mechanic.

        val firstEnchantments = first.readEnchants()
        val resultEnchantments = result.readEnchants()

        var addedPoints = 0
        for ((ench, lvl) in resultEnchantments) {
            val oldLvl = firstEnchantments[ench] ?: 0
            if (lvl > oldLvl) {
                val newCost = getEnchantabilityCost(ench to lvl)
                val oldCost = if (oldLvl > 0) getEnchantabilityCost(ench to oldLvl) else 0
                addedPoints += newCost - oldCost
            }
        }

        val rawCost = when {
            second == null   -> 1
            addedPoints > 0  -> addedPoints
            else             -> resultEnchantments.size + 1
        }
        val cost = rawCost.coerceAtLeast(1)

        anvilView.repairCost = cost
        anvilView.maximumRepairCost = 50
        result.setData(DataComponentTypes.REPAIR_COST, 0)          // never escalate on next use

        val usedPoints = result.getUsedEnchantabilityPoints()
        val maxPoints = result.getMaxEnchantabilityPoints()
        if (usedPoints > maxPoints && result.type != Material.ENCHANTED_BOOK) {
            event.result = null
            event.viewers.forEach { it.sendBarMessage("The item is maxed out on enchantability points.") }
            return
        }

        result.updateToolTip()
        event.result = result
    }


    @EventHandler
    fun grindstoneHandler(event: PrepareResultEvent) {
        if (event.inventory !is GrindstoneInventory) return
        val inventory: GrindstoneInventory = event.inventory as GrindstoneInventory
        if (inventory.result == null) return
        val result = inventory.result ?: return
        if (event.result?.type == Material.BOOK) {
            inventory.result = ItemStack(Material.BOOK)
            event.result = ItemStack(Material.BOOK)
        } else {
            val newItem = result.clone().also {
                it.updateToolTip(forceUpdate = true)
            }
            inventory.result = newItem
            event.result = newItem
        }
    }


    @EventHandler(priority = EventPriority.HIGH)
    fun smithingEnchantHandler(event: PrepareSmithingEvent) {
        val inventory = event.inventory
        val tome = TomeKind.forSmithing(inventory) ?: return
        val equipment = inventory.inputEquipment
        event.result = if (inventory.inputMineral?.type == Material.LAPIS_LAZULI &&
            equipment != null && equipment.type != Material.BOOK
        ) {
            tome.preview(this, equipment.asOne(), event.viewers)?.also { it.updateToolTip() }
        } else null
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun smithingEnchantDoneHandler(event: SmithItemEvent) {
        if (event.action == InventoryAction.NOTHING) return
        val inventory = event.inventory
        if (inventory.inputMineral?.type != Material.LAPIS_LAZULI) return
        val tome = TomeKind.forSmithing(inventory) ?: return
        val complete = tome.afterTake ?: return
        val result = inventory.result?.takeUnless { it.isEmpty }?.clone() ?: return
        val equipment = inventory.inputEquipment?.asOne() ?: return
        val template = inventory.inputTemplate?.clone() ?: return
        val player = event.whoClicked as? Player ?: return
        if (event.action == InventoryAction.MOVE_TO_OTHER_INVENTORY && player.inventory.storageContents.none {
                it == null || it.isEmpty || (it.isSimilar(result) && it.amount + result.amount <= it.maxStackSize)
            }) return

        // Paper emits SmithItemEvent before vanilla takes the result and shrinks the inputs.
        player.scheduler.run(Odyssey.instance, {
            if (event.isCancelled) return@run
            val remaining = inventory.inputTemplate
            if (remaining == null || remaining.isEmpty ||
                (remaining.isSimilar(template) && remaining.amount < template.amount)
            ) complete(this, equipment, result, player)
        }, null)
    }

    @EventHandler(ignoreCancelled = true)
    fun enchantingTableHandler(event: EnchantItemEvent) {
        when (event.item.type) {
            Material.BOOK -> {
                enchantingBookHandler(event)
            }
            else -> {
                enchantingItemHandler(event)
            }
        }
    }

    private fun enchantingBookHandler(event: EnchantItemEvent) {
        val itemID = event.item.getItemNameFromData()
        when (itemID) {
            "arcane_book" -> {
                arcaneBookHandler(event)
            }
            else -> {
            }
        }
    }

    private fun arcaneBookHandler(event: EnchantItemEvent) {
        addChiseledBookshelfBonus(event)
        val book = event.item
        val newEnchants = event.enchantsToAdd
        val hint = event.enchantmentHint
        val tableCost = event.expLevelCost
        val arcaneBonusEnchants = (book.clone().enchantWithLevels(tableCost, false, Random()).itemMeta as EnchantmentStorageMeta).storedEnchants
        for (enchant in arcaneBonusEnchants) {
            if (enchant.key.conflictsWith(hint)) continue
            if (enchant.key == hint) continue
            newEnchants[enchant.key] = enchant.value
        }
        book.updateToolTip()
        event.item = book
    }

    private fun enchantingItemHandler(event: EnchantItemEvent) {
        addChiseledBookshelfBonus(event)
        val item = event.item
        val newEnchants = event.enchantsToAdd
        item.updateToolTip()
        event.item = item
    }

    private fun addChiseledBookshelfBonus(event: EnchantItemEvent) {
        val shelfEnchantsMap = mutableMapOf<Enchantment, Int>()
        val ringList = listOf(
            Pair(2, -1), Pair(2, 0), Pair(2, 1),
            Pair(-2, -1), Pair(-2, 0), Pair(-2, 1),
            Pair(-1, 2), Pair(0, 2), Pair(1, 2),
            Pair(-1, -2), Pair(0, -2), Pair(1, -2),
        )
        for (pair in ringList) {
            val block = event.enchantBlock.location.clone().toCenterLocation().add(pair.first.toDouble(), 1.0, pair.second.toDouble()).block
            if (block.type != Material.CHISELED_BOOKSHELF) continue
            val shelfData = block.blockData
            val blockState = block.state
            if (shelfData !is org.bukkit.block.data.type.ChiseledBookshelf) continue
            if (blockState !is org.bukkit.block.ChiseledBookshelf) continue
            for (book in blockState.inventory.storageContents) {
                if (book == null) continue
                if (!book.hasItemMeta()) continue
                if (book.itemMeta !is EnchantmentStorageMeta) continue
                val bookMeta = book.itemMeta as EnchantmentStorageMeta
                if (bookMeta.storedEnchants.isEmpty()) continue
                bookMeta.storedEnchants.forEach {
                    val enchantWeight = it.key.weight
                    if (it.key !in shelfEnchantsMap) {
                        shelfEnchantsMap[it.key] = enchantWeight
                    }
                    else {
                        shelfEnchantsMap[it.key] = shelfEnchantsMap[it.key]!! + enchantWeight
                    }
                }
            }
        }
        if (shelfEnchantsMap.isEmpty()) return

        val bonusEnchants = mutableMapOf<Enchantment, Int>()
        for (shelfEnchants in shelfEnchantsMap) {
            if (shelfEnchants.value >= (1..100).random()) {
                val enchantment = shelfEnchants.key
                val level = enchantment.maxLevel
                bonusEnchants[shelfEnchants.key] = level
            }
        }

        for (enchant in bonusEnchants) {
            if (enchant.key !in event.enchantsToAdd.keys) {
                event.enchantsToAdd[enchant.key] = enchant.value
            }
        }
    }

    private fun scrollItemEnchanting(item: ItemStack, scroll: ItemStack) {
        val enchantments = scroll.readEnchants()
        if (enchantments.isEmpty()) return
        for (e in enchantments) {
        }
    }

    private fun LivingEntity.sendBarMessage(reason: String, color: TextColor = CustomColors.ENCHANT.color) {
        this.sendActionBar(
            Component.text(
                reason,
                color
            )
        )
    }

}
