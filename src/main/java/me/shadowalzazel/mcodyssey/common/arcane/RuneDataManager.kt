package me.shadowalzazel.mcodyssey.common.arcane

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.AugmentRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.ModifierRune
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.inventory.ItemStack

/**
 * Reads and writes a spell as one serialized string on any item.
 *
 *   spell := [ "@" sourceName ";" ] token { ";" token }
 *   token := runeName [ ":" doubleValue ]
 *
 * Separators are ";" and ":", not ".", because tuned values like "16.0" contain a dot.
 */
@Suppress("UnstableApiUsage")
interface RuneDataManager : DataTagManager {
    fun serializeSpell(runes: List<ArcaneRune>, source: ArcaneSource? = null): String {
        val body = runes.joinToString(";") { runeToken(it) }
        return if (source != null) "@${source.name};$body" else body
    }

    fun deserializeSpell(data: String): Pair<ArcaneSource?, List<ArcaneRune>> {
        var body = data
        var source: ArcaneSource? = null
        if (body.startsWith("@")) {
            val cut = body.indexOf(';')
            val srcName = if (cut >= 0) body.substring(1, cut) else body.substring(1)
            source = arcaneSourceByName(srcName)
            body = if (cut >= 0) body.substring(cut + 1) else ""
        }
        val runes = body.split(";")
            .filter { it.isNotEmpty() }
            .mapNotNull { token ->
                val i = token.indexOf(':')
                val runeName = if (i >= 0) token.substring(0, i) else token
                val arg = if (i >= 0) token.substring(i + 1).toDoubleOrNull() else null
                ArcaneRune.fromNameID(runeName, arg)
            }
        return source to runes
    }

    private fun runeToken(r: ArcaneRune): String = when (r) {
        is ModifierRune.Source -> r.name
        is ModifierRune        -> "${r.name}:${r.value}"
        is AugmentRune.Heal    -> "${r.name}:${r.value}"
        is AugmentRune.Break   -> "${r.name}:${r.value}"
        else                   -> r.name
    }

    private fun arcaneSourceByName(name: String): ArcaneSource? = when (name) {
        "fire"    -> ArcaneSource.Fire
        "frost"   -> ArcaneSource.Frost
        "magic"   -> ArcaneSource.Magic
        "void"    -> ArcaneSource.Void
        "radiant" -> ArcaneSource.Radiant
        "soul"    -> ArcaneSource.Soul
        "aero"    -> ArcaneSource.Aero
        else      -> null
    }

    fun storeSpell(item: ItemStack, runes: List<ArcaneRune>, source: ArcaneSource? = null) {
        item.setStringTag(ItemDataTags.INSCRIBED_RUNES, serializeSpell(runes, source))
    }

    fun readSpell(item: ItemStack): Pair<ArcaneSource?, List<ArcaneRune>>? {
        val data = item.getStringTag(ItemDataTags.INSCRIBED_RUNES) ?: return null
        val (source, runes) = deserializeSpell(data)
        return if (runes.isEmpty()) null else source to runes
    }

    fun readInscribedRunes(item: ItemStack): List<ArcaneRune>? = readSpell(item)?.second

    fun storeInscribedRunes(item: ItemStack, runes: List<ArcaneRune>) = storeSpell(item, runes, null)

    fun readBundledRunes(item: ItemStack): List<ArcaneRune>? {
        val bundleContents = item.getData(DataComponentTypes.BUNDLE_CONTENTS) ?: return null
        val runeItems = bundleContents.contents()
        val runes = mutableListOf<ArcaneRune>()
        for (i in runeItems) {
            val runeID = i.getStringTag(ItemDataTags.STORED_ARCANE_RUNE)
            val namedRune = ArcaneRune.fromNameID(runeID ?: "none")
            if (namedRune == null) {
                val directRune = ArcaneRune.fromRawItem(i) ?: continue
                runes.add(directRune)
            } else {
                runes.add(namedRune)
            }
        }
        return if (runes.isEmpty()) null else runes
    }
}