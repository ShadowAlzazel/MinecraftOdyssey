@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.PotionContents
import io.papermc.paper.datacomponent.item.TooltipDisplay
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.alchemy.utility.IngredientChoice
import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.common.ui.ParchmentButton
import me.shadowalzazel.mcodyssey.util.DataTagManager
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import kotlin.math.roundToInt

internal object CauldronGuide : Listener, DataTagManager {
    private const val TITLE = "Cauldron Codex"
    private val font = Key.key("odyssey", "cauldron_codex")
    private val ink = TextColor.color(0x493323)
    private val darkTeal = TextColor.color(0x28685A)

    private enum class Chapter(val title: String, val blend: ConcoctionBlend?) {
        POTIONS("Potions", null),
        NAMED("Named Concoctions", ConcoctionBlend.NAMED),
        CUSTOM("Custom Blends", ConcoctionBlend.CUSTOM),
    }

    private enum class Layout(val key: String) { INDEX("index"), CHAPTER("chapter"), DETAIL("detail") }

    private class Page(private val heading: Component, private val layout: Layout) : InventoryHolder {
        private lateinit var contents: Inventory
        private val icons = mutableMapOf<Int, ItemStack>()
        val links = mutableMapOf<Int, (Player) -> Unit>()
        override fun getInventory(): Inventory = contents

        fun showItem(slot: Int, item: ItemStack) {
            icons[slot] = item
        }

        fun link(slot: Int, item: ItemStack, action: (Player) -> Unit) {
            showItem(slot, item)
            links[slot] = action
        }

