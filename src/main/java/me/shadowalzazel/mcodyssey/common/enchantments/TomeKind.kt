package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.util.DataTagManager
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.entity.HumanEntity
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.SmithingInventory

internal enum class TomeKind(
    val id: String,
    val tier: Int?,
    val description: String,
    val preview: TomeEnchanting.(ItemStack, List<HumanEntity>) -> ItemStack?,
    val afterTake: (TomeEnchanting.(ItemStack, ItemStack, Player) -> Unit)? = null,
) {
    DISCHARGE("tome_of_discharge", 1, "Remove a random enchantment.", TomeEnchanting::tomeOfDischargeOnItem, TomeEnchanting::completeDischarge),
    PROMOTION("tome_of_promotion", 1, "Raise an enchantment by one level.", TomeEnchanting::tomeOfPromotionOnItem, TomeEnchanting::completePromotion),
    IMITATION("tome_of_imitation", 2, "Copy one enchantment from a book.", TomeEnchanting::tomeOfImitationOnItem, TomeEnchanting::completeImitation),
    EXPENDITURE("tome_of_expenditure", 2, "Sacrifice an item to recover an enchantment.", TomeEnchanting::previewExtractedBook),
    AVARICE("tome_of_avarice", 3, "Trade enchantments for experience.", TomeEnchanting::tomeOfAvariceOnItem, TomeEnchanting::completeAvarice),
    HARMONY("tome_of_harmony", 3, "Repair durability and reset prior work.", { item, _ -> tomeOfHarmonyOnItem(item) }),
    EXTRACTION("tome_of_extraction", null, "Move one enchantment onto a book.", TomeEnchanting::previewExtractedBook, TomeEnchanting::completeExtraction),
    REPLICATION("tome_of_replication", null, "Copy an enchanted book.", TomeEnchanting::tomeOfReplicationOnItem, TomeEnchanting::completeReplication);

    fun createBook(): ItemStack = Item.DataItem(id).newItemStack()

    companion object : DataTagManager {
        private val byId = entries.associateBy { it.id }
        val tableChoices = entries.filter { it.tier != null }
        fun forId(id: String?) = byId[id]

        fun forSmithing(inventory: SmithingInventory): TomeKind? {
            val key = (inventory.recipe as? Keyed)?.key ?: return null
            if (key.namespace != "odyssey" || (key.key != "book_combining" && key.key != "book_smithing")) return null
            val template = inventory.inputTemplate?.takeIf { it.type == Material.ENCHANTED_BOOK } ?: return null
            return forId(template.getItemNameFromData())
        }
    }
}
