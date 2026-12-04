package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.util.AttributeManager
import org.bukkit.entity.LivingEntity
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason

/**
 * An immutable, composable bundle of attribute modifiers, declared once and applied anywhere:
 *     val EDGE = statProfile {
 *         attack(3.0, AttributeTags.MOB_EDGE_ATTACK_BONUS)
 *         health(15.0, AttributeTags.MOB_EDGE_HEALTH_BONUS)
 *     }
 *     EDGE.applyTo(mob)
 */
class StatProfile private constructor(private val ops: List<(LivingEntity) -> Unit>) {

    fun applyTo(mob: LivingEntity) = ops.forEach { it(mob) }

    operator fun plus(other: StatProfile) = StatProfile(ops + other.ops)

    companion object {
        val EMPTY = StatProfile(emptyList())
        internal fun of(ops: List<(LivingEntity) -> Unit>) = StatProfile(ops)
    }

    class Builder : AttributeManager {
        private val ops = mutableListOf<(LivingEntity) -> Unit>()

        fun health(amount: Double, tag: String) = op {
            it.setHealthAttribute(amount, tag)
            it.heal(amount, RegainReason.CUSTOM)
        }

        fun attack(amount: Double, tag: String) = op { it.addAttackAttribute(amount, tag) }
        fun armor(amount: Double, tag: String) = op { it.addArmorAttribute(amount, tag) }
        fun speed(amount: Double, tag: String) = op { it.addSpeedAttribute(amount, tag) }
        fun step(amount: Double, tag: String) = op { it.addStepAttribute(amount, tag) }
        fun scale(amount: Double, tag: String) = op { it.addScaleAttribute(amount, tag) }
        fun reach(amount: Double, tag: String) = op { it.addReachAttribute(amount, tag) }

        fun custom(action: (LivingEntity) -> Unit) = op(action)

        private fun op(action: (LivingEntity) -> Unit) = apply { ops += action }

        fun build() = StatProfile.of(ops.toList())
    }
}

fun statProfile(block: StatProfile.Builder.() -> Unit): StatProfile =
    StatProfile.Builder().apply(block).build()