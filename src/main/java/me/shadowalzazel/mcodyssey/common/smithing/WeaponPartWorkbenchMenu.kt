package me.shadowalzazel.mcodyssey.common.smithing

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.ui.ParchmentButton
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

internal class WeaponPartWorkbenchMenu(val table: Block, private val player: Player) : InventoryHolder {
    data class Weapon(val slot: Int, val stack: ItemStack)
    data class Offer(val patternId: String, val change: WeaponPartChange, val result: ItemStack)

    private val menu = Odyssey.instance.server.createInventory(this, 54, WeaponPartFolio.workbenchTitle())
    private val review by lazy {
        Odyssey.instance.server.createInventory(this, 54, WeaponPartFolio.reviewTitle())
    }
    var weapon: Weapon? = null
        private set
    var offer: Offer? = null
        private set
    private var part: String? = null
    private val parts = mutableMapOf<Int, String>()
    private val patterns = mutableMapOf<Int, String>()

    init {
        render()
    }

    override fun getInventory(): Inventory = menu

    fun partAt(slot: Int): String? = parts[slot]
    fun patternAt(slot: Int): String? = patterns[slot]

    fun selectWeapon(slot: Int, stack: ItemStack, preferredPart: String? = null) {
        val supported = WeaponPartCatalog.partsOf(stack)
        weapon = Weapon(slot, stack.clone())
        selectPart(preferredPart?.takeIf { it in supported } ?: supported.singleOrNull())
    }

    fun openReview(selected: Weapon, selection: Offer) {
        review.clear()
        review.setItem(REVIEW_BEFORE_SLOT, previewIcon(WeaponModelParts.largePreview(selected.stack), "Before"))
        review.setItem(REVIEW_AFTER_SLOT, previewIcon(WeaponModelParts.largePreview(selection.result), "After"))
        review.setItem(BACK_SLOT, control(ParchmentButton.BACK.icon(), "Back", "Return to the pattern picker."))
        review.setItem(CONFIRM_SLOT, control(
            ParchmentButton.APPLY.icon(), "Apply ${title(selection.change.pattern)} ${title(selection.change.part)}",
            "Uses one ${title(selection.change.pattern)} Pattern.",
        ))
        player.openInventory(review)
    }

    fun clearWeapon() {
        weapon = null
        selectPart(null)
    }

    fun selectPart(selected: String?) {
        part = selected
        offer = null
        render()
    }

    fun selectPattern(patternId: String) {
        val stack = weapon?.stack ?: return
        val selected = part ?: return
        val change = WeaponPartCatalog.change(stack, selected, patternId) ?: return
        offer = Offer(patternId, change, change.preview(stack))
        render()
    }

    private fun render() {
        menu.clear()
        parts.clear()
        patterns.clear()

        val stack = weapon?.stack
        val selected = offer
        menu.setItem(BEFORE_SLOT, stack?.let { previewIcon(it, "Current weapon") }
            ?: control(ItemStack(Material.IRON_SWORD), "Select a weapon", "Click an Odyssey weapon in your inventory below."))
        if (stack != null) renderParts(stack)
        if (stack != null) part?.let { renderPatterns(stack, it) }

        menu.setItem(AFTER_SLOT, selected?.let { previewIcon(it.result, "Preview") }
            ?: control(ItemStack(Material.PAPER), "Pattern preview", "Choose a part and a pattern to see the result."))
        val hint = when {
            stack == null -> "Click a weapon in your inventory below."
            part == null -> "Choose a part to customize."
            patterns.isEmpty() -> "Carry a pattern that changes the selected part."
            selected == null -> "Choose a pattern to preview."
            else -> "Open a larger preview and review the pattern cost."
        }
        menu.setItem(REVIEW_SLOT, control(
            (if (selected == null) ParchmentButton.REVIEW_DISABLED else ParchmentButton.REVIEW).icon(),
            if (selected == null) "Review" else "Review Pattern",
            hint,
        ))
    }

    private fun renderParts(stack: ItemStack) {
        val supported = WeaponPartCatalog.partsOf(stack)
        val strings = WeaponModelParts.strings(stack)
        for (button in PART_BUTTONS) {
            if (button.part !in supported) continue
            parts[button.slot] = button.part
            val current = WeaponPartChange.currentPart(button.part, strings)
            menu.setItem(button.slot, control(
                ItemStack(button.icon), title(button.part), "Current style: $current", part == button.part,
            ))
        }
    }

    private fun renderPatterns(stack: ItemStack, selected: String) {
        val carried = player.inventory.storageContents.mapNotNull { item ->
            val id = WeaponPartCatalog.patternId(item) ?: return@mapNotNull null
            id to requireNotNull(item)
        }.groupBy({ it.first }, { it.second }).toSortedMap()
        val eligible = carried.entries.filter { WeaponPartCatalog.change(stack, selected, it.key) != null }
        for ((slot, entry) in PATTERN_SLOTS.zip(eligible)) {
            val (id, stacks) = entry
            patterns[slot] = id
            val icon = stacks.first().asOne()
            icon.editMeta {
                it.lore(it.lore().orEmpty() + lore("Carried: ${stacks.sumOf(ItemStack::getAmount)}"))
                if (offer?.patternId == id) it.setEnchantmentGlintOverride(true)
            }
            menu.setItem(slot, icon)
        }
    }

    private fun previewIcon(stack: ItemStack, role: String): ItemStack = stack.asOne().apply {
        editMeta { it.lore(listOf(lore(role)) + it.lore().orEmpty()) }
    }

    private fun control(icon: ItemStack, name: String, hint: String, selected: Boolean = false): ItemStack =
        icon.apply {
            editMeta {
                it.displayName(Component.text(name, WeaponPartFolio.gold).decoration(TextDecoration.ITALIC, false))
                it.lore(listOf(lore(hint)))
                if (selected) it.setEnchantmentGlintOverride(true)
            }
        }

    private fun lore(text: String): Component =
        Component.text(text, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)

    private fun title(name: String): String = name.replace('_', ' ').replaceFirstChar { it.uppercase() }

    private data class PartButton(val part: String, val slot: Int, val icon: Material)

    companion object {
        const val REVIEW_SLOT = 46
        const val BACK_SLOT = 47
        const val CONFIRM_SLOT = 51
        private const val REVIEW_BEFORE_SLOT = 20
        private const val REVIEW_AFTER_SLOT = 24
        private const val BEFORE_SLOT = 10
        private const val AFTER_SLOT = 28
        private val PART_BUTTONS = listOf(
            PartButton("blade", 12, Material.IRON_SWORD),
            PartButton("hilt", 21, Material.TRIPWIRE_HOOK),
            PartButton("pommel", 30, Material.IRON_NUGGET),
            PartButton("handle", 39, Material.STICK),
        )
        private val PATTERN_SLOTS = listOf(15, 16, 17, 24, 25, 26, 33, 34, 35)
    }
}
