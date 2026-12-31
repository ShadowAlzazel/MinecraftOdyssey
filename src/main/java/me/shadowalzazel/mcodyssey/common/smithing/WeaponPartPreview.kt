package me.shadowalzazel.mcodyssey.common.smithing

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import me.shadowalzazel.mcodyssey.Odyssey
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.SmithItemEvent
import org.bukkit.inventory.ItemStack

internal object WeaponPartPreview {
    private const val BODY_WIDTH = 186
    private val font = Key.key("odyssey", "weapon_parts")
    private val gold = TextColor.color(0xF2D19B)
    private val parchment = TextColor.color(0xE7D6BE)

    fun openIfRequested(event: SmithItemEvent): Boolean {
        if (event.click != ClickType.RIGHT || !event.cursor.isEmpty) return false
        val change = WeaponPartChange.fromInventory(event.inventory) ?: return false
        val player = event.whoClicked as? Player ?: return false
        val before = event.inventory.inputEquipment?.asOne() ?: return false
        val after = event.inventory.result?.takeUnless { it.isEmpty }?.asOne() ?: return false
        if (WeaponModelParts.strings(after).getOrNull(change.index) != change.model) return false

        event.isCancelled = true
        val view = event.view
        player.scheduler.run(Odyssey.instance, {
            if (player.openInventory != view || WeaponPartChange.fromInventory(event.inventory) != change ||
                event.inventory.inputEquipment?.isSimilar(before) != true ||
                event.inventory.result?.isSimilar(after) != true
            ) return@run

            show(player, change, before, after)
        }, null)
        return true
    }

    private fun show(player: Player, change: WeaponPartChange, before: ItemStack, after: ItemStack) {
        val part = change.part.replaceFirstChar { it.uppercase() }
        val current = change.currentPart(WeaponModelParts.strings(before))
        val proposed = change.currentPart(WeaponModelParts.strings(after))
        val body = listOf(
            DialogBody.plainMessage(
                Component.translatable("odyssey.ui.weapon_parts.folio", "").font(font).color(NamedTextColor.WHITE),
                BODY_WIDTH,
            ),
            DialogBody.plainMessage(before.effectiveName(), BODY_WIDTH),
            DialogBody.plainMessage(Component.text(part + " | " + current + " to " + proposed, gold), BODY_WIDTH),
            sample(before, "Current", parchment),
            sample(after, "After smithing", gold),
            DialogBody.plainMessage(Component.text("Left-click the result at the table to apply.", parchment), BODY_WIDTH),
        )
        player.showDialog(Dialog.create { factory ->
            factory.empty()
                .base(
                    DialogBase.builder(Component.text("Weapon Part Preview", gold))
                        .pause(false)
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(body)
                        .build(),
                )
                .type(DialogType.notice(ActionButton.builder(Component.text("Back to smithing", gold)).build()))
        })
    }

    private fun sample(item: ItemStack, label: String, color: TextColor): DialogBody = DialogBody.item(
        item, DialogBody.plainMessage(Component.text(label, color), BODY_WIDTH - 20), false, true, 16, 16,
    )
}
