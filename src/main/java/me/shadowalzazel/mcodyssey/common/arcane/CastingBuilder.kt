package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.ModifierRune
import org.bukkit.Particle
import org.bukkit.damage.DamageType

data class CastingBuilder(
    var damage: Double = 0.0,
    var damageType: DamageType = DamageType.MAGIC,
    var particle: Particle = Particle.WITCH,
    var range: Double = 0.0,
    var spread: Double = 0.0,
    var speed: Double = 0.5,
    var aimAssist: Double = 0.0,
    var delayInTicks: Long = 0L,
    var gravity: Boolean = true,
    var invert: Boolean = false,
    val storedRunes: MutableList<ArcaneRune> = mutableListOf()
) {
    fun storeRune(rune: ArcaneRune) {
        storedRunes.add(rune)
    }

    fun applyModifier(rune: ModifierRune) {
        when (rune) {
            is ModifierRune.Amplify     -> damage       *= rune.value
            is ModifierRune.Range       -> range        *= rune.value
            is ModifierRune.Spread      -> spread       *= rune.value
            is ModifierRune.Speed       -> speed        *= rune.value

            is ModifierRune.Convergence -> aimAssist    += rune.value
            is ModifierRune.Delay       -> delayInTicks += (rune.value * 20).toLong()
            is ModifierRune.Gravity     -> gravity = true
            is ModifierRune.Invert      -> invert = true
            is ModifierRune.Source      -> { damageType = rune.damageType; particle = rune.particle }
            else -> {}
        }
    }

    fun buildStored() {
        if (storedRunes.isEmpty()) return
        for (r in storedRunes) if (r is ModifierRune) applyModifier(r)
        storedRunes.clear()
    }
}