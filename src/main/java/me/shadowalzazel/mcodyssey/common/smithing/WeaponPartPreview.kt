package me.shadowalzazel.mcodyssey.common.smithing

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.type.DialogType
import me.shadowalzazel.mcodyssey.Odyssey
import net.kyori.adventure.text.Component
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.SmithItemEvent
import org.bukkit.inventory.ItemStack

internal object WeaponPartPreview {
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
            WeaponPartFolio.heading(),
            WeaponPartFolio.line(before.effectiveName()),
            WeaponPartFolio.line(Component.text("$part | $current to $proposed", WeaponPartFolio.gold)),
            WeaponPartFolio.item(before, "Current"),
            WeaponPartFolio.item(after, "After smithing", WeaponPartFolio.gold),
            WeaponPartFolio.line(Component.text("Left-click the result at the table to apply.", WeaponPartFolio.parchment)),
        )
        player.showDialog(Dialog.create { factory ->
            factory.empty()
                .base(
                    DialogBase.builder(Component.text("Weapon Part Preview", WeaponPartFolio.gold))
                        .pause(false)
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(body)
                        .build(),
                )
                .type(DialogType.notice(ActionButton.builder(Component.text("Back to smithing", WeaponPartFolio.gold)).build()))
        })
    }
}
