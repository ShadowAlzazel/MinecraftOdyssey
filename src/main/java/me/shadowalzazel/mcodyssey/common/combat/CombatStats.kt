package me.shadowalzazel.mcodyssey.common.combat

/**
 * Global combat numbers. Change combat balance here, and per weapon in [WeaponStats].
 *
 * How one hit is built up ([DamageCalculator] and WeaponDamageListeners):
 *   1. Weapon damage   ToolType base + ToolMaterial, scaled by the attack charge and crits by the game
 *   2. Hands           x TWO_HANDED_DAMAGE or x DUAL_WIELD_EFFICIENCY
 *   3. Weapon traits   true damage, lacerating, bludgeoning, sweep damage, minimum range, crit bonus
 *   4. Enchantments    (damage x multiplier + flat) x (1 + percent) x postPercent, see [DamageMods]
 *   5. Armor           enchantments of the attacker's and target's armor, then the game's own armor rules
 */
object CombatStats {
    /** Share of its own damage that an off-hand weapon deals. 1.0 = full damage, 1.5 = +50%. */
    const val DUAL_WIELD_EFFICIENCY = 1.0

    /** Damage of `twoHanded` weapons while the off-hand is empty. 1.0 = no bonus, 1.5 = 150%. */
    const val TWO_HANDED_DAMAGE = 1.0

    /** Extra damage of a critical hit. 0.5 = +50%. Weapons can have their own `critBonus`. */
    const val CRIT_BONUS = 0.5

    /** Share of incoming melee damage that a parry blocks. */
    const val PARRY_REDUCTION = 0.5F

    const val HITBOX_ASSIST = 0.3F
    const val BASE_ATTACK_RANGE = 3.0

    // What the game itself does. These describe vanilla, so they are not balance numbers.
    const val VANILLA_CRIT_MULTIPLIER = 1.5
    const val VANILLA_SWEEP_DAMAGE = 1.0
    const val VANILLA_UNCHARGED_DAMAGE = 0.2
}
