package me.shadowalzazel.mcodyssey.common.enchantments

import me.shadowalzazel.mcodyssey.common.items.Item
import org.bukkit.inventory.ItemStack

internal enum class TomeTier(val number: Int) {
    I(1), II(2), III(3);

    val cost: Int get() = number + 1
}

internal data class TomeOffer(val tome: TomeKind, val tier: TomeTier) {
    val cost: Int get() = tier.cost
}

internal enum class TomeKind(
    val id: String,
    private val tier: TomeTier?,
    val description: String,
    val smithing: TomeSmithingRule,
) {
    DISCHARGE(
        "tome_of_discharge", TomeTier.I, "Remove a random enchantment.",
        TomeSmithingRule(TomeEnchanting::tomeOfDischargeOnItem, TomeEnchanting::completeDischarge),
    ),
    PROMOTION(
        "tome_of_promotion", TomeTier.I, "Raise an enchantment by one level.",
        TomeSmithingRule(TomeEnchanting::tomeOfPromotionOnItem, TomeEnchanting::completePromotion),
    ),
    IMITATION(
        "tome_of_imitation", TomeTier.II, "Copy one enchantment from a book.",
        TomeSmithingRule(TomeEnchanting::tomeOfImitationOnItem, TomeEnchanting::completeImitation),
    ),
    EXPENDITURE(
        "tome_of_expenditure", TomeTier.II, "Sacrifice an item to recover an enchantment.",
        TomeSmithingRule(TomeEnchanting::previewExtractedBook),
    ),
    AVARICE(
        "tome_of_avarice", TomeTier.III, "Trade enchantments for experience.",
        TomeSmithingRule(TomeEnchanting::tomeOfAvariceOnItem, TomeEnchanting::completeAvarice),
    ),
    HARMONY(
        "tome_of_harmony", TomeTier.III, "Repair durability and reset prior work.",
        TomeSmithingRule({ item, _ -> tomeOfHarmonyOnItem(item) }),
    ),
    EXTRACTION(
        "tome_of_extraction", null, "Move one enchantment onto a book.",
        TomeSmithingRule(TomeEnchanting::previewExtractedBook, TomeEnchanting::completeExtraction),
    ),
    REPLICATION(
        "tome_of_replication", null, "Copy an enchanted book.",
        TomeSmithingRule(TomeEnchanting::tomeOfReplicationOnItem, TomeEnchanting::completeReplication),
    );

    fun createBook(): ItemStack = Item.DataItem(id).newItemStack()

    companion object {
        private val byId = entries.associateBy { it.id }
        val tableOffers = entries.mapNotNull { tome -> tome.tier?.let { TomeOffer(tome, it) } }

        fun forId(id: String?) = byId[id]
    }
}
