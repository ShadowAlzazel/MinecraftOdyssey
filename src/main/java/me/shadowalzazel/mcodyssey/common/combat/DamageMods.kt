package me.shadowalzazel.mcodyssey.common.combat

/** Collects the damage changes of enchantments, so their order doesn't matter. */
class DamageMods {
    var multiplier: Double = 1.0
    var flat: Float = 0.0f
    var percent: Float = 0.0f
    var postPercent: Float = 1.0f

    fun applyTo(damage: Double): Double =
        maxOf(0.0, (damage * multiplier + flat) * (1 + percent) * postPercent)
}
