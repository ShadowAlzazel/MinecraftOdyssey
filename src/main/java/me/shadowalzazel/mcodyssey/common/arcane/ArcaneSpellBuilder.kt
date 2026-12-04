package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.arcane.runes.*
import me.shadowalzazel.mcodyssey.common.arcane.CastingContext
import org.bukkit.inventory.ItemStack

@Deprecated("Outdated API", level=DeprecationLevel.WARNING)
class ArcaneSpellBuilder(
    arcaneItem: ItemStack,
    additionalItems: List<ItemStack> = listOf(),
    providedRunes: List<ArcaneRune>? = null,
    providedSource: ArcaneSource? = null
) : RuneDataManager {

    private var arcaneSource: ArcaneSource? = null
    private var isBuildable: Boolean = true
    private val runeSequence: MutableList<ArcaneRune> = mutableListOf()

    init {
        val itemSource = ArcaneSource.getSourceFromRawItem(arcaneItem)
        if (providedSource != null) {
            arcaneSource = providedSource
        }
        else if (itemSource != null) {
            arcaneSource = itemSource
        }
        else {
            isBuildable = false
        }
        val itemName = arcaneItem.getItemNameId()
        if (itemName == "spell_scroll") {
            val inscribedRunes = readInscribedRunes(arcaneItem)
            if (inscribedRunes == null) {
                isBuildable = false
            }
            else {
                insertSequence(inscribedRunes)
            }
        }
        else {
            readRunesFromItemList(additionalItems)
        }
        if (providedRunes != null) {
            insertSequence(providedRunes)
        }
    }

    private fun readRunesFromItemList(items: List<ItemStack>) {
        val runeList = mutableListOf<ArcaneRune>()
        val unPackedItems = items

        for (item in unPackedItems) {
            val itemRune = ArcaneRune.getRuneFromItem(item) ?: continue
            runeList.add(itemRune)
        }
        if (runeList.isEmpty()) {
            return
        }
        insertSequence(runeList)
    }

    fun canBuildSpell(): Boolean {
        return isBuildable
    }

    fun getRuneSequence(): List<ArcaneRune> {
        return runeSequence
    }

    fun insertSequence(runeList: List<ArcaneRune>) {
        for (r in runeList) {
            runeSequence.add(r)
        }
    }

    fun buildSpell(context: CastingContext): ArcaneSpell {
        println("Making Spell with this sequence:")
        var index = 0
        for (r in runeSequence) {
            println("Rune [${index}] [${r.name}] $r")
            index += 1
        }
        println("")

        val spell = ArcaneSpell(arcaneSource!!, context, runeSequence)
        return spell
    }

    fun readRunesUnordered(items: List<ItemStack>): MutableList<ArcaneRune> {
        val runes = mutableListOf<ArcaneRune>()
        val addRunes: (ArcaneRune, Int) -> Unit = { item, count ->
            repeat(count) {
                runes.add(item)
            }
        }
        for (item in items) {
            val itemRune = ArcaneRune.getRuneFromItem(item) ?: continue
            addRunes(itemRune, items.size)
        }
        return runes
    }

    fun decompressUnorderedRunes(runes: MutableList<ArcaneRune>) {
        val runeSequence = mutableListOf<ArcaneRune>()
        var availableCasts = runes.count { it is CastingRune }
        var availableModifiers = runes.count { it is ModifierRune }
        var availableKernels = runes.count { it is DomainRune }
        var availableVars = runes.count { it is AugmentRune }

        val modifiersPerCast = availableModifiers / availableCasts
        val overflowModifiers = availableModifiers % availableCasts

        var listPointer = 0
        var runesRead = 0
        val runeCount = runes.count()

        for (i in 0 until  availableCasts) {
        }
    }

}