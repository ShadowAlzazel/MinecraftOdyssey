package me.shadowalzazel.mcodyssey.common.ui

import io.papermc.paper.datacomponent.DataComponentTypes
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack

internal enum class ParchmentButton(model: String, private val material: Material) {
    BACK("back", Material.ARROW),
    REVIEW("review", Material.PAPER),
    REVIEW_DISABLED("review_disabled", Material.GRAY_DYE),
    APPLY("apply", Material.LIME_DYE);

    private val itemModel = NamespacedKey("odyssey", "ui/buttons/$model")

    fun icon(): ItemStack = ItemStack(material).apply {
        setData(DataComponentTypes.ITEM_MODEL, itemModel)
    }
}
