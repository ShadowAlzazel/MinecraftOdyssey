package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.AugmentRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.CastingRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.DomainRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.ModifierRune
import org.bukkit.entity.LivingEntity

/**
 * Runs a linear rune sequence, left to right. Each casting rune fires a sub-cast, and the runes
 * after it continue from wherever that cast ended (impact point, entity hit, ...).
 *
 * Chaining uses a completion callback, not polling: synchronous forms (Beam, Zone, Disperse)
 * finish immediately, projectiles (Ball, Bolt) finish on impact. That is what lets
 * `[Bolt, Next, Zone]` wait for the bolt to land before dropping the zone on it.
 */
class ArcaneSpell(
    val source: ArcaneSource,
    private val originalContext: CastingContext,
    private val runeSequence: List<ArcaneRune>,
    private val budget: CastBudget = CastBudget(),
    isBranch: Boolean = false
) {
    private val runeCount = runeSequence.size
    private var seqCounter = 0

    private val context: CastingContext

    // Safety valve for future loop runes (Coda / Repeat) so a spell can never run away.
    private var castsRun = 0
    private val maxCasts = 64

    init {
        // Ignore the caster by default: convert to a target and add to the ignore list.
        // Branches inherit the parent's ignore list (via the cloned context), so only the
        // ROOT spell adds the caster — otherwise every hit re-appends it.
        if (!isBranch) originalContext.ignoredTargets.add(originalContext.caster.convertToTarget())
        context = originalContext.clone()
    }

    fun isFinished(): Boolean = seqCounter >= runeCount

    fun castSpell() = advance()

    private fun advance() {
        if (seqCounter >= runeCount || castsRun >= maxCasts) return
        castsRun++
        runNextCycle(onComplete = ::advance)
    }

    private fun runNextCycle(onComplete: () -> Unit) {
        val builder = CastingBuilder().apply {
            damageType = source.damageType
            particle = source.particle
        }
        var castingRune: CastingRune? = null

        while (seqCounter < runeCount) {
            val rune = runeSequence[seqCounter]
            seqCounter++
            when (rune) {
                DomainRune.Link -> {  }
                is ModifierRune -> builder.storeRune(rune)
                is DomainRune   -> rune.change(originalContext, context)
                is AugmentRune  -> rune.effect(context)
                is CastingRune  -> { castingRune = rune; break }
            }
        }

        val form = castingRune
        if (form != null) {
            form.assemble(builder)
            builder.buildStored()

            if (seqCounter < runeCount && runeSequence[seqCounter] is DomainRune.Link) {
                seqCounter++
                val reaction = runeSequence.subList(seqCounter, runeCount).toList()
                if (reaction.isNotEmpty()) {
                    context.chainSpawner = { hit -> spawnBranch(context, reaction, hit) }
                }
                seqCounter = runeCount
            }

            form.cast(source, context, builder, onComplete)
        } else {
            onComplete()
        }
    }

    private fun spawnBranch(template: CastingContext, tail: List<ArcaneRune>, hit: ArcaneTarget) {
        if (tail.isEmpty()) return
        val child = template.clone()
        child.target = hit
        val e = hit.entityTarget
        if (e is LivingEntity) child.targetLocation = e.eyeLocation
        ArcaneSpell(source, child, tail, budget, isBranch = true).castSpell()
    }
}

/** Shared cast budget so a whole tree of branches can never run away. */
class CastBudget(var remaining: Int = 64) {
    fun tryConsume(): Boolean = if (remaining > 0) { remaining--; true } else false
}