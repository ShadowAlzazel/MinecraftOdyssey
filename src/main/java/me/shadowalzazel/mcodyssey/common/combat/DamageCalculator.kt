package me.shadowalzazel.mcodyssey.common.combat

import me.shadowalzazel.mcodyssey.common.combat.CombatStats.VANILLA_CRIT_MULTIPLIER
import me.shadowalzazel.mcodyssey.common.combat.CombatStats.VANILLA_UNCHARGED_DAMAGE
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player

/** Weapon damage formulas. Only math: nothing here changes an entity or an event. */
object DamageCalculator {

    class TraitDamage(val trueDamage: Double, val bonus: Double)

    /**
     * Odyssey weapons list their full damage, but the game adds it to the 1 damage of an empty hand.
     * This is how much that 1 has become in the finished hit, after charge and crit scaling.
     */
    fun unarmedShare(player: Player, attack: AttackTracker.Attack, isCrit: Boolean): Double {
        val attribute = player.getAttribute(Attribute.ATTACK_DAMAGE) ?: return 0.0
        if (attack.isHeldCharge) return attribute.baseValue

        val flatTotal = attribute.baseValue + attribute.modifiers
            .filter { it.operation == AttributeModifier.Operation.ADD_NUMBER }
            .sumOf { it.amount }
        if (flatTotal <= 0.0) return 0.0
        val unarmed = attribute.baseValue * (attribute.value / flatTotal)
        val crit = if (isCrit) VANILLA_CRIT_MULTIPLIER else 1.0
        return unarmed * chargeScale(attack.charge) * crit
    }

    private fun chargeScale(charge: Double): Double =
        VANILLA_UNCHARGED_DAMAGE + (1.0 - VANILLA_UNCHARGED_DAMAGE) * charge * charge

    fun handMultiplier(player: Player, stats: WeaponStats, isOffHand: Boolean): Double = when {
        isOffHand -> CombatStats.DUAL_WIELD_EFFICIENCY
        stats.twoHanded && player.inventory.itemInOffHand.isEmpty -> CombatStats.TWO_HANDED_DAMAGE
        else -> 1.0
    }

    fun traitDamage(stats: WeaponStats, victim: LivingEntity, charge: Double): TraitDamage {
        val armor = victim.getAttribute(Attribute.ARMOR)?.value ?: 0.0
        val lacerating = maxOf(stats.lacerating - armor, 0.0)
        val bludgeoning = minOf(stats.bludgeoning, armor / 2.0)
        return TraitDamage(
            trueDamage = minOf(stats.trueDamage, armor) * charge,
            bonus = (lacerating + bludgeoning) * charge,
        )
    }

    /** The game has already applied its own crit, so this only makes up the difference. */
    fun critAdjustment(stats: WeaponStats): Double = (1.0 + stats.critBonus) / VANILLA_CRIT_MULTIPLIER

    fun rangeFalloff(stats: WeaponStats, player: Player, victim: LivingEntity): Double {
        val minimumRange = stats.minimumRange ?: return 1.0
        val closest = minOf(
            player.eyeLocation.distance(victim.location),
            player.eyeLocation.distance(victim.eyeLocation),
        )
        return minOf(closest / minimumRange, 1.0)
    }
}
