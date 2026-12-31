package me.shadowalzazel.mcodyssey.common.smithing

import io.papermc.paper.registry.data.dialog.body.DialogBody
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.inventory.ItemStack

internal object WeaponPartFolio {
    private const val BODY_WIDTH = 186
    private val font = Key.key("odyssey", "weapon_parts")
    val gold: TextColor = TextColor.color(0xF2D19B)
    val parchment: TextColor = TextColor.color(0xE7D6BE)

    fun workbenchTitle(): Component = inventoryTitle("workbench", "Weapon Part Workbench")

    fun reviewTitle(): Component = inventoryTitle("review", "Review Weapon Pattern")

    private fun inventoryTitle(glyph: String, title: String): Component = Component.empty()
        .append(Component.translatable("odyssey.ui.weapon_parts.$glyph", "").font(font).color(NamedTextColor.WHITE))
        .append(Component.text(title, TextColor.color(0x4B2E1F)))

    fun heading(): DialogBody =
        line(Component.translatable("odyssey.ui.weapon_parts.folio", "").font(font).color(NamedTextColor.WHITE))

    fun line(text: Component): DialogBody = DialogBody.plainMessage(text, BODY_WIDTH)

    fun item(stack: ItemStack, label: String, color: TextColor = parchment): DialogBody = DialogBody.item(
        stack, DialogBody.plainMessage(Component.text(label, color), BODY_WIDTH - 20), false, true, 16, 16,
    )
}
