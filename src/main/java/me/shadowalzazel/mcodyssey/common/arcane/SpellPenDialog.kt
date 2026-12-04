package me.shadowalzazel.mcodyssey.common.arcane

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import me.shadowalzazel.mcodyssey.common.items.Item
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import java.time.Duration
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * The pen's writer. Runes in the pen's bundle are a read-only palette; the player assembles a
 * working sequence that is inscribed onto a spell scroll on save. Dialogs are static once
 * shown, so every edit rebuilds and re-sends the dialog from the per-player session.
 *
 * Layout constraints (https://minecraft.wiki/w/Dialog):
 *  - No item icon can live inside an action button. A `minecraft:item` body draws its
 *    description beside the icon and text supports click events, so [PaletteStyle.LIST] rows
 *    act as clickable rune icons.
 *  - Click callbacks run as run_command, which closes the dialog; the callback re-sends it, so
 *    LIST rows may blink. [PaletteStyle.GRID] buttons under KEEP_OPEN do not.
 *  - Body elements are one per row, so LIST is taller than GRID; [LIST_PER_PAGE] bounds it.
 */
@Suppress("UnstableApiUsage")
object SpellPenDialog : RuneDataManager {
    private enum class PaletteStyle {
        LIST,

        GRID
    }

    private val PALETTE_STYLE = PaletteStyle.LIST

    private const val LIST_PER_PAGE = 8

    private const val COLUMNS = 3

    private const val ROWS_PER_PAGE = 5

    /** Button width in pixels (vanilla allows 1..1024, default 150). */
    private const val BUTTON_WIDTH = 104

    private const val SPACER_WIDTH = 4

    private const val BODY_WIDTH = 340

    private const val MAX_SPELL_LENGTH = 64

    /**
     * Keep the dialog open between clicks instead of close→reopen. Vanilla only permits
     * `after_action: none` when `pause` is false, so both are set together.
     */
    private const val KEEP_OPEN = true

    /** Write the working draft back onto the pen after every edit, so Esc never loses work. */
    private const val SAVE_DRAFT_TO_PEN = true

    private const val CONSUME_BLANK_SCROLL = true

    private const val GRID_PER_PAGE = COLUMNS * ROWS_PER_PAGE
    private const val BLANK_SCROLL_ID = "scroll"

    private enum class Mode { ADD, REVIEW }

    private data class EditSession(
        val pen: ItemStack,
        val paletteRunes: List<ArcaneRune>,
        val paletteItems: List<ItemStack>,
        val paletteCounts: List<Int>,
        val sequence: MutableList<ArcaneRune> = mutableListOf(),
        var source: ArcaneSource = ArcaneSource.Magic,
        var page: Int = 0,
        var mode: Mode = Mode.ADD,
        var status: Component? = null
    ) {
        val perPage: Int
            get() = if (PALETTE_STYLE == PaletteStyle.LIST) LIST_PER_PAGE else GRID_PER_PAGE

        val pageCount: Int
            get() = if (paletteRunes.isEmpty()) 1 else (paletteRunes.size + perPage - 1) / perPage

        val pageRange: IntRange
            get() {
                val start = page * perPage
                return start until minOf(start + perPage, paletteRunes.size)
            }
    }

    private val sessions = ConcurrentHashMap<UUID, EditSession>()

    private val sourcePalette = listOf(
        ArcaneSource.Fire, ArcaneSource.Frost, ArcaneSource.Magic,
        ArcaneSource.Void, ArcaneSource.Radiant, ArcaneSource.Soul, ArcaneSource.Aero
    )

    internal fun open(player: Player, pen: ItemStack) {
        val contents = pen.getData(DataComponentTypes.BUNDLE_CONTENTS)?.contents() ?: emptyList()

        val runes = mutableListOf<ArcaneRune>()
        val items = mutableListOf<ItemStack>()
        val counts = mutableListOf<Int>()
        val indexByName = mutableMapOf<String, Int>()
        for (item in contents) {
            val rune = ArcaneRune.getRuneFromItem(item) ?: continue
            val existing = indexByName[rune.name]
            if (existing == null) {
                indexByName[rune.name] = runes.size
                runes.add(rune)
                items.add(item)
                counts.add(item.amount)
            } else {
                counts[existing] = counts[existing] + item.amount
            }
        }

        val session = EditSession(pen, runes, items, counts)
        readSpell(pen)?.let { (src, drafted) ->
            session.sequence.addAll(drafted.take(MAX_SPELL_LENGTH))
            if (src != null) session.source = src
        }
        sessions[player.uniqueId] = session
        show(player)
    }

    /** Call from your PlayerQuitEvent listener so sessions don't linger. */
    internal fun clearSession(uuid: UUID) {
        sessions.remove(uuid)
    }

    private fun show(player: Player) {
        val session = sessions[player.uniqueId] ?: return
        val dialog = Dialog.create { factory ->
            val base = DialogBase.builder(Component.text("Spell Writer", NamedTextColor.LIGHT_PURPLE))
                .externalTitle(Component.text("Spell Writer"))
                .canCloseWithEscape(true)
                .body(buildBody(player, session))
            if (KEEP_OPEN) {
                base.pause(false).afterAction(DialogBase.DialogAfterAction.NONE)
            }
            factory.empty()
                .base(base.build())
                .type(
                    DialogType.multiAction(buildButtons(player, session))
                        .columns(COLUMNS)
                        .exitAction(exitButton(player))
                        .build()
                )
        }
        player.showDialog(dialog)
    }

    private fun buildBody(player: Player, session: EditSession): List<DialogBody> {
        val body = mutableListOf<DialogBody>()

        val hint = when {
            session.paletteRunes.isEmpty() -> "This pen holds no runes. Put some in the bundle first."
            session.mode == Mode.REVIEW -> "Click a slot to remove that rune."
            PALETTE_STYLE == PaletteStyle.LIST -> "Click a rune below to add it to the end of the spell."
            else -> "Click a rune to add it to the end of the spell."
        }
        body.add(DialogBody.plainMessage(Component.text(hint, NamedTextColor.GRAY), BODY_WIDTH))

        body.add(
            DialogBody.plainMessage(
                Component.text()
                    .append(Component.text("Element ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(session.source.name, colorOf(session.source)))
                    .append(Component.text("   Length ", NamedTextColor.DARK_GRAY))
                    .append(
                        Component.text(
                            "${session.sequence.size}/$MAX_SPELL_LENGTH",
                            if (session.sequence.size >= MAX_SPELL_LENGTH) NamedTextColor.RED else NamedTextColor.WHITE
                        )
                    )
                    .build(),
                BODY_WIDTH
            )
        )

        val summary = if (session.sequence.isEmpty()) {
            Component.text("(empty spell)", NamedTextColor.DARK_GRAY)
        } else {
            Component.text(
                session.sequence
                    .mapIndexed { i, rune -> "${i + 1}. ${rune.displayName}" }
                    .joinToString("  \u2192  "),
                NamedTextColor.WHITE
            )
        }
        body.add(DialogBody.plainMessage(summary, BODY_WIDTH))

        if (session.mode == Mode.REVIEW) {
            body.addAll(reviewRows(player, session))
        } else if (PALETTE_STYLE == PaletteStyle.LIST) {
            body.addAll(paletteRows(player, session))
        }

        // Feedback. Chat is not readable while a dialog is open, so errors must live here.
        session.status?.let { body.add(DialogBody.plainMessage(it, BODY_WIDTH)) }

        return body
    }

    private fun paletteRows(player: Player, session: EditSession): List<DialogBody> {
        val rows = mutableListOf<DialogBody>()
        rows.add(DialogBody.plainMessage(Component.text("\u2014 Runes \u2014", NamedTextColor.DARK_GRAY), BODY_WIDTH))

        for (i in session.pageRange) {
            val rune = session.paletteRunes[i]
            val used = session.sequence.count { it.name == rune.name }
            val held = session.paletteCounts[i]

            val builder = Component.text()
                .append(Component.text("+ ", NamedTextColor.GREEN))
                .append(
                    Component.text(rune.displayName, NamedTextColor.WHITE)
                        .decorate(TextDecoration.UNDERLINED)
                )
                .append(Component.text("  x$held", NamedTextColor.DARK_GRAY))
            if (used > 0) builder.append(Component.text("   (in spell: $used)", NamedTextColor.GRAY))

            val label = builder.build().clickable(
                Component.text("Append ${rune.displayName} to the spell")
            ) { appendRune(player, session, rune) }

            rows.add(
                DialogBody.item(session.paletteItems[i])
                    .description(DialogBody.plainMessage(label, BODY_WIDTH - 40))
                    .showDecorations(true)
                    .showTooltip(true)
                    .build()
            )
        }
        return rows
    }

    private fun reviewRows(player: Player, session: EditSession): List<DialogBody> {
        val rows = mutableListOf<DialogBody>()
        if (session.sequence.isEmpty()) return rows
        rows.add(DialogBody.plainMessage(Component.text("\u2014 Slots \u2014", NamedTextColor.DARK_GRAY), BODY_WIDTH))

        session.sequence.forEachIndexed { index, rune ->
            val icon = iconFor(session, rune) ?: return@forEachIndexed
            val label = Component.text()
                .append(Component.text("${index + 1}. ", NamedTextColor.DARK_GRAY))
                .append(Component.text(rune.displayName, NamedTextColor.WHITE))
                .append(
                    Component.text("   \u2715 remove", NamedTextColor.RED)
                        .decorate(TextDecoration.UNDERLINED)
                )
                .build()
                .clickable(
                    Component.text("Remove ${rune.displayName} from slot ${index + 1}")
                ) { removeSlot(player, session, index) }

            rows.add(
                DialogBody.item(icon.asQuantity(1))
                    .description(DialogBody.plainMessage(label, BODY_WIDTH - 40))
                    .showDecorations(false)
                    .showTooltip(true)
                    .build()
            )
        }
        return rows
    }

    private fun buildButtons(player: Player, session: EditSession): List<ActionButton> {
        val buttons = mutableListOf<ActionButton>()

        if (session.mode == Mode.REVIEW) {
            if (PALETTE_STYLE == PaletteStyle.GRID) {
                session.sequence.forEachIndexed { index, rune ->
                    buttons.add(button("${index + 1} \u2715 ${rune.displayName}", "Remove from slot ${index + 1}") {
                        removeSlot(player, session, index)
                    })
                }
                buttons.spacerRow(player)
            }

            buttons.add(button("\u2190 Back", "Return to the rune palette") {
                session.mode = Mode.ADD
                session.status = null
                show(player)
            })
            buttons.add(clearButton(player, session))
            buttons.add(inscribeButton(player, session))
            return buttons
        }

        if (PALETTE_STYLE == PaletteStyle.GRID) {
            for (i in session.pageRange) {
                val rune = session.paletteRunes[i]
                val used = session.sequence.count { it.name == rune.name }
                val label = if (used > 0) "${rune.displayName} \u00D7$used" else rune.displayName
                buttons.add(
                    button(label, "Append ${rune.displayName}  (pen holds ${session.paletteCounts[i]})") {
                        appendRune(player, session, rune)
                    }
                )
            }
            buttons.padToGrid(player)
        }

        if (session.pageCount > 1) {
            buttons.add(button("\u25C0 Prev", "Previous page of runes") {
                session.page = (session.page - 1 + session.pageCount) % session.pageCount
                show(player)
            })
            buttons.add(button("Page ${session.page + 1}/${session.pageCount}", "Jump back to the first page") {
                session.page = 0
                show(player)
            })
            buttons.add(button("Next \u25B6", "Next page of runes") {
                session.page = (session.page + 1) % session.pageCount
                show(player)
            })
        }

        buttons.spacerRow(player)

        buttons.add(button("Element: ${session.source.name} \u25B8", "Cycle the spell's element") {
            val i = sourcePalette.indexOf(session.source)
            session.source = sourcePalette[(i + 1) % sourcePalette.size]
            session.status = null
            commit(player, session)
        })
        buttons.add(button("\u21A9 Undo", "Delete the final rune") {
            if (session.sequence.isNotEmpty()) session.sequence.removeAt(session.sequence.lastIndex)
            session.status = null
            commit(player, session)
        })
        buttons.add(button("\u270E Edit Slots", "Review the spell and remove individual runes") {
            if (session.sequence.isEmpty()) {
                session.status = Component.text("Nothing to edit yet.", NamedTextColor.RED)
            } else {
                session.mode = Mode.REVIEW
                session.status = null
            }
            show(player)
        })

        buttons.add(clearButton(player, session))
        buttons.add(inscribeButton(player, session))
        buttons.padToGrid(player)

        return buttons
    }

    private fun appendRune(player: Player, session: EditSession, rune: ArcaneRune) {
        if (session.sequence.size >= MAX_SPELL_LENGTH) {
            session.status = Component.text("Spell is full ($MAX_SPELL_LENGTH runes).", NamedTextColor.RED)
            show(player)
            return
        }
        session.sequence.add(rune)
        session.status = null
        commit(player, session)
    }

    private fun removeSlot(player: Player, session: EditSession, index: Int) {
        if (index in session.sequence.indices) session.sequence.removeAt(index)
        if (session.sequence.isEmpty()) session.mode = Mode.ADD
        session.status = null
        commit(player, session)
    }

    private fun clearButton(player: Player, session: EditSession): ActionButton =
        ActionButton.builder(Component.text("\u2715 Clear All", NamedTextColor.RED))
            .tooltip(Component.text("Empty the whole sequence"))
            .width(BUTTON_WIDTH)
            .action(
                callback {
                    if (session.sequence.isEmpty()) {
                        session.status = Component.text("Already empty.", NamedTextColor.GRAY)
                        show(player)
                    } else {
                        val cleared = session.sequence.size
                        session.sequence.clear()
                        session.mode = Mode.ADD
                        session.status = Component.text("Cleared $cleared runes.", NamedTextColor.GRAY)
                        commit(player, session)
                    }
                }
            )
            .build()

    private fun inscribeButton(player: Player, session: EditSession): ActionButton =
        ActionButton.builder(Component.text("\u2712 Inscribe", NamedTextColor.GREEN))
            .tooltip(Component.text("Write this spell onto the blank scroll in your other hand"))
            .width(BUTTON_WIDTH)
            .action(callback { inscribe(player, session) })
            .build()

    private fun exitButton(player: Player): ActionButton =
        ActionButton.builder(Component.text("Close"))
            .tooltip(Component.text("Close the writer — your draft stays on the pen"))
            .action(
                callback {
                    sessions[player.uniqueId]?.let { saveDraft(it) }
                    sessions.remove(player.uniqueId)
                    player.closeDialog()
                }
            )
            .build()

    private fun button(label: String, tooltip: String, onClick: () -> Unit): ActionButton =
        ActionButton.builder(Component.text(label))
            .tooltip(Component.text(tooltip))
            .width(BUTTON_WIDTH)
            .action(callback(onClick))
            .build()

    private fun MutableList<ActionButton>.padToGrid(player: Player) {
        while (size % COLUMNS != 0) add(filler(player, BUTTON_WIDTH))
    }

    private fun MutableList<ActionButton>.spacerRow(player: Player) {
        padToGrid(player)
        repeat(COLUMNS) { add(filler(player, SPACER_WIDTH)) }
    }

    private fun filler(player: Player, width: Int): ActionButton =
        ActionButton.builder(Component.text(" "))
            .width(width)
            .action(callback { show(player) })
            .build()

    private fun callback(onClick: () -> Unit): DialogAction =
        DialogAction.customClick({ _, audience -> if (audience is Player) onClick() }, clickOptions())

    private fun Component.clickable(tooltip: Component, onClick: () -> Unit): Component =
        this.hoverEvent(HoverEvent.showText(tooltip))
            .clickEvent(
                ClickEvent.callback({ audience -> if (audience is Player) onClick() }, clickOptions())
            )

    private fun clickOptions(): ClickCallback.Options =
        // The dialog is re-sent after every edit, but a row/button can legitimately be clicked more
        // than once, so single-use callbacks would go dead mid-session.
        ClickCallback.Options.builder()
            .uses(ClickCallback.UNLIMITED_USES)
            .lifetime(Duration.ofMinutes(15))
            .build()

    private fun commit(player: Player, session: EditSession) {
        saveDraft(session)
        show(player)
    }

    private fun saveDraft(session: EditSession) {
        if (!SAVE_DRAFT_TO_PEN) return
        storeSpell(session.pen, session.sequence, session.source)
    }

    private fun inscribe(player: Player, session: EditSession) {
        if (session.sequence.isEmpty()) {
            session.status = Component.text("Nothing to inscribe.", NamedTextColor.RED)
            show(player)
            return
        }

        val slot = findBlankScroll(player)
        if (slot == null) {
            session.status = Component.text(
                "Hold an empty scroll in your other hand to inscribe.", NamedTextColor.RED
            )
            show(player)
            return
        }

        if (CONSUME_BLANK_SCROLL) {
            val held = player.inventory.getItem(slot)
            val left = held.amount - 1
            player.inventory.setItem(slot, if (left > 0) held.asQuantity(left) else ItemStack.empty())
        }

        val writtenScroll = Item.SCROLL.newItemStack(1)
        storeSpell(writtenScroll, session.sequence, session.source)
        player.inventory.addItem(writtenScroll).values.forEach { overflow ->
            player.world.dropItem(player.location, overflow)
        }

        player.closeDialog()
        sessions.remove(player.uniqueId)
        player.sendMessage(
            Component.text(
                "Inscribed ${session.sequence.size} runes (${session.source.name}).",
                NamedTextColor.GREEN
            )
        )
    }

    private fun findBlankScroll(player: Player): EquipmentSlot? = when {
        player.inventory.itemInOffHand.getItemNameId() == BLANK_SCROLL_ID -> EquipmentSlot.OFF_HAND
        player.inventory.itemInMainHand.getItemNameId() == BLANK_SCROLL_ID -> EquipmentSlot.HAND
        else -> null
    }

    private fun iconFor(session: EditSession, rune: ArcaneRune): ItemStack? {
        val index = session.paletteRunes.indexOfFirst { it.name == rune.name }
        return if (index >= 0) session.paletteItems[index] else null
    }

    private fun colorOf(source: ArcaneSource): NamedTextColor = when (source) {
        ArcaneSource.Fire -> NamedTextColor.RED
        ArcaneSource.Frost -> NamedTextColor.AQUA
        ArcaneSource.Magic -> NamedTextColor.LIGHT_PURPLE
        ArcaneSource.Void -> NamedTextColor.DARK_PURPLE
        ArcaneSource.Radiant -> NamedTextColor.YELLOW
        ArcaneSource.Soul -> NamedTextColor.BLUE
        ArcaneSource.Aero -> NamedTextColor.WHITE
        else -> NamedTextColor.GRAY
    }
}