        fun open(player: Player) {
            contents = Odyssey.instance.server.createInventory(this, 45, title(heading, layout, icons.keys))
            icons.forEach(contents::setItem)
            player.openInventory(contents)
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun open(event: PlayerInteractEvent) {
        if (event.hand != EquipmentSlot.HAND || event.item?.getItemNameFromData() != Item.CAULDRON_CODEX.name) return
        when (event.action) {
            Action.RIGHT_CLICK_AIR -> Unit
            Action.RIGHT_CLICK_BLOCK -> {
                val type = event.clickedBlock?.type
                if ((type != Material.CAULDRON && type != Material.WATER_CAULDRON) ||
                    event.useInteractedBlock() == Event.Result.DENY
                ) return
                event.setUseInteractedBlock(Event.Result.DENY)
            }
            else -> return
        }
        event.setUseItemInHand(Event.Result.DENY)
        index(event.player)
    }

    @EventHandler(ignoreCancelled = true)
    fun click(event: InventoryClickEvent) {
        val inventory = event.view.topInventory
        val page = inventory.getHolder(false) as? Page ?: return
        event.isCancelled = true
        if (event.click != ClickType.LEFT && event.click != ClickType.RIGHT) return
        if (!event.cursor.isEmpty) return
        val player = event.whoClicked as? Player ?: return
        val navigate = page.links[event.rawSlot] ?: return
        player.scheduler.run(Odyssey.instance, {
            if (player.openInventory.topInventory == inventory) navigate(player)
        }, null)
    }

    @EventHandler(ignoreCancelled = true)
    fun drag(event: InventoryDragEvent) {
        if (event.view.topInventory.getHolder(false) is Page) event.isCancelled = true
    }

    private fun index(player: Player) {
        val page = Page(Component.text(TITLE), Layout.INDEX)
        val chapters = CauldronRecipes.allRecipes.groupBy { it.blend }
        page.showItem(13, brewInstructions())
        for ((chapter, slot) in Chapter.entries.zip(listOf(28, 31, 34))) {
            val recipes = chapters[chapter.blend].orEmpty()
            val preview = recipes.firstOrNull()?.previewResult() ?: continue
            page.link(slot, decorate(preview.asOne(), Component.text(chapter.title), "${recipes.size} recipes", "Open chapter")) {
                chapter(it, chapter)
            }
        }
        page.open(player)
    }

    private fun chapter(player: Player, chapter: Chapter) {
        val page = Page(Component.text(chapter.title), Layout.CHAPTER)
        val recipes = CauldronRecipes.allRecipes.filter { it.blend == chapter.blend }
        val firstSlot = 18 + (9 - recipes.size) / 2
        for ((index, recipe) in recipes.withIndex()) {
            page.link(firstSlot + index, decorate(recipe.previewResult().asOne(), recipeName(recipe), "Open recipe")) {
                detail(it, chapter, recipe)
            }
        }
        page.link(40, decorate(ParchmentButton.BACK.icon(), Component.text("Index")), ::index)
        page.open(player)
    }

    private fun detail(player: Player, chapter: Chapter, recipe: CauldronAlchemyRecipe) {
        val page = Page(recipeName(recipe), Layout.DETAIL)
        val result = recipe.previewResult()
        page.showItem(13, decorate(result.asOne(), recipeName(recipe), "Yield: ${result.amount}"))
        val soulHeat = Material.SOUL_CAMPFIRE in recipe.fuels
        page.showItem(11, if (soulHeat) {
            decorate(ItemStack(Material.SOUL_CAMPFIRE), Component.text("Soul heat"), "Soul fire or a lit soul campfire")
        } else {
            decorate(ItemStack(Material.CAMPFIRE), Component.text("Heat"), "Fire or a lit campfire")
        })
        page.showItem(15, brewInstructions())

        val potionCount = recipe.ingredients.count {
            it is IngredientChoice.AnyEffectChoice || it is IngredientChoice.PotionEffectChoice
        }
        val ingredients = if (recipe.blend == ConcoctionBlend.CUSTOM) {
            listOf(potionIngredient("$potionCount Potions with Effects", "Drop each potion separately.")) +
                recipe.ingredients.filterNot { it is IngredientChoice.AnyEffectChoice }.map(::ingredient)
        } else {
            recipe.ingredients.map(::ingredient)
        }
        val slots = when (ingredients.size) {
            2 -> listOf(30, 32)
            3 -> listOf(29, 31, 33)
            else -> (29..33).filter { it != 31 }
        }
        for ((slot, item) in slots.zip(ingredients)) page.showItem(slot, item)

        page.link(38, decorate(ParchmentButton.BACK.icon(), Component.text(chapter.title))) { chapter(it, chapter) }
        page.link(42, decorate(ItemStack(Material.BOOK), Component.text("Index")), ::index)
        recipe.blend?.let { blend ->
            val concentration = (blend.concentration(potionCount) * 100).roundToInt()
            page.showItem(40, decorate(ItemStack(Material.PAPER), Component.text("Blend Concentration"),
                "Timed effects use $concentration% of the input duration."))
        }
        page.open(player)
    }

    private fun brewInstructions(): ItemStack = decorate(ItemStack(Material.CAULDRON), Component.text("How to Brew"),
        "Heat the cauldron from below.",
        "Drop the ingredients in first, then add water.",
        "Keep it heated for ${CauldronBrewTask.BREW_TICKS / 20} seconds.",
        "Each batch spends one water level.",
    )

    private fun recipeName(recipe: CauldronAlchemyRecipe): Component =
        if (recipe.blend == ConcoctionBlend.CUSTOM) {
            val count = recipe.ingredients.count { it is IngredientChoice.AnyEffectChoice }
            Component.text("Custom Blend · $count Potions")
        } else recipe.previewResult().effectiveName()

    private fun ingredient(choice: IngredientChoice): ItemStack {
        val amount = choice.amount
        return when (choice) {
            is IngredientChoice.MaterialChoice -> decorate(ItemStack(choice.material, amount), Component.translatable(choice.material.translationKey()), quantity(amount))
            is IngredientChoice.OdysseyItemChoice -> choice.item.newItemStack(amount).let {
                decorate(it, it.effectiveName(), quantity(amount))
            }
            is IngredientChoice.SpecificChoice -> decorate(choice.itemStack.asQuantity(amount), choice.itemStack.effectiveName(), quantity(amount))
            is IngredientChoice.ItemNameChoice -> decorate(ItemStack(Material.PAPER), Component.text(choice.itemName), quantity(amount))
            is IngredientChoice.PotionTypeChoice -> ItemStack(Material.POTION).apply {
                setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents().potion(choice.potionType))
            }
            is IngredientChoice.PotionEffectChoice -> ItemStack(Material.POTION).apply {
                setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents().customColor(choice.effectType.color))
            }.let { potion ->
                val key = choice.effectType.key
                val name = Component.text("Potion with ").append(Component.translatable("effect.${key.namespace}.${key.key}"))
                hidePotionDetails(decorate(potion, name, "Drop one potion with this effect."))
            }
            is IngredientChoice.AnyEffectChoice -> potionIngredient("Potion with Effects", "Drop one potion.")
            is IngredientChoice.AnySingleEffectChoice -> potionIngredient("Potion with One Effect", "Drop one potion.")
        }
    }

    private fun potionIngredient(name: String, vararg notes: String): ItemStack =
        hidePotionDetails(decorate(ItemStack(Material.POTION), Component.text(name), *notes))

    private fun hidePotionDetails(item: ItemStack): ItemStack = item.apply {
        setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
            .addHiddenComponents(DataComponentTypes.POTION_CONTENTS))
    }

    private fun quantity(amount: Int): String = "Drop one stack of $amount."

    private fun decorate(item: ItemStack, name: Component, vararg notes: String): ItemStack = item.apply {
        editMeta { meta ->
            meta.displayName(name.color(darkTeal).decoration(TextDecoration.ITALIC, false))
            meta.lore(notes.map { Component.text(it, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false) } + meta.lore().orEmpty())
        }
    }

    private fun title(text: Component, layout: Layout, slots: Set<Int>): Component {
        val title = Component.text().append(artwork("page")).append(artwork("section.${layout.key}"))
        for (slot in slots.sorted()) title.append(artwork("slot.$slot"))
        return title.append(text.color(ink)).build()
    }

    private fun artwork(key: String): Component =
        Component.translatable("odyssey.ui.cauldron_codex.$key", "").font(font).color(NamedTextColor.WHITE)
}
