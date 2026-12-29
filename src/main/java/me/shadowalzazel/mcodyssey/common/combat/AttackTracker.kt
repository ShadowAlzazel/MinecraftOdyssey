package me.shadowalzazel.mcodyssey.common.combat

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent
import org.bukkit.Bukkit
import org.bukkit.damage.DamageSource
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.inventory.EquipmentSlot
import java.util.UUID

/**
 * Remembers how a hit started, because the damage event can't tell:
 *   - the attack charge, which the game resets before the damage event fires
 *   - whether the off-hand weapon is attacking
 *   - whether the plugin dealt the damage itself (area sweeps, thrown weapons)
 */
object AttackTracker : Listener {

    /** `isHeldCharge` is a hit from holding a pike or battlesaw forward, which has no attack charge. */
    data class Attack(
        val target: UUID,
        val tick: Int,
        val charge: Double,
        val isOffHand: Boolean,
        val isHeldCharge: Boolean,
    )

    private val lastAttacks = mutableMapOf<UUID, Attack>()
    private var offHandAttacker: UUID? = null
    private var directHitTarget: UUID? = null

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun attackStartHandler(event: PrePlayerAttackEntityEvent) {
        val player = event.player
        val isHeldCharge = player.hasActiveItem() && player.activeItemHand == EquipmentSlot.HAND
        lastAttacks[player.uniqueId] = Attack(
            target = event.attacked.uniqueId,
            tick = Bukkit.getCurrentTick(),
            charge = if (isHeldCharge) 1.0 else player.attackCooldown.toDouble(),
            isOffHand = offHandAttacker == player.uniqueId,
            isHeldCharge = isHeldCharge,
        )
    }

    fun currentAttack(player: Player, target: Entity): Attack? =
        lastAttacks[player.uniqueId]?.takeIf { it.target == target.uniqueId && it.tick == Bukkit.getCurrentTick() }

    fun chargeOf(attacker: LivingEntity): Double =
        lastAttacks[attacker.uniqueId]?.takeIf { it.tick == Bukkit.getCurrentTick() }?.charge ?: 1.0

    fun duringOffHandAttack(player: Player, attack: () -> Unit) {
        offHandAttacker = player.uniqueId
        try { attack() } finally { offHandAttacker = null }
    }

    /** Damage that already is the final weapon damage, so the held weapon's stats are not applied to it. */
    fun dealDirectHit(target: LivingEntity, damage: Double, source: DamageSource) {
        directHitTarget = target.uniqueId
        try { target.damage(damage, source) } finally { directHitTarget = null }
    }

    /** True once per direct hit, so attacks that an enchantment starts in response count as normal attacks. */
    fun consumeDirectHit(target: Entity): Boolean {
        if (directHitTarget != target.uniqueId) return false
        directHitTarget = null
        return true
    }
}
