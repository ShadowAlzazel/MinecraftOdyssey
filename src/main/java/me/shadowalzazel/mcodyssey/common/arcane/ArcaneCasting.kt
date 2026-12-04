package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import org.bukkit.entity.LivingEntity
import org.bukkit.inventory.ItemStack

/**
 * The single place spells are launched: from an item's stored sequence, a serialized spell
 * string, or an explicit rune list.
 *
 * Casting never consumes or edits runes. The pen's dialog edits sequences; physical runes are
 * only spent when a final spell is inscribed.
 */
object ArcaneCasting : RuneDataManager {
    fun castFromItem(
        item: ItemStack,
        context: CastingContext,
        fallbackSource: ArcaneSource = ArcaneSource.Magic
    ): Boolean {
        val (storedSource, runes) = readSpell(item) ?: return false
        val source = storedSource ?: ArcaneSource.getSourceFromRawItem(item) ?: fallbackSource
        return launch(source, context, runes)
    }

    fun castSpellString(
        data: String,
        context: CastingContext,
        fallbackSource: ArcaneSource = ArcaneSource.Magic
    ): Boolean {
        val (storedSource, runes) = deserializeSpell(data)
        return launch(storedSource ?: fallbackSource, context, runes)
    }

    fun castSequence(
        source: ArcaneSource,
        context: CastingContext,
        runes: List<ArcaneRune>): Boolean =
        launch(source, context, runes)

    fun basicContext(caster: LivingEntity): CastingContext {
        val eye = caster.eyeLocation
        return CastingContext(
            caster = ArcaneCaster(entityCaster = caster),
            world = caster.world,
            castingLocation = eye,
            direction = eye.direction
        )
    }

    private fun launch(source: ArcaneSource, context: CastingContext, runes: List<ArcaneRune>): Boolean {
        if (runes.isEmpty()) return false
        ArcaneSpell(source, context, runes).castSpell()
        return true
    }
}