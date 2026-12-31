package me.shadowalzazel.mcodyssey.common.enchantments

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.time.Duration

internal object TomeArtwork {
    private val font = Key.key("odyssey", "tome_ui")
    val gold: TextColor = TextColor.color(0xF2D19B)

    fun glyph(translation: String): Component =
        Component.translatable(translation, "").font(font).color(NamedTextColor.WHITE)
}

internal object TomeDialog {
    private const val BODY_WIDTH = 186

    private val parchment = TextColor.color(0xE0D3E7)
    private val muted = TextColor.color(0xB3A3BF)
    private val rose = TextColor.color(0xF09CA6)

    fun show(player: Player, offer: TomeOffer, blanks: Int, lapis: Int, confirm: (Player) -> Unit) {
        val costs = listOf(
            Cost("Blank Tome", 1, blanks),
            Cost("Lapis", offer.cost, lapis),
            Cost("XP levels", offer.cost, player.level),
        )
        val body = buildList {
            addAll(tomePreview(offer.tome))
            add(DialogBody.plainMessage(priceLine(costs), BODY_WIDTH))
            val shortages = costs.filter { it.shortfall > 0 }
            if (shortages.isNotEmpty()) {
                val summary = shortages.joinToString(", ") { "${it.shortfall} ${it.label}" }
                add(DialogBody.plainMessage(Component.text("Still needed: " + summary, rose), BODY_WIDTH))
            }
        }
        confirmDialog(player, tomeTitle(offer.tome), body, "Enchant Tome", confirm)
    }

    fun showSmithing(
        player: Player, tome: TomeKind, target: ItemStack, result: ItemStack, confirm: (Player) -> Unit,
    ) {
        val costs = listOf(Cost("Tome", 1, 1), Cost("Lapis", 1, 1))
        val body = tomePreview(tome) + listOf(
            comparisonItem(target, "Before", muted),
            comparisonItem(result, "After", TomeArtwork.gold),
            DialogBody.plainMessage(priceLine(costs), BODY_WIDTH),
        )
        confirmDialog(player, tomeTitle(tome), body, "Apply Tome", confirm)
    }

    private fun tomeTitle(tome: TomeKind): Component =
        Component.text("Tome of " + tomeName(tome).replaceFirstChar { it.uppercase() }, TomeArtwork.gold)

    private fun tomePreview(tome: TomeKind): List<DialogBody> = listOf(
        DialogBody.plainMessage(TomeArtwork.glyph("odyssey.ui.tome.preview." + tomeName(tome)), BODY_WIDTH),
        DialogBody.plainMessage(Component.text(tome.description, parchment), BODY_WIDTH),
    )

    private fun tomeName(tome: TomeKind): String = tome.id.removePrefix("tome_of_")

    private fun comparisonItem(item: ItemStack, label: String, color: TextColor): DialogBody = DialogBody.item(
        item.clone(), DialogBody.plainMessage(Component.text(label, color), BODY_WIDTH - 20),
        false, true, 16, 16,
    )

    private fun confirmDialog(
        player: Player, title: Component, body: List<DialogBody>, action: String, confirm: (Player) -> Unit,
    ) {
        val button = ActionButton.builder(Component.text(action, TomeArtwork.gold))
            .width(96)
            .action(DialogAction.customClick({ _, audience ->
                if (audience is Player && audience.uniqueId == player.uniqueId) confirm(audience)
            }, ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(1)).build()))
            .build()
        val back = ActionButton.builder(Component.text("Back", parchment)).width(80).build()

        player.showDialog(Dialog.create { factory ->
            factory.empty()
                .base(
                    DialogBase.builder(title)
                        .canCloseWithEscape(true)
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(body)
                        .build(),
                )
                .type(DialogType.confirmation(button, back))
        })
    }

    private fun priceLine(costs: List<Cost>): Component = Component.join(
        JoinConfiguration.separator(Component.text("  |  ", muted)),
        costs.map { cost ->
            Component.text("${cost.required} ${cost.label}", if (cost.shortfall == 0) TomeArtwork.gold else rose)
        },
    )

    private data class Cost(val label: String, val required: Int, val available: Int) {
        val shortfall: Int get() = (required - available).coerceAtLeast(0)
    }
}
