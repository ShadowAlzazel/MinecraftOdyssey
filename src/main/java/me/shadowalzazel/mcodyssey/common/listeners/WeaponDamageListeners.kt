package me.shadowalzazel.mcodyssey.common.listeners

import me.shadowalzazel.mcodyssey.common.combat.AreaSweep
import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import me.shadowalzazel.mcodyssey.common.combat.AttackTracker
import me.shadowalzazel.mcodyssey.common.combat.CombatStats
import me.shadowalzazel.mcodyssey.common.combat.DamageCalculator
import me.shadowalzazel.mcodyssey.common.combat.WeaponStats
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent.DamageCause

/** Melee damage of Odyssey weapons. Runs first, so enchantments and armor build on the finished weapon hit. */
object WeaponDamageListeners : Listener, AttackHelper, DataTagManager {

    private var isAreaSweeping = false

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun weaponDamageHandler(event: EntityDamageByEntityEvent) {
        val player = event.damager as? Player ?: return
        val victim = event.entity as? LivingEntity ?: return
        if (event.cause != DamageCause.ENTITY_ATTACK && event.cause != DamageCause.ENTITY_SWEEP_ATTACK) return
        if (AttackTracker.consumeDirectHit(victim)) return
        if (event.damage <= 0.0) return

        val weaponType = player.inventory.itemInMainHand.getStringTag(ItemDataTags.TOOL_TYPE) ?: return
        val stats = WeaponStats.of(weaponType)

        if (event.cause == DamageCause.ENTITY_SWEEP_ATTACK) {
            sweepHit(event, victim, stats)
        } else {
            val attack = AttackTracker.currentAttack(player, victim) ?: return
            mainHit(event, player, victim, stats, attack)
        }
    }

    private fun mainHit(
        event: EntityDamageByEntityEvent,
        player: Player,
        victim: LivingEntity,
        stats: WeaponStats,
        attack: AttackTracker.Attack,
    ) {
        event.damage = maxOf(0.0, event.damage - DamageCalculator.unarmedShare(player, attack, event.isCritical))
        event.damage *= DamageCalculator.handMultiplier(player, stats, attack.isOffHand)
        applyTraits(event, victim, stats, attack.charge)
        if (event.isCritical) event.damage *= DamageCalculator.critAdjustment(stats)
        event.damage *= DamageCalculator.rangeFalloff(stats, player, victim)

        stats.areaSweep?.let { areaSweep(player, victim, event.damage, it) }
    }

    /** An enchantment can attack again from inside a sweep. That attack must not start another sweep. */
    private fun areaSweep(player: Player, victim: LivingEntity, damage: Double, sweep: AreaSweep) {
        if (isAreaSweeping) return
        isAreaSweeping = true
        try {
            doWeaponAOESweep(player, victim, damage, Math.toRadians(sweep.degrees), sweep.radius)
        } finally {
            isAreaSweeping = false
        }
    }

    private fun sweepHit(event: EntityDamageByEntityEvent, victim: LivingEntity, stats: WeaponStats) {
        event.damage = maxOf(0.0, event.damage - CombatStats.VANILLA_SWEEP_DAMAGE) + stats.sweepDamage
        // The game only sweeps on charged attacks
        applyTraits(event, victim, stats, charge = 1.0)
    }

    /** True damage goes straight to health, so armor can't soften it. */
    private fun applyTraits(event: EntityDamageByEntityEvent, victim: LivingEntity, stats: WeaponStats, charge: Double) {
        if (victim.isDead) return
        val traits = DamageCalculator.traitDamage(stats, victim, charge)
        if (traits.trueDamage > 0.0) victim.health = maxOf(0.0, victim.health - traits.trueDamage)
        event.damage = maxOf(0.0, event.damage - traits.trueDamage + traits.bonus)
    }
}
