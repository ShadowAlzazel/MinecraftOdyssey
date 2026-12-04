package me.shadowalzazel.mcodyssey.common.listeners

import com.destroystokyo.paper.event.inventory.PrepareResultEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import me.shadowalzazel.mcodyssey.common.enchantments.TomeEnchanting
import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.LivingEntity
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.enchantment.EnchantItemEvent
import org.bukkit.event.inventory.PrepareAnvilEvent
import org.bukkit.event.inventory.PrepareSmithingEvent
import org.bukkit.event.inventory.SmithItemEvent
import org.bukkit.inventory.EnchantingInventory
import org.bukkit.inventory.GrindstoneInventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import org.bukkit.inventory.meta.Repairable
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
        val recipe = event.inventory.recipe ?: return
        val mineral = event.inventory.inputMineral ?: return
        val equipment = event.inventory.inputEquipment ?: return
        val template = event.inventory.inputTemplate ?: return
        val templateId = template.getItemNameFromData() ?: return
        if (recipe.result.type != Material.ENCHANTED_BOOK) return
        if (event.result?.type == Material.ENCHANTED_BOOK) {
            event.result = ItemStack(Material.AIR)
        }
        val hasLapis = (mineral.type == Material.LAPIS_LAZULI)
        val hasEquipment = equipment.type != Material.ENCHANTED_BOOK && equipment.type != Material.BOOK
        val hasBook = equipment.type == Material.ENCHANTED_BOOK
        val hasItem = hasBook || hasEquipment
        if (hasLapis && hasItem) {
            val result = when(templateId) {
                "tome_of_avarice" -> tomeOfAvariceOnItem(equipment.clone(), event.viewers)
                "tome_of_discharge" -> tomeOfDischargeOnItem(equipment.clone(), event.viewers)
                "tome_of_expenditure" -> tomeOfExpenditureOnItem(equipment.clone(), event.viewers)
                "tome_of_harmony" -> tomeOfHarmonyOnItem(equipment.clone())
                "tome_of_promotion" -> tomeOfPromotionOnItem(equipment.clone(), event.viewers)
                "tome_of_imitation" -> tomeOfImitationOnItem(equipment.clone(), event.viewers)
                "tome_of_replication" -> tomeOfReplicationOnItem(equipment.clone(), event.viewers)
                "tome_of_extraction" -> tomeOfExtractionOnItem(equipment.clone(), event.viewers)
                else -> {
                    null
                }
            }
            result?.updateToolTip()
            event.result = result ?: ItemStack(Material.AIR)
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun smithingEnchantDoneHandler(event: SmithItemEvent) {
        val smithingInventory = event.inventory
        val result = smithingInventory.result ?: return
        val template = smithingInventory.inputTemplate ?: return
        val mineral = smithingInventory.inputMineral ?: return
        val equipment = smithingInventory.inputEquipment ?: return
        val player = event.whoClicked

        val hasLapis = (mineral.type == Material.LAPIS_LAZULI)
        val isTome = (template.type == Material.ENCHANTED_BOOK)
        if (hasLapis && isTome) {
            when(template.getItemNameId()) {
                "tome_of_avarice" -> {
                    tomeOfAvaricePostEffect(equipment, event.viewers)
                }
                "tome_of_imitation" -> {
                    val overflow = player.inventory.addItem(equipment.clone())
                    if (overflow.isNotEmpty()) {
                        player.world.dropItem(player.location, overflow[0]!!)
                    }
                }
                "tome_of_replication" -> {
                    val overflow = player.inventory.addItem(equipment.clone())
                    if (overflow.isNotEmpty()) {
                        player.world.dropItem(player.location, overflow[0]!!)
                    }
                }
                "tome_of_extraction" -> {
                    val extractionItem = tomeOfExtractionPostEffect(equipment, result, event.viewers) ?: return
                    val overflow = player.inventory.addItem(extractionItem)
                    if (overflow.isNotEmpty()) {
                        player.world.dropItem(player.location, overflow[0]!!)
                    }
                }
            }
        }


    }


    @EventHandler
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
            "blank_tome" -> {
                enchantingTomeHandler(event)
            }
            else -> {
            }
        }
    }

    private fun enchantingTomeHandler(event: EnchantItemEvent) {
        val randomTome: Item
        val tierCost: Int
        when (event.whichButton()) {
            0 -> {
                tierCost = 1
                randomTome = listOf(Item.TOME_OF_DISCHARGE, Item.TOME_OF_PROMOTION).random()
            }
            1 -> {
                tierCost = 2
                randomTome = listOf(Item.TOME_OF_IMITATION, Item.TOME_OF_EXPENDITURE).random()
            }
            2 -> {
                tierCost = 3
                randomTome = listOf(Item.TOME_OF_AVARICE, Item.TOME_OF_HARMONY).random()
            }
            else -> {
                tierCost = 0
                randomTome = listOf(Item.TOME_OF_HARMONY).random()
            }
        }
        with(event.enchantBlock.world) {
            val enchantLocation = event.enchantBlock.location.clone().toCenterLocation()
            spawnParticle(Particle.CRIT, enchantLocation, 75, 0.5, 0.5, 0.5)
            spawnParticle(Particle.HAPPY_VILLAGER, enchantLocation, 35, 0.5, 0.5, 0.5)
            playSound(enchantLocation, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 2.5F, 0.9F)
            playSound(enchantLocation, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2.5F, 1.3F)
        }
        val advancement = event.enchanter.server.getAdvancement(NamespacedKey.fromString("odyssey:odyssey/enchant_a_tome")!!)
        if (advancement != null) {
            event.enchanter.getAdvancementProgress(advancement).awardCriteria("requirement")
        }
        (event.inventory as EnchantingInventory).item = randomTome.newItemStack(1)
        event.enchanter.level -= minOf(tierCost, event.enchanter.level)
        event.isCancelled = true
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