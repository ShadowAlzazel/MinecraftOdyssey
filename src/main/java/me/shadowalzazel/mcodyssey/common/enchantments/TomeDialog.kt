package me.shadowalzazel.mcodyssey.common.enchantments

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import java.time.Duration

internal object TomeArtwork {
    private val font = Key.key("odyssey", "tome_ui")
    val gold: TextColor = TextColor.color(0xF2D19B)

    fun glyph(translation: String): Component =
        Component.translatable(translation, "").font(font).color(NamedTextColor.WHITE)
}

internal object TomeDialog {
    private const val BODY_WIDTH = 186

    fun show(player: Player, offer: TomeOffer, blanks: Int, lapis: Int, confirm: (Player) -> Unit) {
        val book = offer.tome.createBook()
        val id = offer.tome.id.removePrefix("tome_of_")
        val title = Component.text("Tome of " + id.replaceFirstChar { it.uppercase() }, TomeArtwork.gold)
        val description = DialogBody.plainMessage(
            Component.text(offer.tome.description, NamedTextColor.GRAY), BODY_WIDTH - 20,
        )
        val costs = Component.text()
            .append(balance("Blank Tome", blanks, 1))
            .append(Component.newline())
            .append(balance("Lapis", lapis, offer.cost))
            .append(Component.newline())
            .append(balance("XP levels", player.level, offer.cost))
            .build()
        val button = ActionButton.builder(Component.text("Enchant Tome", NamedTextColor.GREEN))
            .width(90)
            .action(DialogAction.customClick({ _, audience ->
                if (audience is Player && audience.uniqueId == player.uniqueId) confirm(audience)
            }, ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(1)).build()))
            .build()
        val back = ActionButton.builder(Component.text("Back")).width(82).build()

        player.showDialog(Dialog.create { factory ->
            factory.empty()
                .base(
                    DialogBase.builder(title)
                        .canCloseWithEscape(true)
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(listOf(
                            DialogBody.plainMessage(TomeArtwork.glyph("odyssey.ui.tome.preview." + id), BODY_WIDTH),
                            DialogBody.item(book, description, false, true, 16, 16),
                            DialogBody.plainMessage(costs, BODY_WIDTH),
                        ))
                        .build(),
                )
                .type(DialogType.confirmation(button, back))
        })
    }

    private fun balance(label: String, available: Int, cost: Int): Component =
        Component.text(label + "  ", NamedTextColor.GRAY)
            .append(Component.text(cost.toString(), TomeArtwork.gold))
            .append(Component.text(
                " / " + available + " available",
                if (available >= cost) NamedTextColor.GREEN else NamedTextColor.RED,
            ))
}
