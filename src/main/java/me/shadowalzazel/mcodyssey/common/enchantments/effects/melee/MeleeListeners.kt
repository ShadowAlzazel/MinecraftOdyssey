@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.melee

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.BlocksAttacks
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.TypedKey
import me.shadowalzazel.mcodyssey.common.combat.AttackTracker
import me.shadowalzazel.mcodyssey.common.combat.DamageMods
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import org.bukkit.Material
import org.bukkit.damage.DamageType
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.inventory.ItemStack

internal data class MeleeEnchantContext(
    val eventDamage: Double,
    val attacker: LivingEntity,
    val victim: LivingEntity,
    val attackPower: Double,
    val level: Int,
    val mods: DamageMods,
    val isCritical: Boolean
)

object MeleeListeners : Listener, EnchantmentManager {
    private fun bypassesBlock(comp: BlocksAttacks, damageType: DamageType): Boolean {
        val tagKeySet = comp.bypassedBy() ?: return false
        val incoming = TypedKey.create(RegistryKey.DAMAGE_TYPE, damageType.key)
        return tagKeySet.contains(incoming)
    }


    @Suppress("DEPRECATION")
    private fun blockingItem(event: EntityDamageByEntityEvent): ItemStack? {
        val victim = event.entity as? Player ?: return null
        if (!victim.isBlocking) return null

        val item = victim.activeItem
        val comp = item.getData(DataComponentTypes.BLOCKS_ATTACKS) ?: return null

        // this damage type slips past the block entirely -> not a parry
        if (bypassesBlock(comp, event.damageSource.damageType)) return null
        if (item.type == Material.SHIELD &&
            (!event.isApplicable(EntityDamageEvent.DamageModifier.BLOCKING) ||
                event.getDamage(EntityDamageEvent.DamageModifier.BLOCKING) >= 0.0)
        ) return null

        return item
    }

    private fun processWeapon(
        event: EntityDamageByEntityEvent,
        attacker: LivingEntity,
        victim: LivingEntity,
        weapon: ItemStack,
        attackPower: Double,
        handlerFor: (String) -> ((MeleeEnchantContext) -> Unit)?,
        mods: DamageMods,
    ) {
        for ((enchant, level) in weapon.enchantments) {
            val handler = handlerFor(enchant.getNameId()) ?: continue
            handler(MeleeEnchantContext(
                event.damage,
                attacker,
                victim,
                attackPower,
                level,
                mods,
                event.isCritical
            ))
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun mainMeleeDamageHandler(event: EntityDamageByEntityEvent) {
        if (event.entity !is LivingEntity) return
        if (event.cause != EntityDamageEvent.DamageCause.ENTITY_ATTACK &&
            event.cause != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) return

        val attacker = if (event.damager is LivingEntity) {
            event.damager as LivingEntity
        } else {
            event.damageSource.causingEntity
        }
        if (attacker !is LivingEntity) return

        val victim = event.entity as LivingEntity
        val weapon = attacker.equipment?.itemInMainHand
        val attackPower = AttackTracker.chargeOf(attacker)
        val damageMods = DamageMods()
        val blockedAttack = blockingItem(event)

        if (blockedAttack != null) {
            MeleeBlockEffects.onBlock(victim, attacker, blockedAttack)
            return
        }

        if (weapon != null) {
            processWeapon(event, attacker, victim, weapon, attackPower, MeleeDamageEffects::handlerFor, damageMods)
        }

        val shield = attacker.getShield()
        if (shield != null) {
            processWeapon(event, attacker, victim, shield, attackPower, MeleeDamageEffects::handlerFor, damageMods)
        }

        event.damage = damageMods.applyTo(event.damage)

        if (weapon != null) {
            processWeapon(event, attacker, victim, weapon, attackPower, MeleeHitEffects::handlerFor, damageMods)
        }

        MeleeBlockEffects.finishAttack(attacker)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun confirmedBlock(event: EntityDamageByEntityEvent) {
        when (event.cause) {
            EntityDamageEvent.DamageCause.PROJECTILE -> ProjectileBlockEffects.onHit(event)
            EntityDamageEvent.DamageCause.ENTITY_ATTACK, EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK -> {
                val aggressor = event.damager as? LivingEntity ?: return
                val shield = blockingItem(event)?.takeIf { it.type == Material.SHIELD } ?: return
                MeleeBlockEffects.onConfirmedShieldBlock(event.entity, aggressor, shield)
            }
            else -> Unit
        }
    }

    @EventHandler
    fun mainMeleeDeathHandler(event: EntityDeathEvent) = MeleeAftermathEffects.onDeath(event)

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun reaperKill(event: EntityDeathEvent) = MeleeAftermathEffects.reaperKill(event)

    @EventHandler
    fun entityKnockBackHandler(event: EntityKnockbackByEntityEvent) = MeleeAftermathEffects.onKnockback(event)
}
